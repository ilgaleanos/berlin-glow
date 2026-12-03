package com.lgaleano.berlinglow

import kotlin.math.max
import kotlin.math.round

/** One lamp's position+size+corner radius, in canvas pixels. */
data class LampRect(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float)

/** Port of src/layout.py's get_layout, scaled to an arbitrary canvas size W x H.
 *  Reference design is 432 x 514 (rw5 Mi Create layout); rows are centered and
 *  scaled proportionally, same as the watch-face generator. */
class BerlinLayout(w: Int, h: Int) {
    companion object {
        private const val REF_W = 432f
        private const val REF_H = 514f
    }

    val screenW = w.toFloat()
    val screenH = h.toFloat()
    private val kx = screenW / REF_W
    private val ky = screenH / REF_H
    private val k = minOf(kx, ky)

    private fun sx(v: Float, lo: Float = 1f) = max(lo, round(v * kx))
    private fun sy(v: Float, lo: Float = 1f) = max(lo, round(v * ky))
    private fun sk(v: Float, lo: Float = 1f) = max(lo, round(v * k))

    private data class RowSpec(val n: Int, val y: Float, val w: Float, val h: Float, val gap: Float, val r: Float)

    private val rowSpecs = linkedMapOf(
        "week" to RowSpec(7, 40f, 42f, 36f, 8f, 8f),
        "hours_5" to RowSpec(4, 112f, 88f, 62f, 10f, 12f),
        "hours_1" to RowSpec(4, 186f, 88f, 62f, 10f, 12f),
        "minutes_5" to RowSpec(11, 260f, 30f, 46f, 5f, 8f),
        "minutes_1" to RowSpec(4, 318f, 88f, 62f, 10f, 12f),
    )

    val rows: Map<String, List<LampRect>> = rowSpecs.mapValues { (_, spec) ->
        val w2 = sx(spec.w)
        val h2 = sy(spec.h)
        val gap = sx(spec.gap, 3f)
        val r2 = sk(spec.r)
        val totalW = spec.n * w2 + (spec.n - 1) * gap
        val x0 = ((screenW - totalW) / 2f)
        val y2 = sy(spec.y)
        (0 until spec.n).map { i -> LampRect(x0 + i * (w2 + gap), y2, w2, h2, r2) }
    }

    val fontSize = sk(30f)

    val dividerY1 = sy(94f)
    val dividerY2 = sy(398f)
    val dividerX0 = sx(40f)
    val dividerX1 = screenW - sx(40f)

    /** Vertical center of the date-text band: hugs the last divider instead of floating in
     *  the middle of whatever space is left below it. */
    val dateCenterY = dividerY2 + sy(46f)
}
