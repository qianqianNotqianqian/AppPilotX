package io.github.muntashirakon.AppManager.main

import android.content.Context
import android.content.pm.ApplicationInfo
import io.github.muntashirakon.AppManager.main.AppInfo.CREATOR.getPrimaryCpuAbi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AppScanner {
    suspend fun scanAllApps(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)
        val list = mutableListOf<AppInfo>()

        apps.forEach { info ->
            runCatching {
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val packageName = info.packageName
                val pkgInfo = pm.getPackageInfo(packageName, 0)
                val appSize = File(info.sourceDir).length()
                val dataDir = info.dataDir
                val cacheSize = calculateFolderSize(File(dataDir, "cache"))
                val dataSize = calculateFolderSize(File(dataDir))
                val abiType = getPrimaryCpuAbi(info)
                val minSdk = info.minSdkVersion
                val targetSdk = info.targetSdkVersion

                val appInfo = AppInfo(
                    packageName = packageName,
                    appName = info.loadLabel(pm).toString(),
                    versionName = pkgInfo.versionName ?: "",
                    versionCode = pkgInfo.longVersionCode,
                    isSystem = isSystem,
                    firstInstallTime = pkgInfo.firstInstallTime,
                    lastUpdateTime = pkgInfo.lastUpdateTime,
                    apkDir = info.sourceDir,
                    dataDir = info.dataDir,
                    appSize = appSize,
                    cacheSize = cacheSize,
                    dataSize = dataSize,
                    uid = info.uid,
                    flags = info.flags,
                    abiType = abiType,
                    minSdk = minSdk,
                    targetSdk = targetSdk
                )
                list.add(appInfo)
            }.onFailure {
                // 单个应用解析失败时打印日志，不中断整体扫描
                it.printStackTrace()
            }
        }
        return@withContext list
    }

    private fun calculateFolderSize(file: File?): Long {
        if (file == null || !file.exists()) return 0

        var size: Long = 0
        if (file.isDirectory) {
            val children = file.listFiles() ?: return 0
            for (child in children) {
                size += calculateFolderSize(child)
            }
        } else {
            size = file.length()
        }
        return size
    }
}