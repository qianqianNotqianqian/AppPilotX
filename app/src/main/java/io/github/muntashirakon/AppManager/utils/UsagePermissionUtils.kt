package io.github.muntashirakon.AppManager.utils

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

object UsagePermissionUtils {
    /**
     * 检查：是否拥有 应用使用情况访问权限（Usage Stats）
     * 替代原 SelfPermissions.checkUsageStatsPermission()
     */
    @SuppressLint("WrongConstant")
    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val packageName = context.packageName
        val uid = context.applicationInfo.uid

        return try {
            val mode =
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    uid,
                    packageName
                )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 跳转到系统的 使用情况访问权限 设置页
     */
    fun getUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }
}