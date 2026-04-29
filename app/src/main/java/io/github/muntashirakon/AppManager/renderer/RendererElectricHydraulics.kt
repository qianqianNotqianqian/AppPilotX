package io.github.muntashirakon.AppManager.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import io.github.muntashirakon.AppManager.R
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class RendererElectricHydraulics(private val context: Context) : GLSurfaceView.Renderer {

    init {
        System.loadLibrary("ElectricHydraulics")
    }

    private external fun onSurfaceCreated()
    private external fun onSurfaceChanged(width: Int, height: Int)
    private external fun onDrawFrame()
    private external fun loadTextures(bitmap: Bitmap, bitmap1: Bitmap)

    private var textureLoaded = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        onSurfaceCreated()
        textureLoaded = false
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        onSurfaceChanged(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!textureLoaded) {
            var b0: Bitmap? = null
            var b1: Bitmap? = null
            try {
                b0 = BitmapFactory.decodeResource(context.resources, R.drawable.texture)
                b1 = BitmapFactory.decodeResource(context.resources, R.drawable.texture1)
                loadTextures(b0!!, b1!!)
                textureLoaded = true
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                b0?.recycle()
                b1?.recycle()
            }
        }
        onDrawFrame()
    }
}