package com.hsae.d531mc.launcher.ui.air.view
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionBaseFragment
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionOneRowFragment
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionTwoRowFragment
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionTwoTabFragment
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionViewImpl
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.air.common.Util
import com.hsae.d531mc.launcher.core.contract.AirBarStatusListener
import com.hsae.d531mc.launcher.core.contract.AutoCoreStartListener
import com.hsae.d531mc.launcher.core.contract.CameraViewListener
import com.hsae.d531mc.launcher.core.contract.VRShowListener
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.RemoteException
import android.support.v4.app.Fragment
import android.support.v4.app.FragmentActivity
import android.support.v4.app.FragmentManager
import android.support.v4.app.FragmentTransaction
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.vehicle.Vehicle

import com.hsae.d531mc.launcher.ui.R
class AirConditionerActivity : FragmentActivity(), Soc.SocStatusListener, Vehicle.VehicleStatusListener {
    private var fragmentList: List<Fragment>? = null
    private var mActivityStatusIntent: Intent? = null
    private var mAirCleanView: com.hsae.d531mc.launcher.ui.air.view.impl.AirCleanViewImpl? = null
    private var mAirConditionViewImpl: AirConditionViewImpl? = null
    private var mAutoCloseRunnable: Runnable? = null
    private var mCurrentFragment: AirConditionBaseFragment? = null
    private var mServiceIntent: Intent? = null
    private var mSoc: Soc? = null
    private var mSvmStatusIntentFilter: IntentFilter? = null
    private var mTimeGap: Long = 0
    private var mTouchTime: Long = 0
    private var mViewMonitorStatusReceiver: BroadcastReceiver? = null
    private var mbAirBarShowing: Boolean = false
    private var mbCamearShowing: Boolean = false
    private var mbIsResumeState: Boolean = false
    private var mbIsShowing: Boolean = false
    private var mCloseBtn: ImageView? = null
    private var mtvLoading: TextView? = null
    private val FRESH_FRAGMENT_KEY = 1
    private val mAutoCloseTimeInterval: Long = 10000
    private var mGearStatus: Int = Vehicle.getInstance().getGearStatus()
    private val FOCUSED_ACTIVITY = "focused_activity"
    private var mbFirstStart = true

    private var mFragmentStateChangedListener: AirConditionBaseFragment.FragmentStateChangedListener = object : AirConditionBaseFragment.FragmentStateChangedListener {
        override fun onFragmentStateChanged(iState: Int) {
            LogUtils.d(TAG, "onFragmentStateChanged(...) -> iState：$iState")
            when (iState) {
                2 -> {
                    if (mtvLoading != null && mtvLoading!!.visibility != View.GONE) {
                        mtvLoading!!.visibility = View.GONE
                    }
                }
                3 -> {
                    if (mtvLoading == null || mtvLoading!!.visibility != View.VISIBLE) {
                    }
                }
            }
        }
    }

