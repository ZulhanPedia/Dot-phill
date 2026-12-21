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
    barColor: Int = Color.parseColor("#10B981")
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
            phase += 0.36f
            invalidate()
            handler.postDelayed(this, 55L)
        }
    }

    fun setPlaying(playing: Boolean) {
        if (isPlaying == playing) return
        isPlaying = playing
        handler.removeCallbacks(tickRunnable)
        if (playing) handler.post(tickRunnable) else invalidate()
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
                val p1 = sin((phase + offset).toDouble())
                val p2 = sin((phase * 0.55f + offset * 1.4f).toDouble() + PI / 3.0)
                ((p1 + p2) / 4.0 + 0.5).toFloat().coerceIn(0.22f, 1f)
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
