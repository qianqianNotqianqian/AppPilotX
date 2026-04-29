package io.github.muntashirakon.AppManager.main

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.core.database.sqlite.transaction
import io.github.muntashirakon.AppManager.logs.Log

class AppDao(context: Context) {
    private val TAG = "AppDao"
    private val dbHelper = AppDbHelper.getInstance(context.applicationContext)
    private val db: SQLiteDatabase get() = dbHelper.writableDatabase

    /**
     * 全量同步：新增/更新存在的应用，自动删除已卸载应用
     */
    fun bulkInsertReplace(apps: List<AppInfo>) {
        if (apps.isEmpty()) {
            Log.d(TAG, "bulkInsertReplace: 应用列表为空")
            return
        }

        try {
            db.transaction {
                val newPackages = apps.map { it.packageName }.toSet()

                // 查询数据库现有包名
                val oldPackages = mutableSetOf<String>()
                db.query(
                    AppDbHelper.TABLE_APPS,
                    arrayOf(AppDbHelper.KEY_PACKAGE),
                    null, null, null, null, null
                ).use { c ->
                    while (c.moveToNext()) {
                        oldPackages.add(c.getString(0))
                    }
                }

                // 删除已卸载应用
                val toDelete = oldPackages - newPackages
                toDelete.forEach { pkg ->
                    deleteApp(pkg)
                    Log.d(TAG, "已清理卸载应用: $pkg")
                }

                // 插入/更新当前应用
                apps.forEach { insertOrReplace(it) }
            }
            Log.d(TAG, "bulkInsertReplace: 同步完成 ${apps.size} 条")
        } catch (e: SQLiteException) {
            Log.e(TAG, "bulkInsertReplace: 批量同步失败 $e")
            throw e
        }
    }

    /**
     * 单条插入或替换（内部使用）
     */
    private fun insertOrReplace(app: AppInfo) {
        val cv = ContentValues().apply {
            put(AppDbHelper.KEY_PACKAGE, app.packageName)
            put(AppDbHelper.KEY_APP_NAME, app.appName)
            put(AppDbHelper.KEY_VERSION_NAME, app.versionName)
            put(AppDbHelper.KEY_VERSION_CODE, app.versionCode)
            put(AppDbHelper.KEY_IS_SYSTEM, if (app.isSystem) 1 else 0)
            put(AppDbHelper.KEY_FIRST_INSTALL, app.firstInstallTime)
            put(AppDbHelper.KEY_LAST_UPDATE, app.lastUpdateTime)
            put(AppDbHelper.KEY_APK_DIR, app.apkDir)
            put(AppDbHelper.KEY_DATA_DIR, app.dataDir)
            put(AppDbHelper.KEY_APP_SIZE, app.appSize)
            put(AppDbHelper.KEY_CACHE_SIZE, app.cacheSize)
            put(AppDbHelper.KEY_DATA_SIZE, app.dataSize)
            put(AppDbHelper.KEY_UID, app.uid)
            put(AppDbHelper.KEY_FLAGS, app.flags)
            put(AppDbHelper.KEY_BLOCKED, if (app.blocked) 1 else 0)
            put(AppDbHelper.KEY_FROZEN, if (app.frozen) 1 else 0)
            put(AppDbHelper.KEY_ABI_TYPE, app.abiType)
            put(AppDbHelper.KEY_MIN_SDK, app.minSdk)
            put(AppDbHelper.KEY_TARGET_SDK, app.targetSdk)
        }
        db.replace(AppDbHelper.TABLE_APPS, null, cv)
    }

    /**
     * 单条更新应用信息（高性能，不走全量同步）
     */
    fun updateAppInfo(app: AppInfo) {
        val cv = ContentValues().apply {
            put(AppDbHelper.KEY_APP_NAME, app.appName)
            put(AppDbHelper.KEY_VERSION_NAME, app.versionName)
            put(AppDbHelper.KEY_VERSION_CODE, app.versionCode)
            put(AppDbHelper.KEY_IS_SYSTEM, if (app.isSystem) 1 else 0)
            put(AppDbHelper.KEY_FIRST_INSTALL, app.firstInstallTime)
            put(AppDbHelper.KEY_LAST_UPDATE, app.lastUpdateTime)
            put(AppDbHelper.KEY_APK_DIR, app.apkDir)
            put(AppDbHelper.KEY_DATA_DIR, app.dataDir)
            put(AppDbHelper.KEY_APP_SIZE, app.appSize)
            put(AppDbHelper.KEY_CACHE_SIZE, app.cacheSize)
            put(AppDbHelper.KEY_DATA_SIZE, app.dataSize)
            put(AppDbHelper.KEY_UID, app.uid)
            put(AppDbHelper.KEY_FLAGS, app.flags)
            put(AppDbHelper.KEY_BLOCKED, if (app.blocked) 1 else 0)
            put(AppDbHelper.KEY_FROZEN, if (app.frozen) 1 else 0)
            put(AppDbHelper.KEY_ABI_TYPE, app.abiType)
            put(AppDbHelper.KEY_MIN_SDK, app.minSdk)
            put(AppDbHelper.KEY_TARGET_SDK, app.targetSdk)
        }

        try {
            db.update(
                AppDbHelper.TABLE_APPS,
                cv,
                "${AppDbHelper.KEY_PACKAGE} = ?",
                arrayOf(app.packageName)
            )
            Log.d(TAG, "updateAppInfo: 更新成功 ${app.packageName}")
        } catch (e: SQLiteException) {
            Log.e(TAG, "updateAppInfo: 更新失败 $e")
        }
    }

