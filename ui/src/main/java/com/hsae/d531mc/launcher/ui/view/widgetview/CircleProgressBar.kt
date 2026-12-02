package com.hsae.d531mc.launcher.ui.view.widgetview
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.support.v4.view.ViewCompat
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.animation.OvershootInterpolator
import com.hsae.d531mc.launcher.ui.R
class CircleProgressBar : View {
    private var alphaAngle: Float = 0f
    private var circlePaint: Paint? = null
    private var circleWidth: Int = 0
    private var colorArray: IntArray = intArrayOf(Color.parseColor("#7CBDFF"), Color.parseColor("#ffffff"))
    private var currentValue: Int = 0
    private var firstColor: Int = 0
    private var maxValue = 100
    private var secondColor: Int = 0
    private var textPaint: Paint? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        currentValue = 0
        val ta = context.theme.obtainStyledAttributes(attrs, intArrayOf(R.attr.circleWidth, R.attr.betaAngle, R.attr.firstColor, R.attr.secondColor), defStyleAttr, 0)
        val n = ta.indexCount
        for (i in 0 until n) {
            val attr = ta.getIndex(i)
            when (attr) {
                0 -> circleWidth = ta.getDimensionPixelSize(
                    attr, TypedValue.applyDimension(1, 6.0f, resources.displayMetrics).toInt()
                )
                2 -> firstColor = resources.getColor(R.color.white)
                3 -> secondColor = resources.getColor(R.color.su2_text_color_blue)
            }
        }
        ta.recycle()
        circlePaint = Paint()
        circlePaint!!.isAntiAlias = true
        circlePaint!!.isDither = true
        circlePaint!!.strokeWidth = circleWidth.toFloat()
        textPaint = Paint()
        textPaint!!.isAntiAlias = true
        textPaint!!.isDither = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measureWidth = MeasureSpec.getSize(widthMeasureSpec)
        val measureHeight = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(Math.min(measureWidth, measureHeight), Math.min(measureWidth, measureHeight))
    }

    override fun onDraw(canvas: Canvas) {
        val center = width / 2
        val radius = center - circleWidth / 2
        drawCircle(canvas, center, radius)
    }

    private fun drawCircle(canvas: Canvas, center: Int, radius: Int) {
        circlePaint!!.shader = null
        circlePaint!!.color = firstColor
        circlePaint!!.style = Paint.Style.STROKE
        canvas.drawCircle(center.toFloat(), center.toFloat(), radius.toFloat(), circlePaint!!)
        val oval = RectF(
            (center - radius).toFloat(), (center - radius).toFloat(),
            (center + radius).toFloat(), (center + radius).toFloat()
        )
        circlePaint!!.setShadowLayer(10.0f, 10.0f, 10.0f, -1)
        circlePaint!!.color = secondColor
        circlePaint!!.strokeCap = Paint.Cap.ROUND
        alphaAngle = currentValue * 360.0f / maxValue * 1.0f
        canvas.drawArc(oval!!, -90.0f, alphaAngle, false, circlePaint!!)
    }

    private fun drawText(canvas: Canvas, center: Int, radius: Int) {
        val result = currentValue * 100.0f / maxValue * 1.0f
        val percent = String.format("%.1f", result) + "%"
        textPaint!!.textAlign = Paint.Align.CENTER
        textPaint!!.color = ViewCompat.MEASURED_STATE_MASK
        textPaint!!.textSize = 40.0f
        textPaint!!.strokeWidth = 0.0f
        val bounds = Rect()
        textPaint!!.getTextBounds(percent, 0, percent.length, bounds)
        val fontMetrics = textPaint!!.fontMetricsInt
        val baseline = (fontMetrics.bottom - fontMetrics.top) / 2 + center - fontMetrics.bottom
        canvas.drawText(percent, center.toFloat(), baseline.toFloat(), textPaint!!)
    }

    fun setCircleWidth(width: Int) {
        circleWidth = TypedValue.applyDimension(1, width.toFloat(), resources.displayMetrics).toInt()
        circlePaint!!.strokeWidth = circleWidth.toFloat()
        invalidate()
    }

    fun setFirstColor(color: Int) {
        firstColor = color
        circlePaint!!.color = firstColor
        invalidate()
    }

    fun setSecondColor(color: Int) {
        secondColor = color
        circlePaint!!.color = secondColor
        invalidate()
    }

    fun setColorArray(colors: IntArray) {
        colorArray = colors
        invalidate()
    }

    fun setProgress(progress: Int) {
        var percent = maxValue * progress / 100
        if (percent < 0) {
            percent = 0
        }
        if (percent > 100) {
            percent = 100
        }
        currentValue = percent
        invalidate()
    }

    fun setProgress(progress: Int, useAnimation: Boolean) {
        var percent = maxValue * progress / 100
        if (percent < 0) {
            percent = 0
        }
        if (percent > 100) {
            percent = 100
        }
        if (useAnimation) {
            val animator = ValueAnimator.ofInt(0, percent)
            animator.addUpdateListener { animation ->
                invalidate()
            }
            animator.interpolator = OvershootInterpolator()
            animator.duration = 1000L
            animator.start()
            return
        }
        setProgress(progress)
    }
}
