package dev.velkipo.bezeltv.helper.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger

/**
 * Pre-attached non-interactive `#0E0F12` accessibility overlay toggled synchronously (`< 1 ms`)
 * during Fire OS Home or window redirects so stock screens never flash through.
 */
class HomeVeilOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var veilView: View? = null
    private var attachRetriesRemaining = 0

    private val autoHideRunnable = Runnable { hide() }
    private val retryAttachRunnable = Runnable { attach() }

    fun attach() {
        mainHandler.removeCallbacks(retryAttachRunnable)
        if (veilView != null || windowManager == null) return
        val view = View(context).apply {
            setBackgroundColor(COLOR_SURFACE_THEME)
            visibility = View.GONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        ).apply {
            windowAnimations = 0
        }
        try {
            windowManager.addView(view, params)
            veilView = view
            attachRetriesRemaining = 0
        } catch (err: Throwable) {
            HelperDebugLogger.log(context, "Veil", "attach failed retries=$attachRetriesRemaining", err)
            if (attachRetriesRemaining > 0) {
                attachRetriesRemaining -= 1
                mainHandler.postDelayed(retryAttachRunnable, 200L)
            }
        }
    }

    fun prime() {
        attachRetriesRemaining = 5
        if (Looper.myLooper() == Looper.getMainLooper()) {
            attach()
        } else {
            mainHandler.post { attach() }
        }
    }

    fun showBriefly(durationMs: Long = 1600L) {
        val showBlock: () -> Unit = {
            mainHandler.removeCallbacks(autoHideRunnable)
            if (veilView == null) {
                attach()
            }
            veilView?.let { view ->
                if (view.visibility != View.VISIBLE) {
                    view.visibility = View.VISIBLE
                }
            }
            mainHandler.postDelayed(autoHideRunnable, durationMs.coerceIn(150L, 2200L))
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showBlock()
        } else {
            mainHandler.post(showBlock)
        }
    }

    fun hide() {
        val hideBlock: () -> Unit = {
            mainHandler.removeCallbacks(autoHideRunnable)
            veilView?.let { view ->
                if (view.visibility != View.GONE) {
                    view.visibility = View.GONE
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            hideBlock()
        } else {
            mainHandler.post(hideBlock)
        }
    }

    fun dismiss() {
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.removeCallbacks(retryAttachRunnable)
        val current = veilView ?: return
        veilView = null
        runCatching {
            windowManager?.removeViewImmediate(current)
        }
    }

    private companion object {
        const val COLOR_SURFACE_THEME = 0xFF0E0F12.toInt()
    }
}
