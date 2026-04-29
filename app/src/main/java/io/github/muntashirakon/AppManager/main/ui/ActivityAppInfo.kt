package io.github.muntashirakon.AppManager.main.ui

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.BaseActivity
import io.github.muntashirakon.AppManager.enableEdgeToEdgePaddingListener
import io.github.muntashirakon.AppManager.showDialogs

class ActivityAppInfo : BaseActivity() {

    companion object {
        private const val EXTRA_PACKAGE_NAME = "packageName"
    }

    // 手动声明控件
    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2

    override fun onAuthenticated(savedInstanceState: Bundle?) {
        setContentView(R.layout.activity_app_info)
        initViews()
        enableEdgeToEdge()
        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)?.trim()

        if (packageName.isNullOrEmpty()) {
            // 无效：显示错误弹窗
            tabLayout.visibility = View.GONE
            showDialogs(
                context = this,
                title = getString(R.string.no_value),
                message = getString(R.string.missing_package_name),
                positiveTextId = getString(R.string.action_confirm),
                onPositiveClick = { finish() },
                isCancelable = false
            )
        } else {
            // 有效：正常加载
            tabLayout.visibility = View.VISIBLE
            initViewPager(packageName)
            loadAppTitle(packageName)
        }
    }

    /**
     * 初始化所有控件
     */
    private fun initViews() {
        tabLayout = findViewById(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)
    }

    private fun initViewPager(packageName: String) {
        val pages = AppInfoPages.getPages(this)
        viewPager.offscreenPageLimit = pages.size - 1
        viewPager.adapter = ViewPager2Adapter(this, pages, packageName)

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = pages[position].title
        }.attach()
    }

    private fun loadAppTitle(packageName: String) {
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            val label = packageManager.getApplicationLabel(appInfo).toString()
            setToolbarTitle(label)
        } catch (e: Exception) {
            setToolbarTitle(packageName)
        }
    }

    /**
     * 设置标题（兼容原逻辑）
     */
    private fun setToolbarTitle(title: String) {
        supportActionBar?.title = title
    }
}