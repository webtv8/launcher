package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class DriveMsgProgressWidgetView : MyBaseWidgetView {
    private var decvDistance: TextView? = null
    private var idleTime: Long = 0
    private var ivRefresh: ImageView? = null
    private var llDriveBg: LinearLayout? = null
    private var mContext: Context
    private var mDistance: Int = 0
    private var mIdleTv: TextView? = null
    private var mRunTv: TextView? = null
    private var mTitleTv: TextView? = null
    private var progressBar: ProgressBar? = null
    private var refreshLisenter: RefreshLisenter? = null
    private var rlDriveMsgBg: RelativeLayout? = null
    private var rootView: View? = null
    private var totalTime: Long = 0
    private var travelTime: Long = 0
    private var tvIdleTime: TextView? = null
    private var tvTravelTime: TextView? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        mDistance = 0
        mContext = context
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        mTitleTv!!.text = mContext.resources.getString(R.string.drive_title_test)
        decvDistance!!.text = resources.getString(R.string.drive_distance) + mDistance + resources.getString(R.string.drive_distance_unit)
        mIdleTv!!.text = mContext.resources.getString(R.string.standby)
        mRunTv!!.text = mContext.resources.getString(R.string.runtime)
    }

    override fun onCreate() {}

    override fun onStart() {}

    override fun onResume() {}

    override fun onStop() {}

    override fun onDestroy() {}

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {}

    override fun unRegistLisenter(presenter: LauncherPresenter) {}

    private fun initView(context: Context) {
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_drive_msg_progressbar_layout, this as ViewGroup, false)
        mTitleTv = rootView!!.findViewById(R.id.tv_drive_widget_progress_title)
        mIdleTv = rootView!!.findViewById(R.id.tv_drive_widget_idletime)
        mRunTv = rootView!!.findViewById(R.id.tv_drive_widget_runtime)
        llDriveBg = rootView!!.findViewById(R.id.rl_drive_msg_progress_bg)
        ivRefresh = rootView!!.findViewById(R.id.refresh)
        decvDistance = rootView!!.findViewById(R.id.tv_distance)
        progressBar = rootView!!.findViewById(R.id.progress)
        tvIdleTime = rootView!!.findViewById(R.id.tv_idle_time)
        tvTravelTime = rootView!!.findViewById(R.id.tv_travel_time)
        llDriveBg!!.setOnClickListener { view ->
            StartActivityHelper.getInstance(mContext)!!.startDrivingApp()
        }
        llDriveBg!!.setOnLongClickListener { v ->
            LogUtils.d(TAG, "OnItemLongClickListener() -> startWidgetSlidingActivity()!")
            StartActivityHelper.getInstance(mContext)!!.startWidgetSlidingActivity(true)
            true
        }
        ivRefresh!!.setOnClickListener { view ->
            refreshLisenter!!.onRefresh()
        }
    }

    override fun getView(): View? = rootView

    fun setTimeDatas(values: LongArray) {
        LogUtils.d(TAG, "setTimeDatas()")
        var progress = 0
        totalTime = values[0]
        idleTime = values[1]
        travelTime = values[2]
        LogUtils.i(TAG, "setTimeDatas() totalTime:$totalTime,idleTime:$idleTime,travelTime:$travelTime")
        if (totalTime != 0L) {
            if (idleTime == totalTime) {
                progress = 100
            } else {
                progress = (idleTime / totalTime.toFloat() * 100.0f).toInt()
            }
        }
        LogUtils.d(TAG, "setTimeDatas -> progress == $progress")
        progressBar!!.setProgress(progress)
        val idleHour = (idleTime / 60.0f / 60.0f).toInt()
        val idleMin = ((idleTime / 60.0f) % 60.0f).toInt()
        val showHour = if (idleHour < 10) "0$idleHour" else idleHour.toString()
        val showMin = if (idleMin < 10) "0$idleMin" else idleMin.toString()
        LogUtils.d(TAG, "闲置时间 == $showHour:$showMin")
        tvIdleTime!!.text = "$showHour:$showMin"
        val travelHour = (travelTime / 60.0f / 60.0f).toInt()
        val travelMin = ((travelTime / 60.0f) % 60.0f).toInt()
        val showHour2 = if (travelHour < 10) "0$travelHour" else travelHour.toString()
        val showMin2 = if (travelMin < 10) "0$travelMin" else travelMin.toString()
        LogUtils.d(TAG, "运行时间 == $showHour2:$showMin2")
        tvTravelTime!!.text = "$showHour2:$showMin2"
    }

    fun setOdometer(odometer: Double) {
        LogUtils.i(TAG, "setOdometer() odometer == $odometer")
        mDistance = odometer.toInt()
        decvDistance!!.text = resources.getString(R.string.drive_distance) + mDistance + resources.getString(R.string.drive_distance_unit)
    }

    fun setRefreshLisenter(refreshLisenter: RefreshLisenter) {
        this.refreshLisenter = refreshLisenter
    }

    interface RefreshLisenter {
        fun onRefresh()
    }

    companion object {
        private const val TAG = "DriveMsgProgressWidgetView"
    }
}
