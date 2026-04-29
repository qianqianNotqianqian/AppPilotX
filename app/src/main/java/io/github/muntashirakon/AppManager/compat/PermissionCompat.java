// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.compat;

import static io.github.muntashirakon.AppManager.compat.VirtualDeviceManagerCompat.PERSISTENT_DEVICE_ID_DEFAULT;

import android.annotation.SuppressLint;
import android.annotation.UserIdInt;
import android.content.pm.IPackageManager;
import android.os.Build;
import android.os.RemoteException;
import android.permission.IPermissionManager;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.RequiresPermission;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import io.github.muntashirakon.AppManager.ipc.ProxyBinder;
import io.github.muntashirakon.AppManager.utils.ContextUtils;

public final class PermissionCompat {
    public static final int FLAG_PERMISSION_NONE = 0;

    /**
     * Permission flag: The permission is set in its current state
     * by the user and apps can still request it at runtime.
     */
    public static final int FLAG_PERMISSION_USER_SET = 1;

    /**
     * Permission flag: The permission is set in its current state
     * by the user, and it is fixed, i.e. apps can no longer request
     * this permission.
     */
    public static final int FLAG_PERMISSION_USER_FIXED = 1 << 1;

    /**
     * Permission flag: The permission is set in its current state
     * by device policy and neither apps nor the user can change
     * its state.
     */
    public static final int FLAG_PERMISSION_POLICY_FIXED = 1 << 2;

    /**
     * Permission flag: The permission is set in a granted state but
     * access to resources it guards is restricted by other means to
     * enable revoking a permission on legacy apps that do not support
     * runtime permissions. If this permission is upgraded to runtime
     * because the app was updated to support runtime permissions, the
     * the permission will be revoked in the upgrade process.
     *
     * @deprecated Renamed to {@link #FLAG_PERMISSION_REVOKED_COMPAT}.
     */
    @Deprecated
    public static final int FLAG_PERMISSION_REVOKE_ON_UPGRADE = 1 << 3;

    /**
     * Permission flag: The permission is set in its current state
     * because the app is a component that is a part of the system.
     */
    public static final int FLAG_PERMISSION_SYSTEM_FIXED = 1 << 4;

    /**
     * Permission flag: The permission is granted by default because it
     * enables app functionality that is expected to work out-of-the-box
     * for providing a smooth user experience. For example, the phone app
     * is expected to have the phone permission.
     */
    public static final int FLAG_PERMISSION_GRANTED_BY_DEFAULT = 1 << 5;

    /**
     * Permission flag: The permission has to be reviewed before any of
     * the app components can run.
     */
    public static final int FLAG_PERMISSION_REVIEW_REQUIRED = 1 << 6;

    /**
     * Permission flag: The permission has not been explicitly requested by
     * the app but has been added automatically by the system. Revoke once
     * the app does explicitly request it.
     */
    public static final int FLAG_PERMISSION_REVOKE_WHEN_REQUESTED = 1 << 7;

    /**
     * Permission flag: The permission's usage should be made highly visible to the user
     * when granted.
     */
    public static final int FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED = 1 << 8;

    /**
     * Permission flag: The permission's usage should be made highly visible to the user
     * when denied.
     */
    public static final int FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED = 1 << 9;

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission in its
     * full form and the exemption is provided by the installer on record.
     */
    public static final int FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT = 1 << 11;

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission in its
     * full form and the exemption is provided by the system due to its
     * permission policy.
     */
    public static final int FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT = 1 << 12;

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission and the
     * exemption is provided by the system when upgrading from an OS version
     * where the permission was not restricted to an OS version where the
     * permission is restricted.
     */
    public static final int FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT = 1 << 13;


    /**
     * Permission flag: The permission is disabled but may be granted. If
     * disabled the data protected by the permission should be protected
     * by a no-op (empty list, default error, etc) instead of crashing the
     * client.
     */
    public static final int FLAG_PERMISSION_APPLY_RESTRICTION = 1 << 14;

    /**
     * Permission flag: The permission is granted because the application holds a role.
     */
    public static final int FLAG_PERMISSION_GRANTED_BY_ROLE = 1 << 15;

    /**
     * Permission flag: The permission should have been revoked but is kept granted for
     * compatibility. The data protected by the permission should be protected by a no-op (empty
     * list, default error, etc) instead of crashing the client. The permission will be revoked if
     * the app is upgraded to supports it.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public static final int FLAG_PERMISSION_REVOKED_COMPAT = FLAG_PERMISSION_REVOKE_ON_UPGRADE;

    /**
     * Permission flag: The permission is one-time and should be revoked automatically on app
     * inactivity
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public static final int FLAG_PERMISSION_ONE_TIME = 1 << 16;

    /**
     * Permission flag: Whether permission was revoked by auto-revoke.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public static final int FLAG_PERMISSION_AUTO_REVOKED = 1 << 17;

    /**
     * Permission flags: Reserved for use by the permission controller. The platform and any
     * packages besides the permission controller should not assume any definition about these
     * flags.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public static final int FLAGS_PERMISSION_RESERVED_PERMISSION_CONTROLLER = 1 << 28 | 1 << 29
            | 1 << 30 | 1 << 31;

    /**
     * Mask for all permission flags.
     */
    @PermissionFlags
    public static final int MASK_PERMISSION_FLAGS_ALL;

