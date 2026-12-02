package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.ui.adapter.VerticalViewPager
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
class DriveMsgDistrictionWidgetView : MyBaseWidgetView {
    private var column: LinearLayout? = null
    private var columnView: ColumnView? = null
    private var ivRefresh: ImageView? = null
    private var llDriveBg: LinearLayout? = null
    private var mContext: Context
    private var mDistributionTv: TextView? = null
    private var mTitleTv: TextView? = null
    private var mVerticalViewPager: VerticalViewPager? = null
    private var reDistribution: RelativeLayout? = null
    private var reProgress: RelativeLayout? = null
    private var reSpeed: RelativeLayout? = null
    private var refreshLisenter: RefreshLisenter? = null
    private var rlDriveMsgBg: RelativeLayout? = null
    private var rootView: View? = null
    private var viewPagerList: List<View>? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        mContext = context
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        mTitleTv!!.text = mContext.resources.getString(R.string.drive_title_test)
        mDistributionTv!!.text = mContext.resources.getString(R.string.travel_speed_distriction)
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
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_drive_msg_distribution_layout, this as ViewGroup, false)
        mTitleTv = rootView!!.findViewById(R.id.tv_drive_widget_distribution_title)
        mDistributionTv = rootView!!.findViewById(R.id.tv_drive_widget_distribution)
        llDriveBg = rootView!!.findViewById(R.id.rl_drive_msg_distribution_bg)
        column = rootView!!.findViewById(R.id.column)
        ivRefresh = rootView!!.findViewById(R.id.refresh)
        barChart()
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

    private fun barChart() {
        val transverse = arrayOf("0", "30", "60", "90", "120", "km/h")
        val vertical = arrayOf("", "20%", "40%", "60%", "80%", "100%")
        val data = intArrayOf(0, 0, 0, 0, 0)
        val color = ArrayList<Int>()
        color.add(R.color.line)
        color.add(R.color.white)
        color.add(R.color.white)
        val bitmap = ArrayList<Int>()
        bitmap.add(R.drawable.color1)
        bitmap.add(R.drawable.color1)
        bitmap.add(R.drawable.color1)
        bitmap.add(R.drawable.color1)
        bitmap.add(R.drawable.color1)
        columnView = ColumnView(mContext, transverse, vertical, color, data, bitmap, 0)
        column!!.addView(columnView)
    }

    fun setSpeedUpData(vararg data: Int) {
        columnView!!.setDate(*data)
    }

    fun setRefreshLisenter(refreshLisenter: RefreshLisenter) {
        this.refreshLisenter = refreshLisenter
    }

    interface RefreshLisenter {
        fun onRefresh()
    }

    companion object {
        private const val TAG = "DriveMsgDistrictionWidgetView"
    }
}
