package com.hsae.d531mc.launcher.service
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.ui.air.common.Util
import com.hsae.d531mc.launcher.core.contract.AutoCoreStartListener
import com.hsae.d531mc.launcher.core.contract.BtPhoneCallListener
import com.hsae.d531mc.launcher.core.contract.CameraViewListener
import com.hsae.d531mc.launcher.core.contract.GearStatusListener
import com.hsae.d531mc.launcher.core.contract.HomeViewChangedListener
import com.hsae.d531mc.launcher.core.contract.MapAutoStateListener
import com.hsae.d531mc.launcher.core.contract.PowerOffStateListener
import com.hsae.d531mc.launcher.core.contract.RenderingViewChangedListener
import com.hsae.d531mc.launcher.core.contract.LauncherServiceBridge
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.RemoteException
import android.os.ServiceManager
import android.os.SystemProperties
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import com.baidu.mapauto.IRemoteRenderCallback
import com.baidu.mapauto.IRemoteRenderInterface
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter

import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.ThemeSwitch
import com.hsae.d531mc.launcher.ui.theme.utils.ThemeHomeMetrics
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
class LauncherService : Service(), LauncherServiceBridge {
    private var irInterface: IRemoteRenderInterface? = null
    private var mHandlerRendering: Handler? = null
    private var mHandlerThread: HandlerThread? = null
    private var mMapWidgetControlBinder: MapWidgetControl? = null
    private var mRenderingListener: RenderingViewChangedListener? = null
    private var mSurfaceObject: SurfaceObject? = null
    private var mSurfaceView: SurfaceView? = null
    private var mViewMapLogo: ImageView? = null
    private var mViewParams: WindowManager.LayoutParams? = null
    private var mWindowManager: WindowManager? = null
    private var mbAlreadyAddWindow: Boolean = false
    private var mbAlreadyBindMap: Boolean = false
    // 百度地图未安装时 bind 失败计数与放弃标记（绑定成功后重置）
    private var miBindFailCount: Int = 0
    private var mbBindGaveUp: Boolean = false
    // 百度地图未绑定成功期间收到的添加悬浮窗请求，绑定时补加
    private var mbWindowPending: Boolean = false
    private var mbAlreadyRendering: Boolean = false
    private var mbAlreadyShowing: Boolean = false
    private var mbBtPhoneCalling: Boolean = false
    private var mbChildRendering: Boolean = false
    private var mbChildShotCut: Boolean = false
    private var mbFirstFrame: Boolean = false
    private var mbIsHomeFocus: Boolean = false
    private var mbIsLostFocus: Boolean = false
    private var mbMapAutoStarted: Boolean = false
    private var mbMapLast: Bitmap? = null
    private var mbMapRemoteDeath: Boolean = false
    private var mbPowerStatus: Boolean = false
    private var mbPressMap: Boolean = false
    private var mbResumeEvent: Boolean = false
    private var mbSVMControl: Boolean = false
    private var mbSVMMapShowing: Boolean = false
    private var mbStartMap: Boolean = false
    private var mbStartMapAbnormal: Boolean = false
    private var mbStartMapTimeOut: Boolean = false
    private var mbSvAlreadyCreate: Boolean = false
    private var mbSvmAlreadyShowing: Boolean = false
    private var mflRoot: FrameLayout? = null
    private var miSendNum: Int = 0
    private var miWidgetControl: Int = 0
    private var startActivityHelper: StartActivityHelper? = null

    private val TAG = "LauncherService"

