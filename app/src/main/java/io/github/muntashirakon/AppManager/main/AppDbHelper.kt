package io.github.muntashirakon.AppManager.main

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        // 数据库常量
        private const val DATABASE_NAME = "appmanager.db"
        private const val DATABASE_VERSION = 1
        const val TABLE_APPS = "apps"

        // 字段完全按你要求
        const val KEY_PACKAGE = "package_name"
        const val KEY_APP_NAME = "app_name"
        const val KEY_VERSION_NAME = "version_name"
        const val KEY_VERSION_CODE = "version_code"
        const val KEY_IS_SYSTEM = "is_system"
        const val KEY_FIRST_INSTALL = "first_install_time"
        const val KEY_LAST_UPDATE = "last_update_time"
        const val KEY_APK_DIR = "apk_dir"
        const val KEY_DATA_DIR = "data_dir"
        const val KEY_APP_SIZE = "app_size"
        const val KEY_CACHE_SIZE = "cache_size"
        const val KEY_DATA_SIZE = "data_size"
        const val KEY_UID = "uid"
        const val KEY_FLAGS = "flags"
        const val KEY_BLOCKED = "blocked"
        const val KEY_FROZEN = "frozen"
        const val KEY_ABI_TYPE = "abiType"
        const val KEY_MIN_SDK = "minSdk"
        const val KEY_TARGET_SDK = "targetSdk"

        @Volatile
        private var INSTANCE: AppDbHelper? = null

        fun getInstance(context: Context): AppDbHelper {
            return INSTANCE ?: synchronized(this) {
                val instance = AppDbHelper(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_APPS (
                $KEY_PACKAGE TEXT PRIMARY KEY,
                $KEY_APP_NAME TEXT,
                $KEY_VERSION_NAME TEXT,
                $KEY_VERSION_CODE INTEGER,
                $KEY_IS_SYSTEM INTEGER DEFAULT 0,
                $KEY_FIRST_INSTALL INTEGER,
                $KEY_LAST_UPDATE INTEGER,
                $KEY_APK_DIR TEXT,
                $KEY_DATA_DIR TEXT,
                $KEY_APP_SIZE INTEGER DEFAULT 0,
                $KEY_CACHE_SIZE INTEGER DEFAULT 0,
                $KEY_DATA_SIZE INTEGER DEFAULT 0,
                $KEY_UID INTEGER,
                $KEY_FLAGS INTEGER,
                $KEY_BLOCKED INTEGER DEFAULT 0,
                $KEY_FROZEN INTEGER DEFAULT 0,
                $KEY_ABI_TYPE TEXT,
                $KEY_MIN_SDK INTEGER,
                $KEY_TARGET_SDK INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_APPS")
        onCreate(db)
    }
}