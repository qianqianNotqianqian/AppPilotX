package io.github.muntashirakon.AppManager.renderer

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.muntashirakon.AppManager.R
import io.github.muntashirakon.AppManager.BaseActivity

class ActivityRenderer : BaseActivity() {

    private lateinit var glSurfaceView: GLSurfaceView

    override fun onAuthenticated(savedInstanceState: Bundle?) {
        setContentView(R.layout.activity_renderer)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        glSurfaceView = findViewById(R.id.glSurfaceView)
        glSurfaceView.apply {
            setEGLContextClientVersion(3)
            setRenderer(RendererWorld(this@ActivityRenderer))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    override fun onPause() {
        super.onPause()
        glSurfaceView.onPause()
    }

    override fun onResume() {
        super.onResume()
        glSurfaceView.onResume()
    }
}