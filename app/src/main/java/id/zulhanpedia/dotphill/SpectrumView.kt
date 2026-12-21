package id.zulhanpedia.dotphill

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.math.PI
import kotlin.math.sin

class SpectrumView(
    context: Context,
    private val barCount: Int = 5,
    barColor: Int = Color.parseColor("#2DD4BF")
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = barColor
        style = Paint.Style.FILL
    }
    private val rect = RectF()
    private val handler = Handler(Looper.getMainLooper())
    private var phase = 0f
    private var isPlaying = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isPlaying) return
            phase += 0.34f
            invalidate()
            handler.postDelayed(this, 60L)
        }
    }

    fun setPlaying(playing: Boolean) {
        if (isPlaying == playing) return
        isPlaying = playing
        handler.removeCallbacks(tickRunnable)
        if (playing) {
            handler.post(tickRunnable)
        } else {
            invalidate()
        }
    }

    fun setBarColor(color: Int) {
        paint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || barCount <= 0) return

        val gap = (w / barCount) * 0.36f
        val barWidth = (w - gap * (barCount - 1)) / barCount
        val radius = barWidth / 2f

        for (i in 0 until barCount) {
            val wave = if (isPlaying) {
                val offset = i * 0.72f
                ((sin(phase + offset) + sin(phase * 0.55f + offset * 1.4f + PI / 3f)) / 4f + 0.5f)
                    .toFloat()
                    .coerceIn(0.22f, 1f)
            } else {
                0.24f
            }
            val barHeight = h * wave
            val left = i * (barWidth + gap)
            val top = (h - barHeight) / 2f
            rect.set(left, top, left + barWidth, top + barHeight)
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(tickRunnable)
    }
}
