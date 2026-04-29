package io.github.muntashirakon.AppManager.main

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val collator = Collator.getInstance(Locale.CHINA)
    private val sortSp: SharedPreferences =
        application.getSharedPreferences("app_sort", Context.MODE_PRIVATE)

    init {
        loadSortConfig()
        loadApps()
    }

    // 初始化加载 —— 【修复：等待数据库写入完成】
    private fun loadApps() {
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch(Dispatchers.IO) {
            // 1. 先显示缓存
            val cache = AppDao(getApplication()).getAllApps(
                getSortColumn(_uiState.value.currentSortType),
                _uiState.value.currentAscending
            )
            updateList(cache)

            // 2. 扫描最新应用
            val latest = AppScanner.scanAllApps(getApplication())

            // ========================
            // 核心修复：直接入库，不经过异步的 AppStore
            // ========================
            AppDao(getApplication()).bulkInsertReplace(latest)

            // 3. 现在查库一定是最新的！
            val newList = AppDao(getApplication()).getAllApps(
                getSortColumn(_uiState.value.currentSortType),
                _uiState.value.currentAscending
            )
            updateList(newList)

            // 最后再更新内存缓存
            AppStore.refreshAll(latest)

            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    // 下拉刷新
    fun refresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val latest = AppScanner.scanAllApps(getApplication())

            // 修复：直接同步入库
            AppDao(getApplication()).bulkInsertReplace(latest)

            val newList = AppDao(getApplication()).getAllApps(
                getSortColumn(_uiState.value.currentSortType),
                _uiState.value.currentAscending
            )
            updateList(newList)

            AppStore.refreshAll(latest)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    // 搜索
    fun updateSearchKey(key: String) {
        _uiState.update { it.copy(searchKey = key.trim()) }
        applySortAndFilter()
    }

    // 切换排序
    fun updateSortType(sortType: SortType, ascending: Boolean) {
        _uiState.update {
            it.copy(
                currentSortType = sortType,
                currentAscending = ascending
            )
        }
        saveSortConfig(sortType, ascending)
        applySortAndFilter()
    }

    private fun applySortAndFilter() {
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val sorted = sortList(state.fullList, state.currentSortType, state.currentAscending)
            val filtered = filterList(sorted, state.searchKey)

            _uiState.update { it.copy(filteredList = filtered) }
        }
    }

    private fun updateList(appList: List<AppInfo>) {
        val state = _uiState.value
        val sorted = sortList(appList, state.currentSortType, state.currentAscending)
        val filtered = filterList(sorted, state.searchKey)

        _uiState.update {
            it.copy(
                fullList = appList.toMutableList(),
                filteredList = filtered
            )
        }
    }

    private fun sortList(
        list: List<AppInfo>,
        sortType: SortType,
        ascending: Boolean
    ): List<AppInfo> {
        if (list.isEmpty()) return emptyList()
        return list.sortedWith { a, b ->
            val res = when (sortType) {
                SortType.BY_NAME -> collator.compare(a.appName, b.appName)
                SortType.BY_PACKAGE -> a.packageName.lowercase()
                    .compareTo(b.packageName.lowercase())

                SortType.BY_APK_SIZE -> b.appSize.compareTo(a.appSize)
                SortType.BY_UPDATE_TIME -> b.lastUpdateTime.compareTo(a.lastUpdateTime)
            }
            if (ascending) res else -res
        }
    }

    private fun filterList(list: List<AppInfo>, key: String): List<AppInfo> {
        if (key.isEmpty()) return list
        return list.filter {
            it.appName.contains(key, true) || it.packageName.contains(key, true)
        }
    }

    private fun loadSortConfig() {
        val type = SortType.entries[sortSp.getInt("sort_type", 0)]
        val asc = sortSp.getBoolean("asc", true)
        _uiState.update {
            it.copy(currentSortType = type, currentAscending = asc)
        }
    }

    private fun saveSortConfig(type: SortType, asc: Boolean) {
        sortSp.edit {
            putInt("sort_type", type.ordinal)
            putBoolean("asc", asc)
            apply()
        }
    }

    private fun getSortColumn(sortType: SortType): String = when (sortType) {
        SortType.BY_NAME -> AppDbHelper.KEY_APP_NAME
        SortType.BY_PACKAGE -> AppDbHelper.KEY_PACKAGE
        SortType.BY_APK_SIZE -> AppDbHelper.KEY_APP_SIZE
        SortType.BY_UPDATE_TIME -> AppDbHelper.KEY_LAST_UPDATE
    }

    data class AppUiState(
        val fullList: MutableList<AppInfo> = mutableListOf(),
        val filteredList: List<AppInfo> = emptyList(),
        val searchKey: String = "",
        val currentSortType: SortType = SortType.BY_NAME,
        val currentAscending: Boolean = true,
        val isRefreshing: Boolean = false
    )

    enum class SortType { BY_NAME, BY_APK_SIZE, BY_PACKAGE, BY_UPDATE_TIME }
}