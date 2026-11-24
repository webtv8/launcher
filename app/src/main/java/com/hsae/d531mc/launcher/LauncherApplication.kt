package com.hsae.d531mc.launcher

import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityManagerNative
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import android.os.Parcel
import android.os.Process
import android.os.RemoteException
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.hsae.autosdk.air.AirProxy
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.autosdk.map.MapDayAndNightManager
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.power.IPowerStatusListener
import com.hsae.autosdk.power.PowerProxy
import com.hsae.autosdk.reverse.Reverse
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.userprofile.UserProfileManager
import com.hsae.autosdk.vehicle.Vehicle
import com.hsae.autosdk.vehicle.VehicleStatusListenerIml
import com.hsae.autosdk.viewmontior.ViewMontiorProxy
import com.hsae.d531mc.airconditioner.common.Util
import com.hsae.d531mc.airconditioner.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.airconditioner.service.AirConditionerService
import com.hsae.d531mc.airconditioner.utils.AirUtils
import com.hsae.d531mc.launcher.dialog.MapLoadingDialog
import com.hsae.d531mc.launcher.eventtools.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.eventtools.SvmStatusEvent
import com.hsae.d531mc.launcher.eventtools.UserChangedEvent
import com.hsae.d531mc.launcher.service.LauncherService
import com.hsae.d531mc.launcher.utils.AutoTestControl
import com.hsae.d531mc.launcher.utils.CrashHandler
import com.hsae.d531mc.launcher.utils.Global
import com.hsae.d531mc.launcher.utils.IconBean
import com.hsae.d531mc.launcher.utils.IconStatusBean
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.StartActivityHelper
import com.hsae.d531mc.launcher.utils.UserInfoCollection
import de.greenrobot.event.EventBus
import src.infobank.com.hsae2info.aidl.BlueLinkManager

class LauncherApplication : Application() {

    private var mAirBarStatusListener: AirBarStatusListener? = null
    private var mAirConditionerService: AirConditionerService? = null
    private var mAutoCoreStartListener: AutoCoreStartListener? = null
    private var mAutoTestBroadcastMessageListener: AutoTestBroadcastMessageListener? = null
    private var mAutoTestStatusListener: AutoTestStatusListener? = null
    private var mBtPhoneCallListener: BtPhoneCallListener? = null
    private var mCurrentProcessListener: CurrentProcessListener? = null
    private var mGearStatusListener: GearStatusListener? = null
    private var mHandlerRunInThread: Handler? = null
    private var mHandlerThread: HandlerThread? = null
    private var mHomeViewListener: HomeViewChangedListener? = null
    private var mLauncherService: LauncherService? = null
    private var mListAirBarStatusListener: ArrayList<AirBarStatusListener>? = null
    private var mListAllMenuIconsChangedListener: ArrayList<AllMenuIconsChangedListener>? = null
    private var mListAutoCoreStartListener: ArrayList<AutoCoreStartListener>? = null
    private var mListBtPhoneCallListener: ArrayList<BtPhoneCallListener>? = null
    private var mListBtPhoneStateListener: ArrayList<BtPhoneStateListener>? = null
    private var mListCameraViewListener: ArrayList<CameraViewListener>? = null
    private var mListHomeViewChangedListener: ArrayList<HomeViewChangedListener>? = null
    private var mListPowerOffStateListener: ArrayList<PowerOffStateListener>? = null
    private var mListSeatListener: ArrayList<SeatControlOptionListener>? = null
    private var mListVRShowListener: ArrayList<VRShowListener>? = null
    private var mMapAutoStateListener: MapAutoStateListener? = null
    private var mMapLoadingDialog: MapLoadingDialog? = null
    private var mServiceIntent: Intent? = null
    private var mToastProgress: ToastProgressBar? = null
    private var mUserInfoBroadcastMessageListener: UserInfoBroadcastMessageListener? = null
    private var mVRShowListener: VRShowListener? = null
    private var mVehicleProxyStatusListener: VehicleProxyStatusListener? = null

    private var mbAirBarShowing: Boolean = false
    private var mbAirPanelViewResume: Boolean = false
    private var mbAirPanelViewShowing: Boolean = false
    private var mbAppEnableAirBar: Boolean = false
    private var mbAutoCoreStarted: Boolean = false
    private var mbAutoTestStatus: Boolean = false
    private var mbBtPhoneConnected: Boolean = false
    private var mbCameraViewShowing: Boolean = false
    private var mbDelayHideMapLoading: Boolean = false
    private var mbDiagnoseHideAirBar: Boolean = false
    private var mbHeartBeatRun: Boolean = false
    private var mbHightConfgCar: Boolean = false
    private var mbHomeViewResume: Boolean = false
    private var mbIconEnable: Boolean = false
    private var mbIgnStatus: Boolean = false
    private var mbInitServiceOk: Boolean = false
    private var mbIsAvcDevice: Boolean = false
    private var mbIsHomeFocus: Boolean = false
    private var mbIsHomeShowing: Boolean = false
    private var mbIsVRShowing: Boolean = false
    private var mbLauncherAtFront: Boolean = false
    private var mbMapAutoStarted: Boolean = false
    private var mbMyMenuReturnHomeFlag: Boolean = false
    private var mbPowerStatus: Boolean = false
    private var mbReadyMapLoading: Boolean = false
    private var mbShowAirBar: Boolean = false
    private var mbShowToatDelayMapIn: Boolean = false
    private var mbShowToatMapLoading: Boolean = false
    private var mbVehicleProxyOk: Boolean = false
    private var miAirSeatState: Int = 0
    private var miAllMenuCurrentPage: Int = 0
    private var miGearStatus: Int = 0
    private var miInitServiceCount: Int = 0
    private var miLauncherPid: Int = 0
    private var miSecondMenuReturnHomeFlag: Int = 0
    private var mstrIconPackage: String? = null

    private val ALLMENU_ICONS_CHANGED_TEST = false
    private val MSG_RUN_IN_THREAD_SAVE_SETTINGS_VALUE = 10
    private val MSG_RUN_IN_THREAD_SAVE_MUSIC_FRONT = 11
    private val MSG_RUN_IN_THREAD_SAVE_DRIVERTALK_FRONT = 12
    private val MSG_RUN_IN_THREAD_SAVE_HOME_PAGE_LOCATION = 13
    private val MSG_RUN_IN_THREAD_RUNNABLE_EXE = 14
    private val MSG_RUN_IN_THREAD_SAVE_EDIT_STATUS = 15
    private val MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND = 16
    val MSG_RUN_IN_THREAD_SATELLITES_TOTAL_COUNT = 17
    private val MSG_MAIN_UPDATE_GEAR_STATUS = 100

    private val LAUNCHER_PACKAGE_NAME = "com.hsae.d531mc.launcher"
    private val LAUNCHER_ACTIVITY_NAME = "LauncherActivity"
    private val AIRCONDITION_ACTIVITY_NAME = "com.hsae.d531mc.airconditioner.view.AirConditionerActivity"
    private val ACTION_LAUNCHER_ONRESUME = "action.launcher.home.onresume"

    private val mUserProfileListener = object : UserProfileManager.UserProfileListener {
        override fun onUserIdChanged(userId: Int) {
            LogUtils.i(TAG, "onUserIdChanged（）-> userId：$userId,Thread.getId():" + Thread.currentThread().id)
            getHandler()?.post {
                mUserId = userId
                EventBus.getDefault().post(HomeIconSelectedEvent(false, false, true))
                EventBus.getDefault().post(UserChangedEvent(userId))
            }
        }
    }

    private val mVehicleStatusListenerIml = object : VehicleStatusListenerIml() {
        override fun onGearStatus(status: Int) {
            super.onGearStatus(status)
            LogUtils.i(TAG, "onGearStatus(...) -> status:$status,Thread.getId():" + Thread.currentThread().id)
            val handler = getHandler()
            if (handler != null) {
                handler.removeMessages(MSG_MAIN_UPDATE_GEAR_STATUS)
                handler.sendMessageDelayed(handler.obtainMessage(MSG_MAIN_UPDATE_GEAR_STATUS, status, 0), 200L)
                this@LauncherApplication.miGearStatus = status
            }
        }
    }

    private val mRunnableGetSeatPresetState: Runnable = object : Runnable {
        override fun run() {
        LogUtils.i(TAG, "mRunnableGetSeatPresetState -> getSeatPreset")
        if (AirConditionPresenterImpl.getInstance() != null) {
            setAirSeatState(if (AirConditionPresenterImpl.getInstance()!!.getSeatPreset()) 1 else -1)
            return
        }
        LogUtils.w(TAG, "mRunnableGetSeatPresetState -> AirConditionPresenterImpl == null -> postDelayed 5S")
        if (sHandler != null) {
            sHandler!!.postDelayed(this, 5000L)
        }
        }
    }

    private var mbFirstSetSeat: Boolean = true

