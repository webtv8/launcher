package com.hsae.d531mc.launcher.ui.air.presenter.impl
import com.hsae.d531mc.launcher.core.air.presenter.AirCleanStatusManager
import com.hsae.d531mc.launcher.ui.air.model.impl.AirConditionModelImpl
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionViewImpl
import com.hsae.d531mc.launcher.ui.air.view.AirConditionerActivity
import com.hsae.d531mc.launcher.ui.air.view.impl.AirStatusCallBackKu
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.core.event.DriverSeatOptionChangedEvent
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.air.view.IAirConditionView
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.adapter.MyGridViewAdapter
import com.hsae.d531mc.launcher.core.utils.NumberUtils
import com.hsae.d531mc.launcher.core.utils.SharePreferencesHelper
import com.hsae.d531mc.launcher.ui.air.common.Util
import com.hsae.d531mc.launcher.core.contract.VehicleProxyStatusListener
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Message
import android.os.RemoteException
import android.os.SystemProperties
import android.support.v4.view.MotionEventCompat
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.air.AirExtensionListener
import com.hsae.autosdk.reverse.Reverse
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.vehicle.Vehicle
import com.hsae.autosdk.vehicle.VehicleExtensionListener
import com.hsae.autosdk.viewmontior.IViewMontiorStatusListener
import com.hsae.autosdk.viewmontior.ViewMontiorProxy
import com.hsae.autosdk.voice.VoiceProxy
import de.greenrobot.event.EventBus

class AirConditionPresenterImpl private constructor() : IAirConditionPresenter {
    private var mAirConditionView: AirConditionViewImpl? = null
    private var mAirConditionViewChangedListener: AirConditionViewChangedListener? = null
    private var mIgnStateChangedListener: IgnStateChangedListener? = null
    private var mIsOpenFrontDefrost: Boolean = false
    private var mWindLevel: Int = 0
    private var mbAirConditionIsOn: Boolean = false
    private var mbAlreadySaveDriverOption: Boolean = false
    private var mbAlreadySaveFrontPassengerOption: Boolean = false
    private var mbBeltStatusDriver: Boolean = false
    private var mbBeltStatusFrontPassenger: Boolean = false
    private var mbCameraViewShowing: Boolean = false
    private var mbIgnChanged: Boolean = false
    private var mbIgnStatus: Boolean = false
    private var mbInternalRecycle: Boolean = false
    private var mbRemoterAirListenerOk: Boolean = false
    private var mbSeatAll: Boolean = false
    private var mbSeatPreset: Boolean = false
    private var mbStartFilter: Boolean = false
    private var mbyPresetCount: Byte = 0
    private var mbyRearLevel: Byte = 0
    private var mbySeatHeatCount: Byte = 0
    private var mbyTest: Byte = 0
    private var miAirCleanStatus: Int = 0
    private var miBlowerOption: Int = 0
    private var mbMultiVentStatus: Boolean = false
    private var miMultiVentOption: Int = 0
    private var miWindSpeedDelay: Int = 0
    private var miWindMode = 36866
    private var mTemper = 1.0
    private val TAG = AirConditionPresenterImpl::class.java.simpleName
    private val miArrayFrontPassengerState = intArrayOf(0, 0, 0)
    private val miArrayRLeftPassengerState = intArrayOf(0, 0, 0)
    private val miArrayRRightPassengerState = intArrayOf(0, 0, 0)
    private var mbFirstStart = true

    var mViews: ArrayList<IAirConditionView> = ArrayList(0)

