package com.hsae.d531mc.launcher.ui.view.widgetview
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.NinePatch
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class ColumnView : View {
    private var bitmap: Bitmap? = null
    private var bitmaps: List<Int>? = null
    private var colors: List<Int>? = null
    private var high: IntArray? = null
    private val mContext: Context?
    private var margin = 20
    private var offsetY = 20
    private var marginX = 10
    private var paintAxes: Paint? = null
    private var paintCoordinate: Paint? = null
    private var reserved: Int = 0
    private var transverse: Array<String>? = null
    private var vertical: Array<String>? = null
    private var xPoint: Int = 0
    private var xScale: Int = 0
    private var yPoint: Int = 0
    private var yScale: Int = 0

    constructor(context: Context) : super(context) {
        mContext = context
    }

    constructor(
        context: Context, transverse: Array<String>, vertical: Array<String>,
        colors: List<Int>, high: IntArray, bitmaps: List<Int>, reserved: Int
    ) : super(context) {
        this.margin = 20
        this.marginX = 10
        this.transverse = transverse
        this.vertical = vertical
        this.colors = colors
        this.high = high
        this.mContext = context
        this.bitmaps = bitmaps
        this.reserved = reserved
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        init()
        drawAxesLine(canvas, paintAxes!!)
        drawCoordinate(canvas, paintCoordinate!!)
        drawColumn(canvas, high!!, bitmaps!!)
    }

    fun init() {
        xPoint = margin + marginX
        yPoint = height - margin
        xScale = (width - margin * 2 - marginX) / (transverse!!.size - 1)
        yScale = (height - margin * 2) / (vertical!!.size - 1)
        paintAxes = Paint()
        paintAxes!!.style = Paint.Style.STROKE
        paintAxes!!.isAntiAlias = true
        paintAxes!!.isDither = true
        if (colors!![0] != null) {
            paintAxes!!.color = mContext!!.resources.getColor(colors!![0])
        }
        paintAxes!!.strokeWidth = 1.0f
        paintCoordinate = Paint(1)
        if (colors!![1] != null) {
            paintCoordinate!!.color = mContext!!.resources.getColor(colors!![1])
        }
        paintCoordinate!!.textSize = 13.0f
    }

    private fun drawAxesLine(canvas: Canvas, paint: Paint) {
        canvas.drawLine(
            xPoint.toFloat(), (yPoint - 20).toFloat(),
            (width - margin / 6 + 20).toFloat(), (yPoint - 20).toFloat(), paint
        )
        canvas.drawLine(xPoint.toFloat(), (yPoint - 20).toFloat(), xPoint.toFloat(), (margin / 6 - 20).toFloat(), paint)
    }

    private fun drawCoordinate(canvas: Canvas, paint: Paint) {
        val offsetY: Int
        for (i in 0..transverse!!.size - 1) {
            paint!!.textAlign = Paint.Align.CENTER
            val startX = xPoint + 25 + xScale * i - 25
            canvas.drawText(transverse!![i], startX.toFloat(), (height - margin).toFloat(), paint)
        }
        for (i2 in 0..vertical!!.size - 1) {
            paint!!.textAlign = Paint.Align.LEFT
            val startY = yPoint - yScale * i2
            this.offsetY = if (i2 == 0) 0 else margin / 5
            canvas.drawText(vertical!![i2], 0.0f, (startY + this.offsetY - 15).toFloat(), paint)
        }
    }

    private fun drawColumn(canvas: Canvas, data: IntArray?, bitmaps: List<Int>?) {
        for (i in 1..transverse!!.size - 1) {
            val startX = xPoint + (i - 1) * xScale + xScale / 2
            if (bitmaps!![i - 1] != null && bitmaps.size > 0) {
                bitmap = BitmapFactory.decodeResource(resources, bitmaps[i - 1])
            }
            val ninePatch = NinePatch(bitmap, bitmap!!.ninePatchChunk, null)
            if (data != null && data.size > 0) {
                val rect = RectF(
                    (startX - 10).toFloat(), toY(data[i - 1]),
                    (startX + 10).toFloat(), (height - margin * 2).toFloat()
                )
                ninePatch.draw(canvas, rect)
            }
        }
    }

    private fun toY(num: Int): Float {
        return try {
            ((reserved + 100 - num) * 1.2).toFloat()
        } catch (e: Exception) {
            0.0f
        }
    }

    fun setDate(vararg data: Int) {
        high = data
        postInvalidate()
    }

    companion object {
        private const val TAG = "ColumnView"
        private const val WIDTH = 1
    }
}
