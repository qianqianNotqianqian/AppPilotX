// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.utils;

import androidx.annotation.AnyThread;
import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import io.github.muntashirakon.AppManager.logs.Log;

public class MultithreadedExecutor implements ExecutorService {
    private static final List<MultithreadedExecutor> sExecutorCache = new ArrayList<>();
    private static final int PREF_SKIP = 5;
    @NonNull
    private ExecutorService mExecutor;

    private MultithreadedExecutor() {
        mExecutor = Executors.newFixedThreadPool(getThreadCount());
    }

    @AnyThread
    @NonNull
    public static MultithreadedExecutor getNewInstance() {
        if (!sExecutorCache.isEmpty()) {
            // Check if any executor has been shutdown
            for (MultithreadedExecutor executor : sExecutorCache) {
                if (executor.isTerminated()) {
                    executor.renew();
                    return executor;
                }
            }
        }
        MultithreadedExecutor executor = new MultithreadedExecutor();
        sExecutorCache.add(executor);
        return executor;
    }

    public static int getThreadCount() {
        int configuredCount = PrefKey.PREF_CONCURRENCY_THREAD_COUNT_INT.ordinal();
        int totalCores = Utils.getTotalCores();
        return Math.min(configuredCount, totalCores);
    }

    private void renew() {
        if (mExecutor.isTerminated()) {
            // TODO: 26/5/21 Find a better way to recreate an executor
            mExecutor = Executors.newFixedThreadPool(getThreadCount());
        }
    }

    @Override
    public Future<?> submit(Runnable task) {
        if (mExecutor.isShutdown())
            throw new UnsupportedOperationException("The executor was terminated");
        return mExecutor.submit(task);
    }

