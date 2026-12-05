package com.geekhub.peekscope.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * 无 Emoji 矢量图标徽章。
 * 每个 key 用简单的几何线条绘制，风格统一、可着色、任意密度下都清晰。
 */
class IconBadgeView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var key: String = ""
        set(value) { field = value; invalidate() }

    var tint: Int = 0xFF2563EB.toInt()
        set(value) { field = value; bg.color = value and 0x22FFFFFF; line.color = value; invalidate() }

    private var k = 1f

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = tint and 0x22FFFFFF
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = tint
        strokeWidth = 2.2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onMeasure(w: Int, h: Int) {
        val size = (36 * resources.displayMetrics.density).toInt()
        setMeasuredDimension(
            if (measureSpecMode(w) == MeasureSpec.EXACTLY) w else size,
            if (measureSpecMode(h) == MeasureSpec.EXACTLY) h else size
        )
    }

    private fun measureSpecMode(spec: Int) = MeasureSpec.getMode(spec)

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - 2f
        canvas.drawCircle(cx, cy, r, bg)
        canvas.save()
        canvas.translate(cx, cy)
        k = r * 0.58f
        line.strokeWidth = (2.2f * resources.displayMetrics.density).coerceIn(2f, 3.6f)
        drawGlyph(canvas, key)
        canvas.restore()
    }

    private fun seg(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) =
        c.drawLine(x1 * k, y1 * k, x2 * k, y2 * k, line)

    private fun circ(c: Canvas, x: Float, y: Float, r: Float) =
        c.drawCircle(x * k, y * k, r * k, line)

    private fun oval(c: Canvas, l: Float, t: Float, rr: Float, b: Float) =
        c.drawOval(l * k, t * k, rr * k, b * k, line)

    private fun rect(c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float = 0.16f) =
        c.drawRoundRect(RectF(l * k, t * k, r * k, b * k), radius * k, radius * k, line)

    private fun path(c: Canvas, block: (Path) -> Unit) {
        val p = Path()
        block(p)
        c.drawPath(p, line)
    }

    private fun drawGlyph(c: Canvas, key: String) {
        when (key) {
            "eye" -> { oval(c, -1f, -0.62f, 1f, 0.62f); circ(c, 0f, 0f, 0.28f) }
            "device" -> { rect(c, -0.6f, -0.9f, 0.6f, 0.9f); circ(c, 0f, 0.55f, 0.07f); seg(c, -0.3f, -0.62f, 0.3f, -0.62f) }
            "chip" -> { rect(c, -0.72f, -0.72f, 0.72f, 0.72f); rect(c, -0.3f, -0.3f, 0.3f, 0.3f, 0.05f)
                repeat(3) { seg(c, -0.72f, -0.42f + it * 0.42f, -1f, -0.42f + it * 0.42f)
                    seg(c, 0.72f, -0.42f + it * 0.42f, 1f, -0.42f + it * 0.42f) } }
            "screen" -> { rect(c, -0.88f, -0.7f, 0.88f, 0.62f); seg(c, -0.42f, 0.86f, 0.42f, 0.86f); seg(c, 0f, 0.62f, 0f, 0.86f) }
            "globe" -> { circ(c, 0f, 0f, 0.9f); oval(c, -0.34f, -0.9f, 0.34f, 0.9f); seg(c, -0.9f, 0f, 0.9f, 0f) }
            "battery" -> { rect(c, -0.82f, -0.5f, 0.72f, 0.5f); seg(c, 0.72f, -0.2f, 0.95f, -0.2f); seg(c, 0.72f, 0.2f, 0.95f, 0.2f)
                seg(c, -0.55f, 0f, 0.45f, 0f) }
            "storage" -> { rect(c, -0.9f, -0.62f, 0.9f, 0.62f); seg(c, -0.9f, -0.2f, 0.9f, -0.2f); circ(c, 0.5f, 0.22f, 0.08f) }
            "sensor" -> { seg(c, -0.95f, 0.3f, -0.5f, 0.3f); seg(c, -0.5f, 0.3f, -0.25f, -0.55f); seg(c, -0.25f, -0.55f, 0.1f, 0.55f)
                seg(c, 0.1f, 0.55f, 0.38f, -0.35f); seg(c, 0.38f, -0.35f, 0.95f, 0.2f) }
            "network" -> { circ(c, -0.62f, 0.55f, 0.2f); circ(c, 0.62f, 0.55f, 0.2f); circ(c, 0f, -0.65f, 0.2f)
                seg(c, -0.55f, 0.4f, -0.12f, -0.5f); seg(c, 0.55f, 0.4f, 0.12f, -0.5f); seg(c, -0.42f, 0.55f, 0.42f, 0.55f) }
            "clipboard" -> { rect(c, -0.68f, -0.78f, 0.68f, 0.85f); rect(c, -0.28f, -0.95f, 0.28f, -0.58f, 0.06f)
                seg(c, -0.4f, 0f, 0.4f, 0f); seg(c, -0.4f, 0.35f, 0.2f, 0.35f) }
            "clock" -> { circ(c, 0f, 0f, 0.88f); seg(c, 0f, 0f, 0f, -0.56f); seg(c, 0f, 0f, 0.42f, 0.24f) }
            "puzzle" -> { rect(c, -0.85f, -0.4f, 0.85f, 0.55f); circ(c, 0f, -0.55f, 0.22f); circ(c, -0.62f, 0.55f, 0.2f); circ(c, 0.62f, 0.55f, 0.2f) }
            "sliders" -> { repeat(3) { val y = -0.5f + it * 0.5f; seg(c, -0.9f, y, 0.9f, y); circ(c, -0.35f + it * 0.3f, y, 0.14f) } }
            "location" -> { path(c) { p -> p.moveTo(0f, 1f); p.lineTo(-0.62f, 0.05f); p.quadTo(-0.9f, -0.55f, -0.3f, -0.9f)
                    p.quadTo(0f, -1.05f, 0.3f, -0.9f); p.quadTo(0.9f, -0.55f, 0.62f, 0.05f); p.close() }; circ(c, 0f, -0.35f, 0.22f) }
            "camera" -> { rect(c, -0.92f, -0.55f, 0.92f, 0.65f); circ(c, 0f, 0.02f, 0.35f); circ(c, 0.58f, -0.3f, 0.07f) }
            "mic" -> { rect(c, -0.32f, -0.85f, 0.32f, 0.25f, 0.32f); path(c) { p -> p.moveTo(-0.65f, 0f); p.quadTo(-0.65f, 0.62f, 0f, 0.62f)
                    p.quadTo(0.65f, 0.62f, 0.65f, 0f) }; seg(c, 0f, 0.62f, 0f, 0.9f); seg(c, -0.3f, 0.9f, 0.3f, 0.9f) }
            "contacts" -> { circ(c, 0f, -0.45f, 0.28f); path(c) { p -> p.moveTo(-0.68f, 0.8f); p.quadTo(-0.68f, 0.05f, 0f, 0.05f)
                    p.quadTo(0.68f, 0.05f, 0.68f, 0.8f) } }
            "sms" -> { rect(c, -0.9f, -0.68f, 0.9f, 0.55f); path(c) { p -> p.moveTo(-0.45f, 0.55f); p.lineTo(-0.75f, 0.92f); p.lineTo(-0.1f, 0.55f) }
                seg(c, -0.55f, -0.2f, 0.55f, -0.2f); seg(c, -0.55f, 0.15f, 0.3f, 0.15f) }
            "call" -> { path(c) { p -> p.moveTo(-0.85f, -0.62f); p.lineTo(-0.42f, -0.72f); p.lineTo(-0.1f, -0.28f); p.lineTo(-0.38f, -0.02f)
                    p.quadTo(-0.05f, 0.48f, 0.45f, 0.35f); p.lineTo(0.68f, 0.08f); p.lineTo(0.95f, 0.42f); p.lineTo(0.72f, 0.88f)
                    p.quadTo(-0.55f, 1f, -0.9f, -0.5f); p.close() } }
            "calendar" -> { rect(c, -0.85f, -0.62f, 0.85f, 0.82f); seg(c, -0.85f, -0.2f, 0.85f, -0.2f)
                seg(c, -0.5f, -0.9f, -0.5f, -0.4f); seg(c, 0.5f, -0.9f, 0.5f, -0.4f)
                repeat(3) { seg(c, -0.55f + it * 0.55f, 0.15f, -0.35f + it * 0.55f, 0.15f) } }
            "image" -> { rect(c, -0.9f, -0.7f, 0.9f, 0.7f); circ(c, -0.45f, -0.3f, 0.13f)
                path(c) { p -> p.moveTo(-0.85f, 0.6f); p.lineTo(-0.15f, -0.05f); p.lineTo(0.35f, 0.42f); p.lineTo(0.62f, 0.15f); p.lineTo(0.85f, 0.6f) } }
            "apps" -> { repeat(2) { row -> repeat(2) { col -> val x = -0.7f + col * 0.85f; val y = -0.7f + row * 0.85f
                    rect(c, x, y, x + 0.55f, y + 0.55f, 0.1f) } } }
            "wifi" -> { circ(c, 0f, 0.72f, 0.1f); repeat(3) { val r = 0.35f + it * 0.32f
                    path(c) { p -> p.moveTo(-r, 0.45f - it * 0.12f); p.quadTo(0f, 0.45f - it * 0.12f - r * 0.85f, r, 0.45f - it * 0.12f) } } }
            "bell" -> { path(c) { p -> p.moveTo(-0.6f, 0.45f); p.lineTo(-0.35f, 0.18f); p.lineTo(-0.35f, -0.25f)
                    p.quadTo(0f, -0.85f, 0.35f, -0.25f); p.lineTo(0.35f, 0.18f); p.lineTo(0.6f, 0.45f); p.close() }
                seg(c, -0.18f, 0.68f, 0.18f, 0.68f) }
            "activity" -> { circ(c, 0.42f, -0.72f, 0.18f); seg(c, 0.15f, -0.35f, -0.15f, 0.1f); seg(c, -0.15f, 0.1f, -0.62f, 0.28f)
                seg(c, 0.05f, -0.2f, 0.55f, 0.05f); seg(c, -0.15f, 0.1f, 0.15f, 0.8f) }
            "shield" -> { path(c) { p -> p.moveTo(0f, -0.9f); p.lineTo(0.72f, -0.58f); p.lineTo(0.62f, 0.35f)
                    p.quadTo(0.35f, 0.82f, 0f, 0.95f); p.quadTo(-0.35f, 0.82f, -0.62f, 0.35f); p.lineTo(-0.72f, -0.58f); p.close() }
                seg(c, -0.32f, 0.03f, -0.05f, 0.32f); seg(c, -0.05f, 0.32f, 0.4f, -0.2f) }
            "alert" -> { path(c) { p -> p.moveTo(0f, -0.9f); p.lineTo(0.95f, 0.75f); p.lineTo(-0.95f, 0.75f); p.close() }
                seg(c, 0f, -0.35f, 0f, 0.28f); circ(c, 0f, 0.56f, 0.05f) }
            "unlock" -> { rect(c, -0.72f, -0.1f, 0.72f, 0.85f); path(c) { p -> p.moveTo(-0.42f, -0.12f); p.lineTo(-0.42f, -0.5f)
                    p.quadTo(-0.42f, -0.9f, 0f, -0.9f); p.quadTo(0.42f, -0.9f, 0.42f, -0.5f) } }
            "overlay" -> { rect(c, -0.9f, -0.7f, 0.35f, 0.45f); rect(c, -0.1f, -0.35f, 0.9f, 0.85f)
                seg(c, 0.1f, 0.15f, 0.7f, 0.15f); seg(c, 0.1f, 0.48f, 0.5f, 0.48f) }
            "accessibility" -> { circ(c, 0f, -0.65f, 0.2f); seg(c, 0f, -0.42f, 0f, 0.25f); seg(c, -0.7f, -0.15f, 0.7f, -0.15f)
                seg(c, 0f, 0.25f, -0.5f, 0.9f); seg(c, 0f, 0.25f, 0.5f, 0.9f) }
            "install" -> { rect(c, -0.72f, -0.85f, 0.72f, 0.35f); seg(c, 0f, -0.5f, 0f, 0.35f)
                seg(c, -0.3f, 0.05f, 0f, 0.36f); seg(c, 0.3f, 0.05f, 0f, 0.36f)
                seg(c, -0.85f, 0.72f, 0.85f, 0.72f) }
            "alarm" -> { circ(c, 0f, 0.12f, 0.68f); seg(c, 0f, 0.12f, 0f, -0.2f); seg(c, 0f, 0.12f, 0.34f, 0.3f)
                seg(c, -0.75f, -0.62f, -0.35f, -0.3f); seg(c, 0.75f, -0.62f, 0.35f, -0.3f)
                seg(c, -0.85f, -0.72f, -0.55f, -0.95f); seg(c, 0.85f, -0.72f, 0.55f, -0.95f) }
            "file" -> { path(c) { p -> p.moveTo(-0.72f, -0.9f); p.lineTo(0.3f, -0.9f); p.lineTo(0.78f, -0.42f)
                    p.lineTo(0.78f, 0.88f); p.lineTo(-0.72f, 0.88f); p.close() }
                seg(c, 0.3f, -0.9f, 0.3f, -0.4f); seg(c, 0.3f, -0.4f, 0.78f, -0.4f)
                seg(c, -0.42f, 0.05f, 0.48f, 0.05f); seg(c, -0.42f, 0.42f, 0.28f, 0.42f) }
            "wave" -> { path(c) { p -> p.moveTo(-0.95f, 0f)
                    p.quadTo(-0.7f, -0.85f, -0.45f, 0f); p.quadTo(-0.2f, 0.85f, 0.05f, 0f)
                    p.quadTo(0.3f, -0.85f, 0.55f, 0f); p.quadTo(0.75f, 0.7f, 0.95f, 0f) } }
            "monitor" -> { rect(c, -0.9f, -0.72f, 0.9f, 0.6f); seg(c, -0.3f, 0.86f, 0.3f, 0.86f); seg(c, 0f, 0.6f, 0f, 0.86f)
                circ(c, 0f, -0.05f, 0.28f) }
            else -> { circ(c, 0f, 0f, 0.6f); seg(c, -0.3f, 0f, 0.3f, 0f) }
        }
    }
}
