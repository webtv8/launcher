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
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class DriveMsgSpeedWidgetView : MyBaseWidgetView {
    private var column: LinearLayout? = null
    private var columnView1: ColumnView? = null
    private var columnView2: ColumnView? = null
    private var llColumnShiftDown: LinearLayout? = null
    private var llColumnSpeedUp: LinearLayout? = null
    private var llDriveBg: LinearLayout? = null
    private var mContext: Context
    private var mJiaSuTv: TextView? = null
    private var mJianSuTv: TextView? = null
    private var mTitleTv: TextView? = null
    private var refresh: ImageView? = null
    private var refreshLisenter: RefreshLisenter? = null
    private var rlDriveMsgBg: RelativeLayout? = null
    private var rootView: View? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        mContext = context
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        mTitleTv!!.text = mContext.resources.getString(R.string.drive_title_test)
        mJiaSuTv!!.text = mContext.resources.getString(R.string.speed_up)
        mJianSuTv!!.text = mContext.resources.getString(R.string.speed_down)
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
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_drive_msg_speed_up_layout, this as ViewGroup, false)
        mTitleTv = rootView!!.findViewById(R.id.tv_drive_widget_speed_title)
        mJiaSuTv = rootView!!.findViewById(R.id.tv_drive_widget_jiasu)
        mJianSuTv = rootView!!.findViewById(R.id.tv_drive_widget_jiansu)
        llDriveBg = rootView!!.findViewById(R.id.rl_drive_msg_speed_bg)
        llColumnSpeedUp = rootView!!.findViewById(R.id.column1)
        llColumnShiftDown = rootView!!.findViewById(R.id.column2)
        refresh = rootView!!.findViewById(R.id.refresh)
        barChart()
        barChart2()
        llDriveBg!!.setOnClickListener { view ->
            StartActivityHelper.getInstance(mContext)!!.startDrivingApp()
        }
        llDriveBg!!.setOnLongClickListener { v ->
            LogUtils.d(TAG, "OnItemLongClickListener() -> startWidgetSlidingActivity()!")
            StartActivityHelper.getInstance(mContext)!!.startWidgetSlidingActivity(true)
            true
        }
        refresh!!.setOnClickListener { v ->
            refreshLisenter!!.onRefresh()
        }
    }

    override fun getView(): View? = rootView

    private fun barChart() {
        val transverse = arrayOf("", "-21", "-17", "-13", "-10", "-7")
        val vertical = arrayOf("", "20%", "40%", "60%", "80%", "100%")
        val data = intArrayOf(0, 0, 0, 0, 0)
        val color = ArrayList<Int>()
        color.add(R.color.line)
        color.add(R.color.white)
        color.add(R.color.white)
        val bitmap = ArrayList<Int>()
        bitmap.add(R.drawable.color3)
        bitmap.add(R.drawable.color6)
        bitmap.add(R.drawable.color2)
        bitmap.add(R.drawable.color4)
        bitmap.add(R.drawable.color5)
        columnView1 = ColumnView(mContext, transverse, vertical, color, data, bitmap, 0)
        llColumnSpeedUp!!.addView(columnView1)
    }

    private fun barChart2() {
        val transverse = arrayOf("7", "10", "13", "17", "21")
        val vertical = arrayOf("", "20%", "40%", "60%", "80%", "100%")
        val data = intArrayOf(0, 0, 0, 0, 0)
        val color = ArrayList<Int>()
        color.add(R.color.line)
        color.add(R.color.white)
        color.add(R.color.white)
        val bitmap = ArrayList<Int>()
        bitmap.add(R.drawable.color5)
        bitmap.add(R.drawable.color4)
        bitmap.add(R.drawable.color2)
        bitmap.add(R.drawable.color6)
        bitmap.add(R.drawable.color3)
        columnView2 = ColumnView(mContext, transverse, vertical, color, data, bitmap, 0)
        llColumnShiftDown!!.addView(columnView2)
    }

    fun setBarChart1(vararg data: Int) {
        columnView1!!.setDate(*data)
    }

    fun setBarChart2(vararg data: Int) {
        columnView2!!.setDate(*data)
    }

    fun setRefreshLisenter(refreshLisenter: RefreshLisenter) {
        this.refreshLisenter = refreshLisenter
    }

    interface RefreshLisenter {
        fun onRefresh()
    }

    companion object {
        private const val TAG = "DriveMsgSpeedWidgetView"
    }
}
