package io.github.muntashirakon.AppManager.main

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.PopupMenu
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.textfield.TextInputEditText
import io.github.muntashirakon.AppManager.BaseActivity
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.editor.CodeEditorActivity
import io.github.muntashirakon.AppManager.enableEdgeToEdgePaddingListener
import io.github.muntashirakon.AppManager.fm.FmProvider
import io.github.muntashirakon.AppManager.logs.Log
import io.github.muntashirakon.AppManager.main.ui.ActivityAppInfo
import io.github.muntashirakon.AppManager.misc.HelpActivity
import io.github.muntashirakon.AppManager.settings.SettingsActivity
import io.github.muntashirakon.AppManager.showDialogs
import io.github.muntashirakon.AppManager.terminal.TermActivity
import io.github.muntashirakon.AppManager.toast
import io.github.muntashirakon.AppManager.usage.AppUsageActivity
import io.github.muntashirakon.AppManager.utils.ClipboardUtils
import io.github.muntashirakon.io.Paths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppManagerActivity : BaseActivity() {
    private lateinit var adapter: AppAdapter
    private lateinit var viewModel: AppViewModel
    private lateinit var recyclerView: RecyclerView
    private lateinit var refreshLayout: SwipeRefreshLayout
    private lateinit var searchLayout: View
    private lateinit var searchEt: TextInputEditText

    private val mOnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (searchLayout.isVisible) {
                toggleSearchView()
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
    }

    override fun onAuthenticated(savedInstanceState: Bundle?) {
        setContentView(R.layout.activity_app_manager)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(false)
            setDisplayUseLogoEnabled(false)
        }
        initViews()
        viewModel = ViewModelProvider(this)[AppViewModel::class.java]
        onBackPressedDispatcher.addCallback(this, mOnBackPressedCallback)
        if (!isTaskRoot) {
            if (intent.hasCategory(Intent.CATEGORY_LAUNCHER) && intent.action == Intent.ACTION_MAIN) {
                finish()
                return
            }
        }

        initList()
        initSearch()
        initRefreshLayout()
        observeViewModel()
    }

    /**
     * 5. 统一初始化所有控件
     */
    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        refreshLayout = findViewById(R.id.refreshLayout)
        searchLayout = findViewById(R.id.searchLayout)
        searchEt = findViewById(R.id.searchEt)

    }

    // 观察ViewModel的UI状态变化
    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                // 更新列表
                adapter.submitList(state.filteredList)
                adapter.setSearchQuery(state.searchKey)
                // 更新刷新状态
                refreshLayout.isRefreshing = state.isRefreshing
            }
        }
    }

    private fun initList() {
        adapter = AppAdapter(this)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        recyclerView.enableEdgeToEdgePaddingListener()

        adapter.onItemClick = { appInfo ->
            if (appInfo.packageName.isBlank()) {
                toast(getString(R.string.app_deleted))
            } else {
                val intent = Intent(this, ActivityAppInfo::class.java)
                intent.putExtra("packageName", appInfo.packageName)
                startActivity(intent)
            }
        }

        adapter.onItemLongClick = { appInfo ->
            val position = adapter.currentList.indexOf(appInfo)
            val viewHolder = recyclerView.findViewHolderForAdapterPosition(position)

            viewHolder?.itemView?.let {
                val popup = PopupMenu(this@AppManagerActivity, it)
                popup.gravity = Gravity.END
                popup.menu.add(0, 1, 0, "应用详情")
                popup.menu.add(0, 2, 1, "复制包名")
                popup.menu.add(0, 3, 2, "分享应用")

                popup.setOnMenuItemClickListener { menu ->
                    when (menu.itemId) {
                        1-> {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                intent.data = "package:${appInfo.packageName}".toUri()
                                startActivity(intent)
                            } catch (e: Exception) {
                                toast("无法打开系统详情")
                            }
                            if (appInfo.packageName.isBlank()) {
                                toast(getString(R.string.app_deleted))
                            }
                        }
                        2 -> {
                            ClipboardUtils.copyToClipboard(
                                this@AppManagerActivity,
                                "包名",
                                appInfo.packageName
                            )
                            toast(appInfo.packageName)
                        }

                        3 -> {
                            shareApkFile(appInfo)
                        }
                    }
                    true
                }
                popup.show()
            }
        }
    }

    private fun shareApkFile(appInfo: AppInfo) {
        refreshLayout.isRefreshing = true
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val pkgInfo = packageManager.getPackageInfo(appInfo.packageName, 0)
                val apkPath =
                    Paths.get(pkgInfo.applicationInfo?.sourceDir ?: throw Exception("APK路径为空"))

                val intent = Intent(Intent.ACTION_SEND)
                    .setType(apkPath.type)
                    .putExtra(Intent.EXTRA_STREAM, FmProvider.getContentUri(apkPath))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

                withContext(Dispatchers.Main) {
                    startActivity(Intent.createChooser(intent, "分享APK安装包"))
                }
            } catch (e: Exception) {
                Log.e("ShareApk", "分享APK失败" + e + appInfo.appName)
                withContext(Dispatchers.Main) {
                    toast("分享失败：${e.message}")
                }
            } finally {
                withContext(Dispatchers.Main) {
                    refreshLayout.isRefreshing = false
                }
            }
        }
    }

    private fun initSearch() {
        searchEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val key = s.toString().trim()
                viewModel.updateSearchKey(key)
            }

            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        searchEt.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                hideSearchKeyboard()
                searchEt.clearFocus()
                return@setOnEditorActionListener true
            }
            false
        }
    }

    // 刷新布局逻辑（改为通知ViewModel）
    private fun initRefreshLayout() {
        refreshLayout.setOnRefreshListener {
            viewModel.refresh()
        }
    }

    // 排序弹窗逻辑（改为通知ViewModel）
    private fun showSortDialog() {
        hideSearchKeyboard()
        val currentState = viewModel.uiState.value
        val items = arrayOf(
            getString(R.string.app_sort_by_name),
            getString(R.string.app_sort_by_size),
            getString(R.string.app_sort_by_package),
            getString(R.string.app_sort_by_update_time)
        )
        val orderItems = arrayOf(
            getString(R.string.app_sort_ascending),
            getString(R.string.app_sort_descending)
        )
        var selType = currentState.currentSortType
        var selAsc = currentState.currentAscending

        showDialogs(
            context = this,
            title = getString(R.string.action_select_sort),
            items = items,
            checkedItem = selType.ordinal,
            positiveTextId = getString(R.string.action_confirm),
            negativeTextId = getString(R.string.action_cancel),
            neutralTextId = getString(R.string.action_sort_order),
            onItemSelected = { which ->
                selType = AppViewModel.SortType.entries[which]
            },
            onPositiveClick = {
                viewModel.updateSortType(selType, selAsc)
            },
            onNeutralClick = {
                val currentOrderIndex = if (selAsc) 0 else 1
                showDialogs(
                    context = this,
                    title = getString(R.string.action_sort_order),
                    items = orderItems,
                    checkedItem = currentOrderIndex,
                    positiveTextId = getString(R.string.action_confirm),
                    negativeTextId = getString(R.string.action_cancel),
                    onItemSelected = { which ->
                        selAsc = which == 0
                    }
                )
            }
        )
    }

    // 搜索框显隐逻辑（保留）
    private fun toggleSearchView() {
        if (searchLayout.isVisible) {
            hideSearchKeyboard()
            searchEt.setText("")
            searchLayout.visibility = View.GONE
        } else {
            searchLayout.visibility = View.VISIBLE
            searchEt.requestFocus()
            showSearchKeyboard()
        }
    }

    @SuppressLint("WrongConstant")
    private fun hideSearchKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(searchEt.windowToken, 0)
        searchEt.clearFocus()
    }

    @SuppressLint("WrongConstant")
    private fun showSearchKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(searchEt, InputMethodManager.SHOW_IMPLICIT)
    }

    // 菜单逻辑（保留，排序改为调用ViewModel）
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_actions, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_search -> {
                toggleSearchView()
                return true
            }

            R.id.menu_sort -> {
                showSortDialog()
                return true
            }

            R.id.menu_help -> {
                startActivity(Intent(this, HelpActivity::class.java))
                return true
            }

            R.id.menu_refresh -> {
                viewModel.refresh()
                return true
            }

            R.id.menu_setting -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                return true
            }

            R.id.menu_code_editor -> {
                startActivity(Intent(this, CodeEditorActivity::class.java))
                return true
            }

            R.id.menu_terminal -> {
                startActivity(Intent(this, TermActivity::class.java))
                return true
            }

            R.id.menu_data_usage -> {
                startActivity(Intent(this, AppUsageActivity::class.java))
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }
}