    fun getAllApps(
        sortBy: String = AppDbHelper.KEY_APP_NAME,
        ascending: Boolean = true
    ): List<AppInfo> {
        val list = mutableListOf<AppInfo>()
        val sortOrder = "$sortBy ${if (ascending) "ASC" else "DESC"}"

        try {
            db.query(
                AppDbHelper.TABLE_APPS,
                null, null, null, null, null, sortOrder
            ).use { cursor ->
                if (!cursor.moveToFirst()) return emptyList()

                val colPackage = cursor.getColumnIndex(AppDbHelper.KEY_PACKAGE)
                val colAppName = cursor.getColumnIndex(AppDbHelper.KEY_APP_NAME)
                val colVersionName = cursor.getColumnIndex(AppDbHelper.KEY_VERSION_NAME)
                val colVersionCode = cursor.getColumnIndex(AppDbHelper.KEY_VERSION_CODE)
                val colIsSystem = cursor.getColumnIndex(AppDbHelper.KEY_IS_SYSTEM)
                val colFirstInstall = cursor.getColumnIndex(AppDbHelper.KEY_FIRST_INSTALL)
                val colLastUpdate = cursor.getColumnIndex(AppDbHelper.KEY_LAST_UPDATE)
                val colApkDir = cursor.getColumnIndex(AppDbHelper.KEY_APK_DIR)
                val colDataDir = cursor.getColumnIndex(AppDbHelper.KEY_DATA_DIR)
                val colAppSize = cursor.getColumnIndex(AppDbHelper.KEY_APP_SIZE)
                val colCacheSize = cursor.getColumnIndex(AppDbHelper.KEY_CACHE_SIZE)
                val colDataSize = cursor.getColumnIndex(AppDbHelper.KEY_DATA_SIZE)
                val colUid = cursor.getColumnIndex(AppDbHelper.KEY_UID)
                val colFlags = cursor.getColumnIndex(AppDbHelper.KEY_FLAGS)
                val colBlocked = cursor.getColumnIndex(AppDbHelper.KEY_BLOCKED)
                val colFrozen = cursor.getColumnIndex(AppDbHelper.KEY_FROZEN)
                val colAbiType = cursor.getColumnIndex(AppDbHelper.KEY_ABI_TYPE)
                val colMinSdk = cursor.getColumnIndex(AppDbHelper.KEY_MIN_SDK)
                val colTargetSdk = cursor.getColumnIndex(AppDbHelper.KEY_TARGET_SDK)

                do {
                    val app = AppInfo(
                        packageName = cursor.getString(colPackage),
                        appName = cursor.getString(colAppName),
                        versionName = cursor.getString(colVersionName),
                        versionCode = cursor.getLong(colVersionCode),
                        isSystem = cursor.getInt(colIsSystem) == 1,
                        firstInstallTime = cursor.getLong(colFirstInstall),
                        lastUpdateTime = cursor.getLong(colLastUpdate),
                        apkDir = cursor.getString(colApkDir),
                        dataDir = cursor.getString(colDataDir),
                        appSize = cursor.getLong(colAppSize),
                        cacheSize = cursor.getLong(colCacheSize),
                        dataSize = cursor.getLong(colDataSize),
                        uid = cursor.getInt(colUid),
                        flags = cursor.getInt(colFlags),
                        blocked = cursor.getInt(colBlocked) == 1,
                        frozen = cursor.getInt(colFrozen) == 1,
                        abiType = cursor.getString(colAbiType),
                        minSdk = cursor.getInt(colMinSdk),
                        targetSdk = if (cursor.isNull(colTargetSdk)) null else cursor.getInt(
                            colTargetSdk
                        )
                    )
                    list.add(app)
                } while (cursor.moveToNext())
            }
        } catch (e: SQLiteException) {
            Log.e(TAG, "getAllApps: 查询失败 $e")
        }
        return list
    }

