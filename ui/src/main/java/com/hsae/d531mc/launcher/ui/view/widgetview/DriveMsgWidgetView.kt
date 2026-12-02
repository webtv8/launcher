package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.ui.adapter.VerticalViewPager
import com.hsae.d531mc.launcher.ui.slideing.WidgetSlidingChoose
import android.content.Context
import android.content.Intent
import android.support.v4.view.ViewPager
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
import java.util.ArrayList
import com.hsae.d531mc.launcher.core.contract.DriveMsgDataSource
import com.hsae.d531mc.launcher.core.contract.DriveMsgDataSourceProvider
import com.hsae.d531mc.launcher.core.contract.DriveMsgSnapshot

class DriveMsgWidgetView : MyBaseWidgetView, ViewPager.OnPageChangeListener {
    private var dataSource: DriveMsgDataSource = DriveMsgDataSourceProvider.create(context)
    private var driveMsgDistrictionWidgetView: DriveMsgDistrictionWidgetView? = null
    private var driveMsgProgressWidgetView: DriveMsgProgressWidgetView? = null
    private var driveMsgSpeedWidgetView: DriveMsgSpeedWidgetView? = null
    private var mPointsImg: ImageView? = null
    private var mVerticalViewPager: VerticalViewPager? = null
    private var mbShowNoSpeed: Boolean = false
    private var rlDriveMsgBg: RelativeLayout? = null
    private var rootView: View? = null
    private var tvDefault: TextView? = null
    private var tvTitle: TextView? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: List<View>? = null
    private lateinit var mContext: Context
    private val dataListener = object : DriveMsgDataSource.Listener {
        override fun onData(snapshot: DriveMsgSnapshot) {
            render(snapshot)
        }

        override fun onEngineOff() {
            showEngineOff()
        }

        override fun onInvalidSpeed() {
            showInvalidSpeed()
        }
    }

