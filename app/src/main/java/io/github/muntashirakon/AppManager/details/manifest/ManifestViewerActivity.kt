// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.muntashirakon.AppManager.details.manifest

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.NonNull
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.progressindicator.LinearProgressIndicator
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.apk.ApkSource
import io.github.muntashirakon.AppManager.BaseActivity
import io.github.muntashirakon.AppManager.editor.CodeEditorFragment
import io.github.muntashirakon.AppManager.enableEdgeToEdgePaddingListener
import io.github.muntashirakon.AppManager.intercept.IntentCompat
import io.github.muntashirakon.AppManager.showDialogs

class ManifestViewerActivity : BaseActivity() {
    companion object {
        const val EXTRA_PACKAGE_NAME = "packageName"
    }

    private lateinit var mModel: ManifestViewerViewModel

    override fun onAuthenticated(savedInstanceState: Bundle?) {
        setContentView(R.layout.activity_code_editor)
        mModel = ViewModelProvider(this)[ManifestViewerViewModel::class.java]
        val progressIndicator: LinearProgressIndicator = findViewById(R.id.progress_linear)
        progressIndicator.setVisibilityAfterHide(View.GONE)
        // 获取 Intent 数据
        val intent = intent
        val packageUri: Uri? = IntentCompat.getDataUri(intent)
        val packageName: String? = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        // 空值判断，直接返回
        if (packageUri == null && packageName == null) {
            showDialogs(
                context = this,
                title = getString(R.string.no_value),
                message = getString(R.string.missing_package_name),
                positiveTextId = getString(R.string.action_confirm),
                onPositiveClick = { finish() },
                isCancelable = false
            )
            return
        }
        // 构建 ApkSource
        val apkSource = if (packageUri != null) {
            ApkSource.getApkSource(packageUri, intent.type)
        } else null
        // 监听 Manifest 数据
        mModel.manifestLiveData.observe(this) { manifest ->
            // 构建编辑器配置
            val options = CodeEditorFragment.Options.Builder()
                .setTitle(getString(R.string.manifest_viewer))
                .setSubtitle("AndroidManifest.xml")
                .setReadOnly(true)
                .setUri(manifest)
                .setJavaSmaliToggle(false)
                .setEnableSharing(true)
                .build()
            // 初始化 Fragment
            val fragment = CodeEditorFragment()
            val args = Bundle()
            args.putParcelable(CodeEditorFragment.ARG_OPTIONS, options)
            fragment.arguments = args
            // 替换 Fragment
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.container, fragment)
                .commit()
        }
        // 加载 APK 文件
        mModel.loadApkFile(apkSource, packageName)
        findViewById<FrameLayout>(R.id.container).apply {
            enableEdgeToEdgePaddingListener()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
        if (id == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}