    fun updateState(packageName: String, blocked: Boolean, frozen: Boolean): Int {
        if (packageName.isBlank()) return 0

        val cv = ContentValues().apply {
            put(AppDbHelper.KEY_BLOCKED, if (blocked) 1 else 0)
            put(AppDbHelper.KEY_FROZEN, if (frozen) 1 else 0)
        }

        return try {
            db.update(
                AppDbHelper.TABLE_APPS,
                cv,
                "${AppDbHelper.KEY_PACKAGE} = ?",
                arrayOf(packageName)
            )
        } catch (e: SQLiteException) {
            0
        }
    }

    fun deleteApp(packageName: String): Int {
        if (packageName.isBlank()) return 0
        return try {
            db.delete(
                AppDbHelper.TABLE_APPS,
                "${AppDbHelper.KEY_PACKAGE} = ?",
                arrayOf(packageName)
            )
        } catch (e: SQLiteException) {
            0
        }
    }

    fun getAppByPackage(packageName: String): AppInfo? {
        if (packageName.isBlank()) return null

        return try {
            db.query(
                AppDbHelper.TABLE_APPS,
                null,
                "${AppDbHelper.KEY_PACKAGE} = ?",
                arrayOf(packageName),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    val colPackage = cursor.getColumnIndex(AppDbHelper.KEY_PACKAGE)
                    val colAppName = cursor.getColumnIndex(AppDbHelper.KEY_APP_NAME)
                    val colVersionName = cursor.getColumnIndex(AppDbHelper.KEY_VERSION_NAME)
                    val colVersionCode = cursor.getColumnIndex(AppDbHelper.KEY_VERSION_CODE)
                    val colIsSystem = cursor.getColumnIndex(AppDbHelper.KEY_IS_SYSTEM)
                    val colFirstInstall = cursor.getColumnIndex(AppDbHelper.KEY_FIRST_INSTALL)
                    val colLastUpdate = cursor.getColumnIndex(AppDbHelper.KEY_LAST_UPDATE)
                    val colApkDir = cursor.getColumnIndex(AppDbHelper.KEY_APK_DIR)
                    val colDataDir = cursor.getColumnIndex(AppDbHelper.KEY_DATA_DIR)
                    val colAppSize = cursor.getColumnIndex(AppDbHelper.KEY_APP_SIZE)
                    val colCacheSize = cursor.getColumnIndex(AppDbHelper.KEY_CACHE_SIZE)
                    val colDataSize = cursor.getColumnIndex(AppDbHelper.KEY_DATA_SIZE)
                    val colUid = cursor.getColumnIndex(AppDbHelper.KEY_UID)
                    val colFlags = cursor.getColumnIndex(AppDbHelper.KEY_FLAGS)
                    val colBlocked = cursor.getColumnIndex(AppDbHelper.KEY_BLOCKED)
                    val colFrozen = cursor.getColumnIndex(AppDbHelper.KEY_FROZEN)
                    val colAbiType = cursor.getColumnIndex(AppDbHelper.KEY_ABI_TYPE)
                    val colMinSdk = cursor.getColumnIndex(AppDbHelper.KEY_MIN_SDK)
                    val colTargetSdk = cursor.getColumnIndex(AppDbHelper.KEY_TARGET_SDK)

                    AppInfo(
                        packageName = cursor.getString(colPackage),
                        appName = cursor.getString(colAppName),
                        versionName = cursor.getString(colVersionName),
                        versionCode = cursor.getLong(colVersionCode),
                        isSystem = cursor.getInt(colIsSystem) == 1,
                        firstInstallTime = cursor.getLong(colFirstInstall),
                        lastUpdateTime = cursor.getLong(colLastUpdate),
                        apkDir = cursor.getString(colApkDir),
                        dataDir = cursor.getString(colDataDir),
                        appSize = cursor.getLong(colAppSize),
                        cacheSize = cursor.getLong(colCacheSize),
                        dataSize = cursor.getLong(colDataSize),
                        uid = cursor.getInt(colUid),
                        flags = cursor.getInt(colFlags),
                        blocked = cursor.getInt(colBlocked) == 1,
                        frozen = cursor.getInt(colFrozen) == 1,
                        abiType = cursor.getString(colAbiType),
                        minSdk = cursor.getInt(colMinSdk),
                        targetSdk = if (cursor.isNull(colTargetSdk)) null else cursor.getInt(
                            colTargetSdk
                        )
                    )
                } else null
            }
        } catch (e: SQLiteException) {
            null
        }
    }

    fun close() {
        dbHelper.close()
    }
}