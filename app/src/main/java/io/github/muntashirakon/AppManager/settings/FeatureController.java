// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.settings;

import android.Manifest;
import android.content.ComponentName;
import android.content.pm.PackageManager;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.collection.SparseArrayCompat;

import io.github.muntashirakon.AppManager.BuildConfig;
import io.github.muntashirakon.AppManager.details.manifest.ManifestViewerActivity;
import io.github.muntashirakon.AppManager.editor.CodeEditorActivity;
import io.github.muntashirakon.AppManager.scanner.ScannerActivity;
import io.github.muntashirakon.AppManager.self.SelfPermissions;
import io.github.muntashirakon.AppManager.terminal.TermActivity;
import io.github.muntashirakon.AppManager.utils.AppPref;
import io.github.muntashirakon.AppManager.utils.ContextUtils;

public class FeatureController {
    @IntDef(flag = true, value = {
            FEAT_INTERCEPTOR,
            FEAT_MANIFEST,
            FEAT_SCANNER,
            FEAT_INSTALLER,
            FEAT_USAGE_ACCESS,
            FEAT_LOG_VIEWER,
            FEAT_INTERNET,
            FEAT_APP_EXPLORER,
            FEAT_APP_INFO,
            FEAT_CODE_EDITOR,
            FEAT_VIRUS_TOTAL,
            FEAT_TERMINAL,
    })
    public @interface FeatureFlags {
    }

    private static final int FEAT_INTERCEPTOR = 1;
    private static final int FEAT_MANIFEST = 1 << 1;
    private static final int FEAT_SCANNER = 1 << 2;
    public static final int FEAT_INSTALLER = 1 << 3;
    public static final int FEAT_USAGE_ACCESS = 1 << 4;
    public static final int FEAT_LOG_VIEWER = 1 << 5;
    public static final int FEAT_INTERNET = 1 << 6;
    private static final int FEAT_APP_EXPLORER = 1 << 7;
    private static final int FEAT_APP_INFO = 1 << 8;
    private static final int FEAT_CODE_EDITOR = 1 << 9;
    public static final int FEAT_VIRUS_TOTAL = 1 << 10;
    public static final int FEAT_TERMINAL = 1 << 11;

    @NonNull
    public static FeatureController getInstance() {
        return new FeatureController();
    }

    private static final SparseArrayCompat<ComponentName> sComponentCache = new SparseArrayCompat<>(4);

    private final String mPackageName = BuildConfig.APPLICATION_ID;
    private final PackageManager mPm;
    private int mFlags;

    private FeatureController() {
        mPm = ContextUtils.getContext().getPackageManager();
        mFlags = AppPref.getInt(AppPref.PrefKey.PREF_ENABLED_FEATURES_INT);
    }

    public int getFlags() {
        return mFlags;
    }

    public static boolean isUsageAccessEnabled() {
        return getInstance().isEnabled(FEAT_USAGE_ACCESS);
    }

    public static boolean isLogViewerEnabled() {
        return getInstance().isEnabled(FEAT_LOG_VIEWER);
    }

    public static boolean isInternetEnabled() {
        return getInstance().isEnabled(FEAT_INTERNET);
    }

    public static boolean isVirusTotalEnabled() {
        return getInstance().isEnabled(FEAT_VIRUS_TOTAL);
    }

    public static boolean isCodeEditorEnabled() {
        return getInstance().isEnabled(FEAT_CODE_EDITOR);
    }

    public static boolean isTerminalEnabled() {
        return getInstance().isEnabled(FEAT_TERMINAL);
    }

    private boolean isEnabled(@FeatureFlags int key) {
        switch (key) {
            case FEAT_INSTALLER, FEAT_MANIFEST, FEAT_SCANNER, FEAT_INTERCEPTOR:
                break;
            case FEAT_USAGE_ACCESS:
                return (mFlags & key) != 0;
            case FEAT_VIRUS_TOTAL:
                return (mFlags & key) != 0 && isEnabled(FEAT_INTERNET);
            case FEAT_INTERNET:
                return (mFlags & key) != 0 && SelfPermissions.checkSelfPermission(Manifest.permission.INTERNET);
            case FEAT_LOG_VIEWER:
                break;
            case FEAT_APP_EXPLORER:
                break;
            case FEAT_APP_INFO:
                break;
            case FEAT_CODE_EDITOR:
                break;
            case FEAT_TERMINAL:
                break;
            default:
                throw new IllegalArgumentException();
        }

        return false;
    }

    public void modifyState(@FeatureFlags int key, boolean enabled) {
        switch (key) {
            case FEAT_INSTALLER:
//                modifyState(key, PackageInstallerActivity.class, enabled);
                break;
            case FEAT_INTERCEPTOR:
//                modifyState(key, ActivityInterceptor.class, enabled);
                break;
            case FEAT_MANIFEST:
                modifyState(key, ManifestViewerActivity.class, enabled);
                break;
            case FEAT_SCANNER:
                modifyState(key, ScannerActivity.class, enabled);
                break;
            case FEAT_USAGE_ACCESS:
            case FEAT_INTERNET:
            case FEAT_VIRUS_TOTAL:
                // Only depends on flag
                break;
            case FEAT_LOG_VIEWER:
//                modifyState(key, LogViewerActivity.class, enabled);
                break;
            case FEAT_APP_EXPLORER:
//                modifyState(key, ExplorerActivity.class, enabled);
                break;
            case FEAT_APP_INFO:
//                modifyState(key, AppDetailsActivity.ALIAS_APP_INFO, enabled);
                break;
            case FEAT_CODE_EDITOR:
                modifyState(key, CodeEditorActivity.ALIAS_EDITOR, enabled);
                break;
            case FEAT_TERMINAL:
                modifyState(key, TermActivity.class, enabled);
                break;
        }
        // Modify flags
        mFlags = enabled ? (mFlags | key) : (mFlags & ~key);
        // Save to pref
//        AppPref.set(AppPref.PrefKey.PREF_ENABLED_FEATURES_INT, mFlags);
    }

    private void modifyState(@FeatureFlags int key, @Nullable Class<? extends AppCompatActivity> clazz, boolean enabled) {
        ComponentName cn = getComponentName(key, clazz);
        if (cn == null) return;
        int state = enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        mPm.setComponentEnabledSetting(cn, state, PackageManager.DONT_KILL_APP);
    }

    private void modifyState(@FeatureFlags int key, @Nullable String name, boolean enabled) {
        ComponentName cn = getComponentName(key, name);
        if (cn == null) return;
        int state = enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        mPm.setComponentEnabledSetting(cn, state, PackageManager.DONT_KILL_APP);
    }

    @Nullable
    private ComponentName getComponentName(@FeatureFlags int key, @Nullable Class<? extends AppCompatActivity> clazz) {
        if (clazz == null) return null;
        ComponentName cn = sComponentCache.get(key);
        if (cn == null) {
            cn = new ComponentName(mPackageName, clazz.getName());
            sComponentCache.put(key, cn);
        }
        return cn;
    }

    @Nullable
    private ComponentName getComponentName(@FeatureFlags int key, @Nullable String name) {
        if (name == null) return null;
        ComponentName cn = sComponentCache.get(key);
        if (cn == null) {
            cn = new ComponentName(mPackageName, name);
            sComponentCache.put(key, cn);
        }
        return cn;
    }

    private boolean isComponentEnabled(@Nullable ComponentName componentName) {
        if (componentName == null) return true;
        int status = mPm.getComponentEnabledSetting(componentName);
        return status == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT || status == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }
}
