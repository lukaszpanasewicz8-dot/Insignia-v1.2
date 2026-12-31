package pl.insignia.dashboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Lekki wektorowy łuk prędkościomierza GPS (0-220 km/h).
 * Zero bitmap, zero blur - działa płynnie nawet na słabszym GPU (CVD1810).
 */
class SpeedArcView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val rect = RectF()
    private val strokePx = 10f * resources.displayMetrics.density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokePx
        color = Color.argb(26, 255, 255, 255)
    }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokePx
        color = Color.parseColor("#EF4444")
    }

    private var speedKmh: Float = 0f
    private val maxSpeed: Float = 220f

    fun setSpeed(kmh: Float) {
        val clamped = kmh.coerceIn(0f, maxSpeed)
        if (clamped != speedKmh) {
            speedKmh = clamped
            invalidate()
        }
    }

    fun setAccentColor(color: Int) {
        arcPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        val pad = strokePx * 0.75f
        val left = (width - size) / 2f + pad
        val top = (height - size) / 2f + pad
        rect.set(left, top, left + size - pad * 2f, top + size - pad * 2f)

        val startAngle = 135f
        val maxSweep = 270f
        canvas.drawArc(rect, startAngle, maxSweep, false, trackPaint)

        val sweep = maxSweep * (speedKmh / maxSpeed)
        if (sweep > 0.5f) {
            canvas.drawArc(rect, startAngle, sweep, false, arcPaint)
        }
    }
}