    private val mCameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(z: Boolean) {
            LogUtils.i(TAG, "onCameraViewChanged -> showing:$z")
            applyMapHeightToService(GridColumnsManager.getColumns(applicationContext))
        }
    }
    private val MSG_RENDERING_START = 10
    private val MSG_RENDERING_STOP = 11
    private val MSG_RENDERING_CONTROL = 12
    private val MSG_RENDERING_RESTART = 15
    private val MSG_RENDERING_SURFACE_CREATE = 16
    private val MSG_RENDERING_SURFACE_CHANGED = 17
    private val MSG_RENDERING_SHOT_CUT = 18
    private val MSG_RENDERING_IS_TAG_VALID = 19
    private val MSG_RENDERING_TOUCH_EVENT = 20
    private val MSG_MAIN_THREAD_RENDERING_CHANGED = 10
    private val MSG_MAIN_THREAD_RENDERING_RESET = 11
    private val MSG_MAIN_THREAD_SURFACE_CONTROL = 12
    private val MSG_MAIN_THREAD_SHOT_CUT = 13
    private val MSG_MAIN_THREAD_START_MAP_ABNORMAL = 14
    private val MSG_MAIN_THREAD_START_MAP_APP = 15
    private var mbSvNeedStart = true
    private var mbFirstStart = true
    private var MAPAUTO_SERVICE_ACTION = "com.baidu.mapauto.common.remoterender.RemoteRenderService"
    private var MAPAOTO_SERVICE_PACKAGE_NAME = "com.baidu.mapauto"
    private var MAPAUDTO_INTERFACE_TAG = "su2_ss"

    private val mHandlerCallback: Handler.Callback = object : Handler.Callback {
        override fun handleMessage(msg: Message): Boolean {
            when (msg.what) {
                10 -> {
                    LogUtils.i(TAG, "Main handle rendering changed! -> Return:" + (msg.arg2 == 1) + ",mbFirstFrame:$mbFirstFrame,currentTimeMillis:" + System.currentTimeMillis())
                    if (mHandlerRendering != null) {
                        mHandlerRendering!!.removeMessages(MSG_RENDERING_RESTART)
                    }
                    AppState.app.setRenderingStatus(msg.arg1 == 1)
                    if (msg.arg1 == 1) {
                        mbAlreadyRendering = true
                        if (mHandlerRendering != null && !mbFirstFrame) {
                            mHandlerRendering!!.sendMessageDelayed(mHandlerRendering!!.obtainMessage(MSG_RENDERING_RESTART, mSurfaceObject), 1000L)
                        }
                    } else {
                        mbAlreadyRendering = false
                        mbFirstFrame = false
                    }
                    surfaceViewScale(msg.arg1 == 1)
                    return false
                }
                11 -> {
                    LogUtils.i(TAG, "handleMessage(MSG_MAIN_THREAD_RENDERING_RESET) -> Return:" + (msg.arg2 == 1) + ",currentTimeMillis:" + System.currentTimeMillis() + ",mbFirstFrame:$mbFirstFrame")
                    if (msg.arg1 == 1) {
                        mbAlreadyRendering = true
                        if (mHandlerRendering != null) {
                            mHandlerRendering!!.removeMessages(MSG_RENDERING_RESTART)
                            if (!mbFirstFrame) {
                                LogUtils.d(TAG, "handleMessage(MSG_MAIN_THREAD_RENDERING_RESET) -> Delay 1S restart!")
                                mHandlerRendering!!.sendMessageDelayed(mHandlerRendering!!.obtainMessage(MSG_RENDERING_RESTART, mSurfaceObject), 1000L)
                            } else {
                                LogUtils.d(TAG, "handleMessage(MSG_MAIN_THREAD_RENDERING_RESET) -> Already rendering!")
                            }
                        }
                    } else {
                        mbAlreadyRendering = false
                        mbFirstFrame = false
                    }
                    surfaceViewScale(msg.arg1 == 1)
                    return false
                }
                12 -> {
                    LogUtils.d(TAG, "handleMessage(MSG_MAIN_THREAD_SURFACE_CONTROL) -> Show:" + (msg.arg1 == 1))
                    return false
                }
                AirUtils.VIEW_SHOW_RUNNING -> {
                    if (!mbFirstStart && !mbFirstPressMapWidget && mRenderingListener != null && mbMapLast != null) {
                        LogUtils.d(TAG, "handleMessage(MSG_MAIN_THREAD_SHOT_CUT) -> Rendering stopped!")
                        mRenderingListener!!.onRenderingViewChanged(true, !mbIsLostFocus, mbMapLast!!, false)
                    } else {
                        LogUtils.d(TAG, "handleMessage(MSG_MAIN_THREAD_SHOT_CUT) -> mbFirstStart：$mbFirstStart,mbPowerStatus:$mbFirstPressMapWidget,mbFirstPressMapWidget:$mbPowerStatus,mbBtPhoneCalling:$mbBtPhoneCalling,mbMapLast:" + (mbMapLast != null))
                    }
                    return false
                }
                AirUtils.VIEW_SHOW_PRESS -> {
                    LogUtils.i(TAG, "Main handle -> MSG_MAIN_THREAD_START_MAP_ABNORMAL")
                    mbStartMapAbnormal = true
                    return false
                }
                15 -> {
                    startBaiduMapApp()
                    return false
                }
                else -> return false
            }
        }
    }

    private var mHandler: Handler = Handler(mHandlerCallback)

    private val mRunnableQuitSVM = Runnable {
        AppState.app.quitSvmEvent()
    }

    private val mRunnableSVMControl = Runnable {
        startSVMControl(mbSVMControl)
    }

    private val svmToMapListener: AutomationTest.SvmToMapListener = object : AutomationTest.SvmToMapListener {
        override fun ongetSvmToMap(i: Int) {
            if (irInterface != null) {
                if (i == 1) {
                    LogUtils.i(TAG, "SvmToMapListener() -> BaiduMap currentThread().getId()：" + Thread.currentThread().id + ",SVM In! currentTimeMillis:" + System.currentTimeMillis())
                    if (mHandler != null) {
                        mbSVMControl = true
                        mHandler!!.removeCallbacks(mRunnableSVMControl)
                        mHandler!!.postDelayed(mRunnableSVMControl, 200L)
                        return
                    }
                    return
                }
                if (i == 0) {
                    LogUtils.i(TAG, "SvmToMapListener() -> BaiduMap currentThread().getId()：" + Thread.currentThread().id + ",SVM Out! currentTimeMillis:" + System.currentTimeMillis())
                    if (mHandler != null) {
                        if (mbSVMControl) {
                            mHandler!!.removeCallbacks(mRunnableQuitSVM)
                            mHandler!!.post(mRunnableQuitSVM)
                        }
                        mbSVMControl = false
                        mHandler!!.removeCallbacks(mRunnableSVMControl)
                        mHandler!!.postDelayed(mRunnableSVMControl, 200L)
                        return
                    }
                    return
                }
                LogUtils.i(TAG, "SvmToMapListener() -> ongetSvmToMap!!!!!!!!!!!!!!!!!! i:$i")
            }
        }
    }

    private val CALLSTATUS_INCOMINGCALL = 1
    private val CALLSTATUS_OUTGOINGCALL = 3

    private val mBtPhoneCallListener: BtPhoneCallListener = object : BtPhoneCallListener {
        override fun onBtPhoneCallListener(iStatus: Int) {
        LogUtils.i(TAG, "onBtPhoneCallListener(...) -> iStatus:$iStatus")
        when (iStatus) {
            1, 3 -> {
                mbBtPhoneCalling = true
                if (!mbPowerStatus) {
                    surfaceViewScale(false)
                    LogUtils.d(TAG, "onBtPhoneCallListener(...) -> Phone in coming, Hiding widget view!")
                } else {
                    LogUtils.d(TAG, "onBtPhoneCallListener(...) -> Phone in coming, Keep current status!")
                }
            }
            2, -1 -> {
                mbBtPhoneCalling = false
                if (mbPowerStatus && mbIsHomeFocus) {
                    if (mbAlreadyRendering) {
                        LogUtils.d(TAG, "onBtPhoneCallListener(...) -> Showing widget view!")
                        surfaceViewScale(true)
                    } else {
                        LogUtils.d(TAG, "onBtPhoneCallListener(...) -> Start rendering!")
                        mapControlMainThread(false, true, mSurfaceObject)
                    }
                }
            }
        }
        }
    }

    val STATUSBAR_HEIGHT = 70
    val WIDGET_WIDGTH = 960
    val WIDGET_HEIGHT = 540

    private val mRunnableStartMapTimeOut = Runnable {
        LogUtils.d(TAG, "mRunnableStartMapTimeOut() -> Waiting AutoMap started time out!")
        mbStartMapTimeOut = true
        if (mbFirstShowMap) {
            judgeToStartRendering()
        } else {
            LogUtils.d(TAG, "mRunnableStartMapTimeOut() -> It's not first start!")
        }
        if (mHandler != null) {
            mHandler!!.sendMessageDelayed(mHandler!!.obtainMessage(MSG_MAIN_THREAD_START_MAP_ABNORMAL), 10000L)
        }
    }

    private var mbFirstPressMapWidget = true

    private val mRunnableResetStartMapFlag = Runnable {
        LogUtils.d(TAG, "mRunnableResetStartMapFlag() -> mbFirstPressMapWidget set false!")
        mbFirstPressMapWidget = false
    }

    private val mRunnableJumpMapOk = Runnable {
        if (!mbAlreadyShowing) {
            if (mbFirstPressMapWidget && !mbFirstStart) {
                if (AppState.app.isOnForground(applicationContext, resources.getString(R.string.baidumap_package_name))) {
                    if (mRenderingListener != null && mbMapLast != null) {
                        mRenderingListener!!.onRenderingViewChanged(true, false, mbMapLast!!, false)
                    } else {
                        LogUtils.w(TAG, "mRunnableJumpMapOk() -> mRenderingListener:" + (mRenderingListener != null) + ",mbMapLast:" + (mbMapLast != null))
                    }
                    if (mHandler != null) {
                        mHandler!!.removeCallbacks(mRunnableResetStartMapFlag)
                        mHandler!!.postDelayed(mRunnableResetStartMapFlag, 2500L)
                    }
                } else {
                    LogUtils.d(TAG, "mRunnableJumpMapOk() -> Baidu map is not in the forground!")
                }
            } else {
                LogUtils.d(TAG, "mRunnableJumpMapOk() -> Already stop rendering!")
            }
        } else {
            LogUtils.d(TAG, "mRunnableJumpMapOk() -> Still rendering!")
        }
        if (!mbFirstStart) {
            mbPressMap = false
        }
    }

    private val mSvOnTouchListener = View.OnTouchListener { v, event ->
        LogUtils.d(TAG, "OnTouchListener -> getX:" + event.x + ",getY:" + event.y)
        if (AppState.app.getEnterMapEnable()) {
            if (mbFirstStart) {
            }
            if (event.action == 0 && irInterface != null) {
                try {
                    LogUtils.i(TAG, "OnTouchListener() -> client execute onTouch  Action:" + (if (event != null) event.action else "null"))
                    if (mbStartMapAbnormal) {
                        if (mHandler != null) {
                            mHandler!!.removeMessages(MSG_MAIN_THREAD_START_MAP_APP)
                            mHandler!!.sendMessageDelayed(mHandler!!.obtainMessage(MSG_MAIN_THREAD_START_MAP_APP), 500L)
                        } else {
                            startBaiduMapApp()
                        }
                    } else if (mHandlerRendering != null) {
                        mHandlerRendering!!.obtainMessage(MSG_RENDERING_TOUCH_EVENT, event).sendToTarget()
                    } else {
                        LogUtils.w(TAG, "OnTouchListener -> mHandlerRendering == null!")
                    }
                    AppState.app.pressMapWidget(event)
                    if (startActivityHelper != null) {
                        startActivityHelper!!.judgeShowDriverTalkOsd("OnTouchListener() -> judgeShowDriverTalkOsd(...)!")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            if (event.action == 0) {
                if (mbFirstPressMapWidget && mRenderingListener != null) {
                    if (mbMapLast != null) {
                        mRenderingListener!!.onRenderingViewChanged(true, false, mbMapLast!!, true)
                    } else {
                        LogUtils.w(TAG, "OnTouchListener -> mbMapLast == null! Skip onRenderingViewChanged!")
                    }
                }
                mbPressMap = true
                if (mHandler != null) {
                    mHandler!!.postDelayed(mRunnableJumpMapOk, 200L)
                }
            }
        } else {
            LogUtils.w(TAG, "OnTouchListener -> getEnterMapEnable false -> return!")
        }
        true
    }

    private val mSvCallBack = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
            LogUtils.i(TAG, "mSvCallBack -> surfaceCreated!")
            mbSvAlreadyCreate = true
            mSurfaceObject = SurfaceObject(holder, 0, 0, 0)
            if (mbSvNeedStart && mbAlreadyBindMap) {
                if (mbMapAutoStarted || mbStartMapTimeOut) {
                    if (mbPowerStatus && mbIsHomeFocus) {
                        if (mHandlerRendering != null) {
                            mHandlerRendering!!.obtainMessage(MSG_RENDERING_SURFACE_CREATE, mSurfaceObject).sendToTarget()
                            return
                        }
                        return
                    }
                    LogUtils.d(TAG, "mSvCallBack -> surfaceCreated -> Home page is not showing!")
                }
            }
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            LogUtils.i(TAG, "mSvCallBack -> surfaceChanged -> format:$format,width:$width,height:$height")
            mSurfaceObject = SurfaceObject(holder, format, width, height)
            if (mbAlreadyBindMap && (mbMapAutoStarted || mbStartMapTimeOut)) {
                if (mbPowerStatus && mbIsHomeFocus) {
                    if (mHandlerRendering != null) {
                        mHandlerRendering!!.obtainMessage(MSG_RENDERING_SURFACE_CHANGED, if (mbSvNeedStart) 1 else 0, 0, mSurfaceObject).sendToTarget()
                    }
                } else {
                    LogUtils.d(TAG, "surfaceChanged(...) -> Home page is not showing!")
                }
                if (mbSvNeedStart) {
                    mbSvNeedStart = false
                }
            } else {
                LogUtils.d(TAG, "mSvCallBack -> surfaceChanged -> Not bind map!")
            }
            if (mSurfaceView != null && mSurfaceView!!.rootView != null) {
                LogUtils.d(TAG, "mSvCallBack -> surfaceChanged -> RootView().getWidth():" + mSurfaceView!!.rootView.width + "，RootView().getHeight():" + mSurfaceView!!.rootView.height)
            }
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
            LogUtils.i(TAG, "mSvCallBack -> surfaceDestroyed!")
            if (mbAlreadyRendering) {
                mapControlMainThread(false, false, mSurfaceObject)
            }
            mbSvAlreadyCreate = false
        }
    }

    private val mDeathRecipient: IBinder.DeathRecipient = object : IBinder.DeathRecipient {
        override fun binderDied() {
        LogUtils.w(TAG, "DeathRecipient -> BaiduMap MapAuto service binderDied: ")
        if (mHandler != null) {
            mHandler!!.post(Runnable {
                LogUtils.d(TAG, "DeathRecipient -> BaiduMap stop rendering!")
                mapControlMainThread(false, false, mSurfaceObject)
                if (irInterface != null && irInterface!!.asBinder().isBinderAlive) {
                    try {
                        irInterface!!.unRegisterCallback(MAPAUDTO_INTERFACE_TAG, baiduCallback)
                        irInterface!!.asBinder().unlinkToDeath(this, 0)
                        irInterface = null
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                } else {
                    LogUtils.w(TAG, "DeathRecipient -> irInterface == null!")
                    irInterface = null
                }
                if (mbAlreadyBindMap) {
                    applicationContext.unbindService(mServiceConnection)
                    LogUtils.i(TAG, "DeathRecipient -> unbindService!")
                }
                mbAlreadyBindMap = false
                mbMapAutoStarted = false
                mbFirstFrame = false
                if (mSurfaceView != null) {
                    mSurfaceView!!.visibility = View.INVISIBLE
                    mbSvAlreadyCreate = false
                }
                // 地图死亡，移除悬浮窗避免拦截主页点击
                if (mbAlreadyAddWindow) {
                    addMapWidgetWindow(false, false)
                }
                mbWindowPending = true
            })
            mHandler!!.postDelayed(Runnable {
                if (mSurfaceView != null) {
                    mSurfaceView!!.visibility = View.VISIBLE
                }
                bindMapService()
            }, 2000L)
            SystemProperties.set("debug.baidumap.isstarted", "0")
            LogUtils.d(TAG, " BaiduMap MapAuto service binderDied: end ")
            mbMapRemoteDeath = true
            mbAlreadyBindMap = false
            sendAutoMapStartBroadAgain(1000)
        }
        }
    }

    private val mServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(componentName: ComponentName, iBinder: IBinder) {
            if (iBinder == null) {
                LogUtils.e(TAG, "onServiceConnected(...) -> BaiduMap iBinder == null")
                return
            }
            LogUtils.d(TAG, "onServiceConnected(...) -> BaiduMap iBinder == " + iBinder.toString())
            irInterface = IRemoteRenderInterface.Stub.asInterface(iBinder)
            if (irInterface != null) {
                LogUtils.i(TAG, "onServiceConnected(...) ->  BaiduMap onServiceConnected: MapAuto is connected")
                try {
                    irInterface!!.asBinder().linkToDeath(mDeathRecipient!!, 0)
                    if (mHandlerRendering != null) {
                        mHandlerRendering!!.sendEmptyMessage(MSG_RENDERING_IS_TAG_VALID)
                    } else {
                        LogUtils.w(TAG, "onServiceConnected -> mHandlerRendering == null!")
                    }
                    irInterface!!.registerCallback(MAPAUDTO_INTERFACE_TAG, baiduCallback)
                    SystemProperties.set("debug.baidumap.isstarted", "1")
                    mbAlreadyBindMap = true
                    // 绑定成功，重置 bind 失败计数与放弃标记
                    miBindFailCount = 0
                    mbBindGaveUp = false
                    sendAutoMapStartBroad()
                    judgeToStartRendering()
                    // 百度地图绑定成功后才允许添加地图悬浮窗（无地图时不添加，避免拦截主页点击）
                    if (mbWindowPending && !mbAlreadyAddWindow) {
                        LogUtils.i(TAG, "onServiceConnected(...) -> Map bound, adding pending widget window!")
                        addMapWidgetWindow(true, true)
                    }
                    mbWindowPending = false
                    mbMapRemoteDeath = false
                    if (mHandler != null) {
                        mHandler!!.postDelayed(mRunnableStartMapTimeOut, 3000L)
                        return
                    }
                    return
                } catch (e: Exception) {
                    e.printStackTrace()
                    return
                }
            }
            LogUtils.e(TAG, "onServiceConnected(...) -> BaiduMap irInterface == null!")
        }

        override fun onServiceDisconnected(componentName: ComponentName) {
            LogUtils.d(TAG, " onServiceDisconnected(...) +++")
            mapControlMainThread(false, false, mSurfaceObject)
            mbAlreadyBindMap = false
            // 地图断开连接，移除悬浮窗避免拦截主页点击
            if (mbAlreadyAddWindow) {
                addMapWidgetWindow(false, false)
            }
            mbWindowPending = true
        }
    }

    private val mRunnableBindBaiduMap = object : Runnable {
        override fun run() {
            if (bindMapService()) {
                LogUtils.i(TAG, "RunnableBindBaiduMap -> bindMapService ok!")
            } else if (!mbBindGaveUp && mHandler != null) {
                mHandler!!.postDelayed(this, 3000L)
            } else if (mbBindGaveUp) {
                LogUtils.i(TAG, "RunnableBindBaiduMap -> Map not installed, gave up! Stop retry.")
            }
        }
    }

    private var mbFirstShowMap = true

    var baiduCallback: IRemoteRenderCallback = object : IRemoteRenderCallback.Stub() {
        @Throws(RemoteException::class)
        override fun onFirstFrameReady(tag: String) {
            if (MAPAUDTO_INTERFACE_TAG == tag) {
                if (mHandler != null) {
                    mHandler!!.removeCallbacks(mRunnableStartMapTimeOut)
                }
                if (mHandler != null) {
                    mHandler!!.post(Runnable {
                        LogUtils.d(TAG, "onFirstFrameReady(...) -> Main thread!")
                        if (mHandlerRendering != null) {
                            mHandlerRendering!!.removeMessages(MSG_RENDERING_RESTART)
                            mHandler!!.removeMessages(MSG_MAIN_THREAD_START_MAP_APP)
                        }
                        AppState.app.setMapFirstFrame()
                        mbFirstFrame = true
                        if (mbStartMapTimeOut || mbStartMapAbnormal) {
                            mbStartMapTimeOut = false
                            mbStartMapAbnormal = false
                        }
                        if (mbFirstStart) {
                            mbFirstStart = false
                            if (AppState.app.isOnForground(applicationContext, resources.getString(R.string.baidumap_package_name))) {
                                LogUtils.d(TAG, "onFirstFrameReady() -> Baidu map in the front!")
                                mbFirstPressMapWidget = false
                            }
                            if (mRenderingListener != null && mbMapLast != null) {
                                mRenderingListener!!.onRenderingViewChanged(true, false, mbMapLast!!, false)
                            } else {
                                LogUtils.w(TAG, "onFirstFrameReady() -> mRenderingListener:" + (mRenderingListener != null) + ",mbMapLast:" + (mbMapLast != null))
                            }
                            LogUtils.d(TAG, "onFirstFrameReady() -> First start finished!")
                        }
                        if (mbIsLostFocus && mbIsHomeFocus && !mbSvmAlreadyShowing) {
                            mbIsLostFocus = false
                            LogUtils.d(TAG, "onFirstFrameReady() -> Shot cut!")
                            mHandlerRendering!!.removeMessages(MSG_RENDERING_SHOT_CUT)
                            mHandlerRendering!!.sendMessageDelayed(mHandlerRendering!!.obtainMessage(MSG_RENDERING_SHOT_CUT, 0, 0), 500L)
                        }
                    })
                }
                LogUtils.i(TAG, "onFirstFrameReady(...) -> BaiduMap current view FirstFrame! Thread.getId():" + Thread.currentThread().id + ",TimeMillis:" + System.currentTimeMillis())
                return
            }
            LogUtils.i(TAG, "onFirstFrameReady(...) -> BaiduMap svm view FirstFrame!!!!!!!!!!! tag:$tag")
        }

        @Throws(RemoteException::class)
        override fun onNavitStateChange(isStart: Boolean) {}
    }

    private val mPowerOffStateListener: PowerOffStateListener = object : PowerOffStateListener {
        override fun onPowerOffStateChanged(bPowerOn: Boolean) {
            LogUtils.i(TAG, "onPowerOffStateChanged() -> bPowerOn:$bPowerOn")
            if (bPowerOn) {
                if (mHandler != null) {
                    mHandler!!.post(Runnable {
                        mbPowerStatus = true
                        if (mbPowerStatus && mbIsHomeFocus) {
                            if (mbAlreadyRendering) {
                                if (!mbBtPhoneCalling) {
                                    LogUtils.d(TAG, "PowerOffStateListener() -> onPowerOn() -> Showing widget view!")
                                    surfaceViewScale(true)
                                    return@Runnable
                                }
                                LogUtils.d(TAG, "PowerOffStateListener(...) -> Phone in coming, Hiding widget view!")
                                surfaceViewScale(false)
                                return@Runnable
                            }
                            LogUtils.d(TAG, "PowerOffStateListener() -> onPowerOn() -> Start rendering!")
                            mapControlMainThread(false, true, mSurfaceObject)
                            return@Runnable
                        }
                        LogUtils.d(TAG, "PowerOffStateListener() -> onPowerOn() -> mbIsHomeFocus == false!")
                    })
                }
            } else if (mHandler != null) {
                mHandler!!.post(Runnable {
                    mapControlMainThread(false, false, mSurfaceObject)
                    mbPowerStatus = false
                    LogUtils.d(TAG, "PowerStatusListener(...) -> Hiding widget view!")
                })
            }
        }
    }



    private fun startSVMControl(bStart: Boolean) {
        LogUtils.i(TAG, "startSVMControl() -> bStart:$bStart")
        if (bStart) {
            svmShowing()
        } else {
            svmStopping()
        }
    }

    private fun svmStopping() {
        mbSvmAlreadyShowing = false
        if (mbPowerStatus && mbIsHomeFocus) {
            LogUtils.d(TAG, "svmStopping() -> SVM Out! remoteRenderingControl(true)! ")
            mapControlMainThread(true, true, mSurfaceObject)
        } else if (!AppState.app.isHomeShowing()) {
            LogUtils.d(TAG, "svmStopping() -> SVM Out! remoteRenderingControl(false)! ")
            mapControlMainThread(true, false, mSurfaceObject)
        } else {
            LogUtils.d(TAG, "svmStopping() -> SVM Out! Home page is resume state! ")
        }
    }

    private fun svmShowing() {
        mbSvmAlreadyShowing = true
        if (mbSVMMapShowing) {
            LogUtils.d(TAG, "svmShowing() -> SVM In! remoteRenderingControl(true)! ")
            mapControlMainThread(true, true, mSurfaceObject)
        } else {
            LogUtils.d(TAG, "svmShowing() -> SVM In! remoteRenderingControl(false)! ")
            mapControlMainThread(true, false, mSurfaceObject)
        }
    }

    override fun onCreate() {
        super.onCreate()
        mMapWidgetControlBinder = MapWidgetControl()
        addServiceManager()
        mHandlerThread = HandlerThread("RenderingThread")
        mHandlerThread!!.start()
        mHandlerThread!!.setPriority(10)
        mHandlerRendering = object : Handler(mHandlerThread!!.looper) {
            override fun handleMessage(msg: Message) {
                var bRet = false
                when (msg.what) {
                    MSG_RENDERING_START -> {
                        LogUtils.d(TAG, "handleMessage(MSG_RENDERING_START) -> BaiduMap Rendering Start!")
                        if (!mbChildRendering) {
                            var bRet2 = surfaceCreateChildThread(msg.obj as? SurfaceObject)
                            if (bRet2) {
                                bRet2 = surfaceChangedChildThread(msg.obj as? SurfaceObject)
                            }
                            if (!bRet2) {
                                surfaceDestroyChildThread(msg.obj as? SurfaceObject, msg.arg2 == 1)
                                LogUtils.d(TAG, "handleMessage(MSG_RENDERING_START) -> BaiduMap Start rendering error!")
                            } else {
                                LogUtils.d(TAG, "handleMessage(MSG_RENDERING_START) -> BaiduMap Rendering start ok!")
                                mbChildRendering = true
                            }
                            if (mHandler != null) {
                                mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_CHANGED)
                                mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_CHANGED, 1, if (bRet2) 1 else 0).sendToTarget()
                            }
                        } else {
                            LogUtils.d(TAG, "handleMessage(MSG_RENDERING_START) -> BaiduMap Already rendering!")
                        }
                    }
                    MSG_RENDERING_STOP -> {
                        LogUtils.d(TAG, "handleMessage(MSG_RENDERING_STOP) -> BaiduMap Rendering Stop!")
                        if (mbChildRendering) {
                            val bRet3 = surfaceDestroyChildThread(msg.obj as? SurfaceObject, msg.arg2 == 1)
                            mbChildRendering = false
                            if (bRet3) {
                                LogUtils.d(TAG, "handleMessage(MSG_RENDERING_STOP) -> BaiduMap Rendering stop ok!")
                            }
                            if (mHandler != null) {
                                mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_CHANGED)
                                mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_CHANGED, 0, if (bRet3) 1 else 0).sendToTarget()
                            }
                        } else {
                            LogUtils.d(TAG, "handleMessage(MSG_RENDERING_STOP) -> BaiduMap Rendering already stop!")
                        }
                    }
                    MSG_RENDERING_CONTROL -> {
                        LogUtils.d(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Rendering control : " + (msg.arg1 == 1) + ",currentTimeMillis:" + System.currentTimeMillis())
                        if (msg.arg1 == 1) {
                            if (!mbChildRendering) {
                                mbChildRendering = true
                                mbChildShotCut = false
                                var bRet4 = surfaceCreateChildThread(msg.obj as? SurfaceObject)
                                if (bRet4) {
                                    bRet4 = surfaceChangedChildThread(msg.obj as? SurfaceObject)
                                }
                                if (!bRet4) {
                                    surfaceDestroyChildThread(msg.obj as? SurfaceObject, true)
                                    LogUtils.d(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Start rendering error!")
                                } else {
                                    LogUtils.d(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Rendering start ok!")
                                }
                                if (mHandler != null) {
                                    mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_CHANGED)
                                    mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_CHANGED, 1, if (bRet4) 1 else 0).sendToTarget()
                                }
                            } else {
                                LogUtils.i(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Already rendering!")
                            }
                        } else if (mbChildRendering) {
                            val bRet5 = surfaceDestroyChildThread(msg.obj as? SurfaceObject, msg.arg2 == 1)
                            mbChildRendering = false
                            if (bRet5) {
                                LogUtils.d(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Rendering stop ok!")
                            }
                            if (mHandler != null) {
                                mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_CHANGED)
                                mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_CHANGED, 0, if (bRet5) 1 else 0).sendToTarget()
                            }
                        } else {
                            LogUtils.i(TAG, "handleMessage(MSG_RENDERING_CONTROL) -> BaiduMap Rendering already stop!")
                        }
                    }
                    MSG_RENDERING_RESTART -> {
                        LogUtils.d(TAG, "handleMessage(MSG_RENDERING_RESTART)!")
                        if (mbChildRendering) {
                            bRet = surfaceDestroyChildThread(msg.obj as? SurfaceObject, true)
                        }
                        if (!mbChildRendering || (mbChildRendering && bRet)) {
                            bRet = surfaceCreateChildThread(msg.obj as? SurfaceObject)
                        }
                        if (bRet) {
                            bRet = surfaceChangedChildThread(msg.obj as? SurfaceObject)
                        }
                        if (bRet) {
                            LogUtils.d(TAG, "handleMessage(MSG_RENDERING_RESTART) -> Reset rendering ok!")
                            mbChildRendering = true
                        } else {
                            LogUtils.e(TAG, "handleMessage(MSG_RENDERING_RESTART) -> Reset rendering error!")
                            surfaceDestroyChildThread(msg.obj as? SurfaceObject, true)
                            mbChildRendering = false
                        }
                        if (mHandler != null) {
                            mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_RESET)
                            mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_RESET, if (bRet) 1 else 0, if (bRet) 1 else 0).sendToTarget()
                        }
                    }
                    MSG_RENDERING_SURFACE_CREATE -> {
                        mbChildRendering = true
                        val bRet6 = surfaceCreateChildThread(msg.obj as? SurfaceObject)
                        LogUtils.d(TAG, "handleMessage(MSG_RENDERING_SURFACE_CREATE) -> Rendering create:$bRet6,currentTimeMillis:" + System.currentTimeMillis())
                    }
                    MSG_RENDERING_SURFACE_CHANGED -> {
                        if (mbChildRendering || msg.arg1 == 1) {
                            val bRet7 = surfaceChangedChildThread(msg.obj as? SurfaceObject)
                            if (mHandler != null) {
                                mHandler!!.removeMessages(MSG_MAIN_THREAD_RENDERING_CHANGED)
                                mHandler!!.obtainMessage(MSG_MAIN_THREAD_RENDERING_CHANGED, 1, if (bRet7) 1 else 0).sendToTarget()
                            }
                            mbChildRendering = true
                            LogUtils.d(TAG, "handleMessage(MSG_RENDERING_SURFACE_CHANGED) -> Rendering changed:$bRet7,currentTimeMillis:" + System.currentTimeMillis())
                        } else {
                            LogUtils.d(TAG, "handleMessage(MSG_RENDERING_SURFACE_CHANGED) -> Rendering not start! mbSvNeedStart:" + msg.arg1)
                        }
                    }
                    MSG_RENDERING_SHOT_CUT -> {
                        if (!mbChildShotCut) {
                            val shotCut = getScreenBitMap()
                            if (shotCut == null) {
                                LogUtils.w(TAG, "handleMessage(MSG_RENDERING_SHOT_CUT) -> BaiduMap shot cut == null! Keep last bitmap:" + (mbMapLast != null))
                            } else {
                                mbMapLast = shotCut
                                if (msg.arg1 == 1) {
                                    mbChildShotCut = true
                                }
                                LogUtils.d(TAG, "handleMessage(MSG_RENDERING_SHOT_CUT) -> getByteCount():" + mbMapLast!!.byteCount)
                            }
                            if (mHandler != null) {
                                mHandler!!.removeMessages(MSG_MAIN_THREAD_SHOT_CUT)
                                mHandler!!.obtainMessage(MSG_MAIN_THREAD_SHOT_CUT, 1, if (mbMapLast != null) 1 else 0).sendToTarget()
                            }
                        } else {
                            LogUtils.w(TAG, "handleMessage(MSG_RENDERING_SHOT_CUT) -> Already shot cut!")
                        }
                    }
                    MSG_RENDERING_IS_TAG_VALID -> {
                        LogUtils.d(TAG, "handleMessage -> MSG_RENDERING_IS_TAG_VALID!")
                        if (irInterface != null) {
                            try {
                                LogUtils.i(TAG, "handleMessage -> MSG_RENDERING_IS_TAG_VALID:" + irInterface!!.isTagValid(MAPAUDTO_INTERFACE_TAG))
                            } catch (e: RemoteException) {
                                e.printStackTrace()
                                return
                            }
                        } else {
                            LogUtils.w(TAG, "handleMessage -> MSG_RENDERING_IS_TAG_VALID irInterface == null!")
                        }
                    }
                    MSG_RENDERING_TOUCH_EVENT -> {
                        LogUtils.d(TAG, "handleMessage -> MSG_RENDERING_TOUCH_EVENT!")
                        if (irInterface != null) {
                            try {
                                LogUtils.i(TAG, "handleMessage -> client execute onTouch +++")
                                irInterface!!.onTouchEvent(MAPAUDTO_INTERFACE_TAG, msg.obj as MotionEvent)
                                LogUtils.i(TAG, "handleMessage -> client execute onTouch ---")
                            } catch (e2: RemoteException) {
                                e2.printStackTrace()
                                return
                            }
                        } else {
                            LogUtils.w(TAG, "handleMessage -> MSG_RENDERING_TOUCH_EVENT irInterface == null!")
                        }
                    }
                }
            }
        }
        startActivityHelper = StartActivityHelper(applicationContext)
        AutomationTest.getInstance().unregisterSvmToMapListener(svmToMapListener)
        AutomationTest.getInstance().registerSvmToMapListener(svmToMapListener)
        AppState.app.setAutoCoreStartListener(object : AutoCoreStartListener {
            override fun onAutoCoreStartListener(bStart: Boolean) {
                LogUtils.d(TAG, "onAutoCoreStartListener(...) -> bStart:$bStart")
                if (bStart) {
                    AutomationTest.getInstance().unregisterSvmToMapListener(svmToMapListener)
                    AutomationTest.getInstance().registerSvmToMapListener(svmToMapListener)
                }
            }
        })
        mbMapAutoStarted = AppState.app.getMapAutoStarted()
        AppState.app.setMapAutoStateListener(object : MapAutoStateListener {
            override fun onMapAutoStateChanged(bStart: Boolean) {
                LogUtils.d(TAG, "onMapAutoStateChanged(...):$bStart")
                mbMapAutoStarted = bStart
                try {
                    if (irInterface != null) {
                        irInterface!!.registerCallback(MAPAUDTO_INTERFACE_TAG, baiduCallback)
                        AutomationTest.getInstance().unregisterSvmToMapListener(svmToMapListener)
                        AutomationTest.getInstance().registerSvmToMapListener(svmToMapListener)
                    }
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                judgeToStartRendering()
            }
        })
        if (LauncherUtils.isHighConfigurationCar()) {
            mRunnableBindBaiduMap.run()
        }
        AppState.app.setLauncherService(this)
        AppState.app.setCameraViewListener(mCameraViewListener)
        AppState.app.setHomeViewChangedListener(object : HomeViewChangedListener {
            override fun onHomeViewChanged(bShow: Boolean) {
                LogUtils.d(TAG, "HomeViewChangedListener() -> onHomeViewChanged($bShow)!")
                if (bShow) {
                    mbResumeEvent = true
                    applyMapHeightToService(GridColumnsManager.getColumns(applicationContext))
                    mapControlMainThread(false, true, mSurfaceObject)
                } else {
                    mbSvNeedStart = false
                }
            }

            override fun onHomeViewFocusChanged(bFocus: Boolean) {
                LogUtils.d(TAG, "HomeViewChangedListener() -> onHomeViewFocusChanged($bFocus)!")
                mbIsHomeFocus = bFocus
                if (bFocus) {
                    if (!mbAlreadyRendering) {
                        mapControlMainThread(false, true, mSurfaceObject)
                    } else {
                        surfaceViewScale(true)
                    }
                }
            }

            override fun onHomeViewPaused() {
                if (mbIsHomeFocus && !mbSvmAlreadyShowing) {
                    LogUtils.d(TAG, "HomeViewChangedListener() -> onHomeViewPaused() -> Shot cut!")
                    mHandlerRendering!!.removeMessages(MSG_RENDERING_SHOT_CUT)
                    mHandlerRendering!!.obtainMessage(MSG_RENDERING_SHOT_CUT, 1, 0).sendToTarget()
                } else {
                    LogUtils.d(TAG, "HomeViewChangedListener() -> It's lost focus!")
                    mbIsLostFocus = true
                }
            }
        })
        AppState.app.setBtPhoneCallListener(mBtPhoneCallListener)
        AppState.app.setGearStatusListener(object : GearStatusListener {
            override fun onGearStatusChanged(iGear: Int) {
                LogUtils.i(TAG, "onGearStatusChanged($iGear)!")
                if (iGear == 7) {
                    svmShowing()
                } else {
                    svmStopping()
                }
            }
        })
        AppState.app.registerPowerOffStateListener(mPowerOffStateListener)
        mbMapLast = BitmapFactory.decodeResource(resources, R.drawable.map_starting)
        mbPowerStatus = true
        mbFirstStart = true
    }

    private fun judgeToStartRendering() {
        if (mbSvNeedStart) {
            if (mbAlreadyBindMap) {
                if (mbMapAutoStarted || mbStartMapTimeOut) {
                    if ((mbFirstShowMap && AppState.app.isHomeShowing()) || (mbPowerStatus && mbIsHomeFocus)) {
                        mapControlMainThread(false, true, mSurfaceObject)
                        if (mbFirstShowMap) {
                            mbFirstShowMap = false
                            return
                        }
                        return
                    }
                    LogUtils.d(TAG, "judgeToStartRendering() -> isHomeShowing() == false!")
                    return
                }
                LogUtils.d(TAG, "judgeToStartRendering() -> mbMapAutoStarted == false!")
                return
            }
            reBindBaiduMap()
            return
        }
        LogUtils.d(TAG, "judgeToStartRendering() -> mbSvNeedStart == false!")
    }

    private fun reBindBaiduMap() {
        if (!mbAlreadyBindMap) {
            bindMapService()
            LogUtils.i(TAG, "reBindBaiduMap -> ")
        } else {
            LogUtils.i(TAG, "reBindBaiduMap -> Already bind map!")
        }
    }

    private fun judgeToStopRendering(): Boolean {
        return false
    }

    private fun sendAutoMapStartBroadAgain(delaytime: Int) {
        if (!LauncherUtils.isAppAlive(applicationContext, "com.baidu.mapauto")) {
            val sendRuanable: Runnable = object : Runnable {
                override fun run() {
                    if (LauncherUtils.isAppAlive(applicationContext, "com.baidu.mapauto")) {
                        LogUtils.i(TAG, "sendAutoMapStartBroadAgain(...) -> BaiduMap delay Send!!!!!!!")
                        sendAutoMapStartBroad()
                        return
                    }
                    miSendNum++
                    mHandler!!.removeCallbacks(this)
                    if (miSendNum < 25) {
                        mHandler!!.postDelayed(this, delaytime.toLong())
                    }
                }
            }
            mHandler!!.postDelayed(sendRuanable, delaytime.toLong())
        } else {
            LogUtils.d(TAG, "sendAutoMapStartBroadAgain(...) -> isAppAlive(com.baidu.mapauto) == true!")
        }
    }

    private fun sendAutoMapStartBroad() {
        LogUtils.i(TAG, "sendAutoMapStickyStartBroad()")
        val autoMapIntent = Intent("com.hsae.intent.action.launcher_startup")
        applicationContext.sendStickyBroadcast(autoMapIntent)
    }

    fun addServiceManager(): Boolean {
        return try {
            LogUtils.d(TAG, "addServiceManager() -> addService(map_widget)!")
            // ServiceManager 已由 framework-patch.jar 提供编译桩，直接引用
            ServiceManager.addService("com.hsae.auto.IBINDER_MAP_MANAGER", mMapWidgetControlBinder!!)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            LogUtils.w(TAG, "onStartCommand(...) -> intent == null!")
            return super.onStartCommand(intent, flags, startId)
        }
        val iControlCMD = intent.getIntExtra(Util.MAP_WIDGET_CONRTOL, 0)
        if (miWidgetControl != iControlCMD) {
            LogUtils.i(TAG, "onStartCommand() -> miWidgetControl:$miWidgetControl,iControlCMD:$iControlCMD,Thread().getId()：" + Thread.currentThread().id)
            when (iControlCMD) {
                -1 -> {
                    if (mbAlreadyAddWindow) {
                        miWidgetControl = iControlCMD
                        mapControlMainThread(false, false, mSurfaceObject)
                    }
                }
                1 -> {
                    miWidgetControl = iControlCMD
                    if (mbAlreadyAddWindow) {
                        mapControlMainThread(false, true, mSurfaceObject)
                    } else if (mbAlreadyBindMap) {
                        addMapWidgetWindow(true, true)
                    } else {
                        // 百度地图未绑定成功，悬浮窗挂起待绑定后再添加
                        mbWindowPending = true
                        LogUtils.i(TAG, "onStartCommand(...) -> Map not bound, widget window pending!")
                    }
                }
            }
        } else {
            LogUtils.d(TAG, "onStartCommand() -> miWidgetControl == iControlCMD ：$iControlCMD,Thread().getId()：" + Thread.currentThread().id)
        }
        val iControlCMD2 = intent.getIntExtra(Util.MAP_REVER_CONTROL, 0)
        if (iControlCMD2 == -1) {
            LogUtils.i(TAG, "onStartCommand() -> mbSVMMapShowing = false!")
            mbSVMMapShowing = false
        } else if (iControlCMD2 == 1) {
            LogUtils.i(TAG, "onStartCommand() -> mbSVMMapShowing = true!")
            mbSVMMapShowing = true
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun initParams(iOffSet: Int): WindowManager.LayoutParams {
        if (mViewParams == null) {
            mViewParams = WindowManager.LayoutParams()
        }
        mViewParams!!.format = 1
        mViewParams!!.flags = 8389416
        mViewParams!!.width = -1
        mViewParams!!.height = GridColumnsManager.mapHeight(GridColumnsManager.getColumns(applicationContext))
        mViewParams!!.gravity = 51
        mViewParams!!.y = iOffSet
        mViewParams!!.type = 2002
        mViewParams!!.setTitle("LauncherService")
        return mViewParams!!
    }

    /**
     * 同步地图悬浮窗、SurfaceView 与 logo 遮罩尺寸。
     * 新主题摄像头显示时覆盖悬浮区域至全部菜单栏底边，其余恢复地图高度。
     */
    private fun applyMapHeightToService(columns: Int) {
        if (mViewParams == null) {
            initParams(ThemeHomeMetrics.STATUS_BAR_HEIGHT)
        }
        val isCamera = ThemeSwitch.isEnabled(applicationContext) && AppState.app.isCameraViewShowing()
        val safeColumns = if (columns > 0) columns else GridColumnsManager.getColumns(applicationContext)
        val height = if (isCamera) {
            ThemeHomeMetrics.CAMERA_WINDOW_HEIGHT
        } else {
            GridColumnsManager.mapHeight(safeColumns)
        }
        val y = if (isCamera) ThemeHomeMetrics.CAMERA_WINDOW_TOP else ThemeHomeMetrics.STATUS_BAR_HEIGHT
        mViewParams!!.x = ThemeHomeMetrics.CAMERA_WINDOW_X
        mViewParams!!.y = y
        mViewParams!!.width = -1
        mViewParams!!.height = height
        if (mbAlreadyAddWindow && mWindowManager != null && mflRoot != null) {
            mWindowManager!!.updateViewLayout(mflRoot, mViewParams)
        }
        if (mSurfaceView != null) {
            mSurfaceView!!.layoutParams.height = height
            mSurfaceView!!.requestLayout()
        }
        if (mViewMapLogo != null) {
            mViewMapLogo!!.layoutParams.height = height
            mViewMapLogo!!.requestLayout()
        }
        LogUtils.i(TAG, "applyMapHeightToService -> camera:$isCamera, y:$y, height:$height")
    }

    /**
     * 临时禁用/恢复地图悬浮窗触摸（弹窗模态期间使用）。
     * 仅增删 FLAG_NOT_TOUCHABLE(0x10) 并 updateViewLayout，不触碰 Surface 显隐/重建链路。
     */
    override fun setMapWindowTouchable(enable: Boolean) {
        if (mViewParams == null) {
            LogUtils.w(TAG, "setMapWindowTouchable(...) -> mViewParams == null!")
            return
        }
        val newFlags = if (enable) {
            mViewParams!!.flags and 0x10.inv()
        } else {
            mViewParams!!.flags or 0x10
        }
        if (newFlags == mViewParams!!.flags) {
            LogUtils.d(TAG, "setMapWindowTouchable(...) -> flags unchanged! enable:$enable")
            return
        }
        mViewParams!!.flags = newFlags
        LogUtils.i(TAG, "setMapWindowTouchable(...) -> enable:$enable,flags:$newFlags")
        if (mbAlreadyAddWindow && mWindowManager != null && mflRoot != null) {
            mWindowManager!!.updateViewLayout(mflRoot, mViewParams)
        }
    }

    private fun addMapWidgetWindow(bAdd: Boolean, bShow: Boolean) {
        if (bAdd && mbAlreadyAddWindow) {
            LogUtils.w(TAG, "addMapWidgetWindow(...) -> Already added window! Skip add.")
            return
        }
        if (!bAdd && !mbAlreadyAddWindow) {
            LogUtils.w(TAG, "addMapWidgetWindow(...) -> Window not added! Skip remove.")
            return
        }
        if (mWindowManager == null) {
            mWindowManager = applicationContext.getSystemService("window") as WindowManager
        }
        if (mViewParams == null) {
            initParams(70)
        }
        if (mflRoot == null) {
            mflRoot = View.inflate(applicationContext, R.layout.home_map_widget, null) as FrameLayout
            mSurfaceView = mflRoot!!.findViewById(R.id.sv_map_widget) as SurfaceView
            mViewMapLogo = mflRoot!!.findViewById(R.id.v_map_logo) as ImageView
            mSurfaceView!!.setOnTouchListener(mSvOnTouchListener)
            mSurfaceView!!.holder.addCallback(mSvCallBack)
            if (AppState.mDayNightMode == 0) {
                dayNightModeChanged(AppState.mDayNightMode, resources.getDrawable(R.drawable.map_starting))
            } else {
                dayNightModeChanged(AppState.mDayNightMode, resources.getDrawable(R.drawable.map_night_starting))
            }
            applyMapHeightToService(GridColumnsManager.getColumns(applicationContext))
        }
        if (bAdd) {
            mflRoot!!.visibility = View.VISIBLE
            mWindowManager!!.addView(mflRoot, mViewParams)
            mbAlreadyAddWindow = true
            mbAlreadyShowing = true
            if (bShow) {
                mapControlMainThread(false, true, mSurfaceObject)
                return
            }
            return
        }
        if (!bShow && mbAlreadyAddWindow) {
            mapControlMainThread(false, false, mSurfaceObject)
        }
        mWindowManager!!.removeViewImmediate(mflRoot)
        mbAlreadyAddWindow = false
    }

    private fun surfaceViewScale(bShow: Boolean) {
        if (bShow) {
            if (mbAlreadyAddWindow) {
                if (!mbAlreadyShowing && mbPowerStatus && (mbResumeEvent || mbIsHomeFocus)) {
                    mbAlreadyShowing = true
                    mbResumeEvent = false
                    mflRoot!!.visibility = View.VISIBLE
                    mbSvNeedStart = true
                    LogUtils.i(TAG, "surfaceViewScale(...) -> Framework control showing!")
                    LogUtils.d(TAG, "surfaceViewScale(...) -> showing!")
                    return
                }
                if (!mbPowerStatus) {
                    LogUtils.d(TAG, "surfaceViewScale(...) -> It's power off status!")
                    return
                } else if (mbAlreadyShowing) {
                    mflRoot!!.visibility = View.VISIBLE
                    LogUtils.d(TAG, "surfaceViewScale(...) -> Already showing!")
                    return
                } else {
                    LogUtils.d(TAG, "surfaceViewScale(...) -> Launcher lost focus!")
                    return
                }
            }
            return
        }
        if (mbAlreadyAddWindow) {
            mflRoot!!.visibility = View.GONE
            if (mbAlreadyShowing) {
                mbAlreadyShowing = false
                LogUtils.i(TAG, "surfaceViewScale(...) -> Framework control hiding!")
            } else {
                LogUtils.d(TAG, "surfaceViewScale(...) -> Already hiding!")
            }
        }
    }

    override fun mapControl(bShow: Boolean, bIimmediately: Boolean): Boolean {
        if (bIimmediately && mSurfaceView != null) {
            surfaceViewScale(bShow)
        }
        return mapControlMainThread(false, bShow, mSurfaceObject)
    }

    private fun mapControlMainThread(bRemote: Boolean, bShow: Boolean, obj: SurfaceObject?): Boolean {
        LogUtils.i(TAG, "mapControlMainThread(...) -> bShow:$bShow")
        if (!bRemote && !mbSvmAlreadyShowing && mHandler != null) {
            LogUtils.d(TAG, "removeCallbacks(mRunnableSVMControl)!")
            mHandler!!.removeCallbacks(mRunnableSVMControl)
        }
        if (bShow) {
            if (mHandler != null) {
                mHandler!!.obtainMessage(MSG_MAIN_THREAD_SURFACE_CONTROL, 1, 0).sendToTarget()
            }
            if (mbSvAlreadyCreate && mbAlreadyBindMap && (mbMapAutoStarted || mbStartMapTimeOut)) {
                if (!mbSvmAlreadyShowing) {
                    if (mHandlerRendering != null) {
                        mHandlerRendering!!.removeMessages(MSG_RENDERING_CONTROL)
                        mHandlerRendering!!.obtainMessage(MSG_RENDERING_CONTROL, 1, if (bRemote) 1 else 0, obj).sendToTarget()
                        LogUtils.i(TAG, "mapControlMainThread(...) -> Send rendering on!")
                        return true
                    }
                } else {
                    LogUtils.d(TAG, "mapControlMainThread(...) -> It's SVM status!")
                }
            } else {
                LogUtils.d(TAG, "mapControlMainThread(...) -> mbSvAlreadyCreate:$mbSvAlreadyCreate,mbAlreadyBindMap:$mbAlreadyBindMap,mbMapAutoStarted:$mbMapAutoStarted")
                mbSvNeedStart = true
                if (!mbSvAlreadyCreate) {
                    if (mSurfaceView != null) {
                        LogUtils.i(TAG, "mapControlMainThread(...) -> Restart surface view!")
                        surfaceViewScale(true)
                        mSurfaceView!!.visibility = View.GONE
                        mSurfaceView!!.visibility = View.VISIBLE
                    } else if (mbAlreadyBindMap) {
                        addMapWidgetWindow(true, true)
                    } else {
                        mbWindowPending = true
                        LogUtils.i(TAG, "mapControlMainThread(...) -> Map not bound, widget window pending!")
                        reBindBaiduMap()
                    }
                } else if (!mbAlreadyBindMap) {
                    reBindBaiduMap()
                }
                return false
            }
        } else {
            if (mHandler != null) {
                mHandler!!.obtainMessage(MSG_MAIN_THREAD_SURFACE_CONTROL, 0, 0).sendToTarget()
            }
            if (mHandlerRendering != null) {
                mHandlerRendering!!.removeMessages(MSG_RENDERING_CONTROL)
                mHandlerRendering!!.obtainMessage(MSG_RENDERING_CONTROL, 0, if (!mbIsHomeFocus || mbSvmAlreadyShowing) 0 else 1).sendToTarget()
                LogUtils.i(TAG, "mapControlMainThread(...) -> Send rendering off! And remove delay restart!")
                return true
            }
        }
        return false
    }

    private fun startBaiduMapApp(): Boolean {
        LogUtils.i(TAG, "startBaiduMapApp -> mbStartMapTimeOut:$mbStartMapTimeOut,mbStartMapAbnormal:$mbStartMapAbnormal")
        val intent = Intent()
        intent.flags = 270532608
        intent.setClassName(applicationContext.resources.getString(R.string.baidumap_package_name), applicationContext.resources.getString(R.string.baidumap_class_name))
        return LauncherUtils.startActivityAsCurrentUser(applicationContext, intent)
    }

    override fun startBaiduMapShowLogo(bStart: Boolean): Boolean {
        LogUtils.d(TAG, "startBaiduMapShowLogo(...) -> mbFirstStart:$mbFirstStart")
        if (!bStart) {
            return false
        }
        if (!mbFirstPressMapWidget) {
            return true
        }
        if (mRenderingListener != null && mbMapLast != null) {
            mRenderingListener!!.onRenderingViewChanged(true, false, mbMapLast!!, true)
        } else {
            LogUtils.w(TAG, "startBaiduMapShowLogo(...) -> mRenderingListener:" + (mRenderingListener != null) + ",mbMapLast:" + (mbMapLast != null))
        }
        if (mHandler == null) {
            return true
        }
        mHandler!!.postDelayed(mRunnableJumpMapOk, 200L)
        return true
    }

    private fun bindMapService(): Boolean {
        if (mbBindGaveUp) {
            LogUtils.w(TAG, "bindMapService -> Map not installed, gave up after $MAX_BIND_RETRY times! Skip bind.")
            return false
        }
        if (!mbAlreadyBindMap) {
            // 未安装百度地图时不发起 bind，累计 MAX_BIND_RETRY 次后放弃
            val strMapPkg = applicationContext.resources.getString(R.string.baidumap_package_name)
            if (!isAppInstalled(strMapPkg)) {
                miBindFailCount++
                if (miBindFailCount >= MAX_BIND_RETRY) {
                    mbBindGaveUp = true
                }
                LogUtils.w(TAG, "bindMapService -> Baidu map not installed! bindFailCount:$miBindFailCount, gaveUp:$mbBindGaveUp")
                return false
            }
            val intent = Intent()
            intent.action = MAPAUTO_SERVICE_ACTION
            intent.setPackage(MAPAOTO_SERVICE_PACKAGE_NAME)
            intent.putExtra(MAO_KEY, MAO_VALUES)
            val result = applicationContext.bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE)
            LogUtils.i(TAG, "bindMapService()：$result")
            return result
        }
        LogUtils.i(TAG, "bindMapService -> Already bind map!")
        return false
    }

    private fun isAppInstalled(strPkgName: String): Boolean {
        return try {
            applicationContext.packageManager.getPackageInfo(strPkgName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun viewUnbinService() {
        try {
            if (mServiceConnection != null) {
                if (!mbMapRemoteDeath && irInterface != null && irInterface!!.asBinder().isBinderAlive) {
                    irInterface!!.unRegisterCallback(MAPAUDTO_INTERFACE_TAG, baiduCallback)
                    irInterface!!.asBinder().unlinkToDeath(mDeathRecipient!!, 0)
                    irInterface = null
                    LogUtils.i(TAG, "viewUnbinService -> unlinkToDeath")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            LogUtils.e(TAG, "viewUnbinService -> failed")
        } finally {
            LogUtils.i(TAG, "viewUnbinService -> finished -> mbAlreadyBindMap:$mbAlreadyBindMap")
            if (mbAlreadyBindMap) {
                applicationContext.unbindService(mServiceConnection)
            }
            mbAlreadyBindMap = false
            mbMapAutoStarted = false
            mbFirstFrame = false
            if (mSurfaceView != null) {
                mSurfaceView!!.visibility = View.INVISIBLE
                mbSvAlreadyCreate = false
            }
            // 解绑后移除悬浮窗（如有）
            if (mbAlreadyAddWindow) {
                mWindowManager?.removeViewImmediate(mflRoot)
                mbAlreadyAddWindow = false
                mbAlreadyShowing = false
            }
            mbWindowPending = true
        }
    }

    private fun surfaceCreateChildThread(obj: SurfaceObject?): Boolean {
        LogUtils.i(TAG, "surfaceCreateChildThread() -> currentTimeMillis:" + System.currentTimeMillis())
        if (obj != null && obj.surfaceHolder != null && obj.surfaceHolder!!.surface.isValid) {
            try {
                irInterface!!.onSurfaceCreated(MAPAUDTO_INTERFACE_TAG, obj.surfaceHolder!!.surface)
                return true
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
        return false
    }

    private fun surfaceChangedChildThread(obj: SurfaceObject?): Boolean {
        if (obj != null && obj.surfaceHolder != null && obj.surfaceHolder!!.surface.isValid) {
            try {
                if (mSurfaceView != null) {
                    mSurfaceView!!.isDrawingCacheEnabled = false
                }
                if (obj.width > 0 && obj.height > 0) {
                    LogUtils.i(TAG, "surfaceChangedChildThread(" + obj.width + "，" + obj.height + ") -> currentTimeMillis:" + System.currentTimeMillis())
                    irInterface!!.onSurfaceChanged(MAPAUDTO_INTERFACE_TAG, "", obj.format, obj.width, obj.height)
                }
                return true
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
        return false
    }

    private fun surfaceDestroyChildThread(obj: SurfaceObject?, bFocus: Boolean): Boolean {
        LogUtils.i(TAG, "surfaceDestroyChildThread() -> currentTimeMillis:" + System.currentTimeMillis())
        if (irInterface != null) {
            try {
                irInterface!!.onSurfaceDestroyed(MAPAUDTO_INTERFACE_TAG, "")
                if (bFocus && !mbChildShotCut) {
                    mbChildShotCut = true
                    val shotCut = getScreenBitMap()
                    if (shotCut == null) {
                        LogUtils.w(TAG, "surfaceDestroyChildThread() -> BaiduMap shot cut == null! Keep last bitmap:" + (mbMapLast != null))
                    } else {
                        mbMapLast = shotCut
                        LogUtils.d(TAG, "surfaceDestroyChildThread() -> getByteCount():" + mbMapLast!!.byteCount)
                    }
                    if (mHandler != null) {
                        mHandler!!.removeMessages(MSG_MAIN_THREAD_SHOT_CUT)
                        mHandler!!.obtainMessage(MSG_MAIN_THREAD_SHOT_CUT, 1, if (mbMapLast != null) 1 else 0).sendToTarget()
                    }
                } else if (!mbChildShotCut) {
                    LogUtils.w(TAG, "surfaceDestroyChildThread() -> Home page lose focus!")
                } else {
                    LogUtils.w(TAG, "surfaceDestroyChildThread() -> Already shot cut!")
                }
                LogUtils.d(TAG, "surfaceDestroyChildThread() -> BaiduMap Interface onSurfaceDestroyed!currentTimeMillis:" + System.currentTimeMillis())
                return true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return false
    }

    private fun cropBitmap(bitmap: Bitmap, iLeft: Int, iTop: Int, iWidth: Int, iHeight: Int): Bitmap {
        return Bitmap.createBitmap(bitmap, iLeft, iTop, iWidth, iHeight, null as Matrix?, false)
    }

    private fun getScreenBitMap(): Bitmap? {
        return null
    }

    override fun onDestroy() {
        if (mbAlreadyBindMap) {
            viewUnbinService()
        }
        AutomationTest.getInstance().unregisterSvmToMapListener(svmToMapListener)
        AppState.app.removeCameraViewListener(mCameraViewListener)
        AppState.app.unregisterPowerOffStateListener(mPowerOffStateListener)
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestroy()
            startActivityHelper = null
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        return mMapWidgetControlBinder
    }

    private inner class MapWidgetControl : IMapWidgetControl.Stub() {
        @Throws(RemoteException::class)
        override fun startRendering(): Boolean {
            LogUtils.i(TAG, "IMapWidgetControl() -> startRendering()!")
            return mapControlMainThread(true, true, mSurfaceObject)
        }

        @Throws(RemoteException::class)
        override fun stopRendering(): Boolean {
            LogUtils.i(TAG, "IMapWidgetControl() -> stopRendering()!")
            return mapControlMainThread(true, false, mSurfaceObject)
        }

        @Throws(RemoteException::class)
        override fun setSVMShowMap(bShow: Boolean): Boolean {
            LogUtils.i(TAG, "setSVMShowMap($bShow+)!")
            mbSVMMapShowing = bShow
            return true
        }
    }

    private inner class SurfaceObject(@JvmField var surfaceHolder: SurfaceHolder?, var format: Int, var width: Int, var height: Int) {

        fun setSurfaceHolderValue(surfaceHolder: SurfaceHolder?) {
            this.surfaceHolder = surfaceHolder
        }
    }

    override fun setRenderingViewChangedListener(listener: RenderingViewChangedListener?) {
        mRenderingListener = listener
    }

    override fun updateMapHeight(columns: Int) {
        mHandler.post { applyMapHeightToService(columns) }
    }

    override fun dayNightModeChanged(iMode: Int, drawable: Drawable) {
        LogUtils.i(TAG, "dayNightModeChanged -> iMode:$iMode")
        if (mViewMapLogo != null) {
            mViewMapLogo!!.setImageDrawable(drawable)
        } else {
            LogUtils.e(TAG, "dayNightModeChanged -> mViewMapLogo == null")
        }
    }

    companion object {
        const val USING_FRAMEWORK_CONTROL = true
        const val USING_SHOT_CUT = false
        private const val MAX_BIND_RETRY = 10
        private const val MAO_KEY = "name"
        private const val MAO_VALUES = "Launcher"
    }
}
