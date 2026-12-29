package io.github.bozinsky2023.ingameassistant.core

import kotlin.math.abs
import kotlin.math.roundToInt

/** Rettangolo in pixel, senza dipendenze da Android per poterlo provare sulla JVM. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
}

object BarGeometry {
    const val BAR_WIDTH_DP = 15
    const val BAR_HEIGHT_DP = 180

    /** Barra sul bordo sinistro, col centro a 2/3 dell'altezza partendo dal basso. */
    fun barBounds(width: Int, height: Int, density: Float): Box {
        val barWidth = (BAR_WIDTH_DP * density).roundToInt().coerceAtMost(width)
        val barHeight = (BAR_HEIGHT_DP * density).roundToInt().coerceAtMost(height)
        val top = (height / 3 - barHeight / 2).coerceIn(0, height - barHeight)
        return Box(0, top, barWidth, top + barHeight)
    }

    /** Finestra fluttuante centrata, in proporzione 9:16, sempre dentro lo schermo. */
    fun floatingBounds(width: Int, height: Int): Box {
        val windowHeight = minOf(height * 0.85f, width * 0.75f * 16 / 9).roundToInt()
        val windowWidth = windowHeight * 9 / 16
        val left = (width - windowWidth) / 2
        val top = (height - windowHeight) / 2
        return Box(left, top, left + windowWidth, top + windowHeight)
    }
}

/** Riconosce lo swipe dal bordo verso il centro, oppure un tocco, una sola volta per gesto. */
class SwipeDetector(private val thresholdPx: Float) {
    private var startX = 0f
    private var startY = 0f
    private var tracking = false
    private var moved = false

    fun down(x: Float, y: Float) {
        startX = x
        startY = y
        tracking = true
        moved = false
    }

    fun move(x: Float, y: Float): Boolean {
        if (!tracking) return false
        val dx = x - startX
        val dy = y - startY
        if (abs(dx) >= thresholdPx || abs(dy) >= thresholdPx) moved = true
        if (dx < thresholdPx) return false
        tracking = false
        return true
    }

    fun up(x: Float, y: Float): Boolean {
        val opens = move(x, y) || (tracking && !moved)
        tracking = false
        return opens
    }

    fun cancel() {
        tracking = false
    }
}