    private val mHandlerCallback: Handler.Callback = object : Handler.Callback {
        override fun handleMessage(msg: Message): Boolean {
            when (msg.what) {
                10 -> {
                    dispatchDriverSeatStatusChanged(2.toByte(), 2.toByte(), true, null)
                    dispatchRightSeatStatusChanged(2.toByte(), 2.toByte(), true, null)
                    dispatchAssistSeatOneTouchModeStatus(0, 0, 0, true, null)
                    dispatchRearLeftSeatOneTouchModeStatus(0, 0, true, null)
                    dispatchRearRightSeatOneTouchModeStatus(0, 0, 0, true, null)
                }
                11 -> {
                    dispatchDriverSeatStatusChanged(6.toByte(), 2.toByte(), true, null)
                    dispatchRightSeatStatusChanged(6.toByte(), 2.toByte(), true, null)
                    dispatchAssistSeatOneTouchModeStatus(0, 0, 0, true, null)
                    dispatchRearLeftSeatOneTouchModeStatus(0, 0, true, null)
                    dispatchRearRightSeatOneTouchModeStatus(0, 0, 0, true, null)
                }
                12 -> {
                    dispatchDriverSeatStatusChanged(6.toByte(), 2.toByte(), true, null)
                    dispatchRightSeatStatusChanged(6.toByte(), 2.toByte(), true, null)
                    dispatchAssistSeatOneTouchModeStatus(1, 0, 1, true, null)
                    dispatchRearLeftSeatOneTouchModeStatus(1, 0, true, null)
                    dispatchRearRightSeatOneTouchModeStatus(1, 0, 0, true, null)
                }
                MESSAGE_IGN_STATE_UPDATE -> {
                    val bIsOn = msg.arg1 == 1
                    mViews = mSourceViews
                    for (mView in mViews) {
                        mView.updateViewOnIgnStatusChange(bIsOn)
                    }
                    LogUtils.i(TAG, "handleMessage(...) -> onModelChangeIgnStatus, mViews.size(): " + mViews.size + ", isIgnOn: $bIsOn")
                    if (bIsOn) {
                        mModel.requestAllData()
                        requestUpdateAirListenerCallback()
                    } else {
                        mViews = mNullViews
                    }
                    if (mIgnStateChangedListener != null) {
                        mIgnStateChangedListener!!.onIgnStateChangedListener(if (bIsOn) 1 else 0)
                    }
                    if (mModelStateChangedDelay[0] != null) {
                        mModelStateChangedDelay[0]!!.clearCount()
                    }
                }
                MESSAGE_WIND_SPEED_UPDATE -> {
                    val iLevel = NumberUtils.windLevelModeToLevel(msg.arg1, mWindLevel)
                    LogUtils.i(TAG, "handleMessage -> onModelChangeWindSpeedLevelMode: new WindLevel:$iLevel,old WindLevel:$mWindLevel , mTemper: $mTemper")
                    dispatchWindSpeedStatus(iLevel, null, (mWindLevel <= 0 && iLevel > 0) || (mWindLevel > 0 && iLevel <= 0))
                    mWindLevel = iLevel
                    if (mModelStateChangedDelay[1] != null) {
                        mModelStateChangedDelay[1]!!.clearCount()
                    }
                }
                MESSAGE_WIND_MODE_UPDATE -> {
                    miWindMode = msg.arg1
                    LogUtils.i(TAG, "handleMessage(...) -> onModelChangeWindMode: miWindMode: $miWindMode,mWindLevel:$mWindLevel")
                    dispatchWindModeStatus(miWindMode, null)
                    if (mModelStateChangedDelay[2] != null) {
                        mModelStateChangedDelay[2]!!.clearCount()
                    }
                }
                MESSAGE_AIR_TEMPERATURE_UPDATE -> {
                    mTemper = (msg.obj as Double).toDouble()
                    LogUtils.i(TAG, "handleMessage(...) -> onModelChangeAirConditionTemperatureC: mWindLevel: $mWindLevel , temper: $mTemper")
                    dispatchTemperatureStatus(mTemper, null)
                    if (mModelStateChangedDelay[3] != null) {
                        mModelStateChangedDelay[3]!!.clearCount()
                    }
                }
                MESSAGE_AC_POWER_UPDATE -> {
                    dispathAirConditionStatusChanged(msg.arg1 == 1, null)
                    if (mbAirConditionIsOn != (msg.arg1 == 1)) {
                        mbAirConditionIsOn = msg.arg1 == 1
                    }
                    if (mModelStateChangedDelay[4] != null) {
                        mModelStateChangedDelay[4]!!.clearCount()
                    }
                    LogUtils.i(TAG, "handleMessage(MESSAGE_AC_POWER_UPDATE) -> mbAirConditionIsOn:$mbAirConditionIsOn")
                }
                MESSAGE_AC_CYCLE_UPDATE -> {
                    dispathAirRecycleStatusChanged(msg.arg1 == 1, null)
                    if (mbInternalRecycle != (msg.arg1 == 1)) {
                        mbInternalRecycle = msg.arg1 == 1
                    }
                    if (mModelStateChangedDelay[5] != null) {
                        mModelStateChangedDelay[5]!!.clearCount()
                    }
                }
                MESSAGE_AC_REAR_WIND_UPDATE -> {
                    dispatchRearBlowerLevelChanged(msg.arg1.toByte(), false, null)
                    if (mbyRearLevel != msg.arg1.toByte()) {
                        mbyRearLevel = msg.arg1.toByte()
                    }
                    if (mModelStateChangedDelay[6] != null) {
                        mModelStateChangedDelay[6]!!.clearCount()
                    }
                }
                MESSAGE_AC_REAR_WIND_OPTION -> {
                    if (miBlowerOption != msg.arg1) {
                        LogUtils.i(TAG, "handleMessage(...) -> onBlowerOptionChange(...) -> option:" + msg.arg1)
                        mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_REAR_BLOWER_OPTION, java.lang.Integer.valueOf(msg.arg1))
                        miBlowerOption = msg.arg1
                    }
                    dispathBlowerOptionChanged(msg.arg1, null)
                    if (mModelStateChangedDelay[7] != null) {
                        mModelStateChangedDelay[7]!!.clearCount()
                    }
                }
                MESSAGE_AC_MULTIVENT_UPDATE -> {
                    val bIsOpen = msg.arg1 == 1
                    LogUtils.i(TAG, "handleMessage(MESSAGE_AC_MULTIVENT_UPDATE) -> isOpen:$bIsOpen")
                    if (mbMultiVentStatus != bIsOpen) {
                        mbMultiVentStatus = bIsOpen
                    }
                    dispatchOnMultiVentStatusChange(bIsOpen, null)
                    if (mModelStateChangedDelay[8] != null) {
                        mModelStateChangedDelay[8]!!.clearCount()
                    }
                }
                MESSAGE_AC_MULTIVENT_OPTION -> {
                    if (miMultiVentOption != msg.arg1) {
                        LogUtils.i(TAG, "handleMessage(...) -> onHTPControlOption(...) -> type:" + msg.arg1)
                        mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_MULTIVENT_TYPE, java.lang.Integer.valueOf(msg.arg1))
                        miMultiVentOption = msg.arg1
                    }
                    dispatchOnHTPControlOption(msg.arg1.toByte(), null)
                    if (mModelStateChangedDelay[9] != null) {
                        mModelStateChangedDelay[9]!!.clearCount()
                    }
                }
            }
            return false
        }
    }

    private var mHandler: Handler = Handler(mHandlerCallback)

    private val mRunnableRegisterViewMonitor = object : Runnable {
        override fun run() {
            try {
                if (Reverse.getInstance().getCameraType() == -1) {
                    LogUtils.w(TAG, "mRunnableRegisterViewMonitor() -> Reverse.getInstance() init failed!")
                    if (mHandler != null) {
                        LogUtils.d(TAG, "mRunnableRegisterViewMonitor() -> postDelayed(this, 200)!")
                        mHandler!!.postDelayed(this, 200L)
                    }
                } else if (Reverse.getInstance().getCameraType() == 3) {
                    LogUtils.w(TAG, "mRunnableRegisterViewMonitor() -> It's no camera!")
                } else if (ViewMontiorProxy.getInstance().isViewMontiorProxyEnable()) {
                    LogUtils.i(TAG, "mRunnableRegisterViewMonitor() -> ViewMontiorProxy proxy already start!")
                    ViewMontiorProxy.getInstance().registerIViewMontiorStatusListener(mIViewMontiorStatusListener)
                } else if (mHandler != null) {
                    LogUtils.d(TAG, "mRunnableRegisterViewMonitor() -> postDelayed(this, 200)!")
                    mHandler!!.postDelayed(this, 200L)
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
    }

    private val mIViewMontiorStatusListener = object : IViewMontiorStatusListener.Stub() {
        override fun onCameraView(bShowing: Boolean) {
            LogUtils.i(TAG, "IViewMontiorStatusListener() -> SVM onCameraView is SVM showing: $bShowing")
            mHandler!!.post(Runnable {
                mbCameraViewShowing = bShowing
                AppState.app.setCameraViewShowing(bShowing)
                for (mView in mSourceViews) {
                    mView.onCameraView(bShowing)
                }
            })
        }

        override fun onReversing(bReversing: Boolean) {
            LogUtils.i(TAG, "IViewMontiorStatusListener() -> onReversing(): $bReversing")
            mHandler!!.post(Runnable {
                for (mView in mSourceViews) {
                    mView.onReversing(bReversing)
                }
            })
        }
    }

    private val mVehicleExtensionListener = object : VehicleExtensionListener() {
        override fun onSeatBeltStatusChange(drv: Int, ast: Int) {
            super.onSeatBeltStatusChange(drv, ast)
            mHandler!!.post(Runnable {
                LogUtils.i(TAG, "onSeatBeltStatusChange(...) -> Driver:$drv, FrontPassenger:$ast")
                mbBeltStatusDriver = judgeSeatBeltStatus(drv, mbBeltStatusDriver)
                val bFrontPassenger = judgeSeatBeltStatus(ast, mbBeltStatusFrontPassenger)
                if (mbBeltStatusFrontPassenger != bFrontPassenger) {
                    mbBeltStatusFrontPassenger = bFrontPassenger
                    dispatchFrontPassengerHasPersonChanged(
                        miArrayFrontPassengerState[2] == 1 || mbBeltStatusFrontPassenger, null
                    )
                }
            })
        }
    }

    private val mRunnableReConnectRemoteAirListener = Runnable {
        if (mModel != null) {
            mModel.reConnectRemoteAirListener(true)
        } else {
            LogUtils.e(TAG, "mRunnableReConnectRemoteAirListener() -> mModel == null！")
        }
    }

    private val mRunnableRegisterAirProxy: Runnable = object : Runnable {
        override fun run() {
            try {
                if (Air.getInstance().getVehicleType() != -1) {
                    LogUtils.i(TAG, "mRunnableRegisterAirProxy() -> Air proxy already start!")
                    Air.getInstance().registerAirExtensionCallback(mAirExtensionListener)
                    if (mHandler != null) {
                        mbRemoterAirListenerOk = false
                        mHandler!!.postDelayed(mRunnableReConnectRemoteAirListener, 5000L)
                    }
                    if (mModel != null) {
                        mModel.requestIgnStatus()
                        mModel.requestAllData()
                        return
                    }
                    return
                }
                if (mHandler != null) {
                    LogUtils.d(TAG, "mRunnableRegisterAirProxy() -> postDelayed(this, 200)!")
                    mHandler!!.postDelayed(this, 200L)
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
    }

    private val mAirExtensionListener = object : AirExtensionListener() {
        @Throws(RemoteException::class)
        override fun onAirCleaningStatusChange(isOn: Boolean) {
            super.onAirCleaningStatusChange(isOn)
        }

        @Throws(RemoteException::class)
        override fun onRearBlowerLevelChange(level: Byte) {
            super.onRearBlowerLevelChange(level)
            mHandler!!.post(Runnable {
                LogUtils.i(TAG, "onRearBlowerLevelChange(" + level.toInt() + ")!")
                if (!mbIgnChanged) {
                    mModelStateChangedDelay[6]!!.startDelay(MESSAGE_AC_REAR_WIND_UPDATE, level.toInt(), null)
                } else {
                    LogUtils.d(TAG, "onRearBlowerLevelChange() -> It's ign changed!")
                    mModelStateChangedDelay[6]!!.startDelay(MESSAGE_AC_REAR_WIND_UPDATE, level.toInt(), null, 1500)
                }
            })
        }

        override fun onBlowerOptionChange(option: Int) {
            super.onBlowerOptionChange(option)
            if (mHandler == null) {
                LogUtils.e(TAG, "onBlowerOptionChange(...) -> mHandler == null option:$option")
            } else {
                LogUtils.i(TAG, "onBlowerOptionChange(...) -> option:$option")
                mHandler!!.post(Runnable {
                    if (mbIgnStatus) {
                        mModelStateChangedDelay[7]!!.startDelay(MESSAGE_AC_REAR_WIND_OPTION, option, null, 10, MyGridViewAdapter.LONG_PRESS_TIME_OUT)
                    } else {
                        LogUtils.d(TAG, "onBlowerOptionChange(...) -> mbIgnStatus == false option:$option")
                    }
                })
            }
        }

        @Throws(RemoteException::class)
        override fun onUsmStateOfDefLogicChange(status: Byte) {
            super.onUsmStateOfDefLogicChange(status)
        }

        @Throws(RemoteException::class)
        override fun onUsmStateOfWasherFluidChange(status: Byte) {
            super.onUsmStateOfWasherFluidChange(status)
        }

        @Throws(RemoteException::class)
        override fun onDriverSeatStatusChange(options: Byte, status: Byte) {
            super.onDriverSeatStatusChange(options, status)
            LogUtils.i(TAG, "onDriverSeatStatusChange(...) -> options:" + options.toInt() + ",status:" + status.toInt())
            mHandler!!.post(Runnable {
                if (miDriverSeatState[0] != options.toInt()) {
                    if (options.toInt() == 0 || options.toInt() == 7) {
                        LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> options == OPTION_INIT:" + options.toInt())
                    } else {
                        LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> put(KEY_AIR_DRIVER_SEAT_OPTION,option):" + options.toInt())
                        mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_DRIVER_SEAT_OPTION, java.lang.Integer.valueOf(options.toInt()))
                        mbAlreadySaveDriverOption = false
                    }
                }
                dispatchDriverSeatStatusChanged(options, status, false, null)
            })
        }

        @Throws(RemoteException::class)
        override fun onRightSeatStatusChange(options: Byte, status: Byte) {
            super.onRightSeatStatusChange(options, status)
            LogUtils.i(TAG, "onRightSeatStatusChange(...) -> options:" + options.toInt() + ",status:" + status.toInt())
            mHandler!!.post(Runnable {
                if (miRightSeatState[0] != options.toInt()) {
                    if (options.toInt() == 0 || options.toInt() == 7) {
                        LogUtils.d(TAG, "onRightSeatStatusChange(...) -> options == OPTION_INIT:" + options.toInt())
                    } else {
                        LogUtils.d(TAG, "onRightSeatStatusChange(...) -> put(KEY_AIR_FRONT_PASSENGER_SEAT_OPTION,option):" + options.toInt())
                        mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_SEAT_OPTION, java.lang.Integer.valueOf(options.toInt()))
                        mbAlreadySaveFrontPassengerOption = false
                    }
                }
                dispatchRightSeatStatusChanged(options, status, false, null)
            })
        }

        @Throws(RemoteException::class)
        override fun onMultiVentStatusChange(isOpen: Boolean) {
            super.onMultiVentStatusChange(isOpen)
            LogUtils.i(TAG, "onMultiVentStatusChange(...) -> isOpen:$isOpen")
            mHandler!!.post {
                if (!mbIgnStatus) {
                    LogUtils.d(TAG, "onMultiVentStatusChange() -> It's ign off!")
                    return@post
                }
                val iArg = if (isOpen) 1 else 0
                if (mbIgnChanged) {
                    LogUtils.d(TAG, "onMultiVentStatusChange() -> It's ign changed!")
                    mModelStateChangedDelay[8]!!.startDelay(MESSAGE_AC_MULTIVENT_UPDATE, iArg, null, 2000)
                } else {
                    mModelStateChangedDelay[8]!!.startDelay(MESSAGE_AC_MULTIVENT_UPDATE, iArg, null)
                }
            }
        }

        @Throws(RemoteException::class)
        override fun onHTPControlOption(type: Byte) {
            super.onHTPControlOption(type)
            LogUtils.i(TAG, "onHTPControlOption(...) -> type:" + type.toInt())
            mHandler!!.post {
                if (!mbIgnStatus) {
                    LogUtils.d(TAG, "onHTPControlOption(...) -> mbIgnStatus == false type:" + type.toInt())
                    return@post
                }
                mModelStateChangedDelay[9]!!.startDelay(MESSAGE_AC_MULTIVENT_OPTION, type.toInt(), null, 10, 500)
            }
        }

        override fun onAssistSeatOneTouchModeStatus(option: Int, mode: Int, seated: Int) {
            super.onAssistSeatOneTouchModeStatus(option, mode, seated)
            LogUtils.i(TAG, "onAssistSeatOneTouchModeStatus(...) -> options:$option,mode:$mode,seated:$seated")
            mHandler!!.post(Runnable {
                dispatchAssistSeatOneTouchModeStatus(option, mode, seated, false, null)
            })
        }

        override fun onRearLeftSeatOneTouchModeStatus(option: Int, mode: Int) {
            super.onRearLeftSeatOneTouchModeStatus(option, mode)
            LogUtils.i(TAG, "onRearLeftSeatOneTouchModeStatus(...) -> options:$option,mode:$mode")
            mHandler!!.post(Runnable {
                dispatchRearLeftSeatOneTouchModeStatus(option, mode, false, null)
            })
        }

        override fun onRearRightSeatOneTouchModeStatus(option: Int, mode: Int, seated: Int) {
            super.onRearRightSeatOneTouchModeStatus(option, mode, seated)
            LogUtils.i(TAG, "onRearRightSeatOneTouchModeStatus(...) -> options:$option,mode:$mode,seated:$seated")
            mHandler!!.post(Runnable {
                dispatchRearRightSeatOneTouchModeStatus(option, mode, seated, false, null)
            })
        }

        override fun onRearLeftSeatStatusChange(options: Byte, status: Byte) {
            super.onRearLeftSeatStatusChange(options, status)
            LogUtils.i(TAG, "onRearLeftSeatStatusChange(...) -> Option state changed : " + options.toInt() + ",status:" + status.toInt())
            mHandler!!.post(Runnable {
                dispatchRearLeftSeatStatusChanged(options, status, false, null)
            })
        }

        override fun onRearRightSeatStatusChange(options: Byte, status: Byte) {
            super.onRearRightSeatStatusChange(options, status)
            LogUtils.i(TAG, "onRearRightSeatStatusChange(...) -> Option state changed : " + options.toInt() + ",status:" + status.toInt())
            mHandler!!.post(Runnable {
                dispatchRearRightSeatStatusChanged(options, status, false, null)
            })
        }
    }

    private val miDriverSeatState = IntArray(2)
    private var lastDispatchedDriverSeatOption: Int? = null
    private val miRightSeatState = IntArray(2)
    private val miRearLeftSeatState = IntArray(2)
    private val miRearRightSeatState = IntArray(2)
    private val SYNCHRONIZITION_TIME = 4000

    private val mRunnableRequestAllData = Runnable {
        mModel.requestAllData()
    }

    private val mRunnableChangedDelayTime = Runnable {
        LogUtils.i(TAG, "mRunnableChangedDelayTime() -> End of synchronization time! miWindSpeedDelay:$miWindSpeedDelay")
        mbIgnChanged = false
        resetModelState()
        if (mbIgnStatus) {
            mModel.requestAllData()
        } else {
            LogUtils.d(TAG, "mRunnableChangedDelayTime() -> It's ign off state!")
        }
    }

    private var mbAccOffStatus = true
    private val TEST_VIEW_TYPE = false
    private var mbFirstStartView = true
    private var miCurrentViewType = -1
    private var miCurrentSeatIndex = -1
    private val DELAY_TIME = 100
    private var mbDelayToSetHeatSeatLeft = false

    private val mRunnableDelayToSetHeatSeatLeft = Runnable {
        mbDelayToSetHeatSeatLeft = false
        try {
            Air.getInstance().toggleDriverSeatHeat(false)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    private var mbDelayToSetHeatSeatRight = false

    private val mRunnableDelayToSetHeatSeatRight = Runnable {
        mbDelayToSetHeatSeatRight = false
        try {
            Air.getInstance().togglePassengerSeatHeat(false)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    private var mbDelayToSetWindSeatLeft = false

    private val mRunnableDelayToSetWindSeatLeft = Runnable {
        mbDelayToSetWindSeatLeft = false
        try {
            mModel.driverSeatCoolerControl(false)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    private var mbDelayToSetWindSeatRight = false

    private val mRunnableDelayToSetWindSeatRight = Runnable {
        mbDelayToSetWindSeatRight = false
        try {
            mModel.frontPassengerSeatCoolerControl(false)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    private val mRunnableJudgeSeatHeat = Runnable {
        LogUtils.i(TAG, "mRunnableJudgeSeatHeat(...) -> judgeAirConditionViewType(...)! mbSeatAll：$mbSeatAll")
        judgeAirConditionViewType(mbSeatAll, mbSeatPreset)
        mbySeatHeatCount = 0.toByte()
    }

    private val mRunnableJudgeSeatPreset = Runnable {
        LogUtils.i(TAG, "mRunnableJudgeSeatPreset(...) -> judgeAirConditionViewType(...)! mbSeatPreset:$mbSeatPreset")
        judgeAirConditionViewType(mbSeatAll, mbSeatPreset)
        mbyPresetCount = 0.toByte()
    }

    private var miCurrentViewTypeToActivity = -1

    private val mRunnableJudgetViewType = Runnable {
        LogUtils.i(TAG, "mRunnableJudgetViewType() -> judgeAirConditionViewType(...) mbSeatAll：$mbSeatAll,mbSeatPreset:$mbSeatPreset")
        judgeAirConditionViewType(mbSeatAll, mbSeatPreset)
    }

    private val mRunnableSwitchPage = Runnable {
        if (mAirConditionView != null) {
            LogUtils.i(TAG, "mRunnableSwitchPage() -> onSwitchViewPage(miCurrentViewType：$miCurrentViewType,miCurrentSeatIndex:$miCurrentSeatIndex)!")
            mAirConditionView!!.onSwitchViewPage(miCurrentViewType, miCurrentSeatIndex)
        }
    }

    private val MODEL_STATE_CHANGED_DELAY_TIME = 100
    private val MODEL_STATE_IGN_CHANGED_DELAY_TIME = 1500
    private val MODEL_STATE_CHANGED_TOTAL_COUNT = 10
    private val INDEX_MODEL_STATE_IGN = 0
    private val INDEX_MODEL_STATE_WIND_LEVEL = 1
    private val INDEX_MODEL_STATE_WIND_MODE = 2
    private val INDEX_MODEL_STATE_TEMPERATURE = 3
    private val INDEX_MODEL_STATE_AC_STATE = 4
    private val INDEX_MODEL_STATE_CYCLE_STATE = 5
    private val INDEX_MODEL_STATE_REAR_WIND_STATE = 6
    private val INDEX_MODEL_STATE_REAR_WIND_OPTON = 7
    private var mModelStateChangedDelay = arrayOfNulls<ModelStateChangedDelay>(10)
    private val mContext: Context = AppState.app.appContext
    private val mACSeatOptionSaveHelper = SharePreferencesHelper(getContext(), Constant.SP.NAME_OPTION)
    private val mNullViews = ArrayList<IAirConditionView>(0)
    private val mSourceViews = ArrayList<IAirConditionView>(3)
    private val mModel = AirConditionModelImpl(this)

    interface AirConditionViewChangedListener {
        fun onAirConditionViewChanged(i: Int): Int
    }

    interface IgnStateChangedListener {
        fun onIgnStateChangedListener(i: Int)
    }

    fun getmHandler(): Handler {
        return mHandler
    }

    fun getCurrentTemper(): Double {
        return if (mWindLevel > 0) {
            mTemper
        } else {
            -1.0
        }
    }

    fun getCurrentWindLevel(): Int {
        return if (mWindLevel <= 0) {
            0
        } else {
            mWindLevel
        }
    }

    private fun dispatchWindSpeedStatus(iLevel: Int, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchWindSpeedStatus(...) -> There's only one update! iLevel:$iLevel,mbIgnChanged:$mbIgnChanged,mbIgnStatus:$mbIgnStatus")
            view.updateWindSpeedLevelStatus(iLevel)
            view.updateAirConditionTemperatureC(if (iLevel > 0) mTemper else -1.0)
        } else {
            LogUtils.i(TAG, "dispatchWindSpeedStatus(...) -> Update All! iLevel:$iLevel,mbIgnChanged:$mbIgnChanged,mbIgnStatus:$mbIgnStatus")
            for (mView in mViews) {
                mView.updateWindSpeedLevelStatus(iLevel)
                mView.updateAirConditionTemperatureC(if (iLevel > 0) mTemper else -1.0)
            }
        }
        if (mbIgnChanged) {
            if (mbIgnStatus) {
                if (iLevel <= 0) {
                    LogUtils.d(TAG, "dispatchWindSpeedStatus -> postDelayed(mRunnableChangedDelayTime,1000)!")
                    if (mHandler != null) {
                        mHandler!!.removeCallbacks(mRunnableChangedDelayTime)
                        mHandler!!.postDelayed(mRunnableChangedDelayTime, 1000L)
                        return
                    }
                    return
                }
                return
            }
            LogUtils.d(TAG, "dispatchWindSpeedStatus -> It's ign changed! Ign off!")
        }
    }

    private fun dispatchWindSpeedStatus(iLevel: Int, view: IAirConditionView?, bUpdateTemper: Boolean) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchWindSpeedStatus(...) -> There's only one update! iLevel:$iLevel")
            view.updateWindSpeedLevelStatus(iLevel)
            if (bUpdateTemper) {
                view.updateAirConditionTemperatureC(if (iLevel > 0) mTemper else -1.0)
            }
        } else {
            LogUtils.i(TAG, "dispatchWindSpeedStatus(...) -> Update All! iLevel:$iLevel")
            for (mView in mViews) {
                mView.updateWindSpeedLevelStatus(iLevel)
                if (bUpdateTemper) {
                    if (mView != null) {
                        mView.updateAirConditionTemperatureC(if (iLevel > 0) mTemper else -1.0)
                    } else {
                        LogUtils.w(TAG, "dispatchWindSpeedStatus -> mView == null！")
                    }
                }
            }
        }
        if (mbIgnChanged) {
            if (mbIgnStatus) {
                if (iLevel <= 0) {
                    LogUtils.d(TAG, "dispatchWindSpeedStatus -> postDelayed(mRunnableChangedDelayTime,1000)!")
                    if (mHandler != null) {
                        mHandler!!.removeCallbacks(mRunnableChangedDelayTime)
                        mHandler!!.postDelayed(mRunnableChangedDelayTime, 1000L)
                        return
                    }
                    return
                }
                return
            }
            LogUtils.d(TAG, "dispatchWindSpeedStatus -> It's ign changed! Ign off!")
        }
    }

    private fun dispatchTemperatureStatus(dTemp: Double, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchTemperatureStatus(...) -> There's only one update! dTemp:$dTemp")
            var realTemp = dTemp
            if (mWindLevel <= 0) {
                realTemp = -1.0
            }
            view.updateAirConditionTemperatureC(realTemp)
            return
        }
        LogUtils.i(TAG, "dispatchTemperatureStatus(...) -> Update All! dTemp:$dTemp")
        for (mView in mViews) {
            mView.updateAirConditionTemperatureC(if (mWindLevel > 0) dTemp else -1.0)
        }
    }

    private fun dispatchWindModeStatus(iWindMode: Int, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchWindModeStatus(...) -> There's only one update! iWindMode:$iWindMode")
            view.updateWindModeStatus(iWindMode)
            return
        }
        LogUtils.i(TAG, "dispatchWindModeStatus(...) -> Update All! iWindMode:$iWindMode")
        for (mView in mViews) {
            mView.updateWindModeStatus(iWindMode)
        }
    }

    init {
        getPreferenceDatas(false)
        getBeltPropertiesOption()
        initModelStateChancedDelay(100, 10)
        AppState.app.setVehicleProxyStatusListener(object : VehicleProxyStatusListener {
            override fun onVehicleProxyStatus(bStart: Boolean) {
                LogUtils.i(TAG, "onVehicleProxyStatus(...) -> bStart:$bStart")
                try {
                    Vehicle.getInstance().registerExtensionListener(mVehicleExtensionListener)
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
            }
        })
        mRunnableRegisterAirProxy.run()
        mRunnableRegisterViewMonitor.run()
    }

    fun autoCoreStart() {
        try {
            Air.getInstance().unregisterAirExtensionCallback(mAirExtensionListener)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        mRunnableRegisterAirProxy.run()
    }

    private fun getBeltPropertiesOption() {
        mbBeltStatusDriver = judgeSeatBeltStatus(Vehicle.getInstance().getStatus(1), mbBeltStatusDriver)
        mbBeltStatusFrontPassenger = judgeSeatBeltStatus(Vehicle.getInstance().getStatus(2), mbBeltStatusFrontPassenger)
        LogUtils.i(TAG, "getBeltPropertiesOption() -> mbBeltStatusDriver:$mbBeltStatusDriver,mbBeltStatusFrontPassenger:$mbBeltStatusFrontPassenger")
    }

    private fun getPreferenceDatas(bJudgeProperties: Boolean) {
        var iOption = -2
        var iOption2 = -2
        var iOption3 = -2
        var iOption4 = -2
        var iOption5 = -2
        var iOption6 = -2
        var iOption7 = -2
        if (bJudgeProperties) {
            iOption6 = getBlowerOption()
        }
        if (iOption6 == -2) {
            miBlowerOption = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_REAR_BLOWER_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> miBlowerOption:$miBlowerOption")
        } else if (miBlowerOption != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_REAR_BLOWER_OPTION, 0) as Int).toInt()) {
            LogUtils.d(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_REAR_BLOWER_OPTION,miBlowerOption):$miBlowerOption")
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_REAR_BLOWER_OPTION, java.lang.Integer.valueOf(miBlowerOption))
        }
        if (bJudgeProperties) {
            iOption7 = getMultiVentOption()
        }
        if (iOption7 == -2) {
            miMultiVentOption = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_MULTIVENT_TYPE, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> miMultiVentOption:$miMultiVentOption")
        } else if (miMultiVentOption != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_MULTIVENT_TYPE, 0) as Int).toInt()) {
            LogUtils.d(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_MULTIVENT_TYPE,miMultiVentOption):$miMultiVentOption")
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_MULTIVENT_TYPE, java.lang.Integer.valueOf(miMultiVentOption))
        }
        if (bJudgeProperties) {
            iOption = getDrivierSeatOption(false)
        }
        if (iOption == -2) {
            miDriverSeatState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_DRIVER_SEAT_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> getDrivierSeatOption(...):" + miDriverSeatState[0])
        } else if (miDriverSeatState[0] != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_DRIVER_SEAT_OPTION, 0) as Int).toInt()) {
            LogUtils.i(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_DRIVER_SEAT_OPTION,miDriverSeatState[...]):" + miDriverSeatState[0])
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_DRIVER_SEAT_OPTION, java.lang.Integer.valueOf(miDriverSeatState[0]))
        }
        if (bJudgeProperties) {
            iOption2 = getFrontPassengerSeatOption(false)
        }
        if (iOption2 == -2) {
            miRightSeatState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_SEAT_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> getFrontPassengerSeatOption(...):" + miRightSeatState[0])
        } else if (miRightSeatState[0] != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_SEAT_OPTION, 0) as Int).toInt()) {
            LogUtils.i(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_FRONT_PASSENGER_SEAT_OPTION,miRightSeatState[...]):" + miRightSeatState[0])
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_SEAT_OPTION, java.lang.Integer.valueOf(miRightSeatState[0]))
        }
        miRearLeftSeatState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_SEAT_OPTION, 0) as Int).toInt()
        LogUtils.i(TAG, "getPreferenceDatas() -> miRearLeftSeatState[TYPE_OPTION]:" + miRearLeftSeatState[0])
        miRearRightSeatState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_SEAT_OPTION, 0) as Int).toInt()
        LogUtils.i(TAG, "getPreferenceDatas() -> miRearRightSeatState[TYPE_OPTION]:" + miRearRightSeatState[0])
        if (bJudgeProperties) {
            iOption3 = getFrontPassengerHasAPSU(false)
        }
        if (iOption3 == -2) {
            miArrayFrontPassengerState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> getFrontPassengerHasAPSU(...):" + miArrayFrontPassengerState[0])
        } else if (miArrayFrontPassengerState[0] != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()) {
            LogUtils.i(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_FRONT_PASSENGER_SEAT_OPTION,miArrayFrontPassengerState[...]):" + miArrayFrontPassengerState[0])
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(miArrayFrontPassengerState[0]))
        }
        if (bJudgeProperties) {
            iOption4 = getRearLeftPassengerHasRLPSU(false)
        }
        if (iOption4 == -2) {
            miArrayRLeftPassengerState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> getRearLeftPassengerHasRLPSU(...):" + miArrayRLeftPassengerState[0])
        } else if (miArrayRLeftPassengerState[0] != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()) {
            LogUtils.i(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_FRONT_PASSENGER_SEAT_OPTION,miArrayRLeftPassengerState[...]):" + miArrayRLeftPassengerState[0])
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(miArrayRLeftPassengerState[0]))
        }
        if (bJudgeProperties) {
            iOption5 = getRearRightPassengerHasRRPSU(false)
        }
        if (iOption5 == -2) {
            miArrayRRightPassengerState[0] = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()
            LogUtils.i(TAG, "getPreferenceDatas() -> getRearRightPassengerHasRRPSU(...):" + miArrayRRightPassengerState[0])
        } else if (miArrayRRightPassengerState[0] != (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION, 0) as Int).toInt()) {
            LogUtils.i(TAG, "getPreferenceDatas() -> putInt(KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION,miArrayRRightPassengerState[...]):" + miArrayRRightPassengerState[0])
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(miArrayRRightPassengerState[0]))
        }
        miWindMode = (mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_WIND_MODE, 36866) as Int).toInt()
        mTemper = mACSeatOptionSaveHelper.getDouble(Constant.SP.Key.KEY_AIR_TEMPERATURE, 1.0)
        mWindLevel = NumberUtils.windLevelModeToLevel((mACSeatOptionSaveHelper.getSharedPreference(Constant.SP.Key.KEY_AIR_LEVEL, -1) as Int).toInt(), mWindLevel)
        LogUtils.i(TAG, "getPreferenceDatas() -> mTemper：$mTemper, mWindLevel:$mWindLevel,miWindMode:$miWindMode")
        mbInternalRecycle = mModel.getAirRecycleStatus()
        mbAirConditionIsOn = mModel.getAirConditionStatus()
        LogUtils.i(TAG, "getPreferenceDatas() -> mbInternalRecycle：$mbInternalRecycle, mbAirConditionIsOn:$mbAirConditionIsOn")
        judgeSeatPresetOption(false)
        AppState.app.setAirSeatState(if (mbSeatPreset) 1 else -1)
    }

    fun addView(conditionView: IAirConditionView) {
        if (!mSourceViews.contains(conditionView)) {
            LogUtils.i(TAG, "addView: " + conditionView.javaClass.getSimpleName())
            if (conditionView is AirConditionViewImpl) {
                mAirConditionView = conditionView
                if (mAirConditionView != null && mHandler != null) {
                    mHandler!!.removeCallbacks(mRunnableSwitchPage)
                    mHandler!!.postDelayed(mRunnableSwitchPage, 50L)
                }
            }
            mSourceViews.add(conditionView)
            if (mbCameraViewShowing) {
                LogUtils.i(TAG, "addView(...) -> Update camera view state!")
                conditionView.onCameraView(true)
            }
            requestUpdateAirListenerCallback(conditionView)
        }
    }

    fun removeView(conditionView: IAirConditionView) {
        mSourceViews.remove(conditionView)
        conditionView.onDestroyView()
    }

    override fun onViewCreate() {}

    override fun onViewResume() {}

    override fun onViewPause() {}

    override fun onViewDestroy() {}

    override fun getContext(): Context {
        return mContext
    }

    private fun dispatchRearRightSeatOneTouchModeStatus(option: Int, mode: Int, seated: Int, bForce: Boolean, view: IAirConditionView?) {
        var option = option
        var bShowAll = false
        if (view == null) {
            bShowAll = true
            LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> Update All! option: $option,mode:$mode,seated:$seated")
        } else {
            LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> There's only one update! Option:$option,mode:$mode,seated:$seated")
        }
        if (bForce || option != miArrayRRightPassengerState[0]) {
            LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> Option state changed : $option")
            if (!mbIgnStatus) {
                option = miArrayRRightPassengerState[0]
            } else if (miArrayRRightPassengerState[0] != option) {
                miArrayRRightPassengerState[0] = option
                LogUtils.d(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> put(KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION,option):$option")
                mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(option))
            }
            if (bShowAll) {
                for (mView in mViews) {
                    mView.onRearRightPassengerHasRLPSU(option == 1)
                }
            } else {
                view!!.onRearRightPassengerHasRLPSU(option == 1)
            }
            judgeSeatPresetOption(option == 1)
        }
        if (bForce || mode != miArrayRRightPassengerState[1]) {
            LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> Mode state changed : $mode")
            when (mode) {
                0 -> {
                    if (bShowAll) {
                        for (mView2 in mViews) {
                            mView2.onRearRightPassengerPresetStopping()
                        }
                    } else {
                        view!!.onRearRightPassengerPresetStopping()
                    }
                }
                1, 2, 5 -> {
                    if (bShowAll) {
                        for (mView3 in mViews) {
                            mView3.onRearRightPassengerPresetRunning()
                        }
                    } else {
                        view!!.onRearRightPassengerPresetRunning()
                    }
                }
                3 -> {
                    if (bShowAll) {
                        for (mView4 in mViews) {
                            mView4.onRearRightPassengerPreset1Running()
                        }
                    } else {
                        view!!.onRearRightPassengerPreset1Running()
                    }
                }
                4 -> {
                    if (bShowAll) {
                        for (mView5 in mViews) {
                            mView5.onRearRightPassengerPreset2Running()
                        }
                    } else {
                        view!!.onRearRightPassengerPreset2Running()
                    }
                }
                else -> LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> switch(mode) default : $mode")
            }
            miArrayRRightPassengerState[1] = mode
        }
        if (bForce || seated != miArrayRRightPassengerState[2]) {
            LogUtils.i(TAG, "dispatchRearRightSeatOneTouchModeStatus(...) -> Seat state changed : $seated")
            if (bShowAll) {
                for (mView6 in mViews) {
                    mView6.onRearRightPassengerSeated(seated == 1)
                }
            } else {
                view!!.onRearRightPassengerSeated(seated == 1)
            }
            miArrayRRightPassengerState[2] = seated
        }
    }

    private fun dispatchRearLeftSeatOneTouchModeStatus(option: Int, mode: Int, bForce: Boolean, view: IAirConditionView?) {
        var option = option
        var bShowAll = false
        if (view == null) {
            bShowAll = true
            LogUtils.i(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> Update All! option: $option,mode:$mode")
        } else {
            LogUtils.i(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> There's only one update! Option:$option,mode:$mode")
        }
        if (bForce || option != miArrayRLeftPassengerState[0]) {
            LogUtils.i(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> Option state changed : $option")
            if (!mbIgnStatus) {
                option = miArrayRLeftPassengerState[0]
            } else if (miArrayRLeftPassengerState[0] != option) {
                miArrayRLeftPassengerState[0] = option
                LogUtils.d(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> put(KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION,option):$option")
                mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(option))
            }
            if (bShowAll) {
                for (mView in mViews) {
                    mView.onRearLeftPassengerHasRLPSU(option == 1)
                }
            } else {
                view!!.onRearLeftPassengerHasRLPSU(option == 1)
            }
            judgeSeatPresetOption(option == 1)
        }
        if (bForce || mode != miArrayRLeftPassengerState[1]) {
            LogUtils.i(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> Mode state changed : $mode")
            when (mode) {
                0 -> {
                    if (bShowAll) {
                        for (mView2 in mViews) {
                            mView2.onRearLeftPassengerPresetStopping()
                        }
                    } else {
                        view!!.onRearLeftPassengerPresetStopping()
                    }
                }
                1, 2 -> {
                    if (bShowAll) {
                        for (mView3 in mViews) {
                            mView3.onRearLeftPassengerPresetRunning()
                        }
                    } else {
                        view!!.onRearLeftPassengerPresetRunning()
                    }
                }
                3 -> {
                    if (bShowAll) {
                        for (mView4 in mViews) {
                            mView4.onRearLeftPassengerPreset1Running()
                        }
                    } else {
                        view!!.onRearLeftPassengerPreset1Running()
                    }
                }
                4 -> {
                    if (bShowAll) {
                        for (mView5 in mViews) {
                            mView5.onRearLeftPassengerPreset2Running()
                        }
                    } else {
                        view!!.onRearLeftPassengerPreset2Running()
                    }
                }
                else -> LogUtils.i(TAG, "dispatchRearLeftSeatOneTouchModeStatus(...) -> switch(mode) default : $mode")
            }
            miArrayRLeftPassengerState[1] = mode
        }
    }

    private fun dispatchAssistSeatOneTouchModeStatus(option: Int, mode: Int, seated: Int, bForce: Boolean, view: IAirConditionView?) {
        var option = option
        var bShowAll = false
        if (view == null) {
            bShowAll = true
            LogUtils.i(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> Update All! option: $option,mode:$mode,seated:$seated")
        } else {
            LogUtils.i(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> There's only one update! Option:$option,mode:$mode,seated:$seated")
        }
        if (bForce || option != miArrayFrontPassengerState[0]) {
            LogUtils.i(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> Option state changed : $option")
            if (!mbIgnStatus) {
                option = miArrayFrontPassengerState[0]
            } else if (miArrayFrontPassengerState[0] != option) {
                miArrayFrontPassengerState[0] = option
                LogUtils.d(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> put(KEY_AIR_FRONT_PASSENGER_PRESET_OPTION,option):$option")
                mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_PRESET_OPTION, java.lang.Integer.valueOf(option))
            }
            if (bShowAll) {
                for (mView in mViews) {
                    mView.onFrontPassengerHasAPSU(option == 1)
                }
            } else {
                view!!.onFrontPassengerHasAPSU(option == 1)
            }
            judgeSeatPresetOption(option == 1)
        }
        if (bForce || mode != miArrayFrontPassengerState[1]) {
            LogUtils.i(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> Mode state changed : $mode")
            when (mode) {
                0 -> {
                    if (bShowAll) {
                        for (mView2 in mViews) {
                            mView2.onFrontPassengerPresetStopping()
                        }
                    } else {
                        view!!.onFrontPassengerPresetStopping()
                    }
                }
                1, 3, 4 -> {
                    if (bShowAll) {
                        for (mView3 in mViews) {
                            mView3.onFrontPassengerWalkInRunning()
                        }
                    } else {
                        view!!.onFrontPassengerWalkInRunning()
                    }
                }
                2 -> {
                    if (bShowAll) {
                        for (mView4 in mViews) {
                            mView4.onFrontPassengerPresetRunning()
                        }
                    } else {
                        view!!.onFrontPassengerPresetRunning()
                    }
                }
                else -> LogUtils.i(TAG, "dispatchAssistSeatOneTouchModeStatus(...) -> switch(mode) default : $mode")
            }
            miArrayFrontPassengerState[1] = mode
        }
        if (bForce || seated != miArrayFrontPassengerState[2]) {
            LogUtils.i(TAG, "onAssistSeatOneTouchModeStatus(...) -> Seat state changed : $seated")
            miArrayFrontPassengerState[2] = seated
            dispatchFrontPassengerHasPersonChanged(miArrayFrontPassengerState[2] == 1 || mbBeltStatusFrontPassenger, view)
        }
    }

    private fun dispatchDriverSeatStatusChanged(options: Byte, status: Byte, bForce: Boolean, view: IAirConditionView?) {
        var options = options
        if (!mbIgnStatus && (options.toInt() == 0 || options.toInt() == 7)) {
            options = miDriverSeatState[0].toByte()
        } else {
            miDriverSeatState[0] = options.toInt()
        }
        miDriverSeatState[1] = status.toInt()
        if (lastDispatchedDriverSeatOption != options.toInt()) {
            lastDispatchedDriverSeatOption = options.toInt()
            EventBus.getDefault().post(DriverSeatOptionChangedEvent(options.toInt()))
        }
        if (view != null) {
            LogUtils.i(TAG, "dispatchDriverSeatStatusChanged(...) -> There's only one update! options:" + options.toInt() + ",status:" + status.toInt())
            view.onDriverSeatStatusChange(options, status)
        } else {
            LogUtils.i(TAG, "dispatchDriverSeatStatusChanged(...) -> Update All! options:" + options.toInt() + ",status:" + status.toInt())
            for (mView in mSourceViews) {
                mView.onDriverSeatStatusChange(options, status)
            }
        }
        if (mbSeatAll != (options.toInt() == 5 || options.toInt() == 6)) {
            judgeSeatHeatOption(options.toInt() == 5 || options.toInt() == 6)
        }
    }

    fun saveDriverSeatOption() {
        if (mACSeatOptionSaveHelper != null) {
            if (miDriverSeatState[0] == 0 || miDriverSeatState[0] == 7) {
                if (!mbAlreadySaveDriverOption) {
                    mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_DRIVER_SEAT_OPTION, java.lang.Integer.valueOf(miDriverSeatState[0]))
                    mbAlreadySaveDriverOption = true
                    LogUtils.i(TAG, "saveDriverSeatOption() -> Option:" + miDriverSeatState[0])
                    return
                }
                LogUtils.d(TAG, "saveDriverSeatOption() -> Already save option!")
            }
        }
    }

    fun saveFrontPassengerSeatOption() {
        if (mACSeatOptionSaveHelper != null) {
            if (miRightSeatState[0] == 0 || miRightSeatState[0] == 7) {
                if (!mbAlreadySaveFrontPassengerOption) {
                    mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_FRONT_PASSENGER_SEAT_OPTION, java.lang.Integer.valueOf(miRightSeatState[0]))
                    mbAlreadySaveFrontPassengerOption = true
                    LogUtils.i(TAG, "saveFrontPassengerSeatOption() -> Option:" + miRightSeatState[0])
                    return
                }
                LogUtils.d(TAG, "saveFrontPassengerSeatOption() -> Already save option!")
            }
        }
    }

    private fun dispatchRightSeatStatusChanged(options: Byte, status: Byte, bForce: Boolean, view: IAirConditionView?) {
        var options = options
        if (!mbIgnStatus && (options.toInt() == 0 || options.toInt() == 7)) {
            options = miRightSeatState[0].toByte()
        } else {
            miRightSeatState[0] = options.toInt()
        }
        miRightSeatState[1] = status.toInt()
        if (view != null) {
            LogUtils.i(TAG, "dispatchRightSeatStatusChanged(...) -> There's only one update! options:" + options.toInt() + ",status:" + status.toInt())
            view.onRightSeatStatusChange(options, status)
        } else {
            LogUtils.i(TAG, "dispatchRightSeatStatusChanged(...) -> Update All! options:" + options.toInt() + ",status:" + status.toInt())
            for (mView in mSourceViews) {
                mView.onRightSeatStatusChange(options, status)
            }
        }
        if (mbSeatAll != (options.toInt() == 5 || options.toInt() == 6)) {
            judgeSeatHeatOption(options.toInt() == 5 || options.toInt() == 6)
        }
    }

    private fun dispatchRearLeftSeatStatusChanged(options: Byte, status: Byte, bForce: Boolean, view: IAirConditionView?) {
        var options = options
        if (!mbIgnStatus) {
            options = miRearLeftSeatState[0].toByte()
        } else if (miRearLeftSeatState[0] != options.toInt()) {
            miRearLeftSeatState[0] = options.toInt()
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RLEFT_PASSENGER_SEAT_OPTION, java.lang.Integer.valueOf(miRearLeftSeatState[0]))
        }
        miRearLeftSeatState[1] = status.toInt()
        if (view != null) {
            LogUtils.i(TAG, "dispatchRearLeftSeatStatusChanged(...) -> There's only one update! options:" + options.toInt() + ",status:" + status.toInt())
            view.onRearLeftSeatStatusChange(options, status)
            return
        }
        LogUtils.i(TAG, "dispatchRearLeftSeatStatusChanged(...) -> Update All! options:" + options.toInt() + ",status:" + status.toInt())
        for (mView in mViews) {
            mView.onRearLeftSeatStatusChange(options, status)
        }
    }

    private fun dispatchRearRightSeatStatusChanged(options: Byte, status: Byte, bForce: Boolean, view: IAirConditionView?) {
        var options = options
        if (!mbIgnStatus) {
            options = miRearRightSeatState[0].toByte()
        } else if (miRearRightSeatState[0] != options.toInt()) {
            miRearRightSeatState[0] = options.toInt()
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_RRIGHT_PASSENGER_SEAT_OPTION, java.lang.Integer.valueOf(miRearRightSeatState[0]))
        }
        miRearRightSeatState[1] = status.toInt()
        if (view != null) {
            LogUtils.i(TAG, "dispatchRearRightSeatStatusChanged(...) -> There's only one update! options:" + options.toInt() + ",status:" + status.toInt())
            view.onRearRightSeatStatusChange(options, status)
            return
        }
        LogUtils.i(TAG, "dispatchRearRightSeatStatusChanged(...) -> Update All! options:" + options.toInt() + ",status:" + status.toInt())
        for (mView in mViews) {
            mView.onRearRightSeatStatusChange(options, status)
        }
    }

    private fun dispatchRearBlowerLevelChanged(level: Byte, bForce: Boolean, view: IAirConditionView?) {
        mbyRearLevel = level
        if (view != null) {
            LogUtils.i(TAG, "dispatchRearBlowerLevelChanged(...) -> There's only one update! level:" + level.toInt())
            view.onRearBlowerLevelChange(level)
            return
        }
        LogUtils.i(TAG, "dispatchRearBlowerLevelChanged(...) -> Update All! level:" + level.toInt())
        for (mView in mViews) {
            mView.onRearBlowerLevelChange(level)
        }
    }

    private fun getProperties(strKey: String, strDefault: String): Int {
        val strOption = SystemProperties.get(Constant.DebugTest.BLOWER_CONFIG_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getProperties($strKey):$strOption")
        return strOption.toInt()
    }

    fun getPropertiesData() {
        val iOption = getProperties(Constant.DebugTest.BLOWER_CONFIG_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption != -2 && miBlowerOption != iOption) {
            LogUtils.i(TAG, "autoCoreStart() -> Blower option changed!")
            miBlowerOption = iOption
            dispathBlowerOptionChanged(iOption, null)
        } else {
            LogUtils.i(TAG, "autoCoreStart() -> Blower option no changed!")
        }
        val iOption2 = getProperties("user.seat.heat.option.drv", Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption2 != -2 && miDriverSeatState[0] != iOption2) {
            miDriverSeatState[0] = iOption2
            if (mbSeatAll != (miDriverSeatState[0] == 5 || miDriverSeatState[0] == 6)) {
                judgeSeatHeatOption(miDriverSeatState[0] == 5 || miDriverSeatState[0] == 6)
            }
            LogUtils.i(TAG, "autoCoreStart() -> Driver seat option changed!")
        } else {
            LogUtils.d(TAG, "autoCoreStart() -> Driver seat option no changed!")
        }
        val iOption3 = getProperties("user.seat.heat.option.ast", Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption3 != -2 && miRightSeatState[0] != iOption3) {
            miRightSeatState[0] = iOption3
            if (mbSeatAll != (miRightSeatState[0] == 5 || miRightSeatState[0] == 6)) {
                judgeSeatHeatOption(miRightSeatState[0] == 5 || miRightSeatState[0] == 6)
            }
            LogUtils.i(TAG, "autoCoreStart() -> Front passenger seat option changed!")
        } else {
            LogUtils.d(TAG, "autoCoreStart() -> Front passenger seat option no changed!")
        }
        val iOption4 = getProperties(Constant.DebugTest.FRONT_PASSENGER_APSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption4 != -2 && miArrayFrontPassengerState[0] != iOption4) {
            miArrayFrontPassengerState[0] = iOption4
            judgeSeatPresetOption(miArrayFrontPassengerState[0] == 1)
            LogUtils.i(TAG, "autoCoreStart() -> Front passenger preset apsu option changed!")
        } else {
            LogUtils.d(TAG, "autoCoreStart() -> Front passenger preset apsu option no changed!")
        }
        val iOption5 = getProperties(Constant.DebugTest.REAR_LEFT_PASSENGER_RLPSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption5 != -2 && miArrayRLeftPassengerState[0] != iOption5) {
            miArrayRLeftPassengerState[0] = iOption5
            judgeSeatPresetOption(miArrayRLeftPassengerState[0] == 1)
            LogUtils.i(TAG, "autoCoreStart() -> Front passenger preset rlpsu option changed!")
        } else {
            LogUtils.d(TAG, "autoCoreStart() -> Front passenger preset rlpsu option no changed!")
        }
        val iOption6 = getProperties(Constant.DebugTest.REAR_RIGHT_PASSENGER_RRPSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        if (iOption6 != -2 && miArrayRRightPassengerState[0] != iOption6) {
            miArrayRRightPassengerState[0] = iOption6
            judgeSeatPresetOption(miArrayRRightPassengerState[0] == 1)
            LogUtils.i(TAG, "autoCoreStart() -> Front passenger preset rrpsu option changed!")
        } else {
            LogUtils.d(TAG, "autoCoreStart() -> Front passenger preset rrpsu option no changed!")
        }
        getBeltPropertiesOption()
    }

    private fun dispathBlowerOptionChanged(iOption: Int, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispathBlowerOptionChanged(...) -> There's only one update! iOption:$iOption")
            view.onBlowerOptionChange(iOption)
            return
        }
        LogUtils.i(TAG, "dispathBlowerOptionChanged(...) -> Update All! iOption:$iOption")
        for (mView in mSourceViews) {
            mView.onBlowerOptionChange(iOption)
        }
    }

    private fun dispatchOnMultiVentStatusChange(isOpen: Boolean, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchOnMultiVentStatusChange(...) -> There's only one update! isOpen:$isOpen")
            view.onMultiVentStatusChange(isOpen)
            return
        }
        LogUtils.i(TAG, "dispatchOnMultiVentStatusChange(...) -> Update All! isOpen:$isOpen")
        for (mView in mSourceViews) {
            mView.onMultiVentStatusChange(isOpen)
        }
    }

    private fun dispatchOnHTPControlOption(byOption: Byte, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchOnHTPControlOption(...) -> There's only one update! byOption:" + byOption.toInt())
            view.onHTPControlOption(byOption)
            return
        }
        LogUtils.i(TAG, "dispatchOnHTPControlOption(...) -> Update All! byOption:" + byOption.toInt())
        for (mView in mSourceViews) {
            mView.onHTPControlOption(byOption)
        }
    }

    private fun judgeSeatBeltStatus(iState: Int, bBelt: Boolean): Boolean {
        var belt = bBelt
        when (iState) {
            0 -> belt = false
            1 -> belt = true
            else -> LogUtils.w(TAG, "judgeSeatBeltStatus(...) -> iState：$iState")
        }
        LogUtils.i(TAG, "judgeSeatBeltStatus(...) -> bBelt:$belt")
        return belt
    }

    private fun dispatchFrontPassengerHasPersonChanged(bHas: Boolean, view: IAirConditionView?) {
        if (view == null) {
            LogUtils.i(TAG, "dispatchFrontPassengerHasPersonChanged(...) -> Update All! bHas: $bHas")
            for (mView in mViews) {
                mView.onFrontPassengerSeated(bHas)
            }
            return
        }
        LogUtils.i(TAG, "dispatchFrontPassengerHasPersonChanged(...) -> There's only one update! bHas: $bHas")
        view.onFrontPassengerSeated(bHas)
    }

    private fun openAllForTest() {
        mbAirConditionIsOn = true
        mbInternalRecycle = true
        miAirCleanStatus = 2
        miWindMode = 36866
        mWindLevel = 3
        mTemper = 23.5
        mbyRearLevel = 1.toByte()
        if (LauncherUtils.isKuCar()) {
            miDriverSeatState[0] = 6
            miRightSeatState[0] = 6
            miArrayFrontPassengerState[0] = 1
            miDriverSeatState[1] = 6
            miRightSeatState[1] = 6
        } else {
            miDriverSeatState[0] = 2
            miRightSeatState[0] = 2
            miArrayFrontPassengerState[0] = 0
            miDriverSeatState[1] = 6
            miRightSeatState[1] = 6
        }
        miArrayFrontPassengerState[1] = 2
        miArrayFrontPassengerState[2] = 0
        if (LauncherUtils.isKuCar()) {
            miRearLeftSeatState[0] = 6
            miRearLeftSeatState[1] = 6
            miArrayRLeftPassengerState[0] = 1
            miArrayRLeftPassengerState[1] = 1
            miRearRightSeatState[0] = 6
            miRearRightSeatState[1] = 6
            miArrayRRightPassengerState[0] = 1
            miArrayRRightPassengerState[1] = 1
            miArrayRRightPassengerState[2] = 0
            miBlowerOption = 1
        }
    }

    override fun requestUpdateAirListenerCallback() {
        LogUtils.i(TAG, "requestUpdateAirListenerCallback() Update All！")
        dispathAirConditionStatusChanged(mbAirConditionIsOn, null)
        dispathAirRecycleStatusChanged(mbInternalRecycle, null)
        dispathAirCleanStatusChanged(miAirCleanStatus, null)
        dispatchWindModeStatus(miWindMode, null)
        dispatchWindSpeedStatus(mWindLevel, null, false)
        dispatchTemperatureStatus(mTemper, null)
        dispatchRearBlowerLevelChanged(mbyRearLevel, true, null)
        dispatchOnMultiVentStatusChange(mbMultiVentStatus, null)
        dispatchDriverSeatStatusChanged(miDriverSeatState[0].toByte(), miDriverSeatState[1].toByte(), true, null)
        dispatchRightSeatStatusChanged(miRightSeatState[0].toByte(), miRightSeatState[1].toByte(), true, null)
        dispatchAssistSeatOneTouchModeStatus(miArrayFrontPassengerState[0], miArrayFrontPassengerState[1], miArrayFrontPassengerState[2], true, null)
        dispatchRearLeftSeatOneTouchModeStatus(miArrayRLeftPassengerState[0], miArrayRLeftPassengerState[1], true, null)
        dispatchRearRightSeatOneTouchModeStatus(miArrayRRightPassengerState[0], miArrayRRightPassengerState[1], miArrayRRightPassengerState[2], true, null)
        dispathBlowerOptionChanged(miBlowerOption, null)
        dispatchFrontPassengerHasPersonChanged(miArrayFrontPassengerState[2] == 1 || mbBeltStatusFrontPassenger, null)
        dispatchRearLeftSeatStatusChanged(miRearLeftSeatState[0].toByte(), miRearLeftSeatState[1].toByte(), false, null)
        dispatchRearRightSeatStatusChanged(miRearRightSeatState[0].toByte(), miRearRightSeatState[1].toByte(), false, null)
        dispathIgnStatusChanged(mbIgnStatus, null)
    }

    fun requestUpdateAirListenerCallback(view: IAirConditionView?) {
        LogUtils.i(TAG, "requestUpdateAirListenerCallback() Update All:" + (if (view == null) "true" else "false") + " +++")
        dispathAirConditionStatusChanged(mbAirConditionIsOn, view)
        dispathAirRecycleStatusChanged(mbInternalRecycle, view)
        dispathAirCleanStatusChanged(miAirCleanStatus, view)
        dispatchWindModeStatus(miWindMode, view)
        dispatchWindSpeedStatus(mWindLevel, view, false)
        dispatchTemperatureStatus(mTemper, view)
        dispatchAccOffStatus(java.lang.Boolean.valueOf(mbAccOffStatus), view)
        dispatchRearBlowerLevelChanged(mbyRearLevel, true, view)
        dispatchOnMultiVentStatusChange(mbMultiVentStatus, view)
        dispatchDriverSeatStatusChanged(miDriverSeatState[0].toByte(), miDriverSeatState[1].toByte(), true, view)
        dispatchRightSeatStatusChanged(miRightSeatState[0].toByte(), miRightSeatState[1].toByte(), true, view)
        dispatchAssistSeatOneTouchModeStatus(miArrayFrontPassengerState[0], miArrayFrontPassengerState[1], miArrayFrontPassengerState[2], true, view)
        dispatchRearLeftSeatOneTouchModeStatus(miArrayRLeftPassengerState[0], miArrayRLeftPassengerState[1], true, view)
        dispatchRearRightSeatOneTouchModeStatus(miArrayRRightPassengerState[0], miArrayRRightPassengerState[1], miArrayRRightPassengerState[2], true, view)
        dispathBlowerOptionChanged(miBlowerOption, view)
        dispatchRearLeftSeatStatusChanged(miRearLeftSeatState[0].toByte(), miRearLeftSeatState[1].toByte(), false, view)
        dispatchRearRightSeatStatusChanged(miRearRightSeatState[0].toByte(), miRearRightSeatState[1].toByte(), false, view)
        dispathIgnStatusChanged(mbIgnStatus, view)
    }

    override fun getFrontPassengerHasAPSU(bJudgeOption: Boolean): Int {
        val strOption = SystemProperties.get(Constant.DebugTest.FRONT_PASSENGER_APSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getFrontPassengerHasAPSU():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miArrayFrontPassengerState[0] = iOption and MotionEventCompat.ACTION_MASK
            if (bJudgeOption) {
                judgeSeatPresetOption(miArrayFrontPassengerState[0] == 1)
            }
            return miArrayFrontPassengerState[0]
        }
        LogUtils.w(TAG, "getFrontPassengerHasAPSU() -> Read properties invalid!")
        return iOption
    }

    override fun getRearLeftPassengerHasRLPSU(bJudgeOption: Boolean): Int {
        val strOption = SystemProperties.get(Constant.DebugTest.REAR_LEFT_PASSENGER_RLPSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getRearLeftPassengerHasRLPSU():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miArrayRLeftPassengerState[0] = iOption and MotionEventCompat.ACTION_MASK
            if (bJudgeOption) {
                judgeSeatPresetOption(miArrayRLeftPassengerState[0] == 1)
            }
            return miArrayRLeftPassengerState[0]
        }
        LogUtils.w(TAG, "getRearLeftPassengerHasRLPSU() -> Read properties invalid!")
        return iOption
    }

    override fun getRearRightPassengerHasRRPSU(bJudgeOption: Boolean): Int {
        val strOption = SystemProperties.get(Constant.DebugTest.REAR_RIGHT_PASSENGER_RRPSU_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getRearRightPassengerHasRRPSU():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miArrayRRightPassengerState[0] = iOption and MotionEventCompat.ACTION_MASK
            if (bJudgeOption) {
                judgeSeatPresetOption(miArrayRRightPassengerState[0] == 1)
            }
            return miArrayRRightPassengerState[0]
        }
        LogUtils.w(TAG, "getRearLeftPassengerHasRLPSU() -> Read properties invalid!")
        return iOption
    }

    fun getWindModeValue(): Int {
        return miWindMode
    }

    fun getBlowerOptionValue(): Int {
        return miBlowerOption
    }

    fun getMultiVentOptionValue(): Int {
        return miMultiVentOption
    }

    private fun getMultiVentOption(): Int {
        return -2
    }

    override fun getBlowerOption(): Int {
        val strOption = SystemProperties.get(Constant.DebugTest.BLOWER_CONFIG_OPTION, Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getBlowerOption():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miBlowerOption = iOption and MotionEventCompat.ACTION_MASK
            return miBlowerOption
        }
        LogUtils.w(TAG, "getBlowerOption() -> Read properties invalid!")
        return iOption
    }

    fun getDrivierSeatOptionValue(): Int {
        return miDriverSeatState[0]
    }

    fun getDrivierSeatStateValue(): Int {
        return miDriverSeatState[1]
    }

    override fun getDrivierSeatOption(bJudgeOption: Boolean): Int {
        val strOption = SystemProperties.get("user.seat.heat.option.drv", Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getDrivierSeatOption():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miDriverSeatState[0] = (iOption and MotionEventCompat.ACTION_MASK).toByte().toInt()
            if (bJudgeOption) {
                judgeSeatHeatOption(miDriverSeatState[0] == 5 || miDriverSeatState[0] == 6)
            }
            return miDriverSeatState[0]
        }
        LogUtils.w(TAG, "getDrivierSeatOption() -> Read properties invalid!")
        return iOption
    }

    fun getFrontPassengerSeatOptionValue(): Int {
        return miRightSeatState[0]
    }

    fun getFrontPassengerSeatStateValue(): Int {
        return miRightSeatState[1]
    }

    fun getRearLeftSeatOptionValue(): Int {
        return miRearLeftSeatState[0]
    }

    fun getRearLeftSeatStateValue(): Int {
        return miRearLeftSeatState[1]
    }

    fun getRearRightSeatOptionValue(): Int {
        return miRearRightSeatState[0]
    }

    fun getRearRightSeatStateValue(): Int {
        return miRearRightSeatState[1]
    }

    override fun getFrontPassengerSeatOption(bJudgeOption: Boolean): Int {
        val strOption = SystemProperties.get("user.seat.heat.option.ast", Constant.DebugTest.READ_PROPERTIES_INVALID)
        LogUtils.i(TAG, "getFrontPassengerSeatOption():$strOption")
        val iOption = strOption.toInt()
        if (iOption != -2) {
            miRightSeatState[0] = (iOption and MotionEventCompat.ACTION_MASK).toByte().toInt()
            if (bJudgeOption) {
                judgeSeatHeatOption(miRightSeatState[0] == 5 || miRightSeatState[0] == 6)
            }
            return miRightSeatState[0]
        }
        LogUtils.w(TAG, "getFrontPassengerSeatOption() -> Read properties invalid!")
        return iOption
    }

    override fun onViewClickDriverSeatHeatBeep(bBeep: Boolean) {
        if (!mbDelayToSetHeatSeatLeft) {
            LogUtils.i(TAG, "onViewClickDriverSeatHeatBeep() -> toggleDriverSeatHeat(true -> false)!")
            try {
                Air.getInstance().toggleDriverSeatHeat(true)
                mbDelayToSetHeatSeatLeft = true
                mHandler!!.postDelayed(mRunnableDelayToSetHeatSeatLeft, 100L)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
            if (bBeep) {
                AutoSettings.getInstance().SetBeepAction()
                return
            }
            return
        }
        LogUtils.d(TAG, "onViewClickDriverSeatHeatBeep() -> Delay setting left seat heating!")
    }

    override fun onViewClickFrontPassengerSeatHeatBeep(bBeep: Boolean) {
        if (!mbDelayToSetHeatSeatRight) {
            LogUtils.i(TAG, "onViewClickFrontPassengerSeatHeatBeep() -> togglePassengerSeatHeat(true -> false)!")
            try {
                Air.getInstance().togglePassengerSeatHeat(true)
                mbDelayToSetHeatSeatRight = true
                mHandler!!.postDelayed(mRunnableDelayToSetHeatSeatRight, 100L)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
            if (bBeep) {
                AutoSettings.getInstance().SetBeepAction()
                return
            }
            return
        }
        LogUtils.d(TAG, "onViewClickFrontPassengerSeatHeatBeep() -> Delay setting Right seat heating!")
    }

    override fun onViewClickAirRecycle() {
        LogUtils.i(TAG, "onViewClickAirRecycle() -> Set mbInternalRecycle : " + !mbInternalRecycle)
        mModel.setAirRecycleStatus(!mbInternalRecycle)
    }

    override fun onViewClickAirCondition() {
        LogUtils.i(TAG, "onViewClickAirCondition() -> Set mbAirConditionIsOn : " + !mbAirConditionIsOn)
        mModel.setAirConditionStatus(!mbAirConditionIsOn)
    }

    override fun onViewClickAirClean() {
        val bAirClean = AirCleanStatusManager.getInstance().getToggleStatus()
        LogUtils.i(TAG, "onViewClickAirClean() -> Set air clean : " + !bAirClean)
        mModel.setAirCleanStatus(!bAirClean)
    }

    override fun onViewChangeWindMode(mode: Int) {
        if (mode == 36869) {
            mModel.setFrontDefrostStatus(true)
            LogUtils.i(TAG, "onViewChangeWindMode(...) -> setFrontDefrostStatus(true) -> return!")
            return
        }
        if (mode < 0) {
            miWindMode = if (mIsOpenFrontDefrost) miWindMode else miWindMode + 1
            if (miWindMode > 36868) {
                miWindMode = 36865
            }
        } else {
            miWindMode = mode
        }
        LogUtils.i(TAG, "onViewChangeWindMode() -> Set miWindMode:$miWindMode")
        mModel.setWindModeStatus(miWindMode)
    }

    override fun onViewChangeWindSpeedLevel(level: Int) {
        LogUtils.i(TAG, "onViewChangeWindSpeedLevel(...) -> Set level:$level")
        var level = level
        if (level > 8) {
            level = 8
        } else if (level < 0) {
            level = 0
        }
        mModel.setWindSpeedLevelStatus(level)
    }

    override fun onViewChangeAirConditionTemperatureC(temper: Double) {
        LogUtils.i(TAG, "onViewChangeAirConditionTemperatureC(...) -> Set temper:$temper")
        var temper = temper
        if (temper > 27.0) {
            temper = 254.0
        } else if (temper < 17.0) {
            temper = 1.0
        }
        mModel.setAirConditionTemperatureC(temper)
    }

    override fun toggleRearBlower(open: Boolean) {
        mModel.toggleRearBlower(open)
    }

    override fun toggleMultiVent(open: Boolean) {
        if (LauncherUtils.isMultiVentCar()) {
            mModel.toggleMultiVent(open)
        }
    }

    override fun toggleRearSeatWalkIn(open: Boolean) {
        mModel.toggleRearSeatWalkIn(open)
    }

    override fun toggleFrontPassengerPreset(open: Boolean) {
        mModel.toggleFrontPassengerPreset(open)
    }

    override fun toggleRearLeftPassengerPreset(open: Boolean) {
        mModel.toggleRearLeftPassengerPreset(open)
    }

    override fun toggleRearLeftPassengerPreset1(open: Boolean) {
        mModel.toggleRearLeftPassengerPreset1(open)
    }

    override fun toggleRearLeftPassengerPreset2(open: Boolean) {
        mModel.toggleRearLeftPassengerPreset2(open)
    }

    override fun toggleRearRightPassengerPreset(open: Boolean) {
        mModel.toggleRearRightPassengerPreset(open)
    }

    override fun toggleRearRightPassengerPreset1(open: Boolean) {
        mModel.toggleRearRightPassengerPreset1(open)
    }

    override fun toggleRearRightPassengerPreset2(open: Boolean) {
        mModel.toggleRearRightPassengerPreset2(open)
    }

    override fun driverSeatHeatControl(cmd: Byte) {
        mModel.driverSeatHeatControl(cmd)
    }

    override fun passengerSeatHeatControl(cmd: Byte) {
        mModel.passengerSeatHeatControl(cmd)
    }

    override fun onModelChangeDriverSeatHeatLevel(level: Int) {
        LogUtils.i(TAG, "onModelChangeDriverSeatHeatLevel(...) -> level:$level")
        if (level in 38144..38147) {
            mHandler!!.post(Runnable {
                for (mView in mViews) {
                    mView.updateDriverSeatHeatStatus(level)
                }
            })
        }
    }

    override fun onModelChangeFrontPassengerSeatHeatLevel(level: Int) {
        LogUtils.i(TAG, "onModelChangeFrontPassengerSeatHeatLevel(...) -> level:$level")
        if (level in 38144..38147) {
            mHandler!!.post(Runnable {
                for (mView in mViews) {
                    mView.updateFrontPassengerSeatHeatStatus(level)
                }
            })
        }
    }

    override fun onModelChangeDriverSeatHeatSwitch(isOpen: Boolean) {
        LogUtils.i(TAG, "onModelChangeDriverSeatHeatSwitch(...) -> isOpen:$isOpen")
        mHandler!!.post(Runnable {
            for (mView in mViews) {
                mView.updateDriverSeatHeatStatus(if (isOpen) 2 else 0)
            }
        })
    }

    override fun onModelChangeFrontPassengerSeatHeatSwitch(isOpen: Boolean) {
        LogUtils.i(TAG, "onModelChangeFrontPassengerSeatHeatSwitch(...) -> isOpen:$isOpen")
        mHandler!!.post(Runnable {
            for (mView in mViews) {
                mView.updateFrontPassengerSeatHeatStatus(if (isOpen) 2 else 0)
            }
        })
    }

    private fun dispathAirRecycleStatusChanged(bInternalRecycle: Boolean, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispathAirRecycleStatusChanged(...) -> There's only one update! bInternalRecycle:$bInternalRecycle")
            view.updateAirRecycleStatus(if (bInternalRecycle) 1 else 2)
            return
        }
        LogUtils.i(TAG, "dispathAirRecycleStatusChanged(...) -> Update All! bInternalRecycle:$bInternalRecycle")
        for (mView in mViews) {
            mView.updateAirRecycleStatus(if (bInternalRecycle) 1 else 2)
        }
    }

    override fun onModelChangeAirRecycleStatus(isInternalRecycle: Boolean) {
        LogUtils.i(TAG, "onModelChangeAirRecycleStatus(...) -> isInternalRecycle:$isInternalRecycle")
        mHandler!!.post(Runnable {
            if (mbIgnStatus) {
                if (!mbIgnChanged) {
                    mModelStateChangedDelay[5]!!.startDelay(MESSAGE_AC_CYCLE_UPDATE, if (isInternalRecycle) 1 else 0, null)
                    return@Runnable
                }
                LogUtils.d(TAG, "onModelChangeAirRecycleStatus() -> It's ign changed!")
                mModelStateChangedDelay[5]!!.startDelay(MESSAGE_AC_CYCLE_UPDATE, if (isInternalRecycle) 1 else 0, null, 1500)
                return@Runnable
            }
            LogUtils.d(TAG, "onModelChangeWindMode() -> It's ign off!")
        })
    }

    override fun onModeChangeAutoStatus(bOn: Boolean) {}

    private fun dispathAirConditionStatusChanged(bAirConditionIsOn: Boolean, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispathAirConditionStatusChanged(...) -> There's only one update! bAirConditionIsOn:$bAirConditionIsOn")
            view.updateAirConditionStatus(bAirConditionIsOn)
            return
        }
        LogUtils.i(TAG, "dispathAirConditionStatusChanged(...) -> Update All! bAirConditionIsOn:$bAirConditionIsOn")
        for (mView in mViews) {
            mView.updateAirConditionStatus(bAirConditionIsOn)
        }
    }

    override fun onModelChangeAirConditionStatus(isOn: Boolean) {
        LogUtils.i(TAG, "onModelChangeAirConditionStatus(...) -> isOn:$isOn")
        mHandler!!.post(Runnable {
            if (mbIgnStatus) {
                if (!mbIgnChanged) {
                    mModelStateChangedDelay[4]!!.startDelay(MESSAGE_AC_POWER_UPDATE, if (isOn) 1 else 0, null)
                    return@Runnable
                }
                LogUtils.d(TAG, "onModelChangeAirConditionStatus() -> It's ign changed!")
                mModelStateChangedDelay[4]!!.startDelay(MESSAGE_AC_POWER_UPDATE, if (isOn) 1 else 0, null, 1500)
                return@Runnable
            }
            LogUtils.d(TAG, "onModelChangeAirConditionStatus() -> It's ign off!")
        })
    }

    private fun dispathAirCleanStatusChanged(iAirCleanStatus: Int, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispathAirCleanStatusChanged(...) -> There's only one update! iAirCleanStatus:$iAirCleanStatus")
            view.updateAirCleanStatus(iAirCleanStatus)
            return
        }
        LogUtils.i(TAG, "dispathAirCleanStatusChanged(...) -> Update All! iAirCleanStatus:$iAirCleanStatus")
        for (mView in mViews) {
            mView.updateAirCleanStatus(iAirCleanStatus)
        }
    }

    override fun onModelChangeAirCleanStatus(status: Int) {
        LogUtils.i(TAG, "onModelChangeAirCleanStatus(...) -> status:$status")
        mHandler!!.post(Runnable {
            miAirCleanStatus = status
            dispathAirCleanStatusChanged(status, null)
        })
    }

    override fun onModelChangeWindMode(mode: Int) {
        LogUtils.i(TAG, "onModelChangeWindMode($mode)! currentThread().getId():" + Thread.currentThread().id)
        if (mHandler != null) {
            mHandler!!.post(Runnable {
                if (mbIgnStatus) {
                    if (!mbIgnChanged) {
                        mModelStateChangedDelay[2]!!.startDelay(MESSAGE_WIND_MODE_UPDATE, mode, null)
                        return@Runnable
                    }
                    LogUtils.d(TAG, "onModelChangeWindMode() -> It's ign changed!")
                    mModelStateChangedDelay[2]!!.startDelay(MESSAGE_WIND_MODE_UPDATE, mode, null, 1500)
                    return@Runnable
                }
                LogUtils.d(TAG, "onModelChangeWindMode() -> It's ign off!")
            })
        }
        if (mode != 36864) {
            LogUtils.i(TAG, "onModelChangeWindMode(...) -> put(KEY_AIR_WIND_MODE,option):$mode")
            mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_WIND_MODE, java.lang.Integer.valueOf(mode))
        } else {
            LogUtils.d(TAG, "onModelChangeWindMode(...) -> windModeStatus: $mode")
        }
    }

    override fun onModelChangeFrontDefrostStatus(isOn: Boolean) {
        LogUtils.i(TAG, "onModelChangeFrontDefrostStatus, isOn: $isOn")
        mHandler!!.post(Runnable {
            mIsOpenFrontDefrost = isOn
        })
        if (isOn) {
            onModelChangeWindMode(36869)
        }
    }

    override fun onModelChangeWindSpeedLevelMode(mode: Int) {
        LogUtils.i(TAG, "onModelChangeWindSpeedLevelMode($mode)! currentThread().getId():" + Thread.currentThread().id)
        if (mHandler != null) {
            mHandler!!.post(Runnable {
                if (!mbRemoterAirListenerOk) {
                    mHandler!!.removeCallbacks(mRunnableReConnectRemoteAirListener)
                    mbRemoterAirListenerOk = true
                }
                if (mbIgnStatus) {
                    if (!mbIgnChanged) {
                        mModelStateChangedDelay[1]!!.startDelay(MESSAGE_WIND_SPEED_UPDATE, mode, null)
                    } else {
                        mModelStateChangedDelay[1]!!.startDelay(MESSAGE_WIND_SPEED_UPDATE, mode, null, 1500)
                        if (!mbStartFilter) {
                            if (miWindSpeedDelay == 39168 && mode > 39168) {
                                LogUtils.i(TAG, "onModelChangeWindSpeedLevelMode() -> mRunnableChangedDelayTime.run()! miWindSpeed:$mode")
                                miWindSpeedDelay = mode
                                if (mHandler != null) {
                                    mHandler!!.removeCallbacks(mRunnableChangedDelayTime)
                                    mHandler!!.postDelayed(mRunnableChangedDelayTime, 1000L)
                                }
                            }
                        } else {
                            mbStartFilter = false
                        }
                    }
                } else {
                    LogUtils.d(TAG, "onModelChangeWindSpeedLevelMode() -> It's ign off!")
                }
                miWindSpeedDelay = mode
            })
        }
        mACSeatOptionSaveHelper.putApply(Constant.SP.Key.KEY_AIR_LEVEL, java.lang.Integer.valueOf(mode))
    }

    override fun onModelChangeAirConditionTemperatureC(temper: Double) {
        LogUtils.i(TAG, "onModelChangeAirConditionTemperatureC($temper)! currentThread().getId():" + Thread.currentThread().id)
        if (mHandler != null) {
            mHandler!!.post(Runnable {
                if (mbIgnStatus) {
                    if (!mbIgnChanged) {
                        mModelStateChangedDelay[3]!!.startDelay(MESSAGE_AIR_TEMPERATURE_UPDATE, 0, java.lang.Double.valueOf(temper))
                        return@Runnable
                    }
                    LogUtils.d(TAG, "onModelChangeAirConditionTemperatureC() -> It's ign changed!")
                    mModelStateChangedDelay[3]!!.startDelay(MESSAGE_AIR_TEMPERATURE_UPDATE, 0, java.lang.Double.valueOf(temper), 1500)
                    return@Runnable
                }
                LogUtils.d(TAG, "onModelChangeAirConditionTemperatureC() -> It's ign off!")
            })
        }
        mACSeatOptionSaveHelper.putDoubleApply(Constant.SP.Key.KEY_AIR_TEMPERATURE, temper)
    }

    fun getIgnCurrentStatus(): Boolean {
        return mbIgnStatus
    }

    private fun dispathIgnStatusChanged(iIgnStatus: Boolean, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispathIgnStatusChanged(...) -> There's only one update! iIgnStatus:$iIgnStatus")
            view.updateViewOnIgnStatusChange(iIgnStatus)
            return
        }
        LogUtils.i(TAG, "dispathIgnStatusChanged(...) -> Update All! mbIgnStatus:$iIgnStatus")
        for (mView in mViews) {
            mView.updateViewOnIgnStatusChange(iIgnStatus)
        }
    }

    private fun startIgnDelayTime() {
        LogUtils.i(TAG, "startIgnDelayTime()")
        mbIgnChanged = true
        mbStartFilter = true
        resetModelState()
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableChangedDelayTime)
            mHandler!!.postDelayed(mRunnableChangedDelayTime, 4000L)
        }
    }

    override fun onModelChangeIgnStatus(isOn: Boolean?) {
        LogUtils.i(TAG, "onModelChangeIgnStatus($isOn)! currentThread().getId():" + Thread.currentThread().id)
        mHandler!!.post(Runnable {
            mViews = mSourceViews
            mbIgnStatus = isOn!!
            startIgnDelayTime()
            dispathIgnStatusChanged(isOn, null)
            AppState.app.setIgnStatus(isOn)
            LogUtils.d(TAG, "mViews.size()=" + mViews.size + ", isIgnOn=$isOn")
            if (!isOn) {
                mViews = mNullViews
                miDriverSeatState[1] = 2
                miRightSeatState[1] = 2
                miRearLeftSeatState[1] = 2
                miRearRightSeatState[1] = 2
            } else {
                requestUpdateAirListenerCallback()
            }
            if (mIgnStateChangedListener != null) {
                mIgnStateChangedListener!!.onIgnStateChangedListener(if (isOn) 1 else 0)
            }
        })
    }

    override fun onModelChangeAccStatus(isOff: Boolean?) {
        mHandler!!.post(Runnable {
            LogUtils.i(TAG, "onModelChangeAccOffStatus($isOff)!")
            mbAccOffStatus = isOff!!
            dispatchAccOffStatus(isOff, null)
        })
    }

    private fun dispatchAccOffStatus(isOff: Boolean?, view: IAirConditionView?) {
        if (view != null) {
            LogUtils.i(TAG, "dispatchAccOffStatus(...) -> There's only one update! isOff:$isOff")
            view.updateViewOnAccStatusChange(isOff!!)
            return
        }
        LogUtils.i(TAG, "dispatchAccOffStatus(...) -> Update All! isOff:$isOff")
        for (mView in mSourceViews) {
            mView.updateViewOnAccStatusChange(isOff!!)
        }
    }

    private fun clearAirListenerData() {
        mbyRearLevel = 0.toByte()
        miDriverSeatState[1] = 2
        miRightSeatState[1] = 2
        miArrayFrontPassengerState[1] = 0
        miArrayFrontPassengerState[2] = 0
        miArrayRLeftPassengerState[1] = 0
        miArrayRRightPassengerState[1] = 0
        miArrayRRightPassengerState[2] = 0
    }

    override fun onSBRStatusChanged(bSeated: Boolean) {}

    @Throws(RemoteException::class)
    fun rearBlowerControl(level: Byte) {
        mModel.rearBlowerControl(level)
    }

    fun setCallBack(mCallBack: AirStatusCallBackKu?) {
        mModel.setAirViewProxy(mCallBack)
    }

    fun getCurrentSeatIndex(): Int {
        return miCurrentSeatIndex
    }

    fun setCurrentSeatIndex(iSeatIndex: Int) {
        miCurrentSeatIndex = iSeatIndex
    }

    fun getCurrentViewType(): Int {
        return miCurrentViewType
    }

    fun setCurrentViewType(iViewType: Int) {
        miCurrentViewType = iViewType
    }

    override fun onSwitchViewPage(iViewType: Int, iIndex: Int, bBeep: Boolean): Boolean {
        LogUtils.i(TAG, "onSwitchViewPage(...) -> iViewType:$iViewType , iIndex:$iIndex,TimeMillis()：" + System.currentTimeMillis())
        miCurrentViewType = iViewType
        miCurrentSeatIndex = iIndex
        if (iViewType != IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL) {
            return false
        }
        for (view in mViews) {
            if (view is AirConditionViewImpl) {
                var bRetrun = view.onSwitchViewPage(iViewType, iIndex)
                if (bRetrun) {
                    bRetrun = view.isViewShowing()
                }
                LogUtils.d(TAG, "onSwitchViewPage(...) -> AirConditionViewImpl bRetrun:$bRetrun")
            }
        }
        var iView = 0
        when (iIndex) {
            IAirConditionPresenter.VIEW_INDEX_AC_PAGE -> iView = 0
            IAirConditionPresenter.VIEW_INDEX_LEFT_SEAT_PAGE -> iView = 1
            IAirConditionPresenter.VIEW_INDEX_RIGHT_SEAT_PAGE -> iView = 2
            IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE -> iView = 3
            IAirConditionPresenter.VIEW_INDEX_SEAT_RR_SEAT_PAGE -> iView = 4
            IAirConditionPresenter.VIEW_INDEX_SEAT_DEFAULT_PAGE -> iView = 6
        }
        if (VoiceProxy.getInstance().isVrStarted()) {
            VoiceProxy.getInstance().hideVR()
            LogUtils.i(TAG, "onSwitchViewPage -> hideVR!")
        }
        LauncherUtils.startActivityAsCurrentUser(
            mContext,
            Intent(mContext, AirConditionerActivity::class.java).setFlags(268435456).putExtra(Util.OPEN_AIRFRESH, iView).putExtra("bFromPresenter", true)
        )
        if (mbFirstStartView) {
            mbFirstStartView = false
            AppState.app.mapControl(false, true)
        } else {
            AppState.app.mapControl(false, false)
        }
        if (!bBeep) {
            return true
        }
        AutoSettings.getInstance().SetBeepAction()
        return true
    }

    override fun resetDelayRunnableFlags() {
        mbDelayToSetHeatSeatLeft = false
        mbDelayToSetHeatSeatRight = false
        mbDelayToSetWindSeatLeft = false
        mbDelayToSetWindSeatRight = false
    }

    override fun driverSeatCoolerControlBeep(bBeep: Boolean) {
        if (!mbDelayToSetWindSeatLeft) {
            LogUtils.i(TAG, "driverSeatCoolerControlBeep() -> mModel.driverSeatCoolerControlBeep(true -> false)!")
            try {
                mModel.driverSeatCoolerControl(true)
                mbDelayToSetWindSeatLeft = true
                mHandler!!.postDelayed(mRunnableDelayToSetWindSeatLeft, 100L)
                if (bBeep) {
                    AutoSettings.getInstance().SetBeepAction()
                    return
                }
                return
            } catch (e: RemoteException) {
                e.printStackTrace()
                mbDelayToSetWindSeatLeft = false
                return
            }
        }
        LogUtils.d(TAG, "driverSeatCoolerControlBeep() -> Delay setting left seat wind!")
    }

    override fun frontPassengerSeatCoolerControlBeep(bBeep: Boolean) {
        if (!mbDelayToSetWindSeatRight) {
            LogUtils.i(TAG, "frontPassengerSeatCoolerControlBeep() -> mModel.frontPassengerSeatCoolerControlBeep(true -> false)!")
            try {
                mModel.frontPassengerSeatCoolerControl(true)
                mbDelayToSetWindSeatRight = true
                mHandler!!.postDelayed(mRunnableDelayToSetWindSeatRight, 100L)
                if (bBeep) {
                    AutoSettings.getInstance().SetBeepAction()
                    return
                }
                return
            } catch (e: RemoteException) {
                e.printStackTrace()
                mbDelayToSetWindSeatRight = false
                return
            }
        }
        LogUtils.d(TAG, "frontPassengerSeatCoolerControlBeep() -> Delay setting right seat wind!")
    }

    private fun getSeatHeatCurrentLevel(iStatus: Int): Int {
        when (iStatus) {
            6 -> return 1
            7 -> return 2
            8 -> return 3
            else -> return 0
        }
    }

    private fun getSeatVentCurrentLevel(iStatus: Int): Int {
        when (iStatus) {
            3 -> return 1
            4 -> return 2
            5 -> return 3
            else -> return 0
        }
    }

    fun activityFirstStart() {
        LogUtils.i(TAG, "activityFirstStart() -> TimeMillis():" + System.currentTimeMillis())
        if (mHandler != null) {
            mHandler!!.postDelayed({
                miCurrentViewTypeToActivity = -1
                judgeAirConditionViewType(mbSeatAll, mbSeatPreset)
            }, 15L)
        }
    }

    private fun judgeSeatHeatOption(bSeatHeat: Boolean) {
        LogUtils.d(TAG, "judgeSeatHeatOption($bSeatHeat)!")
        if (!bSeatHeat) {
            mbSeatAll = false
            if (miDriverSeatState[0] == 5 || miDriverSeatState[0] == 6) {
                LogUtils.i(TAG, "miDriverSeatState[...] -> mbSeatAll = true:" + miDriverSeatState[0])
                mbSeatAll = true
            } else if (miRightSeatState[0] == 5 || miRightSeatState[0] == 6) {
                LogUtils.i(TAG, "miRightSeatState[...] -> mbSeatAll = true:" + miRightSeatState[0])
                mbSeatAll = true
            }
        } else {
            mbSeatAll = true
        }
        LogUtils.i(TAG, "judgeSeatHeatOption(...) -> mbSeatAll:$mbSeatAll")
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableJudgetViewType)
            mHandler!!.postDelayed(mRunnableJudgetViewType, 500L)
        }
    }

    private fun judgeSeatPresetOption(bSeatPreset: Boolean) {
        if (!bSeatPreset) {
            mbSeatPreset = miArrayFrontPassengerState[0] == 1 || miArrayRLeftPassengerState[0] == 1 || miArrayRRightPassengerState[0] == 1
        } else {
            mbSeatPreset = true
        }
        LogUtils.i(TAG, "judgeSeatPresetOption(...) -> mbSeatPreset:$mbSeatPreset")
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableJudgetViewType)
            mHandler!!.postDelayed(mRunnableJudgetViewType, 500L)
        }
    }

    fun getSeatPreset(): Boolean {
        return mbSeatPreset
    }

    fun getCurrentViewTypeToActivity(): Int {
        return miCurrentViewTypeToActivity
    }

    private fun judgeAirConditionViewType(bSeatAll: Boolean, bSeatPreset: Boolean): Boolean {
        var iViewType: Int
        mbSeatAll = bSeatAll
        mbSeatPreset = bSeatPreset
        if (bSeatPreset) {
            iViewType = 2
            AppState.app.setAirSeatState(1)
        } else {
            iViewType = if (bSeatAll) {
                1
            } else {
                0
            }
            AppState.app.setAirSeatState(-1)
        }
        if (miCurrentViewTypeToActivity != iViewType) {
            if (mAirConditionViewChangedListener != null) {
                LogUtils.i(TAG, "judgeAirConditionViewType() -> onAirConditionViewChanged(...) iViewType：$iViewType,bSeatAll:$bSeatAll,bSeatPreset:$bSeatPreset")
                miCurrentViewTypeToActivity = mAirConditionViewChangedListener!!.onAirConditionViewChanged(iViewType)
                return true
            }
            LogUtils.d(TAG, "judgeAirConditionViewType() -> mAirConditionViewChangedListener == null! bSeatAll:$bSeatAll,bSeatPreset:$bSeatPreset")
            return true
        }
        LogUtils.i(TAG, "judgeAirConditionViewType() -> miCurrentViewTypeToActivity == iViewType! bSeatAll:$bSeatAll,bSeatPreset:$bSeatPreset")
        return false
    }

    fun setAirConditionViewChangedListener(airConditionViewChangedListener: AirConditionViewChangedListener?) {
        mAirConditionViewChangedListener = airConditionViewChangedListener
        LogUtils.i(TAG, "setAirConditionViewChangedListener() judgeAirConditionViewType(...)!")
    }

    fun setIgnStateChangedListener(ignStateChangedListener: IgnStateChangedListener?) {
        mIgnStateChangedListener = ignStateChangedListener
    }

    private fun initModelStateChancedDelay(iTime: Int, iCount: Int) {
        LogUtils.i(TAG, "initModelStateChancedDelay($iTime,$iCount)!")
        for (i in mModelStateChangedDelay.indices) {
            if (mModelStateChangedDelay[i] == null) {
                mModelStateChangedDelay[i] = ModelStateChangedDelay()
            }
            mModelStateChangedDelay[i]!!.setDelayTime(iTime)
            mModelStateChangedDelay[i]!!.setTotalCount(iCount)
            mModelStateChangedDelay[i]!!.setDelayHandler(mHandler)
        }
        mModelStateChangedDelay[0]!!.setTotalCount(5)
        mModelStateChangedDelay[0]!!.setDelayTime(50)
    }

    private fun resetModelState() {
        LogUtils.i(TAG, "resetModelState()!")
        for (i in mModelStateChangedDelay.indices) {
            if (mModelStateChangedDelay[i] != null) {
                mModelStateChangedDelay[i]!!.clearCount()
            }
        }
        if (mHandler != null) {
            mHandler!!.removeMessages(MESSAGE_WIND_SPEED_UPDATE)
            mHandler!!.removeMessages(MESSAGE_WIND_MODE_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AIR_TEMPERATURE_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_POWER_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_CYCLE_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_REAR_WIND_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_AIR_CLEAN_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_REAR_WIND_OPTION)
            mHandler!!.removeMessages(MESSAGE_AC_MULTIVENT_UPDATE)
            mHandler!!.removeMessages(MESSAGE_AC_MULTIVENT_OPTION)
        }
    }

    inner class ModelStateChangedDelay {
        private var delayHandler: Handler? = null
        private var iDelayTime: Int = 0
        private var iStartCount: Int = 0
        private var iTotalCount: Int = 0
        private var iWhat: Int = 0

        fun setTotalCount(iCount: Int) {
            iTotalCount = iCount
        }

        fun setDelayTime(iTime: Int) {
            iDelayTime = iTime
        }

        fun setDelayHandler(handler: Handler?) {
            delayHandler = handler
        }

        fun clearCount() {
            LogUtils.d(TAG, "clearCount(...)! hashCode()：" + hashCode())
            iStartCount = 0
        }

        fun removeMessages() {
            if (delayHandler != null) {
                delayHandler!!.removeMessages(iWhat)
            }
        }

        fun startDelay(iWhat: Int, iArg0: Int, obj: Any?) {
            startDelay(iWhat, iArg0, obj, iTotalCount, iDelayTime)
        }

        fun startDelay(iWhat: Int, iArg0: Int, obj: Any?, iDelayTimeOne: Int) {
            startDelay(iWhat, iArg0, obj, iTotalCount, iDelayTimeOne)
        }

        fun startDelay(iWhat: Int, iArg0: Int, obj: Any?, iTotalCount: Int, iDelayTime: Int) {
            this.iWhat = iWhat
            if (iStartCount >= iTotalCount) {
                LogUtils.d(TAG, "startDelay(...) -> iStartCount == $iStartCount,hashCode()：" + hashCode())
                iStartCount = 0
                if (delayHandler != null) {
                    delayHandler!!.removeMessages(iWhat)
                    if (obj != null) {
                        delayHandler!!.obtainMessage(iWhat, obj).sendToTarget()
                        return
                    }
                    delayHandler!!.obtainMessage(iWhat, iArg0, 0).sendToTarget()
                    return
                }
                return
            }
            if (delayHandler != null) {
                delayHandler!!.removeMessages(iWhat)
                if (obj != null) {
                    delayHandler!!.sendMessageDelayed(delayHandler!!.obtainMessage(iWhat, obj), iDelayTime.toLong())
                } else {
                    delayHandler!!.sendMessageDelayed(delayHandler!!.obtainMessage(iWhat, iArg0, 0), iDelayTime.toLong())
                }
                iStartCount++
            }
        }
    }

    companion object {
        const val MESSAGE_AC_AIR_CLEAN_UPDATE = 107
        const val MESSAGE_AC_CYCLE_UPDATE = 105
        const val MESSAGE_AC_MULTIVENT_OPTION = 110
        const val MESSAGE_AC_MULTIVENT_UPDATE = 109
        const val MESSAGE_AC_POWER_UPDATE = 104
        const val MESSAGE_AC_REAR_WIND_OPTION = 108
        const val MESSAGE_AC_REAR_WIND_UPDATE = 106
        const val MESSAGE_AIR_TEMPERATURE_UPDATE = 103
        const val MESSAGE_IGN_STATE_UPDATE = 100
        const val MESSAGE_WIND_MODE_UPDATE = 102
        const val MESSAGE_WIND_SPEED_UPDATE = 101
        const val SHOW_ONE_ROW_VIEW_TEST = 10
        const val SHOW_TWO_ROW_VIEW_TEST = 11
        const val SHOW_TWO_TAB_VIEW_TEST = 12
        const val SUPPORTED_SEAT_PRESET = 1
        const val UNKOWN_SEAT_PRESET = 0
        const val UNSUPPORTED_SEAT_PRESET = -1
        const val VIEW_TYPE_COMPACT_VIEW = 3
        const val VIEW_TYPE_ONE_ROW = 0
        const val VIEW_TYPE_TWO_ROW = 1
        const val VIEW_TYPE_TWO_TAB = 2

        private var mInstance: AirConditionPresenterImpl? = null

        @JvmStatic
        fun getInstance(): AirConditionPresenterImpl? {
            if (mInstance == null) {
                synchronized(AirConditionPresenterImpl::class.java) {
                    if (mInstance == null) {
                        mInstance = AirConditionPresenterImpl()
                    }
                }
            }
            return mInstance
        }
    }
}
