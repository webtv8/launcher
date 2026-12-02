package com.hsae.d531mc.launcher.ui.view.clock
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.hsae.d531mc.launcher.ui.R
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LauncherDigitalClockReceiver private constructor(context: Context) : BroadcastReceiver() {
    private var date: Date? = null
    private var mContext: Context? = context.applicationContext
    private var sdfDate: SimpleDateFormat? = null
    private var sdfTime: SimpleDateFormat? = null
    private val calendar = Calendar.getInstance()
    private val mClockTimeChangedListener = ArrayList<OnClockTimeChangedListener>()

    init {
        setCurrentTimeFormat()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        onTimeChanged(action)
    }

    fun registListener(listener: OnClockTimeChangedListener) {
        if (!mClockTimeChangedListener.contains(listener)) {
            mClockTimeChangedListener.add(listener)
        }
        onTimeChanged("")
    }

    fun unRegistListener(listener: OnClockTimeChangedListener) {
        if (mClockTimeChangedListener.contains(listener)) {
            mClockTimeChangedListener.remove(listener)
        }
    }

    fun free() {
        mClockTimeChangedListener.clear()
        instance = null
        mContext = null
    }

    private fun onTimeChanged(action: String?) {
        var act = action
        if (act == null) {
            act = ""
        }
        if (act == "android.intent.action.TIME_SET") {
            setCurrentTimeFormat()
        }
        date = Date()
        val clockTime = getCurrentTime(date)
        val clockData = getCurrentDate(date)
        LogUtils.i(TAG, "clockTime = $clockTime, clockData = $clockData,mClockTimeChangedListener = $mClockTimeChangedListener")
        if (mClockTimeChangedListener != null && mClockTimeChangedListener.size > 0) {
            val size = mClockTimeChangedListener.size
            for (i in 0 until size) {
                mClockTimeChangedListener[i].onTimeChanged(clockTime, clockData)
            }
        }
    }

    private fun setCurrentTimeFormat() {
        val cv: ContentResolver = mContext!!.contentResolver
        val strTimeFormat = Settings.System.getString(cv, "time_12_24")
        LogUtils.i(TAG, "strTimeFormat = $strTimeFormat")
        sdfTime = if ("24" == strTimeFormat) {
            SimpleDateFormat("HH:mm", Locale.getDefault())
        } else {
            SimpleDateFormat("hh:mm", Locale.getDefault())
        }
    }

    private fun getCurrentTime(date: Date?): String = sdfTime!!.format(date)

    private fun getCurrentDate(date: Date?): String {
        val dateFormat = mContext!!.getString(R.string.clock_date)
        sdfDate = SimpleDateFormat(dateFormat, Locale.getDefault())
        val tempDate = sdfDate!!.format(date)
        val tempWeekDay = getCurrentWeekDay(date)
        val dateStringBuilder = StringBuilder(9)
        dateStringBuilder.append(tempDate)
        dateStringBuilder.append(" ")
        dateStringBuilder.append(tempWeekDay)
        return dateStringBuilder.toString()
    }

    private fun getCurrentWeekDay(date: Date?): String {
        calendar.time = date
        val weekDays = mContext!!.resources.getStringArray(R.array.clock_week_day)
        var w = calendar.get(7) - 1
        LogUtils.i(TAG, "calendar week = $w")
        if (w < 0) {
            w = 0
        }
        return weekDays[w]
    }

    fun changeLanguage() {
        LogUtils.i(TAG, "Language changed")
        onTimeChanged("")
    }

    companion object {
        private const val TAG = "DigitalClockReceiver"
        private var instance: LauncherDigitalClockReceiver? = null

        @JvmStatic
        @Synchronized
        fun getInstance(context: Context): LauncherDigitalClockReceiver {
            if (instance == null) {
                instance = LauncherDigitalClockReceiver(context)
            }
            return instance!!
        }
    }
}