    static {
        int allPerms = FLAG_PERMISSION_NONE;
        allPerms |= FLAG_PERMISSION_USER_SET
                | FLAG_PERMISSION_USER_FIXED
                | FLAG_PERMISSION_POLICY_FIXED
                | FLAG_PERMISSION_REVOKE_ON_UPGRADE
                | FLAG_PERMISSION_SYSTEM_FIXED
                | FLAG_PERMISSION_GRANTED_BY_DEFAULT;
        allPerms |= FLAG_PERMISSION_REVIEW_REQUIRED;
        allPerms |= FLAG_PERMISSION_REVOKE_WHEN_REQUESTED
                | FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED
                | FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED
                | FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT
                | FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT
                | FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT
                | FLAG_PERMISSION_APPLY_RESTRICTION
                | FLAG_PERMISSION_GRANTED_BY_ROLE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            allPerms |= FLAG_PERMISSION_REVOKED_COMPAT
                    | FLAG_PERMISSION_ONE_TIME
                    | FLAG_PERMISSION_AUTO_REVOKED;
        }
        MASK_PERMISSION_FLAGS_ALL = allPerms;
    }

    /**
     * Grant a permission. May also require {@link ManifestCompat.permission#ADJUST_RUNTIME_PERMISSIONS_POLICY}.
     */
    @SuppressWarnings("deprecation")
    @RequiresPermission(ManifestCompat.permission.GRANT_RUNTIME_PERMISSIONS)
    public static void grantPermission(@NonNull String packageName,
                                       @NonNull String permissionName,
                                       @UserIdInt int userId)
            throws RemoteException {
        IPackageManager pm = PackageManagerCompat.getPackageManager();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            IPermissionManager permissionManager = getPermissionManager();
            try {
                permissionManager.grantRuntimePermission(packageName, permissionName, userId);
            } catch (NoSuchMethodError e) {
                try {
                    permissionManager.grantRuntimePermission(packageName, permissionName,
                            ContextUtils.getContext().getDeviceId(), userId);
                } catch (NoSuchMethodError e2) {
                    permissionManager.grantRuntimePermission(packageName, permissionName,
                            PERSISTENT_DEVICE_ID_DEFAULT, userId);
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().grantRuntimePermission(packageName, permissionName, userId);
        } else {
            pm.grantRuntimePermission(packageName, permissionName, userId);
        }
    }

    /**
     * Revoke a permission. May also require {@link ManifestCompat.permission#ADJUST_RUNTIME_PERMISSIONS_POLICY}.
     */
    @RequiresPermission(ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS)
    public static void revokePermission(@NonNull String packageName,
                                        @NonNull String permissionName,
                                        @UserIdInt int userId) throws RemoteException {
        revokePermission(packageName, permissionName, userId, null);
    }

    /**
     * Revoke a permission. May also require {@link ManifestCompat.permission#ADJUST_RUNTIME_PERMISSIONS_POLICY}.
     */
    @SuppressWarnings("deprecation")
    @RequiresPermission(ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS)
    public static void revokePermission(@NonNull String packageName,
                                        @NonNull String permissionName,
                                        @UserIdInt int userId,
                                        @Nullable String reason) throws RemoteException {
        IPackageManager pm = PackageManagerCompat.getPackageManager();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            IPermissionManager permissionManager = getPermissionManager();
            try {
                permissionManager.revokeRuntimePermission(packageName, permissionName, userId, reason);
            } catch (NoSuchMethodError e) {
                try {
                    permissionManager.revokeRuntimePermission(packageName, permissionName,
                            ContextUtils.getContext().getDeviceId(), userId, reason);
                } catch (NoSuchMethodError e2) {
                    permissionManager.revokeRuntimePermission(packageName, permissionName,
                            PERSISTENT_DEVICE_ID_DEFAULT, userId, reason);
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().revokeRuntimePermission(packageName, permissionName, userId, reason);
        } else {
            pm.revokeRuntimePermission(packageName, permissionName, userId);
        }
    }

    @NonNull
    public static IPermissionManager getPermissionManager() {
        return IPermissionManager.Stub.asInterface(ProxyBinder.getService("permissionmgr"));
    }

    /**
     * Permission flags set when granting or revoking a permission.
     */
    @SuppressLint("NewApi")
    @IntDef(flag = true, value = {
            FLAG_PERMISSION_NONE,
            FLAG_PERMISSION_USER_SET,
            FLAG_PERMISSION_USER_FIXED,
            FLAG_PERMISSION_POLICY_FIXED,
//            FLAG_PERMISSION_REVOKE_ON_UPGRADE,
            FLAG_PERMISSION_SYSTEM_FIXED,
            FLAG_PERMISSION_GRANTED_BY_DEFAULT,
            FLAG_PERMISSION_REVIEW_REQUIRED,
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED,
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED,
            FLAG_PERMISSION_REVOKE_WHEN_REQUESTED,
            FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT,
            FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT,
            FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT,
            FLAG_PERMISSION_APPLY_RESTRICTION,
            FLAG_PERMISSION_GRANTED_BY_ROLE,
            FLAG_PERMISSION_REVOKED_COMPAT,
            FLAG_PERMISSION_ONE_TIME,
            FLAG_PERMISSION_AUTO_REVOKED
    })
    @Retention(RetentionPolicy.SOURCE)
    public @interface PermissionFlags {
    }
}
