package com.movtery.zalithlauncher.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

/** Purple Christmas background: gradient sky, snow hills and falling snow. */
class NoelBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    /** Set to false when the user picked a custom background image, so only the snow is drawn. */
    var drawScenery = true
        set(value) {
            field = value
            invalidate()
        }

    var theme: KzTheme = KzTheme.current(context)
        set(value) {
            field = value
            updateSky()
            invalidate()
        }

    private val startTime = SystemClock.uptimeMillis()

    private class Flake(
        val x: Float, val y: Float, val radius: Float,
        val speed: Float, val phase: Float, val alpha: Int
    )

    private val flakes = List(110) {
        Flake(
            Random.nextFloat(), Random.nextFloat(), 1.2f + Random.nextFloat() * 2.8f,
            0.02f + Random.nextFloat() * 0.05f, Random.nextFloat() * 6.28f, 70 + Random.nextInt(150)
        )
    }
    private val skyPaint = Paint()
    private val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val path = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        updateSky()
    }

    private fun updateSky() {
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(), theme.sky, null, Shader.TileMode.CLAMP
        )
    }

    private fun drawHill(canvas: Canvas, base: Float, amplitude: Float, phase: Float, color: Int) {
        path.reset()
        path.moveTo(0f, height.toFloat())
        for (i in 0..40) {
            val x = width * i / 40f
            path.lineTo(x, height * base + height * amplitude * sin(i / 40f * 6.28f + phase))
        }
        path.lineTo(width.toFloat(), height.toFloat())
        path.close()
        hillPaint.color = color
        canvas.drawPath(path, hillPaint)
    }

    private fun drawSaturn(canvas: Canvas) {
        val x = width * 0.6f
        val y = height * 0.3f
        val r = height * 0.11f
        hillPaint.color = 0xFFD9B77A.toInt()
        canvas.drawCircle(x, y, r, hillPaint)
        hillPaint.style = Paint.Style.STROKE
        hillPaint.strokeWidth = r * 0.18f
        hillPaint.color = 0xAAF3E3C0.toInt()
        canvas.save()
        canvas.rotate(-18f, x, y)
        canvas.drawOval(x - r * 1.9f, y - r * 0.45f, x + r * 1.9f, y + r * 0.45f, hillPaint)
        canvas.restore()
        hillPaint.style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        if (drawScenery) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
            if (theme == KzTheme.SATURN) drawSaturn(canvas)
            if (theme != KzTheme.NONE) {
                val color = theme.sky[2] and 0x00FFFFFF
                drawHill(canvas, 0.62f, 0.04f, 0f, color or 0x44000000)
                drawHill(canvas, 0.73f, 0.05f, 2.1f, color or 0x66000000)
                drawHill(canvas, 0.86f, 0.03f, 4.2f, color or 0x88000000.toInt())
            }
        }
        val particle = theme.particle ?: return
        snowPaint.color = particle

        val time = (SystemClock.uptimeMillis() - startTime) / 1000f
        val density = resources.displayMetrics.density
        for (flake in flakes) {
            val y = (flake.y + time * flake.speed) % 1f * height
            val x = flake.x * width + sin(time + flake.phase) * 8f * density
            snowPaint.alpha = flake.alpha
            canvas.drawCircle(x, y, flake.radius * density, snowPaint)
        }
        //about 30 fps, the loop stops by itself while the view is not drawn
        postInvalidateDelayed(33)
    }
}
