package io.github.muntashirakon.AppManager.main

import android.content.Context
import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson

// 全局单例
object AppStore {
    private val _appList = MutableLiveData<MutableList<AppInfo>>(mutableListOf())
    val appList: MutableLiveData<MutableList<AppInfo>> = _appList
    val appMap = mutableMapOf<String, AppInfo>()

    private lateinit var appDao: AppDao
    private val gson = Gson()

    fun init(context: Context) {
        appDao = AppDao(context)
    }

    fun loadFromDb() {
        val apps = appDao.getAllApps()
        val mutableApps = apps.toMutableList()
        _appList.postValue(mutableApps)
        appMap.clear()
        apps.forEach { appMap[it.packageName] = it }
    }

    // ======================
    // 🔥 核心修复：去掉 Thread 异步！同步执行，保证 ViewModel 能查到最新数据
    // ======================
    fun refreshAll(apps: List<AppInfo>) {
        val mutableApps = apps.toMutableList()
        _appList.postValue(mutableApps)
        appMap.clear()
        apps.forEach { appMap[it.packageName] = it }

        // 直接同步写入，不新开线程！
        appDao.bulkInsertReplace(apps)
    }
}