    constructor(context: Context) : this(context, null) {
        LogUtils.i(TAG, "DriveMsgWidgetView()")
    }

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        mContext = context
        dataSource.bind(context)
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        tvTitle?.text = mContext.resources.getString(R.string.drive_title_test)
        if (mbShowNoSpeed) {
            tvDefault?.text = mContext.getString(R.string.driver_speed_invailed_text)
        } else {
            tvDefault?.text = mContext.getString(R.string.driver_engine_off_text)
        }
        driveMsgProgressWidgetView?.onWidgetLanguageChanged()
        driveMsgSpeedWidgetView?.onWidgetLanguageChanged()
        driveMsgDistrictionWidgetView?.onWidgetLanguageChanged()
    }

    override fun onCreate() {}

    override fun onStart() {
        LogUtils.i(TAG, "onStart()")
        dataSource.startPolling(dataListener)
    }

    override fun onResume() {}

    override fun onStop() {
        LogUtils.i(TAG, "onStop()")
        dataSource.stopPolling()
    }

    override fun onDestroy() {
        dataSource.unbind()
    }

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {}

    override fun unRegistLisenter(presenter: LauncherPresenter) {}

    private fun initView(context: Context) {
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_drive_msg_layout, this as ViewGroup, false)
        rlDriveMsgBg = rootView!!.findViewById(R.id.rl_drive_msg_bg)
        tvDefault = rootView!!.findViewById(R.id.tv_default)
        tvTitle = rootView!!.findViewById(R.id.tv_title)
        mVerticalViewPager = rootView!!.findViewById(R.id.verticalViewPager)
        mPointsImg = rootView!!.findViewById(R.id.img_drive_points)
        driveMsgProgressWidgetView = DriveMsgProgressWidgetView(mContext)
        driveMsgSpeedWidgetView = DriveMsgSpeedWidgetView(mContext)
        driveMsgDistrictionWidgetView = DriveMsgDistrictionWidgetView(mContext)
        viewPagerList = ArrayList()
        (viewPagerList as ArrayList<View>).add(driveMsgProgressWidgetView!!.getView()!!)
        (viewPagerList as ArrayList<View>).add(driveMsgSpeedWidgetView!!.getView()!!)
        (viewPagerList as ArrayList<View>).add(driveMsgDistrictionWidgetView!!.getView()!!)
        driveMsgProgressWidgetView!!.setRefreshLisenter(object : DriveMsgProgressWidgetView.RefreshLisenter {
            override fun onRefresh() = dataSource.refresh()
        })
        driveMsgSpeedWidgetView!!.setRefreshLisenter(object : DriveMsgSpeedWidgetView.RefreshLisenter {
            override fun onRefresh() = dataSource.refresh()
        })
        driveMsgDistrictionWidgetView!!.setRefreshLisenter(object : DriveMsgDistrictionWidgetView.RefreshLisenter {
            override fun onRefresh() = dataSource.refresh()
        })
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        mVerticalViewPager!!.setAdapter(viewPagerAdapter)
        mVerticalViewPager!!.setOnPageChangeListener(this)
        rlDriveMsgBg!!.setOnLongClickListener {
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
        rlDriveMsgBg!!.setBackgroundResource(
            if (LauncherUtils.isNuflCar()) R.drawable.widget_drive_message_nu else R.drawable.widget_drive_message
        )
    }

    private fun render(snapshot: DriveMsgSnapshot) {
        LogUtils.d(TAG, "render: engineOn=${snapshot.engineOn}, odometer=${snapshot.odometer}")
        if (!snapshot.engineOn) {
            showEngineOff()
            return
        }
        if (snapshot.speedInvalid) {
            showInvalidSpeed()
            return
        }
        tvDefault?.visibility = View.GONE
        tvTitle?.visibility = View.GONE
        mVerticalViewPager?.visibility = View.VISIBLE
        mPointsImg?.visibility = View.VISIBLE
        driveMsgProgressWidgetView?.setTimeDatas(snapshot.runningTime)
        driveMsgProgressWidgetView?.setOdometer(snapshot.odometer)
        val accel = snapshot.speedAccelDecel
        if (accel.size >= 9) {
            driveMsgSpeedWidgetView?.setBarChart1(accel[0], accel[1], accel[2], accel[3], accel[4])
            driveMsgSpeedWidgetView?.setBarChart2(accel[5], accel[6], accel[7], accel[8])
        }
        val distribution = snapshot.speedDistribution
        if (distribution.size >= 5) {
            driveMsgDistrictionWidgetView?.setSpeedUpData(distribution[0], distribution[1], distribution[2], distribution[3], distribution[4])
        }
    }

    private fun showInvalidSpeed() {
        mbShowNoSpeed = true
        tvDefault?.text = mContext.getString(R.string.driver_speed_invailed_text)
        mVerticalViewPager?.visibility = View.GONE
        mPointsImg?.visibility = View.GONE
        tvDefault?.visibility = View.VISIBLE
        tvTitle?.visibility = View.VISIBLE
    }

    private fun showEngineOff() {
        mbShowNoSpeed = false
        tvDefault?.text = mContext.getString(R.string.driver_engine_off_text)
        mVerticalViewPager?.visibility = View.GONE
        mPointsImg?.visibility = View.GONE
        tvDefault?.visibility = View.VISIBLE
        tvTitle?.visibility = View.VISIBLE
    }

    override fun getView(): View? = rootView

    override fun onPageScrolled(i: Int, v: Float, i1: Int) {}

    override fun onPageSelected(i: Int) {
        when (i) {
            0 -> mPointsImg?.setBackgroundResource(R.drawable.drive_points_1)
            1 -> mPointsImg?.setBackgroundResource(R.drawable.drive_points_2)
            2 -> mPointsImg?.setBackgroundResource(R.drawable.drive_points_3)
        }
    }

    override fun onPageScrollStateChanged(i: Int) {}

    companion object {
        private const val TAG = "DriveMsgWidgetView"
    }
}
