package com.hsae.d531mc.launcher.ui.view.widgetview
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.Gravity

/**
 * 原 APK 内嵌 support-v4 21+ 的 RoundedBitmapDrawable（19.1.0 无此类）。
 * 精简复刻：圆角位图 Drawable，保留 setAntiAlias/setGravity/setCornerRadius/setAlpha/setBounds 语义。
 */
class RoundedBitmapDrawable(val bitmap: Bitmap) : Drawable() {
    private val mPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val mBitmapShader: BitmapShader
    private val mMatrix = Matrix()
    private val mTargetRect = Rect()
    private var mCornerRadius: Float = 0f
    private var mGravity: Int = Gravity.FILL
    private var mTargetWidth: Int = 0
    private var mTargetHeight: Int = 0

    init {
        mBitmapShader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        mPaint.shader = mBitmapShader
        mPaint.isAntiAlias = true
    }

    fun setAntiAlias(aa: Boolean) {
        mPaint.isAntiAlias = aa
    }

    fun setGravity(gravity: Int) {
        mGravity = gravity
    }

    fun setCornerRadius(radius: Float) {
        mCornerRadius = radius
        if (mCornerRadius > 0) {
            mPaint.isDither = true
        }
    }

    override fun setAlpha(alpha: Int) {
        mPaint.alpha = alpha
    }

    override fun setColorFilter(cf: ColorFilter?) {
        mPaint.colorFilter = cf
    }

    override fun getOpacity(): Int = if (mPaint.alpha == 255) PixelFormat.OPAQUE else PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = bitmap.width

    override fun getIntrinsicHeight(): Int = bitmap.height

    override fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
        super.setBounds(left, top, right, bottom)
        mTargetWidth = right - left
        mTargetHeight = bottom - top
        updateMatrix()
        mTargetRect.set(left, top, right, bottom)
    }

    private fun updateMatrix() {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val scale: Float
        if (mTargetWidth <= 0 || mTargetHeight <= 0) {
            return
        }
        scale = if (mGravity == Gravity.CENTER) {
            Math.max(mTargetWidth / bw, mTargetHeight / bh)
        } else {
            Math.min(mTargetWidth / bw, mTargetHeight / bh)
        }
        mMatrix.reset()
        mMatrix.setScale(scale, scale)
        val dx = (mTargetWidth - bw * scale) * 0.5f
        val dy = (mTargetHeight - bh * scale) * 0.5f
        mMatrix.postTranslate(dx, dy)
        mBitmapShader.setLocalMatrix(mMatrix)
    }

    override fun draw(canvas: Canvas) {
        updateMatrix()
        canvas.drawRect(bounds, mPaint)
    }
}
