// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.muntashirakon.AppManager

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.CallSuper
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.menu.MenuBuilder
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.color.MaterialColors
import io.github.muntashirakon.AppManager.self.SelfPermissions

abstract class BaseActivity : AppCompatActivity() {
    protected open fun showHomeAsUpEnabled(): Boolean = true

    companion object {
        val ASKED_PERMISSIONS: HashMap<String, Boolean> = HashMap<String, Boolean>().apply {
            // (permission, required) pairs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                put(Manifest.permission.POST_NOTIFICATIONS, false)
                put(Manifest.permission.QUERY_ALL_PACKAGES, false)
            }
        }
    }

    private val mPermissionCheckActivity: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            onAuthenticated(null)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!initPermissionChecks(true)) {
            onAuthenticated(savedInstanceState)
            initBaseToolbar()
            val appBarLayout: AppBarLayout? = findViewById(R.id.appBarLayout)
            appBarLayout?.enableEdgeToEdgePaddingListener()
            enableEdgeToEdge()
        }
    }

    fun initBaseToolbar() {
        val toolbar: MaterialToolbar? = findViewById(R.id.toolbar)
        toolbar?.let {
            setSupportActionBar(toolbar)
            supportActionBar?.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    this,
                    android.R.color.transparent
                )
            )
            supportActionBar?.apply {
                setHomeAsUpIndicator(R.drawable.ic_arrow_back)
                setDisplayHomeAsUpEnabled(showHomeAsUpEnabled())
                setDisplayUseLogoEnabled(showHomeAsUpEnabled())
            }

            val overflowIcon: Drawable? = ContextCompat.getDrawable(this, R.drawable.ic_more_vert)
            overflowIcon?.let {
                val color = MaterialColors.getColor(
                    toolbar,
                    com.google.android.material.R.attr.colorOnSurface
                )
                val tintedIcon = DrawableCompat.wrap(it)
                DrawableCompat.setTint(tintedIcon, color)
                toolbar.overflowIcon = tintedIcon
            }
        }

    }

    protected abstract fun onAuthenticated(savedInstanceState: Bundle?)

    fun startActivity(target: Class<*>) {
        val intent = Intent(this, target)
        startActivity(intent)
    }

    protected fun setToolbarTitle(title: CharSequence?) {
        supportActionBar?.title = title
    }

    protected fun setToolbarSubtitle(subtitle: CharSequence?) {
        supportActionBar?.subtitle = subtitle
    }

    protected fun hideToolbar() {
        supportActionBar?.hide()
    }

    protected fun showToolbar() {
        supportActionBar?.show()
    }

    protected fun getToolbar(): MaterialToolbar? {
        return findViewById(R.id.toolbar)
    }

    private fun initPermissionChecks(checkAll: Boolean): Boolean {
        val permissionsToBeAsked = ArrayList<String>(ASKED_PERMISSIONS.size)
        for ((permission, required) in ASKED_PERMISSIONS) {
            if (!SelfPermissions.checkSelfPermission(permission) && (required || checkAll)) {
                permissionsToBeAsked.add(permission)
            }
        }
        return if (permissionsToBeAsked.isNotEmpty()) {
            mPermissionCheckActivity.launch(permissionsToBeAsked.toTypedArray())
            true
        } else {
            false
        }
    }

    @CallSuper
    @SuppressLint("RestrictedApi")
    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        if (menu is MenuBuilder) {
            menu.setOptionalIconsVisible(true)
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

}