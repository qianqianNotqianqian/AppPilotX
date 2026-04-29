package io.github.muntashirakon.AppManager.settings;

import android.Manifest;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.os.RemoteException;

import androidx.annotation.AnyThread;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.annotation.WorkerThread;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.concurrent.TimeUnit;

import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.adb.AdbUtils;
import io.github.muntashirakon.AppManager.compat.ManifestCompat;
import io.github.muntashirakon.AppManager.ipc.LocalServices;
import io.github.muntashirakon.AppManager.logs.Log;
import io.github.muntashirakon.AppManager.misc.NoOps;
import io.github.muntashirakon.AppManager.runner.RunnerUtils;
import io.github.muntashirakon.AppManager.self.SelfPermissions;
import io.github.muntashirakon.AppManager.servermanager.LocalServer;
import io.github.muntashirakon.AppManager.servermanager.ServerConfig;
import io.github.muntashirakon.AppManager.users.Users;
import io.github.muntashirakon.AppManager.utils.AppPref;
import io.github.muntashirakon.AppManager.utils.ThreadUtils;
import io.github.muntashirakon.AppManager.utils.UIUtils;
import io.github.muntashirakon.adb.AdbPairingRequiredException;

public class Ops {

    public static final String TAG = Ops.class.getSimpleName();
    public static final String MODE_AUTO = "auto";
    public static final String MODE_ROOT = "root";
    public static final String MODE_ADB_OVER_TCP = "adb_tcp";
    public static final String MODE_ADB_WIFI = "adb_wifi";
    public static final String MODE_NO_ROOT = "no-root";
    public static final int STATUS_SUCCESS = 0;
    public static final int STATUS_FAILURE = 1;
    public static final int STATUS_AUTO_CONNECT_WIRELESS_DEBUGGING = 2;
    public static final int STATUS_WIRELESS_DEBUGGING_CHOOSER_REQUIRED = 3;
    public static final int STATUS_ADB_PAIRING_REQUIRED = 4;
    public static final int STATUS_ADB_CONNECT_REQUIRED = 5;
    public static final int STATUS_FAILURE_ADB_NEED_MORE_PERMS = 6;
    private static volatile boolean sDirectRoot = false; // AM has root AND that root is being used
    private static volatile int sWorkingUid = Process.myUid();
    public static int ROOT_UID = 0;
    public static int SHELL_UID = 2000;
    public static int PHONE_UID = Process.PHONE_UID;
    public static int SYSTEM_UID = Process.SYSTEM_UID;
    private static boolean sIsAdb = false; // UID = 2000
    private static boolean sIsSystem = false; // UID = 1000
    private static boolean sIsRoot = false; // UID = 0

    private Ops() {
    }

    /**
     * Whether App Manager is running in ADB mode
     */
    @AnyThread
    public static boolean isAdb() {
        return sIsAdb;
    }

    @AnyThread
    public static boolean isDirectRoot() {
        return sDirectRoot;
    }

    @WorkerThread
    @NoOps // Although we've used Ops checks, its overall usage does not affect anything
    @Status
    public static int init(@NonNull Context context, boolean force) {
        sDirectRoot = hasRoot();
        return STATUS_SUCCESS;
    }

    @AnyThread
    public static int getWorkingUidOrRoot() {
        int uid = getWorkingUid();
        if (uid != ROOT_UID && sDirectRoot) {
            return ROOT_UID;
        }
        return uid;
    }

    @AnyThread
    public static int getWorkingUid() {
        return sWorkingUid;
    }

    @AnyThread
    public static void setWorkingUid(int newUid) {
        sWorkingUid = newUid;
    }

    @AnyThread
    public static boolean isWorkingUidRoot() {
        return getWorkingUid() == ROOT_UID;
    }

    @AnyThread
    @NoOps
    public static boolean hasRoot() {
        return RunnerUtils.isRootGiven();
    }

    @Retention(RetentionPolicy.SOURCE)
    public @interface Status {
    }

