package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.slideing.WidgetSlidingChoose
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.userprofile.UserProfile
import com.hsae.d531mc.launcher.ui.R
import java.util.Calendar

class ClockWidgetView : MyBaseWidgetView {
    private var clockStyle: Int = 0
    private var customeClock: CustomeClockView? = null
    private var isCreated: Boolean = false
    private var llCustomeClock: LinearLayout? = null
    private var mContext: Context
    private var mTimeReceiver: BroadcastReceiver? = null
    private var rlClockBg: RelativeLayout? = null
    private var rootView: View? = null
    private var tvClockTitle: TextView? = null
    private var tvCompany: TextView? = null
    private var tvNumberTime: TextView? = null
    private var tvNumberYear: TextView? = null
    private var tvYearText: TextView? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        isCreated = false
        mTimeReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                LogUtils.d(TAG, "mTimeReceiver onReceive: ")
                this@ClockWidgetView.updateTime()
            }
        }
        mContext = context
        initView()
        updateTime()
    }

    override fun onWidgetLanguageChanged() {
        LogUtils.d(TAG, "onWidgetLanguageChanged() ")
        tvClockTitle!!.text = resources.getString(R.string.widget_clock_title)
    }

    override fun onCreate() {
        LogUtils.i(TAG, "onCreate: ")
        isCreated = true
        initRegistClockReceiver()
    }

    private fun initRegistClockReceiver() {
        LogUtils.d(TAG, "initRegistClockReceiver() ")
        val filter = IntentFilter()
        filter.addAction("android.intent.action.TIME_TICK")
        filter.addAction("android.intent.action.TIME_SET")
        mContext.registerReceiver(mTimeReceiver, filter)
    }

    override fun onStop() {
        LogUtils.i(TAG, "onStop: unregisterClockReceiver")
    }

    override fun onDestroy() {
        LogUtils.i(TAG, "onDestroy")
        if (isCreated && mTimeReceiver != null) {
            mContext.unregisterReceiver(mTimeReceiver)
        }
        isCreated = false
    }

    override fun onStart() {
        LogUtils.i(TAG, "onStart: ")
    }

    override fun onResume() {
        updateTime()
        clockStyle = getStandByScreenMode()
        LogUtils.i(TAG, "onResume -> clockStyle:$clockStyle")
        if (clockStyle == 2) {
            LogUtils.d(TAG, "加载模拟时钟")
            tvNumberTime!!.visibility = View.GONE
            tvCompany!!.visibility = View.GONE
            tvNumberYear!!.visibility = View.GONE
            llCustomeClock!!.visibility = View.VISIBLE
            rlClockBg!!.setBackgroundResource(R.drawable.widget_public_bg1)
            return
        }
        LogUtils.d(TAG, "加载数字时钟")
        llCustomeClock!!.visibility = View.GONE
        tvNumberTime!!.visibility = View.VISIBLE
        tvNumberYear!!.visibility = View.VISIBLE
        rlClockBg!!.setBackgroundResource(R.drawable.widget_clock_bg)
        if (DateFormat.is24HourFormat(mContext)) {
            tvCompany!!.visibility = View.GONE
        } else {
            tvCompany!!.visibility = View.VISIBLE
        }
    }

    override fun isCreated(): Boolean = isCreated

    override fun registLisenter(presenter: LauncherPresenter) {}

    override fun unRegistLisenter(presenter: LauncherPresenter) {}

    private fun initView() {
        removeAllViews()
        rootView = LayoutInflater.from(mContext).inflate(R.layout.widget_clock_layout, this as ViewGroup, false)
        rlClockBg = rootView!!.findViewById(R.id.widget_clock_bg)
        tvCompany = rootView!!.findViewById(R.id.tv_company)
        tvNumberTime = rootView!!.findViewById(R.id.tv_number_time)
        tvNumberYear = rootView!!.findViewById(R.id.tv_number_year)
        llCustomeClock = rootView!!.findViewById(R.id.ll_custome_clock)
        customeClock = rootView!!.findViewById(R.id.custome_clock)
        tvYearText = rootView!!.findViewById(R.id.tv_year_text)
        tvClockTitle = rootView!!.findViewById(R.id.widget_clock_title)
        updateTime()
        rlClockBg!!.setOnClickListener { view ->
            AutoSettings.getInstance().startSettingForPage(mContext, 2, null)
        }
        rlClockBg!!.setOnLongClickListener { view ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
    }

    override fun getView(): View? = rootView

    private fun updateTime() {
        val calendar = Calendar.getInstance()
        val mode = calendar.get(Calendar.AM_PM)
        if (DateFormat.is24HourFormat(mContext)) {
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            LogUtils.i(TAG, "updateTime: is24HourFormat hour = $hour")
            val currentHour = if (hour < 10) "0$hour" else hour.toString()
            tvCompany!!.visibility = View.GONE
            tvNumberTime!!.text = "$currentHour:${padMinute(calendar)}"
        } else {
            var hour2 = calendar.get(Calendar.HOUR)
            if (clockStyle == 1) {
                tvCompany!!.visibility = View.VISIBLE
            }
            LogUtils.i(TAG, "updateTime: is12HourFormat hour = $hour2,mode:$mode")
            if (mode == 0) {
                LogUtils.d(TAG, "updateTime: am")
                tvCompany!!.setText(R.string.widget_clock_am)
            } else {
                LogUtils.d(TAG, "updateTime: pm")
                tvCompany!!.setText(R.string.widget_clock_pm)
            }
            if (hour2 == 0) {
                hour2 += 12
            }
            val currentHour = if (hour2 < 10) "0$hour2" else hour2.toString()
            tvNumberTime!!.text = "$currentHour:${padMinute(calendar)}"
        }
        tvNumberYear!!.text = currentDateText(calendar)
        tvYearText!!.text = currentDateText(calendar)
        if (customeClock != null) {
            customeClock!!.updateTime()
        }
    }

    private fun padMinute(calendar: Calendar): String {
        val minute = calendar.get(Calendar.MINUTE)
        LogUtils.d(TAG, "updateTime: minute : $minute")
        return if (minute < 10) "0$minute" else minute.toString()
    }

    private fun currentDateText(calendar: Calendar): String {
        val year = calendar.get(1)
        val month = calendar.get(2) + 1
        val day = calendar.get(5)
        var currentMonth = month.toString()
        var currentDay = day.toString()
        if (month < 10) {
            currentMonth = "0$currentMonth"
        }
        if (day < 10) {
            currentDay = "0$currentDay"
        }
        LogUtils.d(TAG, "updateTime: year : $year")
        LogUtils.d(TAG, "updateTime: month : $currentMonth")
        LogUtils.d(TAG, "updateTime: day : $currentDay")
        return "$year.$currentMonth.$currentDay  ${getWeek()}"
    }

    fun getWeek(): String {
        val cal = Calendar.getInstance()
        return when (cal.get(7)) {
            1 -> mContext.getString(R.string.widget_clock_sunday)
            2 -> mContext.getString(R.string.widget_clock_monday)
            3 -> mContext.getString(R.string.widget_clock_tuesday)
            4 -> mContext.getString(R.string.widget_clock_wednesday)
            5 -> mContext.getString(R.string.widget_clock_thursday)
            6 -> mContext.getString(R.string.widget_clock_friday)
            7 -> mContext.getString(R.string.widget_clock_saturday)
            else -> ""
        }
    }

    fun getStandByScreenMode(): Int {
        return UserProfile.getInstance(mContext).getIntegerValue(STANDBY_SCREEN_MODE, 1)
    }

    companion object {
        val CONTENT_URI: Uri = Uri.parse("content://com.hsae.d531mc.systemsetting/haseSettingsTable")
        const val METHOD_GET_VALUE = "getValue"
        const val METHOD_PUT_VALUE = "putValue"
        const val STANDBY_SCREEN_MODE = "StandbyScreenMode"

        private const val TAG = "ClockWidgetView"
        const val VALUE = "value"
    }
}
