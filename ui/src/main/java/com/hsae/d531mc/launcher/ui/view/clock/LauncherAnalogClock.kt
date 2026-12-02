package com.hsae.d531mc.launcher.ui.view.clock
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.text.format.Time
import android.util.AttributeSet
import android.view.View
import android.widget.RemoteViews
import com.hsae.d531mc.launcher.ui.R
@RemoteViews.RemoteView
class LauncherAnalogClock : View {
    private var deviation: Int = 0
    private var mAttached: Boolean = false
    private var mCalendar: Time? = null
    private var mChanged: Boolean = false
    private var mDial: Drawable? = null
    private var mDialHeight: Int = 0
    private var mDialWidth: Int = 0
    private val mHandler: Handler
    private var mHour: Float = 0f
    private var mHourHand: Drawable? = null
    private var mMinuteHand: Drawable? = null
    private var mMinutes: Float = 0f
    private var mSecondHand: Drawable? = null
    private var mSeconds: Float = 0f
    private var secondsMsg: Message? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle) {
        mHandler = Handler(Looper.getMainLooper()) { msg ->
            when (msg.what) {
                SECONDS_FLAG -> {
                    onTimeChanged()
                    invalidate()
                }
            }
            false
        }
        val r: Resources = context.resources
        deviation = r.getDimension(R.dimen.analog_clock_deviation).toInt()
        if (mDial == null) {
            mDial = r.getDrawable(R.drawable.bg_clock_dial)
        }
        if (mHourHand == null) {
            mHourHand = r.getDrawable(R.drawable.ic_clock_hand_hour)
        }
        if (mMinuteHand == null) {
            mMinuteHand = r.getDrawable(R.drawable.ic_clock_hand_minute)
        }
        if (mSecondHand == null) {
            mSecondHand = r.getDrawable(R.drawable.ic_clock_hand_second)
        }
        mCalendar = Time()
        mDialWidth = mDial!!.intrinsicWidth
        mDialHeight = mDial!!.intrinsicHeight
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!mAttached) {
            mAttached = true
        }
        mCalendar = Time()
        onTimeChanged()
        initSecondsThread()
    }

    private fun initSecondsThread() {
        secondsMsg = mHandler.obtainMessage(SECONDS_FLAG)
        val newThread = object : Thread() {
            override fun run() {
                while (this@LauncherAnalogClock.mAttached) {
                    this@LauncherAnalogClock.secondsMsg = mHandler.obtainMessage(SECONDS_FLAG)
                    mHandler.sendMessage(secondsMsg!!)
                    try {
                        sleep(1000L)
                    } catch (e: InterruptedException) {
                        e.printStackTrace()
                    }
                }
            }
        }
        newThread.start()
    }

    override fun onDetachedFromWindow() {
        if (DEBUG) {
            LogUtils.d(TAG, "onDetachedFromWindow")
        }
        super.onDetachedFromWindow()
        if (mAttached) {
            mAttached = false
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (DEBUG) {
            LogUtils.d(TAG, "onMeasure")
        }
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
        if (DEBUG) {
            LogUtils.d(TAG, "onSizeChange")
        }
        super.onSizeChanged(w, h, oldw, oldh)
        mChanged = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val changed = mChanged
        if (changed) {
            mChanged = false
        }
        val availableWidth = width
        val availableHeight = height
        val x = availableWidth / 2
        val y = availableHeight / 2
        val dial = mDial!!
        val w = dial.intrinsicWidth
        val h = dial.intrinsicHeight
        var scaled = false
        if (availableWidth < w || availableHeight < h) {
            scaled = true
            val scale = Math.min(availableWidth / w.toFloat(), availableHeight / h.toFloat())
            canvas.save()
            canvas.scale(scale, scale, x.toFloat(), y.toFloat())
        }
        if (changed) {
            dial.setBounds(x - w / 2, y - h / 2, w / 2 + x, h / 2 + y)
        }
        dial.draw(canvas)
        canvas.save()
        canvas.rotate(mHour / 12.0f * 360.0f, x.toFloat(), (y - deviation).toFloat())
        val hourHand = mHourHand!!
        if (changed) {
            val w2 = hourHand.intrinsicWidth
            val h2 = hourHand.intrinsicHeight
            hourHand.setBounds(x - w2 / 2, y - deviation - h2 / 2, w2 / 2 + x, y - deviation + h2 / 2)
        }
        hourHand.draw(canvas)
        canvas.restore()
        canvas.save()
        canvas.rotate(mMinutes / 60.0f * 360.0f, x.toFloat(), (y - deviation).toFloat())
        val minuteHand = mMinuteHand!!
        if (changed) {
            val w3 = minuteHand.intrinsicWidth
            val h3 = minuteHand.intrinsicHeight
            minuteHand.setBounds(x - w3 / 2, y - deviation - h3 / 2, w3 / 2 + x, y - deviation + h3 / 2)
        }
        minuteHand.draw(canvas)
        canvas.restore()
        canvas.save()
        canvas.rotate(mSeconds / 60.0f * 360.0f, x.toFloat(), (y - deviation).toFloat())
        val secondHand = mSecondHand!!
        if (changed) {
            val w4 = secondHand.intrinsicWidth
            val h4 = secondHand.intrinsicHeight
            secondHand.setBounds(x - w4 / 2, y - deviation - h4 / 2, w4 / 2 + x, y - deviation + h4 / 2)
        }
        secondHand.draw(canvas)
        canvas.restore()
        if (scaled) {
            canvas.restore()
        }
    }

    private fun onTimeChanged() {
        mCalendar!!.setToNow()
        val hour = mCalendar!!.hour
        val minute = mCalendar!!.minute
        val second = mCalendar!!.second + 1
        mMinutes = minute + second / 60.0f
        mHour = hour + mMinutes / 60.0f
        mSeconds = second.toFloat()
        mChanged = true
    }

    companion object {
        private const val TAG = "MyAnalogClock"
        private var SECONDS_FLAG = 0
        private const val DEBUG = false
    }
}