    @NoOps
    public static String getMode() {
        String mode = AppPref.getString(AppPref.PrefKey.PREF_MODE_OF_OPS_STR);
        // Backward compatibility for v2.6.0
        if (mode.equals("adb")) {
            mode = MODE_ADB_OVER_TCP;
        }
        if ((MODE_ADB_OVER_TCP.equals(mode) || MODE_ADB_WIFI.equals(mode))
                && !SelfPermissions.checkSelfPermission(Manifest.permission.INTERNET)) {
            // ADB enabled but the INTERNET permission is not granted, replace current with auto.
            return MODE_AUTO;
        }
        return mode;
    }

    @NoOps
    public static void setMode(@NonNull String newMode) {
        AppPref.set(AppPref.PrefKey.PREF_MODE_OF_OPS_STR, newMode);
    }

    @WorkerThread
    @NoOps // Although we've used Ops checks, its overall usage does not affect anything
    @Status
    public static int autoConnectWirelessDebugging(@NonNull Context context) {
        boolean lastAdb = sIsAdb;
        boolean lastSystem = sIsSystem;
        boolean lastRoot = sIsRoot;
        sIsAdb = true;
        sIsSystem = sIsRoot = false;
        try {
            ServerConfig.setAdbPort(findAdbPort(context, 5, ServerConfig.getAdbPort()));
            LocalServer.restart();
            LocalServices.bindServicesIfNotAlready();
            return checkRootOrIncompleteUsbDebuggingInAdb();
        } catch (RemoteException | IOException | AdbPairingRequiredException e) {
            Log.e(TAG, "Could not auto-connect to adbd", e);
            // Go back to the last mode
            sIsAdb = lastAdb;
            sIsSystem = lastSystem;
            sIsRoot = lastRoot;
            if (e instanceof AdbPairingRequiredException) {
                // Only pairing is required
                return STATUS_ADB_PAIRING_REQUIRED;
            } else return STATUS_WIRELESS_DEBUGGING_CHOOSER_REQUIRED;
        }
    }

    @NoOps // Although we've used Ops checks, its overall usage does not affect anything
    private static int checkRootOrIncompleteUsbDebuggingInAdb() {
        // ADB already granted and AM service is running
        int uid = Users.getSelfOrRemoteUid();
        if (uid == ROOT_UID) {
            // AM service is being run as root
            sIsRoot = true;
            sIsSystem = sIsAdb = false;
            ThreadUtils.postOnMainThread(() -> UIUtils.displayLongToast(R.string.warning_working_on_root_mode));
        } else if (uid == SYSTEM_UID) {
            // AM service is being run as system
            sIsSystem = true;
            sIsRoot = sIsAdb = false;
            ThreadUtils.postOnMainThread(() -> UIUtils.displayLongToast(R.string.warning_working_on_system_mode));
        } else if (uid == SHELL_UID) { // ADB mode
            if (!SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.GRANT_RUNTIME_PERMISSIONS)) {
                // USB debugging is incomplete, revert back to no-root
                sIsAdb = sIsSystem = sIsRoot = false;
                return STATUS_FAILURE_ADB_NEED_MORE_PERMS;
            }
            ThreadUtils.postOnMainThread(() -> UIUtils.displayShortToast(R.string.working_on_adb_mode));
        } else {
            // No-root mode
            sIsAdb = sIsSystem = sIsRoot = false;
            return STATUS_FAILURE;
        }
        return initPermissionsWithSuccess();
    }

    private static int initPermissionsWithSuccess() {
        SelfPermissions.init();
        return STATUS_SUCCESS;
    }

    @WorkerThread
    @RequiresApi(Build.VERSION_CODES.R)
    @NoOps
    private static int findAdbPort(@NonNull Context context, long timeoutInSeconds)
            throws IOException, InterruptedException {
        return AdbUtils.getLatestAdbDaemon(context, timeoutInSeconds, TimeUnit.SECONDS).second;
    }

    @WorkerThread
    @NoOps
    private static int findAdbPort(@NonNull Context context, long timeoutInSeconds, int defaultPort)
            throws IOException {
        if (!AdbUtils.isAdbdRunning()) {
            throw new IOException("ADB daemon not running.");
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Find ADB port only in Android 11 (R) or later
            try {
                return findAdbPort(context, timeoutInSeconds);
            } catch (IOException | InterruptedException e) {
                Log.w(TAG, "Could not find ADB port", e);
            }
        }
        return defaultPort;
    }

}
