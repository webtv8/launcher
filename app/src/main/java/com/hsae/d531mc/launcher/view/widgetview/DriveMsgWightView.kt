package com.hsae.d531mc.launcher.view.widgetview

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.RemoteException
import android.support.v4.view.ViewPager
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.adapter.VerticalViewPager
import com.hsae.d531mc.launcher.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.slideing.WidgetSlidingChoose
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import infobank.com.hsae2info.aidl.ITlcan2HSAEService
import java.util.ArrayList
import java.util.Arrays

class DriveMsgWightView : MyBaseWidgetView, ViewPager.OnPageChangeListener {
    private var connection: ServiceConnection? = null
    private var delayMillis: Long = 10000
    private var driveMsgDistrictionWightView: DriveMsgDistrictionWightView? = null
    private var driveMsgProgressWightView: DriveMsgProgressWightView? = null
    private var driveMsgSpeedWightView: DriveMsgSpeedWightView? = null
    private var handler: Handler? = null
    private var isStart: Boolean = false
    private lateinit var mContext: Context
    private var mPointsImg: ImageView? = null
    private var mTlcanAidl: ITlcan2HSAEService? = null
    private var mVerticalViewPager: VerticalViewPager? = null
    private var mbShowNoSpeed: Boolean = false
    private lateinit var msgRunnable: MsgRunnable
    private var rlDriveMsgBg: RelativeLayout? = null
    private var rootView: View? = null
    private var tvDefault: TextView? = null
    private var tvTitle: TextView? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: List<View>? = null
    private var mDeathRecipient: IBinder.DeathRecipient? = null

    constructor(context: Context) : this(context, null) {
        LogUtils.i(TAG, "DriveMsgWightView() ")
        handler = Handler()
        msgRunnable = MsgRunnable()
        bindService(mContext!!)
    }

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        delayMillis = 10000
        isStart = false
        connection = object : ServiceConnection {
            override fun onServiceConnected(componentName: ComponentName, iBinder: IBinder) {
                LogUtils.i(TAG, "onServiceConnected: Info is connected")
                mTlcanAidl = ITlcan2HSAEService.Stub.asInterface(iBinder)
                handler!!.postDelayed(msgRunnable, 20000L)
                try {
                    mTlcanAidl!!.asBinder().linkToDeath(mDeathRecipient!!, 0)
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
            }

            override fun onServiceDisconnected(componentName: ComponentName) {}
        }
        mDeathRecipient = IBinder.DeathRecipient {
            LogUtils.i(TAG, "MapAuto service binderDied: ")
            if (mTlcanAidl != null) {
                mTlcanAidl!!.asBinder().unlinkToDeath(mDeathRecipient!!, 0)
                mTlcanAidl = null
                bindService(mContext!!)
            }
        }
        mContext = context
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        tvTitle!!.text = mContext.resources.getString(R.string.drive_title_test)
        if (mbShowNoSpeed) {
            tvDefault!!.text = mContext.getString(R.string.driver_speed_invailed_text)
        } else {
            tvDefault!!.text = mContext.getString(R.string.driver_engine_off_text)
        }
        driveMsgProgressWightView!!.onWidgetLanguageChanged()
        driveMsgSpeedWightView!!.onWidgetLanguageChanged()
        driveMsgDistrictionWightView!!.onWidgetLanguageChanged()
    }

    override fun onCreate() {}

    override fun onStart() {
        LogUtils.i(TAG, "onStart() ")
        isStart = true
        handler!!.post(msgRunnable)
    }

    override fun onResume() {}

