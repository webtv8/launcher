package com.hsae.d531mc.launcher.ui.air.view
import com.hsae.d531mc.launcher.ui.air.common.Util
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.AttributeSet
import android.util.Log
import android.view.View
import com.hsae.d531mc.launcher.ui.R
class PMView : View {
    private var angle: Int = 0
    private var bmpBg: Bitmap? = null
    private var bmpForbg: Bitmap? = null
    private var mMode: PorterDuffXfermode? = null
    private var mOval: RectF? = null
    private var mXferPaint: Paint? = null

    constructor(context: Context, attrs: AttributeSet) : super(context, attrs) {
        init()
    }

    private fun init() {
        isFocusable = true
        bmpBg = BitmapFactory.decodeResource(resources, R.drawable.air_fresh_bg)
        bmpForbg = BitmapFactory.decodeResource(resources, R.drawable.air_fresh_progress)
        mMode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        mXferPaint = Paint()
        mXferPaint!!.setXfermode(mMode)
        mOval = RectF()
        mOval!!.left = 0.0f
        mOval!!.top = 0.0f
        angle = 0
    }

    override fun onDraw(canvas: Canvas) {
        mXferPaint!!.setXfermode(null)
        canvas.drawBitmap(bmpBg!!, 0.0f, 0.0f, mXferPaint)
        val saveCount = canvas.saveLayer(0.0f, 0.0f, bmpBg!!.width.toFloat(), (bmpBg!!.height * 2).toFloat(), null, 31)
        mOval!!.left = 0.0f
        mOval!!.top = 0.0f
        mOval!!.right = bmpBg!!.width.toFloat()
        mOval!!.bottom = (bmpBg!!.height * 2).toFloat()
        canvas.drawArc(mOval!!, 180.0f, angle.toFloat(), true, mXferPaint!!)
        mXferPaint!!.setXfermode(mMode)
        canvas.drawBitmap(bmpForbg!!, 0.0f, 0.0f, mXferPaint)
        canvas.restoreToCount(saveCount)
    }

    fun setPMBitmap(value: Int) {
        if (value > 340) {
            angle = 180
            invalidate()
        } else {
            val tenNum = value / 10
            angle = (tenNum + 1) * 5
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        Log.e(Util.TAG_AFTER, "onDetachedFromWindow")
        if (bmpBg != null && !bmpBg!!.isRecycled()) {
            bmpBg!!.recycle()
        }
        if (bmpForbg != null && !bmpForbg!!.isRecycled()) {
            bmpForbg!!.recycle()
        }
        super.onDetachedFromWindow()
    }
}
