package io.github.bozinsky2023.ingameassistant

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import io.github.bozinsky2023.ingameassistant.core.BarGeometry
import io.github.bozinsky2023.ingameassistant.core.SwipeDetector

/** La barra sul bordo sinistro: invisibile finché non si tocca la sua zona. */
class EdgeBar(
    context: Context,
    private val windows: WindowManager,
    private val onOpen: () -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private val view = BarView(context)
    private var params: WindowManager.LayoutParams? = null

    fun show() {
        if (params != null) return
        val added = overlayParams("inGameAssistant:bar").also(::place)
        if (windows.tryAdd(view, added)) params = added
    }

    fun hide() {
        if (params == null) return
        params = null
        view.conceal()
        windows.removeViewImmediate(view)
    }

    /** Da richiamare quando lo schermo ruota o cambia dimensioni. */
    fun reposition() {
        val current = params ?: return
        if (place(current)) windows.updateViewLayout(view, current)
    }

    private fun place(target: WindowManager.LayoutParams): Boolean {
        val screen = windows.maximumWindowMetrics.bounds
        val box = BarGeometry.barBounds(screen.width(), screen.height(), density)
        if (target.x == box.left && target.y == box.top &&
            target.width == box.width && target.height == box.height
        ) return false
        target.x = box.left
        target.y = box.top
        target.width = box.width
        target.height = box.height
        return true
    }

    private inner class BarView(context: Context) : View(context) {
        private val detector = SwipeDetector(SWIPE_DP * density)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.bar) }
        private val concealLater = Runnable { conceal() }
        private var revealed = false

        init {
            contentDescription = context.getString(R.string.bar_description)
        }

        fun conceal() {
            removeCallbacks(concealLater)
            detector.cancel()
            revealed = false
            invalidate()
        }

        private fun reveal() {
            removeCallbacks(concealLater)
            revealed = true
            invalidate()
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            super.onLayout(changed, l, t, r, b)
            systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
        }

        override fun onDraw(canvas: Canvas) {
            if (!revealed) return
            val margin = 4 * density
            val radius = (width - 2 * margin) / 2
            canvas.drawRoundRect(margin, 0f, width - margin, height.toFloat(), radius, radius, paint)
        }

        // Il tocco semplice mostra solo la barra; il "clic" serve ai lettori di schermo.
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    reveal()
                    detector.down(event.rawX, event.rawY)
                }
                MotionEvent.ACTION_MOVE -> if (detector.move(event.rawX, event.rawY)) onOpen()
                MotionEvent.ACTION_UP -> {
                    if (detector.up(event.rawX, event.rawY)) onOpen()
                    postDelayed(concealLater, VISIBLE_MS)
                }
                MotionEvent.ACTION_CANCEL -> conceal()
            }
            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            onOpen()
            return true
        }
    }

    private companion object {
        const val SWIPE_DP = 24f
        const val VISIBLE_MS = 1500L
    }
}

/** Finestra sopra le altre app che non toglie il focus al gioco e usa tutto lo schermo. */
internal fun overlayParams(name: String) = WindowManager.LayoutParams(
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT,
).apply {
    title = name
    gravity = Gravity.TOP or Gravity.LEFT
    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    fitInsetsTypes = 0
}

/** Il permesso di sovrapposizione può essere revocato in qualsiasi momento. */
internal fun WindowManager.tryAdd(view: View, params: WindowManager.LayoutParams): Boolean = try {
    addView(view, params)
    true
} catch (e: RuntimeException) {
    Log.w("inGameAssistant", "Finestra non aggiunta: ${params.title}", e)
    false
}
