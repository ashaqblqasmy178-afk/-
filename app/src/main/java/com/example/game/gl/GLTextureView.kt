package com.example.game.gl

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.view.TextureView

class GLTextureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextureView(context, attrs), TextureView.SurfaceTextureListener {

    private var renderer: GLSurfaceView.Renderer? = null
    private var renderThread: RenderThread? = null

    private val lock = Object()
    private var currentSurface: SurfaceTexture? = null
    private var surfaceAvailable = false
    private var paused = false
    private var shouldExit = false
    private var viewWidth = 0
    private var viewHeight = 0
    private var sizeChanged = false

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun setRenderer(renderer: GLSurfaceView.Renderer) {
        this.renderer = renderer
        if (isAvailable && surfaceTexture != null && renderThread == null) {
            onSurfaceTextureAvailable(surfaceTexture!!, width, height)
        }
    }

    fun onResume() {
        synchronized(lock) {
            paused = false
            lock.notifyAll()
        }
    }

    fun onPause() {
        synchronized(lock) {
            paused = true
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            currentSurface = surface
            viewWidth = width
            viewHeight = height
            surfaceAvailable = true
            sizeChanged = true
            shouldExit = false
            if (renderThread == null && renderer != null) {
                renderThread = RenderThread(renderer!!).apply { start() }
            }
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        synchronized(lock) {
            viewWidth = width
            viewHeight = height
            sizeChanged = true
            lock.notifyAll()
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val threadToJoin: RenderThread?
        synchronized(lock) {
            surfaceAvailable = false
            shouldExit = true
            currentSurface = null
            threadToJoin = renderThread
            renderThread = null
            lock.notifyAll()
        }
        runCatching { threadToJoin?.join(400) }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private inner class RenderThread(
        private val activeRenderer: GLSurfaceView.Renderer
    ) : Thread("GLTextureRenderThread") {

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        private var eglConfig: EGLConfig? = null

        override fun run() {
            try {
                sleep(60)
                if (shouldExit) return
                if (!initEgl()) return

                var surfaceCreatedCalled = false

                while (true) {
                    val tex: SurfaceTexture?
                    val w: Int
                    val h: Int
                    val notifySize: Boolean

                    synchronized(lock) {
                        while (!shouldExit && (!surfaceAvailable || paused || viewWidth <= 0 || viewHeight <= 0 || currentSurface == null)) {
                            lock.wait(100)
                        }
                        if (shouldExit) return
                        tex = currentSurface
                        w = viewWidth
                        h = viewHeight
                        notifySize = sizeChanged
                        sizeChanged = false
                    }

                    if (tex != null && eglSurface == EGL14.EGL_NO_SURFACE) {
                        if (!createWindowSurface(tex)) {
                            sleep(16)
                            continue
                        }
                        if (!surfaceCreatedCalled) {
                            activeRenderer.onSurfaceCreated(null, null)
                            surfaceCreatedCalled = true
                        }
                        activeRenderer.onSurfaceChanged(null, w, h)
                    } else if (notifySize) {
                        activeRenderer.onSurfaceChanged(null, w, h)
                    }

                    val frameStartMs = System.currentTimeMillis()
                    if (eglSurface != EGL14.EGL_NO_SURFACE) {
                        activeRenderer.onDrawFrame(null)
                        if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                            val err = EGL14.eglGetError()
                            if (err == EGL14.EGL_CONTEXT_LOST) {
                                destroyEgl()
                                if (!initEgl()) return
                                surfaceCreatedCalled = false
                            } else if (err == EGL14.EGL_BAD_SURFACE) {
                                destroyWindowSurface()
                            }
                        }
                    }
                    val elapsedMs = System.currentTimeMillis() - frameStartMs
                    val sleepMs = (16L - elapsedMs).coerceIn(2L, 16L)
                    sleep(sleepMs)
                }
            } catch (_: InterruptedException) {
                // Clean thread exit
            } finally {
                destroyEgl()
            }
        }

        private fun initEgl(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val attribList = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )

            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] <= 0 ||
                configs[0] == null
            ) {
                return false
            }
            eglConfig = configs[0]

            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE
            )
            eglContext = EGL14.eglCreateContext(
                eglDisplay,
                eglConfig,
                EGL14.EGL_NO_CONTEXT,
                contextAttribs,
                0
            )
            return eglContext != EGL14.EGL_NO_CONTEXT
        }

        private fun createWindowSurface(surfaceTexture: SurfaceTexture): Boolean {
            val config = eglConfig ?: return false
            val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(
                eglDisplay,
                config,
                surfaceTexture,
                surfaceAttribs,
                0
            )
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false
            return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }

        private fun destroyWindowSurface() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(
                    eglDisplay,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_SURFACE,
                    EGL14.EGL_NO_CONTEXT
                )
                EGL14.eglDestroySurface(eglDisplay, eglSurface)
                eglSurface = EGL14.EGL_NO_SURFACE
            }
        }

        private fun destroyEgl() {
            destroyWindowSurface()
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                    eglContext = EGL14.EGL_NO_CONTEXT
                }
                EGL14.eglTerminate(eglDisplay)
                eglDisplay = EGL14.EGL_NO_DISPLAY
            }
        }
    }
}