    override fun onStop() {
        LogUtils.i(TAG, "onStop() ")
        isStart = false
        handler!!.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {}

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
        driveMsgProgressWightView = DriveMsgProgressWightView(mContext)
        driveMsgSpeedWightView = DriveMsgSpeedWightView(mContext)
        driveMsgDistrictionWightView = DriveMsgDistrictionWightView(mContext)
        viewPagerList = ArrayList()
        (viewPagerList as ArrayList<View>).add(driveMsgProgressWightView!!.getView()!!)
        (viewPagerList as ArrayList<View>).add(driveMsgSpeedWightView!!.getView()!!)
        (viewPagerList as ArrayList<View>).add(driveMsgDistrictionWightView!!.getView()!!)
        driveMsgProgressWightView!!.setRefreshLisenter(object : DriveMsgProgressWightView.RefreshLisenter {
            override fun onRefresh() {
                LogUtils.i(TAG, "driveMsgProgressWightView refreshBtn ")
                handler!!.removeCallbacksAndMessages(null)
                handler!!.post(msgRunnable)
            }
        })
        driveMsgSpeedWightView!!.setRefreshLisenter(object : DriveMsgSpeedWightView.RefreshLisenter {
            override fun onRefresh() {
                LogUtils.i(TAG, "driveMsgSpeedWightView refreshBtn ")
                handler!!.removeCallbacksAndMessages(null)
                handler!!.post(msgRunnable)
            }
        })
        driveMsgDistrictionWightView!!.setRefreshLisenter(object : DriveMsgDistrictionWightView.RefreshLisenter {
            override fun onRefresh() {
                LogUtils.i(TAG, "driveMsgDistrictionWightView refreshBtn ")
                handler!!.removeCallbacksAndMessages(null)
                handler!!.post(msgRunnable)
            }
        })
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        mVerticalViewPager!!.setAdapter(viewPagerAdapter)
        mVerticalViewPager!!.setOnPageChangeListener(this)
        rlDriveMsgBg!!.setOnLongClickListener { view ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
        if (LauncherUtils.isNuflCar()) {
            rlDriveMsgBg!!.setBackgroundResource(R.drawable.widget_drive_message_nu)
        } else {
            rlDriveMsgBg!!.setBackgroundResource(R.drawable.widget_drive_message)
        }
    }

    override fun getView(): View? = rootView

    fun bindService(ctx: Context) {
        LogUtils.d(TAG, "bindService() InfoTLCan AIDL")
        val intent = Intent(ITlcan2HSAEService::class.java.name)
        val result = ctx.bindService(intent, connection!!, 1)
        LogUtils.i(TAG, "bindService result : $result")
    }

    fun getEngineState(): Boolean {
        LogUtils.d(TAG, "getEngineState() ")
        return try {
            if (mTlcanAidl != null) {
                val retValue = mTlcanAidl!!.getEngineStatus()
                LogUtils.i(TAG, "getEngineState() retValue == $retValue")
                retValue == 1
            } else {
                false
            }
        } catch (e: RemoteException) {
            e.printStackTrace()
            LogUtils.e(TAG, "[Exception] getEngineState():  " + e.message)
            false
        }
    }

    fun getSpeedAccelDecelList(): IntArray {
        LogUtils.d(TAG, "getSpeedAccelDecelList() ")
        val defValue = IntArray(9)
        return try {
            if (mTlcanAidl != null) {
                mTlcanAidl!!.getSpeedAccelDecelList()
            } else {
                defValue
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LogUtils.e(TAG, "[Exception] getSpeedAccelDecelList(): " + e.message)
            defValue
        }
    }

    fun getOdometerDuringRunningTime(): Double {
        LogUtils.d(TAG, "getOdometerDuringRunningTime() ")
        return try {
            if (mTlcanAidl == null) {
                0.0
            } else {
                mTlcanAidl!!.getOdometerDuringRunningTime()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LogUtils.e(TAG, "[Exception] getOdometerDuringRunningTime(): " + e.message)
            0.0
        }
    }

    fun getRunningTimeDuringEngineOn(): LongArray {
        val defValue = LongArray(3)
        return try {
            if (mTlcanAidl != null) {
                mTlcanAidl!!.getRunningTimeDuringEngineOn()
            } else {
                defValue
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LogUtils.e(TAG, "[Exception] getRunningTimeDuringEngineOn(): " + e.message)
            defValue
        }
    }

    fun getSpeedDistribution(): IntArray {
        val defValue = IntArray(5)
        return try {
            if (mTlcanAidl != null) {
                mTlcanAidl!!.getSpeedDistribution()
            } else {
                defValue
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LogUtils.e(TAG, "[Exception] getSpeedDistribution(): " + e.message)
            defValue
        }
    }

    override fun onPageScrolled(i: Int, v: Float, i1: Int) {}

    override fun onPageSelected(i: Int) {
        when (i) {
            0 -> mPointsImg!!.setBackgroundResource(R.drawable.drive_points_1)
            1 -> mPointsImg!!.setBackgroundResource(R.drawable.drive_points_2)
            2 -> mPointsImg!!.setBackgroundResource(R.drawable.drive_points_3)
        }
    }

    override fun onPageScrollStateChanged(i: Int) {}

    private inner class MsgRunnable : Runnable {
        override fun run() {
            LogUtils.d(TAG, "run() ")
            val engineState = getEngineState()
            LogUtils.i(TAG, "MsgRunnable : engineState == $engineState")
            var bUpdateUi = false
            var odometer = 0.0
            if (engineState) {
                odometer = getOdometerDuringRunningTime()
                bUpdateUi = true
                if (odometer <= -1000.0) {
                    bUpdateUi = false
                    LogUtils.w(TAG, "MsgRunnable : odometer == Invalid : $odometer")
                } else {
                    LogUtils.i(TAG, "MsgRunnable : odometer == $odometer")
                }
            }
            if (bUpdateUi) {
                tvDefault!!.visibility = View.GONE
                tvTitle!!.visibility = View.GONE
                mVerticalViewPager!!.visibility = View.VISIBLE
                mPointsImg!!.visibility = View.VISIBLE
                val timeDatas = getRunningTimeDuringEngineOn()
                LogUtils.d(TAG, "MsgRunnable : timeDatas[] == " + Arrays.toString(timeDatas))
                driveMsgProgressWightView!!.setTimeDatas(timeDatas)
                driveMsgProgressWightView!!.setOdometer(odometer)
                val speedAccelDecel = getSpeedAccelDecelList()
                LogUtils.d(TAG, "MsgRunnable : speedAccelDecel[] == " + Arrays.toString(speedAccelDecel))
                driveMsgSpeedWightView!!.setBarChart1(speedAccelDecel[0], speedAccelDecel[1], speedAccelDecel[2], speedAccelDecel[3], speedAccelDecel[4])
                driveMsgSpeedWightView!!.setBarChart2(speedAccelDecel[5], speedAccelDecel[6], speedAccelDecel[7], speedAccelDecel[8])
                val speedDistri = getSpeedDistribution()
                LogUtils.d(TAG, "MsgRunnable : speedDistri[] == " + Arrays.toString(speedDistri))
                driveMsgDistrictionWightView!!.setSpeedUpData(speedDistri[0], speedDistri[1], speedDistri[2], speedDistri[3], speedDistri[4])
            } else {
                if (engineState) {
                    tvDefault!!.text = mContext.getString(R.string.driver_speed_invailed_text)
                    mbShowNoSpeed = true
                } else {
                    tvDefault!!.text = mContext.getString(R.string.driver_engine_off_text)
                    mbShowNoSpeed = false
                }
                mVerticalViewPager!!.visibility = View.GONE
                mPointsImg!!.visibility = View.GONE
                tvDefault!!.visibility = View.VISIBLE
                tvTitle!!.visibility = View.VISIBLE
            }
            if (isStart) {
                handler!!.removeCallbacks(msgRunnable)
                handler!!.postDelayed(msgRunnable, delayMillis)
            }
        }
    }

    companion object {
        private const val ENGINE_ON = 1
        private const val TAG = "DriveMsgWightView"
    }
}
