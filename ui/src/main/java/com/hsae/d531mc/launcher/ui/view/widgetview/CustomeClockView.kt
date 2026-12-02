package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.view.clock.LauncherAnalogClock
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.text.format.Time
import android.util.AttributeSet
import android.view.View
import android.widget.RemoteViews
import com.hsae.d531mc.launcher.ui.R
@RemoteViews.RemoteView
class CustomeClockView : View {
    private var CLOCK_PROGRESS_PERIOD_12: Boolean = false
    private var deviation: Int = 0
    private var mCalendar: Time? = null
    private var mDial: Drawable? = null
    private var mDialHeight: Int = 0
    private var mDialWidth: Int = 0
    private var mHour: Float = 0f
    private var mHourHand: Drawable? = null
    private var mMinuteHand: Drawable? = null
    private var mMinutes: Float = 0f
    private var mProgress: Drawable? = null
    private var mSecondHand: Drawable? = null
    private var mSeconds: Float = 0f

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle) {
        CLOCK_PROGRESS_PERIOD_12 = true
        val r: Resources = context.resources
        deviation = r.getDimension(R.dimen.analog_clock_deviation).toInt()
        if (mDial == null) {
            mDial = r.getDrawable(R.drawable.bg_clock_dial)
        }
        if (mProgress == null) {
            mProgress = r.getDrawable(R.drawable.clock_progress)
        }
        if (mHourHand == null) {
            mHourHand = r.getDrawable(R.drawable.ic_clock_hand_hour)
        }
        if (mMinuteHand == null) {
            mMinuteHand = r.getDrawable(R.drawable.ic_clock_hand_minute)
        }
        if (mSecondHand == null) {
            mSecondHand = r.getDrawable(R.drawable.clock_centre)
        }
        mCalendar = Time()
        mDialWidth = mDial!!.intrinsicWidth
        LogUtils.d(TAG, "LauncherAnalogClock: mDialWidth $mDialWidth")
        mDialHeight = mDial!!.intrinsicHeight
        LogUtils.d(TAG, "LauncherAnalogClock: mDialHeight $mDialHeight")
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)
        var hScale = 1.0f
        var vScale = 1.0f
        if (widthMode != 0 && widthSize < mDialWidth) {
            hScale = widthSize / mDialWidth.toFloat()
        }
        if (heightMode != 0 && heightSize < mDialHeight) {
            vScale = heightSize / mDialHeight.toFloat()
        }
        val scale = Math.min(hScale, vScale)
        setMeasuredDimension(
            resolveSizeAndState((mDialWidth * scale).toInt(), widthMeasureSpec, 0),
            resolveSizeAndState((mDialHeight * scale).toInt(), heightMeasureSpec, 0)
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        deviation = 0
        val availableWidth = width
        val availableHeight = height
        val x = availableWidth / 2
        val y = availableHeight / 2
        val dial = mDial!!
        val w = dial.intrinsicWidth
        val h = dial.intrinsicHeight
        if (availableWidth < w || availableHeight < h) {
            val scale = Math.min(availableWidth / w.toFloat(), availableHeight / h.toFloat())
            canvas.save()
            canvas.scale(scale, scale, x.toFloat(), y.toFloat())
        }
        dial.setBounds(x - w / 2, y - h / 2, w / 2 + x, h / 2 + y)
        dial.draw(canvas)
        canvas.save()
        if (CLOCK_PROGRESS_PERIOD_12) {
            canvas.rotate(mHour / 12.0f * 360.0f + 60.0f, x.toFloat(), (y - deviation).toFloat())
        } else {
            canvas.rotate(((mHour * 60.0f + mMinutes) / 1440.0f * 360.0f) + 60.0f, x.toFloat(), (y - deviation).toFloat())
        }
        val progress = mProgress!!
        progress.setBounds(x - w / 2, y - deviation - h / 2, w / 2 + x, y - deviation + h / 2)
        progress.draw(canvas)
        canvas.restore()
        canvas.save()
        canvas.rotate(mMinutes / 60.0f * 360.0f, x.toFloat(), (y - deviation).toFloat())
        val minuteHand = mMinuteHand!!
        val w2 = minuteHand.intrinsicWidth
        val h2 = minuteHand.intrinsicHeight
        minuteHand.setBounds(x - w2 / 2, y - deviation - h2 / 2, w2 / 2 + x, y - deviation + h2 / 2)
        minuteHand.draw(canvas)
        canvas.restore()
        canvas.save()
        canvas.rotate(mHour / 12.0f * 360.0f, x.toFloat(), (y - deviation).toFloat())
        val hourHand = mHourHand!!
        hourHand.setBounds(x - w2 / 2, y - deviation - h2 / 2, w2 / 2 + x, y - deviation + h2 / 2)
        hourHand.draw(canvas)
        canvas.restore()
        mSecondHand!!.setBounds(x - w2 / 2, y - h2 / 2, w2 / 2 + x, h2 / 2 + y)
        mSecondHand!!.draw(canvas)
    }

    private fun getTimeData() {
        mCalendar!!.setToNow()
        val hour = mCalendar!!.hour
        val minute = mCalendar!!.minute
        val second = mCalendar!!.second + 1
        mMinutes = minute + second / 60.0f
        mHour = hour + mMinutes / 60.0f
        mSeconds = second.toFloat()
        LogUtils.i(TAG, "getTimeData() mHour:$mHour,mMinutes:$mMinutes")
    }

    fun updateTime() {
        getTimeData()
        invalidate()
    }

    companion object {
        private const val TAG = "MyAnalogClock"
        private var SECONDS_FLAG = 0
    }
}
