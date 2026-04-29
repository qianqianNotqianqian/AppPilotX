package io.github.muntashirakon.AppManager.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLSurfaceView
import io.github.muntashirakon.AppManager.R
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class RendererWorld(private val context: Context) : GLSurfaceView.Renderer {

    init {
        System.loadLibrary("emptyworld")
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        onSurfaceCreated()
        // 加载纹理并传递给Native层
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.texture)
        loadTexture(bitmap)
        bitmap.recycle()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        onSurfaceChanged(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        onDrawFrame()
    }

    // JNI 方法声明
    private external fun onSurfaceCreated()
    private external fun onSurfaceChanged(width: Int, height: Int)
    private external fun onDrawFrame()
    private external fun loadTexture(bitmap: Bitmap)
}