    @Override
    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) throws InterruptedException {
        return mExecutor.invokeAll(tasks);
    }

    @Override
    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit)
            throws InterruptedException {
        return mExecutor.invokeAll(tasks, timeout, unit);
    }

    @Override
    public <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException, InterruptedException {
        return mExecutor.invokeAny(tasks);
    }

    @Override
    public <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws ExecutionException, InterruptedException, TimeoutException {
        return mExecutor.invokeAny(tasks, timeout, unit);
    }

    @Override
    public <T> Future<T> submit(Callable<T> task) {
        if (mExecutor.isShutdown())
            throw new UnsupportedOperationException("The executor was terminated");
        return mExecutor.submit(task);
    }

    @Override
    public <T> Future<T> submit(Runnable task, T result) {
        if (mExecutor.isShutdown())
            throw new UnsupportedOperationException("The executor was terminated");
        return mExecutor.submit(task, result);
    }

    @WorkerThread
    public void awaitCompletion() {
        shutdown();
        while (!isTerminated()) {
            try {
                awaitTermination(1, TimeUnit.MINUTES);
            } catch (InterruptedException e) {
                Log.e("MultithreadedExecutor", e.toString());
            }
        }
    }

    @Override
    public void shutdown() {
        mExecutor.shutdown();
    }

    @Override
    public List<Runnable> shutdownNow() {
        return mExecutor.shutdownNow();
    }

    @Override
    public boolean isShutdown() {
        return mExecutor.isShutdown();
    }

    @Override
    public boolean isTerminated() {
        return mExecutor.isTerminated();
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return mExecutor.awaitTermination(timeout, unit);
    }

    @Override
    public void execute(Runnable command) {
        mExecutor.execute(command);
    }

    public enum PrefKey {
        PREF_ADB_LOCAL_SERVER_PORT_INT,
        PREF_APP_OP_SHOW_DEFAULT_BOOL,
        PREF_APP_OP_SORT_ORDER_INT,
        PREF_APP_THEME_INT,
        PREF_APP_THEME_CUSTOM_INT,
        // This is just a placeholder to prevent crash
        PREF_APP_THEME_PURE_BLACK_BOOL,
        // We store this in plain text because if the attackers attack us, they can also attack the other apps
        PREF_AUTHORIZATION_KEY_STR,

        PREF_BACKUP_ANDROID_KEYSTORE_BOOL,
        PREF_BACKUP_COMPRESSION_METHOD_STR,
        PREF_BACKUP_FLAGS_INT,
        PREF_BACKUP_VOLUME_STR,

        PREF_COMPONENTS_SORT_ORDER_INT,
        PREF_CONCURRENCY_THREAD_COUNT_INT,
        PREF_CUSTOM_LOCALE_STR,

        PREF_DISPLAY_CHANGELOG_BOOL,
        PREF_DISPLAY_CHANGELOG_LAST_VERSION_LONG,

        PREF_DEBLOATER_FILTER_FLAGS_INT,

        PREF_ENABLE_KILL_FOR_SYSTEM_BOOL,
        PREF_ENABLE_AUTO_LOCK_BOOL,
        PREF_ENABLE_PERSISTENT_SESSION_BOOL,
        PREF_ENABLE_SCREEN_LOCK_BOOL,
        PREF_ENABLED_FEATURES_INT,
        PREF_ENCRYPTION_STR,

        PREF_FREEZE_TYPE_INT,
        PREF_FM_DISPLAY_IN_LAUNCHER_BOOL,
        PREF_FM_HOME_STR,
        PREF_FM_LAST_PATH_STR,
        PREF_FM_OPTIONS_INT,
        PREF_FM_REMEMBER_LAST_PATH_BOOL,
        PREF_FM_SORT_ORDER_INT,
        PREF_FM_SORT_REVERSE_BOOL,

        PREF_GLOBAL_BLOCKING_ENABLED_BOOL,
        PREF_DEFAULT_BLOCKING_METHOD_STR,

        PREF_INSTALLER_BLOCK_TRACKERS_BOOL,
        PREF_INSTALLER_ALWAYS_ON_BACKGROUND_BOOL,
        PREF_INSTALLER_DEFAULT_PKG_SOURCE_INT,
        PREF_INSTALLER_DISABLE_VERIFICATION_BOOL,
        PREF_INSTALLER_DISPLAY_CHANGES_BOOL,
        PREF_INSTALLER_FORCE_DEX_OPT_BOOL,
        PREF_INSTALLER_INSTALL_LOCATION_INT,
        PREF_INSTALLER_INSTALLER_APP_STR,
        PREF_INSTALLER_SET_ORIGIN_BOOL,
        PREF_INSTALLER_SIGN_APK_BOOL,
        PREF_INSTALLER_UPDATE_OWNERSHIP_BOOL,

        PREF_LAST_VERSION_CODE_LONG,
        PREF_LAYOUT_ORIENTATION_INT,

        PREF_LOG_VIEWER_BUFFER_INT,
        PREF_LOG_VIEWER_DEFAULT_LOG_LEVEL_INT,
        PREF_LOG_VIEWER_DISPLAY_LIMIT_INT,
        PREF_LOG_VIEWER_EXPAND_BY_DEFAULT_BOOL,
        PREF_LOG_VIEWER_FILTER_PATTERN_STR,
        PREF_LOG_VIEWER_OMIT_SENSITIVE_INFO_BOOL,
        PREF_LOG_VIEWER_SHOW_PID_TID_TIMESTAMP_BOOL,
        PREF_LOG_VIEWER_WRITE_PERIOD_INT,

        PREF_MAIN_WINDOW_FILTER_FLAGS_INT,
        PREF_MAIN_WINDOW_FILTER_PROFILE_STR,
        PREF_MAIN_WINDOW_SORT_ORDER_INT,
        PREF_MAIN_WINDOW_SORT_REVERSE_BOOL,

        PREF_MODE_OF_OPS_STR,
        PREF_OPEN_PGP_PACKAGE_STR,
        PREF_OPEN_PGP_USER_ID_STR,
        PREF_PERMISSIONS_SORT_ORDER_INT,
        PREF_OVERLAYS_SORT_ORDER_INT,

        PREF_RUNNING_APPS_FILTER_FLAGS_INT,
        PREF_RUNNING_APPS_SORT_ORDER_INT,

        PREF_SAVED_APK_FORMAT_STR,
        PREF_SELECTED_USERS_STR,
        PREF_SEND_NOTIFICATIONS_TO_CONNECTED_DEVICES_BOOL,
        PREF_SIGNATURE_SCHEMES_INT,
        PREF_SHOW_DISCLAIMER_BOOL,

        PREF_TIPS_PREFS_INT,

        PREF_VIRUS_TOTAL_API_KEY_STR,
        PREF_VIRUS_TOTAL_PROMPT_BEFORE_UPLOADING_BOOL,

        PREF_USE_SYSTEM_FONT_BOOL,
        PREF_ZIP_ALIGN_BOOL,
        ;

        private static final String[] sKeys = new String[values().length];
        @Type
        private static final int[] sTypes = new int[values().length];
        private static final List<PrefKey> sPrefKeyList = Arrays.asList(values());

        static {
            String keyStr;
            int typeSeparator;
            PrefKey[] keyValues = values();
            for (int i = 0; i < keyValues.length; ++i) {
                keyStr = keyValues[i].name();
                typeSeparator = keyStr.lastIndexOf('_');
                sKeys[i] = keyStr.substring(PREF_SKIP, typeSeparator).toLowerCase(Locale.ROOT);
            }
        }

        public static int indexOf(PrefKey key) {
            return sPrefKeyList.indexOf(key);
        }

        public static int indexOf(String key) {
            return ArrayUtils.indexOf(sKeys, key);
        }

    }

    @Retention(RetentionPolicy.SOURCE)
    public @interface Type {
    }

}
