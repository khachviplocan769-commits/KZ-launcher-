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
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF150629.toInt(), 0xFF3A1470.toInt(), 0xFF7B3FC4.toInt()),
            null, Shader.TileMode.CLAMP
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

    override fun onDraw(canvas: Canvas) {
        if (drawScenery) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
            drawHill(canvas, 0.62f, 0.04f, 0f, 0x555B2A9D)
            drawHill(canvas, 0.73f, 0.05f, 2.1f, 0x668B5CD6)
            drawHill(canvas, 0.86f, 0.03f, 4.2f, 0x77C9A7F5)
        }

        val time = SystemClock.uptimeMillis() / 1000f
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
