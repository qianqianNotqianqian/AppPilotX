package io.github.muntashirakon.AppManager.misc

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewClientCompat
import io.github.muntashirakon.AppManager.BaseActivity
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.utils.ResourceUtil
import io.github.muntashirakon.util.UiUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.zhanghai.android.fastscroll.FastScrollWebView
import me.zhanghai.android.fastscroll.FastScrollerBuilder

class HelpActivity : BaseActivity() {

    private lateinit var mContainer: FrameLayout
    private lateinit var mWebView: FastScrollWebView

    private val mOnBackPressedCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (mWebView.canGoBack()) {
                mWebView.goBack()
                return
            }
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            isEnabled = true
        }
    }

    override fun onAuthenticated(savedInstanceState: Bundle?) {
        setContentView(R.layout.activity_help)
        initViews()
        onBackPressedDispatcher.addCallback(this, mOnBackPressedCallback)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_WEBVIEW)
            || ResourceUtil.getRawDataId(this, "index") == 0
        ) {
            openDocsSite()
            return
        }

        UiUtils.applyWindowInsetsAsPaddingNoTop(mContainer)

        // 代码创建 FastScrollWebView
        mWebView = FastScrollWebView(this)
        mWebView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        mContainer.addView(mWebView)
        lifecycleScope.launch(Dispatchers.Main) {
            // WebView 设置
            val settings = mWebView.settings
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true

            mWebView.webViewClient = WebViewClientImpl()
            mWebView.setNetworkAvailable(false)
            mWebView.loadUrl("file:///android_res/raw/index.html")
            FastScrollerBuilder(mWebView).useMd2Style().build()
        }
    }

    private fun initViews() {
        mContainer = findViewById(R.id.container)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        super.onPrepareOptionsMenu(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
        if (id == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun openDocsSite() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            getString(R.string.website_message).toUri()
        )
        startActivity(intent)
        finish()
    }

    inner class WebViewClientImpl : WebViewClientCompat() {
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest
        ): Boolean {
            val uri: Uri = request.url
            if (uri.toString().startsWith("file:///android_res")) {
                return false
            }
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
            return true
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            mOnBackPressedCallback.isEnabled = view.canGoBack()
        }
    }
}