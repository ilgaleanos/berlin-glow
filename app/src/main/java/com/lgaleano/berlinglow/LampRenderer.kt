package com.lgaleano.berlinglow

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/** Port of src/gradients.py's render_lamp: a rounded-rect "lamp" with a vertical
 *  gradient fill, a soft highlight when lit, and a background glow when lit. */
object LampRenderer {

    private data class Palette(val top: Int, val bottom: Int, val highlight: Int?, val glow: Int?, val border: Int?)

    private val palette = mapOf(
        "yellow_on" to Palette(Color.parseColor("#F29A1E"), Color.parseColor("#FFD21F"), Color.parseColor("#FFF06A"), Color.parseColor("#FF9A1E"), null),
        "red_on" to Palette(Color.parseColor("#C8202A"), Color.parseColor("#FF6A1A"), Color.parseColor("#FF9A3A"), Color.parseColor("#FF4A1A"), null),
        "yellow_off" to Palette(Color.parseColor("#2a1f10"), Color.parseColor("#3d2c14"), null, null, Color.parseColor("#4a3a22")),
        "red_off" to Palette(Color.parseColor("#2a1414"), Color.parseColor("#3d1e1a"), null, null, Color.parseColor("#4d2a26")),
    )

    /** state: "red_on" | "red_off" | "yellow_on" | "yellow_off" */
    fun draw(canvas: Canvas, rect: LampRect, state: String, maxGlowRadius: Float = Float.MAX_VALUE) {
        val p = palette.getValue(state)
        val body = RectF(rect.x, rect.y, rect.x + rect.w, rect.y + rect.h)

        // Glow: a blurred halo OUTSIDE the lamp body, lit states only. Capped so it never
        // bleeds past half the gap to the next lamp (that bleed read as "blurry/low-res").
        if (p.glow != null) {
            val blurR = minOf(maxGlowRadius, rect.r * 0.55f).coerceAtLeast(1f)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.glow
                alpha = 65
                maskFilter = BlurMaskFilter(blurR, BlurMaskFilter.Blur.OUTER)
            }
            canvas.drawRoundRect(body, rect.r, rect.r, glowPaint)
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, body.top, 0f, body.bottom, p.top, p.bottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(body, rect.r, rect.r, fillPaint)

        if (p.highlight != null) {
            val hw = rect.w * 0.55f
            val hh = rect.h * 0.35f
            val cx = rect.x + rect.w * 0.5f
            val cy = rect.y + rect.h * 0.28f
            val hiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, maxOf(hw, hh), p.highlight, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(body, rect.r, rect.r, hiPaint)
        }

        if (p.border != null) {
            val sw = maxOf(1.5f, rect.r * 0.08f)
            val insetBody = RectF(body).apply { inset(sw / 2f, sw / 2f) }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sw
                color = p.border
            }
            canvas.drawRoundRect(insetBody, rect.r, rect.r, borderPaint)
        }
    }
}