    private val mRunnableHeartBeatCalled: Runnable = object : Runnable {
        override fun run() {
        try {
            Soc.getInstance().sendHeartBeat(30)
            LogUtils.i(TAG, "mRunnableHeartBeatCalled -> Delay 5S sendHeartBeat!")
            getHandler()?.postDelayed(this, 5000L)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        }
    }

    private val itMapControl = Intent(Util.LAUNCHER_SERVICE_ACTION)
    private var miPowerStatus = -1
    private var miSMKOptionTemp = -1

    private val MSG_USER_PROFILE_RESTART = "com.hsae.userprofile.addService"
    private val FILTER_START_BAIDU_MAP = "filter_start_baidu_map"
    private val FILTER_SET_SATELLITES_TOTAL_COUNT = "filter_satellites_total"
    private val FILTER_SMK_OPTION_CHANGED = "smk_option_change"
    private val IGN_ON_UPDATE_OK = "infobank.com.common.TlsBroadcastIntnet.action.noti_device_update_completed"
    private val ACTION_REMOTE_START_ACTIVITY = "com.hsae.launcher.startapp"
    private val MSG_ACTION_CONNECT_STATUS = "android.bluetooth.anw.action.CONNECT_STATUS"
    private val MSG_ACTION_AUTO_TEST_SIMULATE = "com.hsae.launcher.auto.test.simulate"

    private val mBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val strAction = intent.action
            if (strAction == null) {
                LogUtils.w(TAG, "BroadcastReceiver() -> strActicon == null!")
                return
            }
            LogUtils.i(TAG, "BroadcastReceiver() -> strActicon:$strAction")
            when (strAction) {
                MSG_USER_PROFILE_RESTART -> {
                    UserProfileManager.getInstance().unRegisterUserProfileListener(mUserProfileListener)
                    mUserId = UserProfileManager.getInstance().userType
                    LogUtils.i(TAG, "BroadcastReceiver() -> mUserId:$mUserId")
                    registerUserChangedListener()
                }
                FILTER_START_BAIDU_MAP -> {
                    val bStart = intent.getBooleanExtra("bStart", false)
                    mAutoTestBroadcastMessageListener?.onAutoTestBroadcastReceiver(1, if (bStart) 1 else 0)
                }
                FILTER_SET_SATELLITES_TOTAL_COUNT -> {
                    // 原版此分支为空
                }
                IGN_ON_UPDATE_OK -> {
                    mUserInfoBroadcastMessageListener?.onUserInfoBroadcastReceiver(1, 1)
                }
                "android.intent.action.LOCALE_CHANGED" -> {
                    mUserInfoBroadcastMessageListener?.onUserInfoBroadcastReceiver(2, 1)
                }
                ACTION_REMOTE_START_ACTIVITY -> {
                    val iconBean = IconBean()
                    iconBean.name = intent.getStringExtra(Global.NAME)
                    iconBean.packageName = intent.getStringExtra("packageName")
                    iconBean.className = intent.getStringExtra("className")
                    LogUtils.i(TAG, "BroadcastReceiver() -> startIconIntent() -> name:" + iconBean.name + ",packageName:" + iconBean.packageName + ",className:" + iconBean.className)
                    StartActivityHelper.getInstance(applicationContext)!!.startIconIntent(iconBean)
                }
                com.hsae.d531mc.airconditioner.constant.Constant.Intent.Action.VR_DIALOG_STATUS -> {
                    val vrShowing = intent.getBooleanExtra(
                        com.hsae.d531mc.airconditioner.constant.Constant.Intent.Key.BOOLEAN_VR_DIALOG_SHOWING, false
                    )
                    Log.i(TAG, "BroadcastReceiver() -> VR_DIALOG_STATUS, vrShowing=$vrShowing")
                    this@LauncherApplication.mbIsVRShowing = vrShowing
                    if (!mbIsAvcDevice) {
                        if (vrShowing) {
                            showAirBarView(true)
                        } else {
                            showAirBarView(getEnableAirBarShow())
                        }
                    } else {
                        Log.d(TAG, "BroadcastReceiver() -> VR_DIALOG_STATUS, It's AVC device!")
                    }
                    mVRShowListener?.onVRShow(vrShowing)
                    if (mListVRShowListener != null) {
                        for (listener in mListVRShowListener!!) {
                            listener?.onVRShow(vrShowing)
                        }
                    }
                }
                FILTER_SMK_OPTION_CHANGED -> {
                    miSMKOptionTemp = intent.getIntExtra("option", LauncherUtils.getSMKOption())
                    Log.i(TAG, "BroadcastReceiver() -> FILTER_SMK_OPTION_CHANGED -> mbIgnStatus:$mbIgnStatus,iOption:$miSMKOptionTemp")
                    getHandler()?.removeCallbacks(mRunnableUpdataSMKOption)
                    getHandler()?.postDelayed(mRunnableUpdataSMKOption, 500L)
                }
                MSG_ACTION_AUTO_TEST_SIMULATE -> {
                    val bStart2 = intent.getBooleanExtra("bStart", false)
                    LogUtils.i(TAG, "BroadcastReceiver -> MSG_ACTION_AUTO_TEST_SIMULATE -> mbAutoTestStatus:$bStart2")
                    setAutoTestStart(bStart2)
                    mAutoTestBroadcastMessageListener?.onAutoTestBroadcastReceiver(2, if (bStart2) 1 else 0)
                }
                MSG_ACTION_CONNECT_STATUS -> {
                    val bundle = intent.extras
                    if (bundle != null) {
                        val iProfile = bundle.getInt("Profile")
                        val iState = bundle.getInt("Value")
                        LogUtils.d(TAG, "BroadcastReceiver -> Profile:$iProfile,iState:$iState")
                        if (iProfile == 0) {
                            if (iState == 1) {
                                if (!mbBtPhoneConnected) {
                                    mbBtPhoneConnected = true
                                }
                            } else if (iState == 0 && mbBtPhoneConnected) {
                                mbBtPhoneConnected = false
                            }
                            LogUtils.i(TAG, "BroadcastReceiver -> mbBtPhoneConnected:$mbBtPhoneConnected")
                            if (mListBtPhoneStateListener != null && (iState == 0 || iState == 1)) {
                                for (listener2 in mListBtPhoneStateListener!!) {
                                    listener2?.onBtPhoneStateChanged(mbBtPhoneConnected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val mRunnableUpdataSMKOption = Runnable {
        updataSMKOption(miSMKOptionTemp)
    }

    private val mRunnableInitServiceOk: Runnable = object : Runnable {
        override fun run() {
        if (alreadyInitService() || miInitServiceCount >= 25) {
            if (miInitServiceCount >= 25) {
                LogUtils.d(TAG, "mRunnableInitServiceOk() -> miInitServiceCount >= 25 Failed!")
                mbInitServiceOk = true
            } else {
                LogUtils.i(TAG, "mRunnableInitServiceOk() -> Init OK!")
            }
            showAirBarView(mbShowAirBar)
            return
        }
        if (getHandler() != null) {
            LogUtils.d(TAG, "mRunnableInitServiceOk() -> postDelayed(this, 200)! miInitServiceCount:$miInitServiceCount")
            getHandler()!!.postDelayed(this, 200L)
            miInitServiceCount++
        }
        }
    }

    private var mbEnterMapEnable = true

    private val mRunnableEnterMapEnable = Runnable {
        LogUtils.i(TAG, "mRunnableEnterMapEnable -> enable!")
        mbEnterMapEnable = true
    }

    private val mRunnableJudgeLauncherOnsForeground = Runnable {
        LogUtils.w(TAG, "mRunnableJudgeLauncherOnsForeground() -> Launcher exit foreground!")
        getInstance()!!.mapControl(false, true)
        if (!mbDiagnoseHideAirBar) {
            showAirBarView(true)
            mbAppEnableAirBar = true
        }
        mbAirPanelViewResume = false
        mbHomeViewResume = false
        mbLauncherAtFront = false
    }

    // 原版 extends IProcessObserver.Stub（@hide framework 接口）。
    // 该接口不在任何编译 jar 中（framework-patch.jar 仅含 IActivityManager），采用两层结构：
    // 1) 自建 Binder 按 IProcessObserver 的 transact 码（1/2/3）解析 parcel，与 system server 侧
    //    Stub.asInterface 的调用约定一致；
    // 2) 外层动态代理实现运行时 IProcessObserver 接口（asBinder 返回上述 Binder），
    //    供 registerProcessObserver/unregisterProcessObserver 注册使用。
    // 注意：旧反射版按 IBinder 参数查找方法，与实际签名 IProcessObserver 不符而静默失败，
    // 进程观察者从未注册成功；本实现修复该问题（登记台账）。
    private val mIProcessObserverBinder = object : Binder() {
        @Throws(RemoteException::class)
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            when (code) {
                1 -> { // onForegroundActivitiesChanged(int pid, int uid, boolean foreground)
                    data.enforceInterface("android.app.IProcessObserver")
                    val pid = data.readInt()
                    val uid = data.readInt()
                    val foreground = data.readInt() != 0
                    onForegroundActivitiesChanged(pid, uid, foreground)
                    return true
                }
                2 -> { // onProcessDied(int pid, int uid)
                    data.enforceInterface("android.app.IProcessObserver")
                    val pid = data.readInt()
                    val uid = data.readInt()
                    onProcessDied(pid, uid)
                    return true
                }
                3 -> { // onImportanceChanged(int pid, int uid, int importance)
                    data.enforceInterface("android.app.IProcessObserver")
                    val pid = data.readInt()
                    val uid = data.readInt()
                    val importance = data.readInt()
                    onImportanceChanged(pid, uid, importance)
                    return true
                }
                else -> return super.onTransact(code, data, reply, flags)
            }
        }
    }

    private val mIProcessObserverClass: Class<*> by lazy {
        Class.forName("android.app.IProcessObserver")
    }

    private val mIProcessObserver = java.lang.reflect.Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(mIProcessObserverClass)
    ) { _, method, _ ->
        if (method.name == "asBinder") mIProcessObserverBinder else null
    }

    private fun onForegroundActivitiesChanged(pid: Int, uid: Int, foreground: Boolean) {
        LogUtils.i(TAG, "activityMonitor() -> onForegroundActivitiesChanged($pid,$uid)! Foreground:$foreground")
        val handler = getHandler() ?: return
        handler.removeCallbacks(mRunnableJudgeLauncherOnsForeground)
        handler.post {
            if (foreground) {
                if (miLauncherPid != pid) {
                    LogUtils.d(TAG, "activityMonitor() -> onForegroundActivitiesChanged(...) -> Hiding mapControl(...)!")
                    mCurrentProcessListener?.onCurrentProcessChanged(pid)
                    getInstance()!!.mapControl(false, true)
                    if (!mbDiagnoseHideAirBar) {
                        showAirBarView(true)
                    }
                    mbLauncherAtFront = false
                    mbAppEnableAirBar = true
                    getHandler()?.removeCallbacks(mRunnableReJudgePowerStatus)
                    if (mbShowToatMapLoading) {
                        showDialogMapLoading(false)
                    }
                } else {
                    LogUtils.d(TAG, "activityMonitor() -> onForegroundActivitiesChanged(true) -> miLauncherPid == i :$miLauncherPid,miPowerStatus:$miPowerStatus")
                    mbLauncherAtFront = true
                    if (miPowerStatus != 1) {
                        getHandler()?.postDelayed(mRunnableReJudgePowerStatus, 2000L)
                    }
                }
            } else {
                if (miLauncherPid == pid) {
                    if (!mbDiagnoseHideAirBar) {
                        showAirBarView(true)
                        mbAppEnableAirBar = true
                    }
                    mbAirPanelViewResume = false
                    mbHomeViewResume = false
                    mbLauncherAtFront = false
                    getHandler()?.removeCallbacks(mRunnableReJudgePowerStatus)
                } else {
                    LogUtils.d(TAG, "activityMonitor() -> onForegroundActivitiesChanged(false) -> miLauncherPid != i :$pid")
                }
            }
        }
    }

    private fun onImportanceChanged(pid: Int, uid: Int, importance: Int) {
    }

    private fun onProcessDied(pid: Int, uid: Int) {
        LogUtils.d(TAG, "activityMonitor() -> activityMonitor() -> onProcessDied($pid,$uid)!")
    }

    private val mActivityLifecycleCallbacks = object : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

        override fun onActivityStarted(activity: Activity) {}

        override fun onActivityResumed(activity: Activity) {
            val handler = getHandler()
            if (activity == null) {
                LogUtils.w(TAG, "activityMonitor() -> onActivityResumed(...) -> activity == null!")
                return
            }
            handler?.removeCallbacks(mRunnableJudgeLauncherOnsForeground)
            if (LAUNCHER_ACTIVITY_NAME == activity.localClassName) {
                LogUtils.i(TAG, "activityMonitor() -> onActivityResumed(...) -> Showing map!getLocalClassName()：" + activity.localClassName)
                getInstance()!!.mapControl(true, false)
                if (mbIsAvcDevice) {
                    mbAppEnableAirBar = false
                    if (!mbCameraViewShowing) {
                        showAirBarView(false)
                    }
                } else {
                    mbAppEnableAirBar = true
                    if (!mbDiagnoseHideAirBar) {
                        showAirBarView(true)
                    }
                }
                mbAirPanelViewResume = false
                mbHomeViewResume = true
                sendHomeResumeBroadcast()
                if (getHandler() != null) {
                    mbEnterMapEnable = false
                    getHandler()!!.removeCallbacks(mRunnableEnterMapEnable)
                    getHandler()!!.postDelayed(mRunnableEnterMapEnable, 200L)
                }
            } else {
                LogUtils.i(TAG, "activityMonitor() -> onActivityResumed(...) -> Hiding map!getLocalClassName()：" + activity.localClassName)
                getInstance()!!.mapControl(false, true)
                if (AIRCONDITION_ACTIVITY_NAME == activity.localClassName) {
                    mbAppEnableAirBar = false
                    mbAirPanelViewResume = true
                    mbHomeViewResume = false
                    if (!mbCameraViewShowing) {
                        showAirBarView(false)
                    }
                } else {
                    mbAirPanelViewResume = false
                    mbHomeViewResume = false
                    if (!mbDiagnoseHideAirBar) {
                        mbAppEnableAirBar = true
                        showAirBarView(true)
                    }
                }
                if (mbShowToatMapLoading) {
                    showDialogMapLoading(false)
                }
            }
        }

        override fun onActivityPaused(activity: Activity) {
            if (activity == null) {
                LogUtils.w(TAG, "activityMonitor() -> onActivityPaused(...) -> activity == null!")
                return
            }
            getHandler()?.postDelayed(mRunnableJudgeLauncherOnsForeground, 1500L)
            LogUtils.i(TAG, "activityMonitor() -> onActivityPaused(...) -> getLocalClassName()：" + activity.localClassName)
            if (AIRCONDITION_ACTIVITY_NAME == activity.localClassName) {
                if (!mbIsAvcDevice) {
                    if (!mbDiagnoseHideAirBar) {
                        LogUtils.i(TAG, "activityMonitor() -> onActivityPaused(...) -> showAirBarView(true) 1 !")
                        mbAppEnableAirBar = true
                        showAirBarView(true)
                    }
                } else if (!mbLauncherAtFront && !mbDiagnoseHideAirBar) {
                    LogUtils.i(TAG, "activityMonitor() -> onActivityPaused(...) -> showAirBarView(true) 2 !")
                    mbAppEnableAirBar = true
                    showAirBarView(true)
                }
            }
        }

        override fun onActivityStopped(activity: Activity) {
            if (activity == null) {
                LogUtils.w(TAG, "activityMonitor() -> onActivityStopped(...) -> activity == null!")
                return
            }
            LogUtils.i(TAG, "activityMonitor() -> onActivityStopped(...) -> getLocalClassName()：" + activity.localClassName)
            if (LAUNCHER_ACTIVITY_NAME != activity.localClassName) {
                if (AIRCONDITION_ACTIVITY_NAME == activity.localClassName) {
                    if (!mbIsAvcDevice) {
                        if (!mbDiagnoseHideAirBar) {
                            mbAppEnableAirBar = true
                        }
                    } else if (!mbHomeViewResume && !mbDiagnoseHideAirBar) {
                        mbAppEnableAirBar = true
                    }
                    if ((!mbLauncherAtFront && miPowerStatus == 0) || (!mbDiagnoseHideAirBar && !mbHomeViewResume)) {
                        LogUtils.i(TAG, "activityMonitor() -> onActivityStopped(...) -> Air pannel stopped! Power off showAirBarView(true)")
                        showAirBarView(true)
                    }
                }
            } else {
                LogUtils.d(TAG, "activityMonitor() -> onActivityStopped(...) -> Hiding map!getLocalClassName()：" + activity.localClassName)
                getInstance()!!.mapControl(false, true)
                LogUtils.i(TAG, "activityMonitor() -> onActivityStopped(...) -> Launcher stopped! mbLauncherAtFront:$mbLauncherAtFront,miPowerStatus:$miPowerStatus")
                if ((!mbLauncherAtFront && miPowerStatus == 0 && !mbAirPanelViewResume) || (!mbDiagnoseHideAirBar && !mbAirPanelViewResume)) {
                    mbAppEnableAirBar = true
                    showAirBarView(true)
                }
            }
        }

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

        override fun onActivityDestroyed(activity: Activity) {}
    }

    private var mIntentHomeResume = Intent(ACTION_LAUNCHER_ONRESUME)

    private val mRunnableRegisterVehicleListener: Runnable = object : Runnable {
        override fun run() {
        if (isVehicleServiceReady()) {
            try {
                LogUtils.d(TAG, "mRunnableRegisterVehicleListener(...) -> registerListener(...)!")
                mbVehicleProxyOk = true
                Vehicle.getInstance().registerListener(mVehicleStatusListenerIml)
                mVehicleProxyStatusListener?.onVehicleProxyStatus(true)
                val iOption = Vehicle.getInstance().getConfig(4)
                LogUtils.i(TAG, "mRunnableRegisterVehicleListener(...) -> getSMKOption: $iOption")
                LauncherUtils.setSMKOption(iOption)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        } else {
            if (getHandler() != null) {
                LogUtils.d(TAG, "mRunnableRegisterVehicleListener(...) -> postDelayed(200)!")
                getHandler()!!.postDelayed(this, 200L)
            } else {
                LogUtils.e(TAG, "mRunnableRegisterVehicleListener(...) -> getHandler() == null!")
            }
        }
        }
    }

    private var miSecondMenuCurrentPage = SECOND_MENU_FRONT
    private var miSatellitesCountInChild = -1
    private var miCallStatus = -100

    private val mRunnableReJudgePowerStatus = Runnable {
        LogUtils.i(TAG, "mRunnableReJudgePowerStatus() -> Launcher at the front! miPowerStatus:$miPowerStatus")
        if (miPowerStatus != 1) {
            try {
                mbPowerStatus = AutoSettings.getInstance().getPowerState()
                miPowerStatus = if (mbPowerStatus) 1 else 0
                if (miPowerStatus == 1 && mListPowerOffStateListener != null) {
                    PowerProxy.getInstance().registerPowerStatusListener(mPowerStatusListener)
                    mRunnableRegisterPowerStatusListener.run()
                    for (listener in mListPowerOffStateListener!!) {
                        listener?.onPowerOffStateChanged(true)
                    }
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
    }

    private val mRunnableRegisterPowerStatusListener: Runnable = object : Runnable {
        override fun run() {
        if (!PowerProxy.getInstance().isNeedInitServer()) {
            LogUtils.i(TAG, "mRunnableRegisterPowerStatusListener() -> registerPowerStatusListener(...) +++")
            try {
                mbPowerStatus = AutoSettings.getInstance().getPowerState()
                miPowerStatus = if (mbPowerStatus) 1 else 0
                PowerProxy.getInstance().registerPowerStatusListener(mPowerStatusListener)
                if (mbPowerStatus && mListPowerOffStateListener != null) {
                    for (listener in mListPowerOffStateListener!!) {
                        listener?.onPowerOffStateChanged(true)
                    }
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        } else if (getHandler() != null) {
            LogUtils.i(TAG, "mRunnableRegisterPowerStatusListener() -> postDelayed(this, 200)!")
            getHandler()!!.postDelayed(this, 200L)
        }
        }
    }

    private val mPowerStatusListener = PowerStatusListener()

    val mRunnableShowToatDelayMapIn = Runnable {
        mbShowToatDelayMapIn = false
    }

    private val MAP_WIDGET_BUTTON_LEFT = 0
    private val MAP_WIDGET_BUTTON_RIGHT = 87
    private val MAP_WIDGET_BUTTON_TOP = 24
    private val MAP_WIDGET_BUTTON_BOTTOM = 442
    private val DELAY_HIDE_LOADING_TIME = 2500

    val mRunnableMapLoading = Runnable {
        LogUtils.i(TAG, "mRunnableMapLoading -> mbReadyMapLoading：false")
        mbReadyMapLoading = false
    }

    val mRunnableDelayHideLoading = Runnable {
        LogUtils.i(TAG, "mRunnableMapLoading -> mRunnableDelayHideLoading mbShowToatMapLoading:$mbShowToatMapLoading")
        mbDelayHideMapLoading = false
        if (!mbShowToatMapLoading) {
            showDialogMapLoading(false)
        }
    }

    @Synchronized
    fun getAirSeatState(): Int = miAirSeatState

    fun setAirSeatState(iState: Int) {
        LogUtils.i(TAG, "setAirSeatState(...) -> iState:$iState,Thread.getId():" + Thread.currentThread().id)
        if (sHandler != null) {
            sHandler!!.removeCallbacks(mRunnableGetSeatPresetState)
        }
        if (mbFirstSetSeat || miAirSeatState != iState) {
            miAirSeatState = iState
            if (mListSeatListener != null) {
                LogUtils.d(TAG, "setAirSeatState(...) -> mListSeatListener size():" + mListSeatListener!!.size)
                for (listener in mListSeatListener!!) {
                    if (listener != null) {
                        LogUtils.d(TAG, "setAirSeatState(...) -> listener:" + listener.hashCode())
                        listener.onSeatControlOptionChanged(iState)
                    } else {
                        LogUtils.e(TAG, "setAirSeatState(...) -> listener == null！")
                    }
                }
            } else {
                LogUtils.w(TAG, "setAirSeatState(...) -> mListSeatListener == null！")
            }
            if (mbFirstSetSeat) {
                mbFirstSetSeat = false
            }
        } else {
            LogUtils.d(TAG, "setAirSeatState(...) -> miAirSeatState == iState:$iState")
        }
    }

    fun isAvcDevice(): Boolean = mbIsAvcDevice

    fun isCameraViewShowing(): Boolean = mbCameraViewShowing

    fun setCameraViewShowing(bCameraViewShowing: Boolean) {
        mbCameraViewShowing = bCameraViewShowing
        if (mListCameraViewListener != null) {
            for (item in mListCameraViewListener!!) {
                item?.onCameraViewChanged(mbCameraViewShowing)
            }
        }
    }

    fun getIgnStatus(): Boolean = mbIgnStatus

    fun setIgnStatus(bOn: Boolean) {
        LogUtils.i(TAG, "setIgnStatus($bOn) -> miSMKOptionTemp:$miSMKOptionTemp")
        mbIgnStatus = bOn
        IconStatusBean.getInstance().ignStatus = if (bOn) 2 else 1
    }

    fun startHeartBeatCalled(bStart: Boolean) {
        LogUtils.i(TAG, "startHeartBeatCalled(...) -> bStart:$bStart")
        mbHeartBeatRun = bStart
        if (getHandler() != null) {
            getHandler()!!.removeCallbacks(mRunnableHeartBeatCalled)
            if (bStart) {
                getHandler()!!.post(mRunnableHeartBeatCalled)
            }
        } else {
            LogUtils.e(TAG, "startHeartBeatCalled(...) -> getHandler() == null!")
        }
    }

    fun isHomeShowing(): Boolean = mbIsHomeShowing

    fun setHomeShowing(bIsHomeShowing: Boolean) {
        mbIsHomeShowing = bIsHomeShowing
        mHomeViewListener?.onHomeViewChanged(bIsHomeShowing)
        if (mListHomeViewChangedListener != null) {
            for (listener in mListHomeViewChangedListener!!) {
                listener?.onHomeViewChanged(bIsHomeShowing)
            }
        }
        if (!mbHeartBeatRun) {
            startHeartBeatCalled(true)
        }
    }

    fun getLauncherAtFrontState(): Boolean {
        LogUtils.d(TAG, "getLauncherAtFrontState() -> mbLauncherAtFront:$mbLauncherAtFront")
        return mbLauncherAtFront
    }

    fun isHomeFocus(): Boolean = mbIsHomeFocus

    fun setHomeFocus(bIsHomeFocus: Boolean) {
        mbIsHomeFocus = bIsHomeFocus
        mHomeViewListener?.onHomeViewFocusChanged(bIsHomeFocus)
        if (mListHomeViewChangedListener != null) {
            for (listener in mListHomeViewChangedListener!!) {
                listener?.onHomeViewFocusChanged(bIsHomeFocus)
            }
        }
    }

    fun setHomePause() {
        mHomeViewListener?.onHomeViewPaused()
        if (mListHomeViewChangedListener != null) {
            for (listener in mListHomeViewChangedListener!!) {
                listener?.onHomeViewPaused()
            }
        }
    }

    fun setAirBarShowing(bShowing: Boolean) {
        mbAirBarShowing = bShowing
        mAirBarStatusListener?.onAirBarStatusListener(mbAirBarShowing)
        if (mListAirBarStatusListener != null) {
            for (listener in mListAirBarStatusListener!!) {
                listener.onAirBarStatusListener(bShowing)
            }
        }
    }

    fun getAirBarShowingStatus(): Boolean = mbAirBarShowing

    fun getSecondMenuReturnFlag(): Int = miSecondMenuReturnHomeFlag

    fun setSecondMenuReturnFlag(iFlag: Int) {
        miSecondMenuReturnHomeFlag = iFlag
    }

    fun getMyMenuReturnHomeFlag(): Boolean = mbMyMenuReturnHomeFlag

    fun setMyMenuReturnHomeFlag(bFlag: Boolean) {
        mbMyMenuReturnHomeFlag = bFlag
    }

    fun getAirPanelViewStatus(): Boolean = mbAirPanelViewShowing

    fun setAirPanelViewShowing(bShowing: Boolean) {
        mbAirPanelViewShowing = bShowing
    }

    fun getLauncherService(): LauncherService? = mLauncherService

    fun setLauncherService(service: LauncherService?) {
        mLauncherService = service
    }

    fun setAllMenuCurrentPage(iPage: Int) {
        miAllMenuCurrentPage = iPage
    }

    fun getAllMenuCurrentPage(): Int = miAllMenuCurrentPage

    fun setAppEnableAirBar(bEnable: Boolean) {
        mbAppEnableAirBar = bEnable
    }

    fun getEnableAirBar(): Boolean = mbAppEnableAirBar

    fun setDiagnoseHideAirBar(bDiagnose: Boolean) {
        mbDiagnoseHideAirBar = bDiagnose
    }

    fun getDiagnoseHideAirBar(): Boolean = mbDiagnoseHideAirBar

    fun getEnableAirBarShow(): Boolean {
        LogUtils.d(TAG, "getEnableAirBarShow() -> mbIsVRShowing:$mbIsVRShowing,mbAppEnableAirBar:$mbAppEnableAirBar,mbDiagnoseHideAirBar:$mbDiagnoseHideAirBar")
        return mbIsVRShowing || (mbAppEnableAirBar && !mbDiagnoseHideAirBar)
    }

    fun setAirConditionerService(servie: AirConditionerService?) {
        mAirConditionerService = servie
    }

    fun mapControl(bShow: Boolean, bIimmediately: Boolean): Boolean {
        if (mbHightConfgCar) {
            if (mLauncherService != null) {
                LogUtils.i(TAG, "mapControl() -> bShow:$bShow,bIimmediately:$bIimmediately")
                mLauncherService!!.mapControl(bShow, bIimmediately)
                return true
            }
            LogUtils.i(TAG, "mapControl() -> startService(...) bShow:$bShow,bIimmediately:$bIimmediately")
            if (bShow) {
                itMapControl.putExtra(Util.MAP_WIDGET_CONRTOL, 1)
            } else {
                itMapControl.putExtra(Util.MAP_WIDGET_CONRTOL, -1)
            }
            applicationContext.startService(itMapControl)
        } else {
            LogUtils.i(TAG, "mapControl() -> It's not support map widget!")
        }
        return false
    }

    fun setRenderingViewChangedListener(listener: LauncherService.RenderingViewChangedListener?): Boolean {
        if (mLauncherService == null) {
            return false
        }
        mLauncherService!!.setRenderingViewChangedListener(listener)
        return true
    }

    fun getVRShowingStatus(): Boolean = mbIsVRShowing

    fun getPowerOffState(): Int = miPowerStatus

    private fun updataSMKOption(iOption: Int) {
        if (LauncherUtils.getSMKOption() != iOption) {
            LauncherUtils.setSMKOption(iOption)
            if (mbIsAvcDevice) {
                mstrIconPackage = resources.getString(R.string.ble_package_name)
                mbIconEnable = iOption == 1
                if (mListAllMenuIconsChangedListener != null) {
                    for (listener in mListAllMenuIconsChangedListener!!) {
                        listener.onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
                    }
                }
            }
            LogUtils.i(TAG, "updataSMKOption($iOption),mstrIconPackage:$mstrIconPackage,mbIconEnable:$mbIconEnable")
        } else {
            LogUtils.i(TAG, "updataSMKOption($iOption)")
        }
    }

    internal inner class AppHandler : Handler() {
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            when (msg.what) {
                MSG_MAIN_UPDATE_GEAR_STATUS -> updateGearStatus(msg.arg1)
                else -> LogUtils.d(TAG, "handleMessage(...) -> default msg.what:" + msg.what)
            }
        }
    }

    private fun alreadyInitService(): Boolean {
        if (!mbInitServiceOk) {
            mbInitServiceOk = !AirProxy.getInstance().isNeedInitServer()
            LogUtils.d(TAG, "alreadyInitService() -> AirProxy:$mbInitServiceOk")
            if (mbInitServiceOk) {
                try {
                    if (Reverse.getInstance().getCameraType() != -1) {
                        if (Reverse.getInstance().getCameraType() != 3) {
                            mbInitServiceOk = !ViewMontiorProxy.getInstance().isNeedInitServer()
                            LogUtils.i(TAG, "alreadyInitService() -> ViewMontiorProxy:$mbInitServiceOk")
                        } else {
                            mbInitServiceOk = true
                            LogUtils.i(TAG, "alreadyInitService() -> It's no camera!")
                        }
                    } else {
                        mbInitServiceOk = false
                        LogUtils.w(TAG, "alreadyInitService() -> Reverse.getInstance() init failed!")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        if (mServiceIntent == null) {
            mServiceIntent = Intent("com.hsae.auto.AIR_SERVICE")
        }
        return mbInitServiceOk
    }

    // FragmentTransaction.TRANSIT_FRAGMENT_OPEN = 4097（support-v4 常量，原版即引用该值）
    private fun showAirBarView(bShow: Boolean) {
        if (mbInitServiceOk) {
            if (mAirConditionerService != null) {
                mAirConditionerService!!.samePorcessControlAirBar(bShow)
            } else if (bShow) {
                LogUtils.i(TAG, "showAirBarView() -> Showing air bar view!")
                AirProxy.getInstance().setViewStatus(4096)
            } else {
                LogUtils.i(TAG, "showAirBarView() -> Hiding air bar view!")
                AirProxy.getInstance().setViewStatus(4097)
            }
        } else {
            if (bShow) {
                LogUtils.i(TAG, "showAirBarView() -> Init no finished!")
            }
            mbShowAirBar = bShow
        }
    }

    fun getEnterMapEnable(): Boolean = mbEnterMapEnable

    override fun onCreate() {
        super.onCreate()
        instance = this
        sHandler = AppHandler()
        LogUtils.i(TAG, "LauncherApplication onCreate")
        try {
            try {
                mUserId = UserProfileManager.getInstance().userType
                mCameraType = Reverse.getInstance().getCameraType()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            registerUserChangedListener()
            registerVehicalCallback()
            mbIsAvcDevice = LauncherUtils.isAvcDevice()
            mbHightConfgCar = LauncherUtils.isHighConfigurationCar()
            if (mbIsAvcDevice == mbHightConfgCar) {
                mbIsAvcDevice = !mbHightConfgCar
            }
            LogUtils.i(TAG, "onCreate -> CameraType:$mCameraType,mbIsAvcDevice:$mbIsAvcDevice")
            if (mbHightConfgCar) {
                mbAppEnableAirBar = true
                mbShowAirBar = true
            }
            if (MapDayAndNightManager.getInstance().getMapDayNightMode() == 0) {
                Log.i(TAG, "onCreate -> getMapDayNightMode : day")
                mDayNightMode = 0
            } else {
                Log.d(TAG, "onCreate -> getMapDayNightMode : night")
                mDayNightMode = 1
            }
            BlueLinkManager.getInstance(this).bindService()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        UsbStatusManager.getInstance()
        mHandlerThread = HandlerThread("run_in_thread")
        mHandlerThread!!.start()
        mHandlerRunInThread = object : Handler(mHandlerThread!!.looper) {
            override fun handleMessage(msg: Message) {
                super.handleMessage(msg)
                when (msg.what) {
                    MSG_RUN_IN_THREAD_SAVE_SETTINGS_VALUE,
                    MSG_RUN_IN_THREAD_SAVE_MUSIC_FRONT,
                    MSG_RUN_IN_THREAD_SAVE_DRIVERTALK_FRONT,
                    AirUtils.VIEW_SHOW_RUNNING,
                    MSG_RUN_IN_THREAD_SAVE_EDIT_STATUS -> {
                        val strKey = msg.obj as String?
                        LogUtils.d(TAG, "handleMessage(...) -> strKey:" + (strKey ?: "NULL") + ",iValue:" + msg.arg1)
                        if (strKey != null) {
                            Settings.System.putInt(
                                applicationContext.contentResolver, strKey, msg.arg1
                            )
                        }
                    }
                    MSG_RUN_IN_THREAD_RUNNABLE_EXE -> {
                        LogUtils.d(TAG, "handleMessage(MSG_RUN_IN_THREAD_RUNNABLE_EXE) -> hashCode():" + msg.obj.hashCode())
                        (msg.obj as Runnable).run()
                    }
                    MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND -> {
                        val bForeground = isOnForground(
                            applicationContext, resources.getString(R.string.baidumap_package_name)
                        )
                        if (msg.arg1 == 1) {
                            LogUtils.d(TAG, "handleMessage(MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND) -> Open GPS! bForeground：$bForeground")
                            AutomationTest.getInstance().sendSwitchSourceInterfaceRespond(2.toByte(), bForeground)
                        } else {
                            LogUtils.d(TAG, "handleMessage(MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND) -> Quit GPS! bForeground：$bForeground")
                            AutomationTest.getInstance().sendSwitchSourceInterfaceRespond(2.toByte(), !bForeground)
                        }
                    }
                    MSG_RUN_IN_THREAD_SATELLITES_TOTAL_COUNT -> {
                        miSatellitesCountInChild = msg.arg1
                    }
                }
            }
        }
        if (sHandler != null) {
            sHandler!!.postDelayed(mRunnableHeartBeatCalled, 5000L)
        }
        if ("1" == SystemProperties.get("debug.baidumap.isstarted")) {
            mbMapAutoStarted = true
        } else {
            mbMapAutoStarted = false
        }
        UserInfoCollection.getInstance(applicationContext).init()
        AutoTestControl.getInstance(applicationContext).init()
        val am = getSystemService("activity") as ActivityManager
        val infos = am.runningAppProcesses
        for (item in infos) {
            LogUtils.i(TAG, "onCreate -> RunningAppProcessInfo() -> pid:" + item.pid + ",processName:" + item.processName)
            if (LAUNCHER_PACKAGE_NAME == item.processName) {
                miLauncherPid = item.pid
                break
            }
        }
        activityMonitor()
        val filter = IntentFilter()
        filter.addAction(MSG_USER_PROFILE_RESTART)
        filter.addAction(FILTER_START_BAIDU_MAP)
        filter.addAction(IGN_ON_UPDATE_OK)
        filter.addAction(ACTION_REMOTE_START_ACTIVITY)
        filter.addAction(MSG_ACTION_CONNECT_STATUS)
        filter.addAction(FILTER_SMK_OPTION_CHANGED)
        filter.addAction(MSG_ACTION_AUTO_TEST_SIMULATE)
        filter.addAction("android.intent.action.LOCALE_CHANGED")
        filter.addAction(com.hsae.d531mc.airconditioner.constant.Constant.Intent.Action.VR_DIALOG_STATUS)
        applicationContext.registerReceiver(mBroadcastReceiver, filter)
        mRunnableRegisterPowerStatusListener.run()
        mRunnableInitServiceOk.run()
        val crashHandler = CrashHandler.getInstance()
        crashHandler.setCrashHanler(applicationContext)
        if (sHandler != null) {
            sHandler!!.post {
                try {
                    Soc.getInstance().sendHeartBeat(30)
                    LogUtils.i(TAG, "onCreate -> First sendHeartBeat(30)!")
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            LogUtils.e(TAG, "onCreate -> sHandler == null!")
        }
    }

    private fun sendHomeResumeBroadcast() {
        LauncherUtils.sendBroadcastAsCurrentUser(applicationContext, mIntentHomeResume)
    }

    private fun activityMonitor() {
        try {
            // ActivityManagerNative 已由 framework-patch.jar 提供编译桩；
            // registerProcessObserver 参数为 @hide 接口 IProcessObserver（不在编译 jar），
            // 按运行时类反射传入动态代理实例
            val am = ActivityManagerNative.getDefault()
            val method = am.javaClass.getMethod("registerProcessObserver", mIProcessObserverClass)
            method.invoke(am, mIProcessObserver)
            registerActivityLifecycleCallbacks(mActivityLifecycleCallbacks)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun registerUserChangedListener() {
        UserProfileManager.getInstance().registerUserProfileListener(mUserProfileListener)
    }

    private fun isVehicleServiceReady(): Boolean {
        return try {
            Vehicle.getInstance().getVehicleType() != -1
        } catch (e: RemoteException) {
            e.printStackTrace()
            false
        }
    }

    private fun updateGearStatus(iGearStatus: Int) {
        var iCameraType = -1
        try {
            iCameraType = Reverse.getInstance().getCameraType()
            Log.i(TAG, "onGearStatus(...) -> CameraType： $iCameraType, status:$iGearStatus")
        } catch (e: RemoteException) {
            e.printStackTrace()
            Log.e(TAG, "onGearStatus(...) -> getCameraType fail： $e")
        }
        IconStatusBean.getInstance().cameraType = iCameraType
        IconStatusBean.getInstance().svmStatus = iGearStatus
        EventBus.getDefault().post(SvmStatusEvent(iGearStatus))
        mCameraType = iCameraType
    }

    private fun registerVehicalCallback() {
        mRunnableRegisterVehicleListener.run()
    }

    fun getChildHandler(): Handler? = mHandlerRunInThread

    override fun onTerminate() {
        super.onTerminate()
        miInitServiceCount = 0
        UserInfoCollection.getInstance(applicationContext).destory()
        AutoTestControl.getInstance(applicationContext).destory()
        applicationContext.unregisterReceiver(mBroadcastReceiver)
        PowerProxy.getInstance().unregisterPowerStatusListener(mPowerStatusListener)
        try {
            val am = ActivityManagerNative.getDefault()
            val method = am.javaClass.getMethod("unregisterProcessObserver", mIProcessObserverClass)
            method.invoke(am, mIProcessObserver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        unregisterActivityLifecycleCallbacks(mActivityLifecycleCallbacks)
        try {
            Vehicle.getInstance().unRegisterListener(mVehicleStatusListenerIml)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        startHeartBeatCalled(false)
        mbFirstSetSeat = true
        mbVehicleProxyOk = false
        LogUtils.i(TAG, "LauncherApplication onTerminate")
    }

    fun getVersionName(): String {
        val pm = packageManager
        return try {
            val info = pm.getPackageInfo(packageName, 0)
            info.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            ""
        }
    }

    fun runInChildThread(runnable: Runnable): Boolean {
        return mHandlerRunInThread?.post(runnable) ?: false
    }

    fun removeChildThreadRunnable(runnable: Runnable): Boolean {
        if (mHandlerRunInThread == null) {
            return false
        }
        mHandlerRunInThread!!.removeCallbacks(runnable)
        return true
    }

    fun setSecondMenuCurrentPage(iCurrentPage: Int) {
        miSecondMenuCurrentPage = iCurrentPage
    }

    fun getSecondMenuCurrentPage(): Int = miSecondMenuCurrentPage

    fun saveHomePageLocation(strKey: String, iValue: Int) {
        LogUtils.i(TAG, "saveHomePageLocation(...) -> strKey:$strKey,iValue:$iValue")
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.removeMessages(MSG_RUN_IN_THREAD_SAVE_HOME_PAGE_LOCATION)
            mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SAVE_HOME_PAGE_LOCATION, iValue, 0, strKey).sendToTarget()
        } else {
            LogUtils.e(TAG, "saveHomePageLocation(...) -> mHandlerRunInThread == null!")
        }
    }

    fun saveMusicWidgetFront(strKey: String, iValue: Int) {
        LogUtils.i(TAG, "saveMusicWidgetFront(...) -> strKey:$strKey,iValue:$iValue")
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.removeMessages(MSG_RUN_IN_THREAD_SAVE_MUSIC_FRONT)
            mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SAVE_MUSIC_FRONT, iValue, 0, strKey).sendToTarget()
        } else {
            LogUtils.e(TAG, "saveMusicWidgetFront(...) -> mHandlerRunInThread == null!")
        }
    }

    fun saveDriverTalkWidgetFront(strKey: String, iValue: Int) {
        LogUtils.i(TAG, "saveDriverTalkWidgetFront(...) -> strKey:$strKey,iValue:$iValue")
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.removeMessages(MSG_RUN_IN_THREAD_SAVE_DRIVERTALK_FRONT)
            mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SAVE_DRIVERTALK_FRONT, iValue, 0, strKey).sendToTarget()
        } else {
            LogUtils.e(TAG, "saveDriverTalkWidgetFront(...) -> mHandlerRunInThread == null!")
        }
    }

    fun saveHomeViewEditStatus(strKey: String, iValue: Int) {
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.removeMessages(MSG_RUN_IN_THREAD_SAVE_EDIT_STATUS)
            mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SAVE_EDIT_STATUS, iValue, 0, strKey).sendToTarget()
        } else {
            LogUtils.e(TAG, "saveDriverTalkWidgetFront(...) -> mHandlerRunInThread == null!")
        }
    }

    fun setSettingsSystemValue(strKey: String, iValue: Int) {
        LogUtils.d(TAG, "setSettingsSystemValue(...) -> strKey:$strKey,iValue:$iValue")
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SAVE_SETTINGS_VALUE, iValue, 0, strKey).sendToTarget()
        } else {
            LogUtils.e(TAG, "setSettingsSystemValue(...) -> mHandlerRunInThread == null!")
        }
    }

    fun getSatellitesCountInChild(): Int = miSatellitesCountInChild

    fun sendOpenGpsRespond(bOpen: Boolean): Boolean {
        if (bOpen && mLauncherService != null) {
            mLauncherService!!.startBaiduMapShowLogo(true)
        }
        if (mHandlerRunInThread != null) {
            mHandlerRunInThread!!.removeMessages(MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND)
            mHandlerRunInThread!!.sendMessageDelayed(
                mHandlerRunInThread!!.obtainMessage(MSG_RUN_IN_THREAD_SEND_OPEN_GPS_RESPOND, if (bOpen) 1 else 0, 0), 200L
            )
            return true
        }
        LogUtils.e(TAG, "setSettingsSystemValue(...) -> mHandlerRunInThread == null!")
        return false
    }

    fun isOnForground(context: Context, packageName: String): Boolean {
        val activityManager = context.getSystemService("activity") as ActivityManager
        val appProcessInfoList = activityManager.runningAppProcesses ?: return false
        for (processInfo in appProcessInfoList) {
            if (processInfo.processName == packageName && processInfo.importance == 100) {
                LogUtils.i(TAG, "isOnForground($packageName):true")
                return true
            }
        }
        LogUtils.i(TAG, "isOnForground($packageName):false")
        return false
    }

    fun setSeatControlListener(listener: SeatControlOptionListener?) {
        if (mListSeatListener == null) {
            mListSeatListener = ArrayList()
        }
        if (listener != null && !mListSeatListener!!.contains(listener)) {
            mListSeatListener!!.add(listener)
            if (miAirSeatState != 0) {
                listener.onSeatControlOptionChanged(miAirSeatState)
            }
            LogUtils.d(TAG, "setSeatControlListener(...) -> mListSeatListener.size():" + mListSeatListener!!.size + ",miAirSeatState:$miAirSeatState,listener.hashCode()：" + listener.hashCode())
        }
    }

    fun removeSeatControlListener(listener: SeatControlOptionListener?) {
        if (mListSeatListener != null && mListSeatListener!!.contains(listener)) {
            mListSeatListener!!.remove(listener)
            LogUtils.d(TAG, "removeSeatControlListener(...) -> mListSeatListener.size():" + mListSeatListener!!.size + ",listener.hashCode()：" + listener?.hashCode())
        }
    }

    fun registerAllMenuIconsChangedListener(listener: AllMenuIconsChangedListener?) {
        if (mListAllMenuIconsChangedListener == null) {
            mListAllMenuIconsChangedListener = ArrayList()
        }
        if (listener != null) {
            if (!mListAllMenuIconsChangedListener!!.contains(listener)) {
                mListAllMenuIconsChangedListener!!.add(listener)
                if (mstrIconPackage != null) {
                    listener.onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
                }
                LogUtils.d(TAG, "registerAllMenuIconsChangedListener(...) -> mListAllMenuIconsChangedListener.size():" + mListAllMenuIconsChangedListener!!.size + ",miAirSeatState:$miAirSeatState,listener.hashCode()：" + listener.hashCode())
            }
            mstrIconPackage = null
        }
    }

    fun unregisterAllMenuIconsChangedListener(listener: AllMenuIconsChangedListener?) {
        if (mListAllMenuIconsChangedListener != null && mListAllMenuIconsChangedListener!!.contains(listener)) {
            mListAllMenuIconsChangedListener!!.remove(listener)
            LogUtils.d(TAG, "removeAllMenuIconsChangedListener(...) -> mListAllMenuIconsChangedListener.size():" + mListAllMenuIconsChangedListener!!.size + ",listener.hashCode()：" + listener?.hashCode())
        }
    }

    fun getMapAutoStarted(): Boolean = mbMapAutoStarted

    fun setMapAutoStarted(bStart: Boolean) {
        mbMapAutoStarted = bStart
        mMapAutoStateListener?.onMapAutoStateChanged(bStart)
    }

    fun isHightConfgCar(): Boolean = mbHightConfgCar

    fun setHightConfgCar(bHightConfgCar: Boolean) {
        mbHightConfgCar = bHightConfgCar
    }

    fun setMapAutoStateListener(listener: MapAutoStateListener?) {
        mMapAutoStateListener = listener
    }

    fun getAutoCoreStarted(): Boolean = mbAutoCoreStarted

    fun setAutoCoreStarted(bStart: Boolean) {
        mbAutoCoreStarted = bStart
        mAutoCoreStartListener?.onAutoCoreStartListener(bStart)
        if (mListAutoCoreStartListener != null) {
            for (listener in mListAutoCoreStartListener!!) {
                listener?.onAutoCoreStartListener(bStart)
            }
        }
        LogUtils.i(TAG, "setAutoCoreStarted() -> mbAutoCoreStarted:$mbAutoCoreStarted,mbIgnStatus:$mbIgnStatus")
        updataSMKOption(Vehicle.getInstance().getConfig(4))
        try {
            Vehicle.getInstance().unRegisterListener(mVehicleStatusListenerIml)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        getHandler()?.removeCallbacks(mRunnableRegisterVehicleListener)
        registerVehicalCallback()
        val iStatus = Vehicle.getInstance().getGearStatus()
        LogUtils.i(TAG, "setAutoCoreStarted() -> miGearStatus:$miGearStatus,iCurrentStatus:$iStatus")
        if (miGearStatus != iStatus) {
            updateGearStatus(iStatus)
        }
    }

    fun setAutoCoreStartListener(listener: AutoCoreStartListener?) {
        mAutoCoreStartListener = listener
    }

    fun registerAutoCoreStartListener(listener: AutoCoreStartListener?) {
        if (mListAutoCoreStartListener == null) {
            mListAutoCoreStartListener = ArrayList()
        }
        if (listener != null) {
            if (!mListAutoCoreStartListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerAutoCoreStartListener(...) -> mListAutoCoreStartListener.add(listener):" + listener.hashCode())
                mListAutoCoreStartListener!!.add(listener)
            }
            if (mbAutoCoreStarted) {
                listener.onAutoCoreStartListener(true)
            }
        }
    }

    fun unregisterAutoCoreStartListener(listener: AutoCoreStartListener?) {
        if (mListAutoCoreStartListener != null && listener != null && mListAutoCoreStartListener!!.contains(listener)) {
            LogUtils.d(TAG, "unregisterAutoCoreStartListener(...) -> mListAutoCoreStartListener.remove(listener):" + listener.hashCode())
            mListAutoCoreStartListener!!.remove(listener)
        }
    }

    fun registerHomeViewChangedListener(listener: HomeViewChangedListener?) {
        if (mListHomeViewChangedListener == null) {
            mListHomeViewChangedListener = ArrayList()
        }
        if (listener != null) {
            if (!mListHomeViewChangedListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerHomeViewChangedListener(...) -> mListHomeViewChangedListener.add(listener):" + listener.hashCode())
                mListHomeViewChangedListener!!.add(listener)
            }
            if (mbIsHomeShowing) {
                listener.onHomeViewChanged(true)
            }
            if (mbIsHomeFocus) {
                listener.onHomeViewFocusChanged(true)
            }
        }
    }

    fun unregisterHomeViewChangedListener(listener: HomeViewChangedListener?) {
        if (mListHomeViewChangedListener != null && listener != null && mListHomeViewChangedListener!!.contains(listener)) {
            LogUtils.d(TAG, "unregisterHomeViewChangedListener(...) -> mListHomeViewChangedListener.remove(listener):" + listener.hashCode())
            mListHomeViewChangedListener!!.remove(listener)
        }
    }

    fun setHomeViewChangedListener(listener: HomeViewChangedListener?) {
        mHomeViewListener = listener
    }

    fun getBtPhoneCallStatus(): Int = miCallStatus

    fun setBtPhoneCallStatus(iStatus: Int) {
        sHandler?.post {
            miCallStatus = iStatus
            mBtPhoneCallListener?.onBtPhoneCallListener(iStatus)
            if (mListBtPhoneCallListener != null) {
                for (listener in mListBtPhoneCallListener!!) {
                    listener?.onBtPhoneCallListener(miCallStatus)
                }
            }
        }
    }

    fun setBtPhoneCallListener(listener: BtPhoneCallListener?) {
        mBtPhoneCallListener = listener
    }

    fun registerBtPhoneCallListener(listener: BtPhoneCallListener?) {
        if (mListBtPhoneCallListener == null) {
            mListBtPhoneCallListener = ArrayList()
        }
        if (listener != null) {
            if (!mListBtPhoneCallListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerBtPhoneCallListener(...) -> mListBtPhoneCallListener.add(listener):" + listener.hashCode())
                mListBtPhoneCallListener!!.add(listener)
                if (miCallStatus != -100) {
                    listener.onBtPhoneCallListener(miCallStatus)
                }
            } else {
                LogUtils.d(TAG, "registerBtPhoneCallListener.contains(listener)!")
            }
        }
    }

    fun unregisterBtPhoneCallListener(listener: BtPhoneCallListener?) {
        if (mListBtPhoneCallListener != null && listener != null) {
            if (mListBtPhoneCallListener!!.contains(listener)) {
                mListBtPhoneCallListener!!.remove(listener)
                LogUtils.d(TAG, "unregisterBtPhoneCallListener(...) -> mListBtPhoneCallListener.remove(listener)：" + listener.hashCode())
            } else {
                LogUtils.d(TAG, "unregisterBtPhoneCallListener(...) -> It does not contains listener!")
            }
        }
    }

    fun registerPowerOffStateListener(listener: PowerOffStateListener?) {
        if (mListPowerOffStateListener == null) {
            mListPowerOffStateListener = ArrayList()
        }
        if (listener != null) {
            if (!mListPowerOffStateListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerPowerOffStateListener(...) -> mListPowerOffStateListener.add(listener)：" + listener.hashCode())
                mListPowerOffStateListener!!.add(listener)
                if (miPowerStatus != -1) {
                    listener.onPowerOffStateChanged(miPowerStatus == 1)
                }
            } else {
                LogUtils.d(TAG, "registerPowerOffStateListener.contains(listener)!")
            }
        }
    }

    fun unregisterPowerOffStateListener(listener: PowerOffStateListener?) {
        if (mListPowerOffStateListener != null && listener != null) {
            if (mListPowerOffStateListener!!.contains(listener)) {
                mListPowerOffStateListener!!.remove(listener)
                LogUtils.d(TAG, "unregisterPowerOffStateListener(...) -> mListPowerOffStateListener.remove(listener)：" + listener.hashCode())
            } else {
                LogUtils.d(TAG, "unregisterPowerOffStateListener(...) -> It does not contains listener!")
            }
        }
    }

    fun registerBtPhoneStateListener(listener: BtPhoneStateListener?) {
        if (mListBtPhoneStateListener == null) {
            mListBtPhoneStateListener = ArrayList()
        }
        if (listener != null) {
            if (!mListBtPhoneStateListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerBtPhoneStateListener(...) -> mListBtPhoneStateListener.add(listener):" + listener.hashCode())
                mListBtPhoneStateListener!!.add(listener)
            }
            if (mbBtPhoneConnected) {
                listener.onBtPhoneStateChanged(true)
            }
        }
    }

    fun unregisterBtPhoneStateListener(listener: BtPhoneStateListener?) {
        if (listener != null && mListBtPhoneStateListener != null && mListBtPhoneStateListener!!.contains(listener)) {
            LogUtils.d(TAG, "unregisterBtPhoneStateListener(...) -> mListBtPhoneStateListener.remove(listener):" + listener.hashCode())
            mListBtPhoneStateListener!!.remove(listener)
        }
    }

    fun setGearStatusListener(listener: GearStatusListener?) {
        mGearStatusListener = listener
    }

    fun setmCameraViewListener(listener: CameraViewListener?) {
        if (mListCameraViewListener == null) {
            mListCameraViewListener = ArrayList()
        }
        if (!mListCameraViewListener!!.contains(listener)) {
            mListCameraViewListener!!.add(listener!!)
        }
        if (mbCameraViewShowing) {
            for (item in mListCameraViewListener!!) {
                item?.onCameraViewChanged(true)
            }
        }
    }

    fun removeCameraViewListener(listener: CameraViewListener?) {
        if (mListCameraViewListener != null && mListCameraViewListener!!.contains(listener)) {
            mListCameraViewListener!!.remove(listener)
        }
    }

    fun setVehicleProxyStatusListener(listener: VehicleProxyStatusListener?) {
        mVehicleProxyStatusListener = listener
        if (mbVehicleProxyOk && listener != null) {
            listener.onVehicleProxyStatus(true)
        }
    }

    fun setAutoTestBroadcastMessageListener(listener: AutoTestBroadcastMessageListener?) {
        mAutoTestBroadcastMessageListener = listener
    }

    fun setUserInfoBroadcastMessageListener(listener: UserInfoBroadcastMessageListener?) {
        mUserInfoBroadcastMessageListener = listener
    }

    fun setAirBarStatusListener(listener: AirBarStatusListener?) {
        mAirBarStatusListener = listener
    }

    fun registerAirBarStatusListener(listener: AirBarStatusListener?) {
        if (mListAirBarStatusListener == null) {
            mListAirBarStatusListener = ArrayList()
        }
        if (listener != null) {
            if (!mListAirBarStatusListener!!.contains(listener)) {
                LogUtils.d(TAG, "registerAirBarStatusListener(...) -> mListAirBarStatusListener.add(listener)：" + listener.hashCode())
                mListAirBarStatusListener!!.add(listener)
                listener.onAirBarStatusListener(mbAirBarShowing)
            } else {
                LogUtils.d(TAG, "registerAirBarStatusListener.contains(listener)!")
            }
        }
    }

    fun unregisterAirBarStatusListener(listener: AirBarStatusListener?) {
        if (mListAirBarStatusListener != null && listener != null) {
            if (mListAirBarStatusListener!!.contains(listener)) {
                mListAirBarStatusListener!!.remove(listener)
                LogUtils.d(TAG, "unregisterAirBarStatusListener(...) -> mListAirBarStatusListener.remove(listener)：" + listener.hashCode())
            } else {
                LogUtils.d(TAG, "unregisterAirBarStatusListener(...) -> It does not contains listener!")
            }
        }
    }

    fun setCurrentProcessListener(listener: CurrentProcessListener?) {
        mCurrentProcessListener = listener
    }

    internal inner class PowerStatusListener : IPowerStatusListener.Stub() {
        @Throws(RemoteException::class)
        override fun onPowerOff() {
            getHandler()?.post {
                LogUtils.i(TAG, "PowerStatusListener -> onPowerOff")
                miPowerStatus = 0
                if (mListPowerOffStateListener != null) {
                    for (listener in mListPowerOffStateListener!!) {
                        listener?.onPowerOffStateChanged(false)
                    }
                }
            }
        }

        @Throws(RemoteException::class)
        override fun onPowerOn() {
            getHandler()?.post {
                LogUtils.i(TAG, "PowerStatusListener -> onPowerOn")
                miPowerStatus = 1
                if (mListPowerOffStateListener != null) {
                    for (listener in mListPowerOffStateListener!!) {
                        listener?.onPowerOffStateChanged(true)
                    }
                }
            }
        }
    }

    fun setVRShowListener(listener: VRShowListener?) {
        mVRShowListener = listener
    }

    fun registerVRShowListener(listener: VRShowListener?) {
        if (mListVRShowListener == null) {
            mListVRShowListener = ArrayList()
        }
        if (listener != null) {
            if (!mListVRShowListener!!.contains(listener)) {
                LogUtils.d(TAG, "registermListVRShowListener(...) -> mListVRShowListener.add(listener):" + listener.hashCode())
                mListVRShowListener!!.add(listener)
            }
            if (mbIsVRShowing) {
                listener.onVRShow(true)
            }
        }
    }

    fun unregisterVRShowListener(listener: VRShowListener?) {
        if (mListVRShowListener != null && listener != null && mListVRShowListener!!.contains(listener)) {
            LogUtils.d(TAG, "unregisterVRShowListener(...) -> mListVRShowListener.remove(listener):" + listener.hashCode())
            mListVRShowListener!!.remove(listener)
        }
    }

    fun setOnAutoTestStatusListener(listener: AutoTestStatusListener?) {
        mAutoTestStatusListener = listener
        if (mbAutoTestStatus && mAutoTestStatusListener != null) {
            mAutoTestStatusListener!!.onAutoTestStart(true)
        }
    }

    fun setAutoTestStart(bStart: Boolean) {
        LogUtils.i(TAG, "setAutoTestStart -> bStart:$bStart")
        mbAutoTestStatus = bStart
        mAutoTestStatusListener?.onAutoTestStart(bStart)
    }

    fun quitSvmEvent() {
        mbShowToatDelayMapIn = true
        mbReadyMapLoading = true
        getHandler()!!.removeCallbacks(mRunnableShowToatDelayMapIn)
        getHandler()!!.postDelayed(mRunnableShowToatDelayMapIn, 3000L)
        getHandler()!!.removeCallbacks(mRunnableMapLoading)
        getHandler()!!.postDelayed(mRunnableMapLoading, 500L)
    }

    private fun pressMapWidgetButton(iPressX: Float, iPressY: Float): Boolean {
        if (iPressX < 0.0f || iPressX > 87.0f || iPressY < 24.0f || iPressY > 442.0f) {
            return false
        }
        LogUtils.i(TAG, "pressMapWidgetButton -> iPressX:$iPressX,iPressY$iPressY")
        return true
    }

    fun pressMapWidget(event: MotionEvent) {
        if (mbShowToatDelayMapIn && !pressMapWidgetButton(event.x, event.y)) {
            showDialogMapLoading(false)
            mToastProgress?.cancel()
            mToastProgress = ToastProgressBar(applicationContext, 0)
            mToastProgress!!.show()
        }
    }

    inner class ToastProgressBar(context: Context?, form: Int) : Toast(context) {
        private fun initView(form: Int) {
            val inflate = applicationContext.getSystemService("layout_inflater") as LayoutInflater
            val view = inflate.inflate(R.layout.toast_progress_dialog, null as ViewGroup?)
            if (form == 1) {
                setGravity(48, 0, 540)
                val progressTipText = view.findViewById<TextView>(R.id.progress_tip_text)
                progressTipText.text = "正在退出地图..."
                duration = LENGTH_SHORT
            } else {
                setGravity(48, 0, 290)
                duration = LENGTH_LONG
            }
            setView(view)
        }

        init {
            initView(form)
        }
    }

    fun setRenderingStatus(bStart: Boolean) {
        LogUtils.i(TAG, "mRunnableMapLoading -> setRenderingStatus：$bStart,mbReadyMapLoading:$mbReadyMapLoading")
        getHandler()!!.removeCallbacks(mRunnableMapLoading)
        getHandler()!!.removeCallbacks(mRunnableDelayHideLoading)
        if (bStart && mbReadyMapLoading) {
            showDialogMapLoading(true)
            mbDelayHideMapLoading = true
        } else {
            showDialogMapLoading(false)
            mbDelayHideMapLoading = false
        }
    }

    fun setMapFirstFrame() {
        if (mbShowToatMapLoading) {
            LogUtils.i(TAG, "mRunnableMapLoading -> setMapFirstFrame mbDelayHideMapLoading:$mbDelayHideMapLoading,Delay time:2.5")
            if (!mbDelayHideMapLoading) {
                showDialogMapLoading(false)
            } else {
                getHandler()!!.postDelayed(mRunnableDelayHideLoading, 2500L)
            }
            mbShowToatMapLoading = false
            mbReadyMapLoading = false
        }
    }

    private fun showDialogMapLoading(bShow: Boolean) {
        LogUtils.i(TAG, "mRunnableMapLoading -> showDialogMapLoading:$bShow")
        if (bShow) {
            if (mMapLoadingDialog == null) {
                mMapLoadingDialog = MapLoadingDialog(applicationContext)
            }
            mMapLoadingDialog!!.show()
            mbShowToatMapLoading = true
        } else {
            if (mMapLoadingDialog != null) {
                mMapLoadingDialog!!.dismiss()
                mMapLoadingDialog = null
            }
            mbShowToatMapLoading = false
        }
        mbReadyMapLoading = false
    }

    fun homePageDestory() {
        getHandler()!!.postDelayed({
            killApplication(miLauncherPid)
        }, 1000L)
    }

    fun killApplication(iPid: Int) {
        LogUtils.i(TAG, "killApplication -> iPid:$iPid")
        Process.killProcess(iPid)
    }

    interface AirBarStatusListener {
        fun onAirBarStatusListener(z: Boolean)
    }

    interface AllMenuIconsChangedListener {
        fun onAllMenuIconsChanged(str: String, z: Boolean)
    }

    interface AutoCoreStartListener {
        fun onAutoCoreStartListener(z: Boolean)
    }

    interface AutoTestBroadcastMessageListener {
        fun onAutoTestBroadcastReceiver(i: Int, i2: Int)
    }

    interface AutoTestStatusListener {
        fun onAutoTestStart(z: Boolean)
    }

    interface BtPhoneCallListener {
        fun onBtPhoneCallListener(i: Int)
    }

    interface BtPhoneStateListener {
        fun onBtPhoneStateChanged(z: Boolean)
    }

    interface CameraViewListener {
        fun onCameraViewChanged(z: Boolean)
    }

    interface CurrentProcessListener {
        fun onCurrentProcessChanged(i: Int)
    }

    interface GearStatusListener {
        fun onGearStatusChanged(i: Int)
    }

    interface HomeViewChangedListener {
        fun onHomeViewChanged(z: Boolean)

        fun onHomeViewFocusChanged(z: Boolean)

        fun onHomeViewPaused()
    }

    interface MapAutoStateListener {
        fun onMapAutoStateChanged(z: Boolean)
    }

    interface PowerOffStateListener {
        fun onPowerOffStateChanged(z: Boolean)
    }

    interface SeatControlOptionListener {
        fun onSeatControlOptionChanged(i: Int)
    }

    interface UserInfoBroadcastMessageListener {
        fun onUserInfoBroadcastReceiver(i: Int, i2: Int)
    }

    interface VRShowListener {
        fun onVRShow(z: Boolean)
    }

    interface VehicleProxyStatusListener {
        fun onVehicleProxyStatus(z: Boolean)
    }

    companion object {
        const val CURRENT_HOME_PAGE_LOCATION = "home_page_location"
        const val DRIVERTALK_WIDGET_FRONT = "drivertalk_widget_front"
        const val MAP_ACTIVITY_CONTROL = false
        const val MUSIC_WIDGET_FRONT = "music_widget_front"
        const val NO_USED_LOCAL_CACHE = false
        const val SECOND_MENU_RETURN_ALLMENU = 2
        const val SECOND_MENU_RETURN_HOME = 1
        const val SECOND_MENU_RETURN_MYMENU = 3

        private const val TAG = "LauncherApplication"
        private var sHandler: Handler? = null
        private var instance: LauncherApplication? = null

        @JvmStatic
        var mUserId = 0
        @JvmStatic
        var mCameraType = 2
        @JvmStatic
        var mDayNightMode = 0
        @JvmStatic
        var HOME_PAGE_FRONT = 1
        @JvmStatic
        var ALL_MENU_FRONT = 2
        @JvmStatic
        var MY_MENU_FRONT = 3
        @JvmStatic
        var SECOND_MENU_FRONT = 4
        @JvmStatic
        var BAIDU_MENU_FRONT = 5

        @JvmStatic
        fun getInstance(): LauncherApplication? = instance

        @JvmStatic
        fun getHandler(): Handler? = sHandler
    }
}
