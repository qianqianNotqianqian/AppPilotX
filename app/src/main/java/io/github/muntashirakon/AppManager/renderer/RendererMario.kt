package io.github.muntashirakon.AppManager.renderer

import android.content.Context
import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class RendererMario(private val context: Context) : GLSurfaceView.Renderer {

    init {
        System.loadLibrary("mario")
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        onSurfaceCreated()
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
}