    private val mCameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(bShow: Boolean) {
            LogUtils.i(TAG, "onCameraViewChanged(...) -> bShow:$bShow,mbIsResumeState:$mbIsResumeState")
            mbCamearShowing = bShow
            if (bShow && mbIsResumeState) {
                moveTaskToBack(true)
            }
        }
    }

    private val mAirBarStatusListener = object : AirBarStatusListener {
        override fun onAirBarStatusListener(bShowing: Boolean) {
            LogUtils.i(TAG, "onAirBarStatusListener(...) -> bShowing:$bShowing")
            mbAirBarShowing = bShowing
            if (bShowing) {
                if (mCloseBtn!!.visibility != View.INVISIBLE) {
                    LogUtils.d(TAG, "onAirBarStatusListener(...) ->  mCloseBtn.setVisibility(INVISIBLE) !")
                    mCloseBtn!!.visibility = View.INVISIBLE
                    return
                }
                return
            }
            if (mbIsResumeState && mCloseBtn!!.visibility != View.VISIBLE) {
                LogUtils.d(TAG, "onAirBarStatusListener(...) -> mCloseBtn(View.VISIBLE)!")
                mCloseBtn!!.visibility = View.VISIBLE
            }
        }
    }

    private val mAutoCoreStartListener = object : AutoCoreStartListener {
        override fun onAutoCoreStartListener(bStart: Boolean) {
            LogUtils.d(TAG, "onAutoCoreStartListener() +++")
            mSoc = Soc()
            mSoc!!.registerSocStatusListener(this@AirConditionerActivity)
        }
    }

    private val mRunnableDelayHiding = Runnable {
        mGearStatus = Vehicle.getInstance().getGearStatus()
        AppState.getHandler()!!.removeCallbacks(mAutoCloseRunnable!!)
        if (mGearStatus == 0) {
            LogUtils.d(TAG, "onGearStatus(...) -> mGearStatus == VehicleConst.GearStatus.P!")
            return@Runnable
        }
        mTouchTime = System.currentTimeMillis()
        AppState.getHandler()!!.postDelayed(mAutoCloseRunnable!!, 10000L)
        LogUtils.i(TAG, "onGearStatus(...) -> mGearStatus:$mGearStatus,postDelayed(mAutoCloseRunnable, mAutoCloseTimeInterval)!")
    }

    private val mRunnableRejudge = Runnable {
        if (miAirConditionViewType != AirConditionPresenterImpl.getInstance()!!.getCurrentViewTypeToActivity()) {
            LogUtils.i(TAG, "mRunnableRejudge() -> activityFirstStart()!")
            AirConditionPresenterImpl.getInstance()!!.activityFirstStart()
        } else {
            LogUtils.i(TAG, "mRunnableRejudge() -> Activity start finished! miAirConditionViewType == $miAirConditionViewType")
        }
    }

    private var miAirConditionViewType = -1

    private val mAirConditionViewChangedListener = object : AirConditionPresenterImpl.AirConditionViewChangedListener {
        override fun onAirConditionViewChanged(vType: Int): Int {
            val iViewType = miAirConditionViewType
            LogUtils.i(TAG, "AirConditionViewImpl.AirConditionViewChangedListener() vType : $vType")
            if (miAirConditionViewType != vType) {
                LogUtils.d(TAG, "AirConditionViewImpl.AirConditionViewChangedListener() onAirConditionViewChangedFragment() vType : $vType")
                return onAirConditionViewChangedFragment(vType)
            }
            LogUtils.d(TAG, "AirConditionViewImpl.AirConditionViewChangedListener() miAirConditionViewType == vType : $vType")
            return iViewType
        }
    }

    fun onFragmentResumeState(fragment: AirConditionBaseFragment?) {
        if (fragment != null) {
            fragment.setFragmentStateChangedListener(mFragmentStateChangedListener)
        }
        if (mtvLoading != null && mtvLoading!!.visibility != View.GONE) {
            mtvLoading!!.visibility = View.GONE
        }
    }

    fun setAirConditionView(view: AirConditionViewImpl?) {
        mAirConditionViewImpl = view
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_air_conditioner)
        window.addFlags(201326592)
        LogUtils.d(TAG, "onCreate +++ -> TimeMillis()：" + System.currentTimeMillis())
        mbFirstStart = true
        mSoc = Soc()
        mSoc!!.registerSocStatusListener(this)
        AppState.app.registerAutoCoreStartListener(mAutoCoreStartListener)
        mCloseBtn = findViewById(R.id.main_ac_close_btn) as ImageView
        mtvLoading = findViewById(R.id.tv_loading) as TextView
        if (mtvLoading!!.visibility != View.VISIBLE) {
            mtvLoading!!.visibility = View.VISIBLE
        }
        mServiceIntent = Intent("com.hsae.auto.AIR_SERVICE")
        mActivityStatusIntent = Intent("hsae.intent.action.AIR_CONDITIONER_ACTIVITY_STATUS_CHANGE")
        mCloseBtn!!.setOnClickListener { v ->
            mCloseBtn!!.visibility = View.INVISIBLE
            moveTaskToBack(true)
        }
        mViewMonitorStatusReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (Constant.Intent.Action.SVM_STATUS == intent.action) {
                    val isShowing = intent.getBooleanExtra(Constant.Intent.Key.BOOLEAN_SHOW_SVM, false)
                    if (isShowing && mbIsResumeState) {
                        moveTaskToBack(true)
                    }
                    Log.i(TAG, "SVM BroadcastReceiver is SVM showing=$isShowing")
                }
            }
        }
        mSvmStatusIntentFilter = IntentFilter(Constant.Intent.Action.SVM_STATUS)
        mAutoCloseRunnable = Runnable {
            mTimeGap = 10000 - (System.currentTimeMillis() - mTouchTime)
            Log.d(TAG, "mAutoCloseRunnable(...) -> run: timeGap = $mTimeGap")
            if (mTimeGap <= 0) {
                mGearStatus = Vehicle.getInstance().getGearStatus()
                if (mGearStatus != 0) {
                    if (mbIsShowing) {
                        Log.i(TAG, "mAutoCloseRunnable(...) -> Auto close air conditioner screen mGearStatus:$mGearStatus")
                        if (mbIsResumeState) {
                            moveTaskToBack(true)
                            return@Runnable
                        }
                        return@Runnable
                    }
                    LogUtils.d(TAG, "mAutoCloseRunnable(...) -> mbIsShowing = false! mGearStatus:$mGearStatus")
                    return@Runnable
                }
                LogUtils.d(TAG, "mAutoCloseRunnable(...) -> mGearStatus == VehicleConst.GearStatus.P!")
                return@Runnable
            }
            AppState.getHandler()!!.removeCallbacks(mAutoCloseRunnable!!)
            if (mTimeGap < 10000) {
                AppState.getHandler()!!.postDelayed(mAutoCloseRunnable!!, mTimeGap)
                LogUtils.d(TAG, "mAutoCloseRunnable(...) -> postDelayed(this, mTimeGap)!")
            } else {
                AppState.getHandler()!!.postDelayed(mAutoCloseRunnable!!, 10000L)
                LogUtils.d(TAG, "mAutoCloseRunnable(...) -> postDelayed(this, mAutoCloseTimeInterval)!")
            }
        }
        AppState.app.setCameraViewListener(mCameraViewListener)
        AppState.app.setAirBarStatusListener(mAirBarStatusListener)
        AppState.app.setVRShowListener(object : VRShowListener {
            override fun onVRShow(bShow: Boolean) {
                Log.d(TAG, "VRShowListener() -> vrShowing=$bShow")
                if (bShow) {
                    mCloseBtn!!.visibility = View.INVISIBLE
                } else {
                    mCloseBtn!!.visibility = View.VISIBLE
                }
            }
        })
        try {
            Vehicle.getInstance().registerListener(this)
            LogUtils.d(TAG, "onCreate(...) -> registerListener()!")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        AirConditionPresenterImpl.getInstance()!!.setAirConditionViewChangedListener(mAirConditionViewChangedListener)
        LogUtils.d(TAG, "onCreate --- -> TimeMillis()：" + System.currentTimeMillis())
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        mTouchTime = System.currentTimeMillis()
        return super.dispatchTouchEvent(ev)
    }

    override fun onNewIntent(intent: Intent) {
        LogUtils.i(TAG, "onNewIntent(...)!")
        super.onNewIntent(intent)
        setIntent(intent)
    }

    // Soc.SocStatusListener 空回调与转发
    override fun onMcuUpdateProgress(i: Int) {}
    override fun onMcuUpdateState(i: Int) {}
    override fun onPowerStatus(i: Int, i1: Int) {}
    override fun onPowerErrorDetection(i: Int, i1: Int) {}

    override fun onIGNStatus(i: Int) {
        LogUtils.i(TAG, "onIGNStatus() -> iIgnState:$i")
        if (i == 1) {
            runOnUiThread {
                if (mbIsResumeState) {
                    moveTaskToBack(true)
                }
            }
        }
    }

    override fun onADMStatus(i: Int) {}
    override fun onBatteryInfo(i: Int, i1: Int, i2: Int, i3: Int) {}

    override fun onAccOffStatus(b: Boolean) {
        LogUtils.i(TAG, "onAccOffStatus():$b")
    }

    override fun onBleCurrentUserName(bytes: ByteArray?) {}

    override fun onGearStatus(i: Int) {
        LogUtils.i(TAG, "onGearStatus(...) -> Thread.currentThread().getId()：" + Thread.currentThread().id)
        if (AppState.getHandler() != null) {
            LogUtils.d(TAG, "onGearStatus(...) -> postDelayed(mRunnableDelayHiding, 500)! Thread().getId()：" + Thread.currentThread().id)
            AppState.getHandler()!!.removeCallbacks(mRunnableDelayHiding)
            AppState.getHandler()!!.postDelayed(mRunnableDelayHiding, 500L)
            return
        }
        LogUtils.d(TAG, "onGearStatus(...) -> getHandler() == null! Thread().getId()：" + Thread.currentThread().id)
    }

    override fun onCarSpeed(i: Int, i1: Int) {}
    override fun onCarTurnSignal(b: Boolean, b1: Boolean) {}
    override fun onCarWarnStatus(b: Boolean, b1: Boolean, b2: Boolean, b3: Boolean) {}
    override fun onCarLockStatus(b: Boolean, b1: Boolean, b2: Boolean, b3: Boolean, b4: Boolean, b5: Boolean) {}
    override fun onCarLampStatus(b: Boolean, b1: Boolean, b2: Boolean) {}
    override fun onCarWindowStatus(b: Boolean, b1: Boolean, b2: Boolean, b3: Boolean) {}
    override fun onSteelWheelAngle(v: Double) {}
    override fun onRadarStatus(i: Int, i1: Int, i2: Int, i3: Int, i4: Int) {}
    override fun onBVMKeyValue(i: Int) {}
    override fun onMcuSVMState(b: Byte) {}
    override fun onMcuReverseState(b: Byte) {}
    override fun onMcuParkState(b: Byte) {}
    override fun onFuelState(b: Byte) {}
    override fun onSunroofStatus(b: Byte, b1: Byte, b2: Byte, b3: Byte, b4: Byte) {}
    override fun onRVMStatus(i: Int) {}
    override fun onAccStateResponse(b: Boolean) {}
    override fun onFuelConsumption(v: Double) {}
    override fun onFuelWarnStatusChanged(b: Boolean) {}
    override fun onCarLowFuelDistance(b: Byte, b1: Byte) {}
    override fun onLowfuelAndInhibitRMTStatus(b: Boolean, b1: Boolean) {}
    override fun onDriverWindowState(b: Boolean, b1: Byte, b2: Byte, b3: Boolean) {}
    override fun onDrivingRegulationInfo(b: Byte, b1: Byte, b2: Byte, b3: Byte, b4: Byte) {}
    override fun onDrivingMode(b: Boolean) {}
    override fun onGwCarInfoStatus(b: Byte, b1: Boolean, b2: Boolean) {}
    override fun onRemoteCtrlDoorLock(b: Boolean) {}
    override fun onWiperSwStatus(b: Boolean) {}

    override fun onStart() {
        LogUtils.d(TAG, "onStart +++ -> TimeMillis()：" + System.currentTimeMillis())
        super.onStart()
        registerReceiver(mViewMonitorStatusReceiver, mSvmStatusIntentFilter)
        mTouchTime = System.currentTimeMillis()
        AppState.getHandler()!!.removeCallbacks(mAutoCloseRunnable!!)
        AppState.getHandler()!!.postDelayed(mAutoCloseRunnable!!, 10000L)
        // sendBroadcastAsUser 由 framework-patch 编译桩直调（反射桥 HiddenApiBridge 已退役）
        this.sendBroadcastAsUser(mActivityStatusIntent!!.putExtra(FOCUSED_ACTIVITY, true), android.os.UserHandle.CURRENT)
        LogUtils.d(TAG, "onStart --- -> TimeMillis()：" + System.currentTimeMillis())
    }

    override fun onResume() {
        var iPage: Int
        LogUtils.i(TAG, "onResume +++ -> TimeMillis()：" + System.currentTimeMillis())
        AppState.app.setAirPanelViewShowing(true)
        if (!AppState.app.isCameraViewShowing()) {
            mCloseBtn!!.visibility = View.VISIBLE
        } else if (mbAirBarShowing && mCloseBtn!!.visibility == View.VISIBLE) {
            mCloseBtn!!.visibility = View.INVISIBLE
        }
        super.onResume()
        mbIsShowing = true
        mbIsResumeState = true
        mGearStatus = Vehicle.getInstance().getGearStatus()
        if (miAirConditionViewType == -1 && AppState.getHandler() != null) {
            AppState.getHandler()!!.post {
                LogUtils.i(TAG, "onResume() activityFirstStart()!")
                AirConditionPresenterImpl.getInstance()!!.activityFirstStart()
            }
        }
        val intent = getIntent()
        if (intent != null) {
            val bFromPresenter = intent.getBooleanExtra("bFromPresenter", false)
            val iPage2 = intent.getIntExtra(Util.OPEN_AIRFRESH, 0)
            LogUtils.i(TAG, "onResume() -> iPage:$iPage2")
            when (iPage2) {
                0 -> iPage = IAirConditionPresenter.VIEW_INDEX_AC_PAGE
                1 -> iPage = IAirConditionPresenter.VIEW_INDEX_LEFT_SEAT_PAGE
                2 -> iPage = IAirConditionPresenter.VIEW_INDEX_RIGHT_SEAT_PAGE
                3 -> iPage = IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE
                4 -> iPage = IAirConditionPresenter.VIEW_INDEX_SEAT_RR_SEAT_PAGE
                else -> iPage = IAirConditionPresenter.VIEW_INDEX_SEAT_DEFAULT_PAGE
            }
            if (!bFromPresenter) {
                if (mAirConditionViewImpl != null) {
                    LogUtils.d(TAG, "onResume() -> onSwitchViewPage(VIEW_TYPE_AC_CONTROL_PANEL(${IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL}),$iPage)!")
                    mAirConditionViewImpl!!.onSwitchViewPage(IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL, iPage)
                } else {
                    LogUtils.d(TAG, "onResume() -> First start! Save air condition page!")
                    AirConditionPresenterImpl.getInstance()!!.setCurrentViewType(IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL)
                    AirConditionPresenterImpl.getInstance()!!.setCurrentSeatIndex(iPage)
                }
            } else {
                LogUtils.d(TAG, "onResume() -> It's from presenter!")
                if (AppState.getHandler() != null) {
                    AppState.getHandler()!!.removeCallbacks(mRunnableRejudge)
                    AppState.getHandler()!!.postDelayed(mRunnableRejudge, 5000L)
                }
            }
        } else {
            LogUtils.w(TAG, "onResume() -> intent == null!")
        }
        setIntent(null)
        LogUtils.d(TAG, "onResume --- -> TimeMillis()：" + System.currentTimeMillis())
    }

    override fun onPause() {
        LogUtils.i(TAG, "onPause: AirConditionerActivity")
        super.onPause()
        mbIsResumeState = false
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i(TAG, "onStop:")
        mbIsShowing = false
        AppState.app.setAirPanelViewShowing(false)
        if (LauncherUtils.isAvcDevice()) {
            if (!AppState.app.isHomeShowing()) {
                LogUtils.d(TAG, "onStop() -> mCloseBtn.setVisibility(View.INVISIBLE)! 1")
                mCloseBtn!!.visibility = View.INVISIBLE
            }
        } else {
            LogUtils.d(TAG, "onStop() -> mCloseBtn.setVisibility(View.INVISIBLE)! 2")
            mCloseBtn!!.visibility = View.INVISIBLE
        }
        unregisterReceiver(mViewMonitorStatusReceiver)
        AppState.getHandler()!!.removeCallbacks(mAutoCloseRunnable!!)
        sendBroadcast(mActivityStatusIntent!!.putExtra(FOCUSED_ACTIVITY, false))
    }

    override fun onDestroy() {
        mSoc!!.unregisterSocStatusListener(this)
        AppState.app.unregisterAutoCoreStartListener(mAutoCoreStartListener)
        AppState.app.setVRShowListener(null)
        try {
            LogUtils.d(TAG, "onDestroy(...) -> Vehicle.getInstance().unregisterListener()!")
            Vehicle.getInstance().unRegisterListener(this)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        if (AppState.getHandler() != null) {
            AppState.getHandler()!!.removeCallbacks(mRunnableRejudge)
        }
        AppState.app.removeCameraViewListener(mCameraViewListener)
        AppState.app.setAirBarStatusListener(null)
        miAirConditionViewType = -1
        super.onDestroy()
    }

    fun onAirConditionViewChangedFragment(iViewType: Int): Int {
        LogUtils.i(TAG, "onAirConditionViewChangedFragment() -> iViewType:$iViewType")
        val fm = supportFragmentManager
        val tran = fm.beginTransaction()
        if (mCurrentFragment != null) {
            tran.remove(mCurrentFragment)
        }
        when (iViewType) {
            1 -> mCurrentFragment = AirConditionTwoRowFragment()
            2 -> mCurrentFragment = AirConditionTwoTabFragment()
            else -> mCurrentFragment = AirConditionOneRowFragment()
        }
        mCurrentFragment!!.setFragmentStateChangedListener(mFragmentStateChangedListener)
        tran.replace(R.id.fragment_ac, mCurrentFragment)
        tran.setTransition(0)
        tran.commitAllowingStateLoss()
        miAirConditionViewType = iViewType
        return iViewType
    }

    companion object {
        private val TAG = AirConditionerActivity::class.java.getSimpleName()
    }
}
