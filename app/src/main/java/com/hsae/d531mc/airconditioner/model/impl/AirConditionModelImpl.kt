package com.hsae.d531mc.airconditioner.model.impl

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Handler
import android.os.RemoteException
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.voice.VoiceProxy
import com.hsae.d531mc.airconditioner.constant.Constant
import com.hsae.d531mc.airconditioner.model.IAirConditionModel
import com.hsae.d531mc.airconditioner.presenter.AirCleanStatusManager
import com.hsae.d531mc.airconditioner.presenter.IAirConditionPresenter
import com.hsae.d531mc.airconditioner.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.airconditioner.utils.DeviceUtil
import com.hsae.d531mc.airconditioner.view.impl.AirStatusCallBackKu
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.UserInfoCollection

class AirConditionModelImpl(presenter: IAirConditionPresenter) : IAirConditionModel, Air.AirListener, Soc.SocStatusListener, AirCleanStatusManager.AirCleanStatusChangeListener {
    private var mBlowerControlTimeGap: Long = 0
    private var mBlowerControlUpdateParamTime: Long = 0
    private var mCallBack: AirStatusCallBackKu? = null
    private var mDelayBlowerControlRunnable: Runnable? = null
    private var mDelayTemperControlRunnable: Runnable? = null
    private val mHandler: Handler
    private var mIgnStatus: Int = 0
    private var mPresenter: IAirConditionPresenter
    private val mSharedPreferences: SharedPreferences
    private var mSoc: Soc = Soc.getInstance()
    private var mSupportDriverSeatHeat: Boolean = false
    private var mSupportFontPassengerSeatHeat: Boolean = false
    private var mTemperControlTimeGap: Long = 0
    private var mTemperControlUpdateParamTime: Long = 0
    private var mTouchPadEnable: Boolean = false
    private var mTouchPadEnableBroadcastReceiver: BroadcastReceiver? = null
    private val TAG = AirConditionModelImpl::class.java.simpleName
    private var mTemperControlRunnableEnable = false
    private var mBlowerControlRunnableEnable = false
    private val mDelayTime: Long = 400
    private var mUnsetWindSpeedLevelParam = -1
    private var mUnsetTemperatureParam = -1.0
    private var mbFirstStart = true

    private val mAutoCoreStartListener = object : LauncherApplication.AutoCoreStartListener {
        override fun onAutoCoreStartListener(bStart: Boolean) {
            LogUtils.d(TAG, "onAutoCoreStartListener() +++")
            AirConditionPresenterImpl.getInstance()!!.autoCoreStart()
            reConnectRemoteAirListener(false)
            if (mSoc != null) {
                mSoc.unregisterSocStatusListener(this@AirConditionModelImpl)
            }
            mSoc = Soc()
            mSoc.registerSocStatusListener(this@AirConditionModelImpl)
            if (mbFirstStart) {
                mbFirstStart = false
            } else {
                LogUtils.d(TAG, "onAutoCoreStartListener() getIgnState()!")
                mSoc.getIgnState()
            }
        }
    }

    fun reConnectRemoteAirListener(bRequest: Boolean) {
        try {
            Air.getInstance().reconnectCallback()
            Air.getInstance().unRegisterListener(this)
            Air.getInstance().registerListener(this)
            if (bRequest) {
                requestAllData()
            }
            LogUtils.i(TAG, "reConnectRemoteAirListener($bRequest) ---")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    init {
        LogUtils.i(TAG, "AirConditionModelImpl")
        this.mPresenter = presenter
        this.mHandler = Handler()
        this.mSoc = Soc.getInstance()
        try {
            Air.getInstance().registerListener(this)
            this.mSoc.registerSocStatusListener(this)
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        LauncherApplication.getInstance()!!.registerAutoCoreStartListener(mAutoCoreStartListener)
        AirCleanStatusManager.getInstance().addStatusChangeListener(this)
        this.mSharedPreferences = this.mPresenter.getContext().getSharedPreferences(Constant.SP.NAME, 0)
        this.mSupportDriverSeatHeat = DeviceUtil.isSupportDriverSeatHeat()
        this.mSupportFontPassengerSeatHeat = DeviceUtil.isSupportFontPassengerSeatHeat()
        this.mTouchPadEnable = DeviceUtil.isTouchPadEnable()
        LogUtils.i(TAG, "AirConditionModelImpl， mTouchPadEnable: $mTouchPadEnable")
        if (!this.mTouchPadEnable) {
            this.mTouchPadEnableBroadcastReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    LauncherApplication.getInstance()!!.unregisterReceiver(this@AirConditionModelImpl.mTouchPadEnableBroadcastReceiver)
                    this@AirConditionModelImpl.mTouchPadEnable = true
                    LogUtils.i(TAG, "AirConditionModelImpl, mTouchPadEnableBroadcastReceiver, mTouchPadEnable: " + this@AirConditionModelImpl.mTouchPadEnable)
                    this@AirConditionModelImpl.mPresenter.onModelChangeIgnStatus(java.lang.Boolean.valueOf(this@AirConditionModelImpl.mIgnStatus == 2))
                }
            }
            LauncherApplication.getInstance()!!.registerReceiver(mTouchPadEnableBroadcastReceiver, IntentFilter(Constant.Intent.Action.TOUCH_PAD_ENABLE))
        }
        this.mDelayBlowerControlRunnable = Runnable {
            mBlowerControlTimeGap = 400 - (System.currentTimeMillis() - mBlowerControlUpdateParamTime)
            LogUtils.i(TAG, "AirConditionModelImpl, mDelayBlowerControlRunnable, mBlowerControlTimeGap: $mBlowerControlTimeGap, mUnsetWindSpeedLevelParam: $mUnsetWindSpeedLevelParam")
            if (mBlowerControlTimeGap <= 0) {
                LogUtils.d(TAG, "mDelayBlowerControlRunnable: mUnsetWindSpeedLevelParam=$mUnsetWindSpeedLevelParam")
                setWindSpeedLevelStatusImmediately(mUnsetWindSpeedLevelParam)
                mBlowerControlRunnableEnable = false
                return@Runnable
            }
            LauncherApplication.getHandler()!!.postDelayed(this.mDelayBlowerControlRunnable!!, mBlowerControlTimeGap)
        }
        this.mDelayTemperControlRunnable = Runnable {
            mTemperControlTimeGap = 400 - (System.currentTimeMillis() - mTemperControlUpdateParamTime)
            LogUtils.i(TAG, "AirConditionModelImpl, mDelayTemperControlRunnable, mTemperControlTimeGap: $mTemperControlTimeGap, mUnsetTemperatureParam: $mUnsetTemperatureParam")
            if (mTemperControlTimeGap <= 0) {
                LogUtils.d(TAG, "mDelayTemperControlRunnable: mUnsetTemperatureParam=$mUnsetTemperatureParam")
                setAirConditionTemperatureCImmediately(mUnsetTemperatureParam)
                mTemperControlRunnableEnable = false
                return@Runnable
            }
            LauncherApplication.getHandler()!!.postDelayed(this.mDelayTemperControlRunnable!!, mTemperControlTimeGap)
        }
    }

    // Air.AirListener 空回调与转发（Java 接口覆写需 override）
    override fun onAirConnectedResponse(b: Boolean) {}
    override fun maxAcResponse(b: Boolean, i: Int) {}
    override fun acResponse(b: Boolean, i: Int) {}
    override fun internalRecycleResponse(b: Boolean, i: Int) {}
    override fun outerCirculationResponse(b: Boolean, i: Int) {}
    override fun dualResponse(b: Boolean, i: Int) {}
    override fun modeResponse(i: Int, i1: Int) {}
    override fun airAmplifierResponse(b: Boolean, i: Int) {}
    override fun frontDefrostResponse(b: Boolean, i: Int) {}
    override fun rearDefrostResponse(b: Boolean, i: Int) {}
    override fun displayStatusResponse(b: Boolean, i: Int) {}
    override fun windSpeedResponse(i: Int, i1: Int) {}
    override fun leftTemperatureResponse(i: Int, i1: Int) {}
    override fun rightTemperatureResponse(i: Int, i1: Int) {}
    override fun autoStatusResponse(b: Boolean, i: Int) {}
    override fun aqsResponse(i: Int) {}
    override fun lonResponse(i: Int) {}
    override fun outResponse(i: Int) {}
    override fun onTemperatureC(v: Double) {}
    override fun onTemperatureF(i: Int) {}

    override fun onTemperatureSeatC(v: Double) {
        LogUtils.i(TAG, "onTemperatureSeatC, temperatureC: $v")
        mPresenter.onModelChangeAirConditionTemperatureC(v)
        mSharedPreferences.edit().putFloat(Constant.SP.Key.FLOAT_AIR_CONDITION_TEMPERATURE_C, v.toFloat()).apply()
    }

    override fun onTemperatureSeatF(i: Int) {}

    override fun onDisplayAcMode(i: Int) {
        LogUtils.i(TAG, "onDisplayAcMode, windMode: $i")
        mPresenter.onModelChangeWindMode(i)
    }

    override fun onTemperatureUnit(i: Int) {}

    override fun onAirCleanSystem(b: Boolean) {
        LogUtils.i(TAG, "onAirCleanSystem, cleanSystem: $b")
        mHandler.post(Runnable {
            if (b) {
                AirCleanStatusManager.getInstance().notiOpen()
            } else {
                AirCleanStatusManager.getInstance().notiClose()
            }
        })
    }

    override fun onDisplayAuto(b: Boolean) {
        mPresenter.onModeChangeAutoStatus(b)
    }

    override fun onDisplayIntake(b: Boolean) {
        LogUtils.i(TAG, "onDisplayIntake, recycleStatus: $b")
        mPresenter.onModelChangeAirRecycleStatus(b)
        mSharedPreferences.edit().putBoolean(Constant.SP.Key.BOOLEAN_AIR_INTERNAL_RECYCLE_OPEN, b).apply()
    }

    override fun onDisplayAc(b: Boolean) {
        LogUtils.i(TAG, "onDisplayAc, airConditionStatus: $b")
        mPresenter.onModelChangeAirConditionStatus(b)
        mSharedPreferences.edit().putBoolean(Constant.SP.Key.BOOLEAN_AIR_CONDITION_OPEN, b).apply()
    }

    override fun onDisplayAcOperation(i: Int) {}

    override fun onFrontLedStatus(b: Boolean) {
        LogUtils.i(TAG, "onFrontLedStatus, frontDefrostStatus: $b")
        mPresenter.onModelChangeFrontDefrostStatus(b)
    }

    override fun onDisplayMainBlower(i: Int) {
        LogUtils.i(TAG, "onDisplayMainBlower, windSpeedLevelMode: $i")
        mPresenter.onModelChangeWindSpeedLevelMode(i)
        if (i > 39169 && i <= 39177) {
            mSharedPreferences.edit().putInt(Constant.SP.Key.INT_WIND_SPEED_LEVEL, i).apply()
        }
    }

    override fun onDefogState(b: Boolean) {}

    override fun onDriverHeat(b: Boolean) {
        LogUtils.i(TAG, "onDriverHeat, driverSeatHeat: $b")
        if (b != mSupportDriverSeatHeat) {
            LogUtils.e(TAG, "是否支持驾驶座加热与配置不一致：" + !b + "-->" + b + ",现重新写入配置并刷新界面")
            mSupportDriverSeatHeat = b
            DeviceUtil.setSupportDriverSeatHeat(b)
            mPresenter.onModelChangeDriverSeatHeatSwitch(b)
        }
    }

    override fun onDriverLevel(i: Int) {
        LogUtils.i(TAG, "onDriverLevel, driverSeatHeatLevel: $i")
        mPresenter.onModelChangeDriverSeatHeatLevel(i)
        mSharedPreferences.edit().putInt(Constant.SP.Key.INT_DRIVER_SEAT_HEAT_LEVEL, i).apply()
    }

    override fun onRightHeat(b: Boolean) {
        LogUtils.i(TAG, "onRightHeat, fontPassengerSeatHeat: $b")
        if (b != mSupportFontPassengerSeatHeat) {
            LogUtils.e(TAG, "是否支持副驾驶座加热与配置不一致：" + !b + "-->" + b + ",现重新写入配置并刷新界面")
            mSupportFontPassengerSeatHeat = b
            DeviceUtil.setSupportFontPassengerSeatHeat(b)
            mPresenter.onModelChangeFrontPassengerSeatHeatSwitch(b)
        }
    }

    override fun onRightLevel(i: Int) {
        LogUtils.i(TAG, "onRightLevel, frontPassengerSeatHeatLevel: $i")
        mPresenter.onModelChangeFrontPassengerSeatHeatLevel(i)
        mSharedPreferences.edit().putInt(Constant.SP.Key.INT_FRONT_PASSENGER_SEAT_HEAT_LEVEL, i).apply()
    }

    override fun onAcSelfDiagnosis(i: Int) {}
    override fun onSensorError(i: Int) {}
    override fun onAcVariant(i: Int) {}
    override fun onAcTemperatureRange(i: Int) {}
    override fun onOptionSystem(i: Int) {}
    override fun onAcOption2(i: Int) {}
    override fun onACDiagCodeValue(b: Boolean, b1: Byte) {}
    override fun onSeatDiagInfo(b: Byte, b1: Byte, b2: Byte) {}

    fun getAirRecycleStatus(): Boolean {
        return mSharedPreferences.getBoolean(Constant.SP.Key.BOOLEAN_AIR_INTERNAL_RECYCLE_OPEN, false)
    }

    fun getAirConditionStatus(): Boolean {
        return mSharedPreferences.getBoolean(Constant.SP.Key.BOOLEAN_AIR_CONDITION_OPEN, false)
    }

    override fun requestAllData() {
        try {
            LogUtils.i(TAG, "requestAllData() +++")
            Air.getInstance().controlTemperature(true)
            LogUtils.i(TAG, "requestAllData() ---")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun requestIgnStatus() {
        mSoc.getIgnState()
        LogUtils.i(TAG, "requestIgnStatus")
    }

    override fun setDriverSeatHeatStatus(level: Int) {
        try {
            Air.getInstance().toggleDriverSeatHeat(true)
            Air.getInstance().toggleDriverSeatHeat(false)
            LogUtils.i(TAG, "setDriverSeatHeatStatus, level: $level")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setFrontPassengerSeatHeatStatus(level: Int) {
        try {
            Air.getInstance().togglePassengerSeatHeat(true)
            Air.getInstance().togglePassengerSeatHeat(false)
            LogUtils.i(TAG, "setFrontPassengerSeatHeatStatus, level: $level")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun driverSeatHeatControl(cmd: Byte) {
        try {
            Air.getInstance().driverSeatHeatControl(cmd)
            LogUtils.i(TAG, "driverSeatHeatControl, cmd: " + cmd.toInt())
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun passengerSeatHeatControl(cmd: Byte) {
        try {
            Air.getInstance().passengerSeatHeatControl(cmd)
            LogUtils.i(TAG, "passengerSeatHeatControl, cmd: " + cmd.toInt())
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setAirRecycleStatus(isInternalRecycle: Boolean) {
        try {
            Air.getInstance().toggleIntakeSet(isInternalRecycle)
            LogUtils.i(TAG, "setAirRecycleStatus, isInternalRecycle: $isInternalRecycle")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setAirConditionStatus(isOn: Boolean) {
        try {
            Air.getInstance().setAc(isOn)
            UserInfoCollection.getInstance(AirConditionPresenterImpl.getInstance()!!.getContext()).setACCollection(isOn)
            LogUtils.i(TAG, "setAirConditionStatus, isOn: $isOn")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setAirCleanStatus(isOn: Boolean) {
        if (isOn) {
            VoiceProxy.getInstance().airCleanMode()
        }
        try {
            Air.getInstance().toggleCleaningSystem((if (isOn) 1 else 0).toByte())
            LogUtils.i(TAG, "setAirCleanStatus, isOn: $isOn")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setWindModeStatus(mode: Int) {
        val mode2: Int
        when (mode) {
            36864 -> mode2 = 0
            36865 -> mode2 = 1
            36866 -> mode2 = 2
            36867 -> mode2 = 3
            36868 -> mode2 = 4
            else -> return
        }
        try {
            Air.getInstance().controlFrontMode(mode2)
            UserInfoCollection.getInstance(AirConditionPresenterImpl.getInstance()!!.getContext()).setWindModeCollection(mode2, mode2)
            LogUtils.i(TAG, "setWindModeStatus, mode: $mode2")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setFrontDefrostStatus(isOn: Boolean) {
        try {
            Air.getInstance().toggleDefogSet(isOn)
            LogUtils.i(TAG, "setFrontDefrostStatus, isOn: $isOn")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setWindSpeedLevelStatus(level: Int) {
        mUnsetWindSpeedLevelParam = level
        LogUtils.i(TAG, "setWindSpeedLevelStatus, mDelayBlowerControlRunnable: $mTemperControlRunnableEnable, level: $level")
        mBlowerControlUpdateParamTime = System.currentTimeMillis()
        if (!mBlowerControlRunnableEnable) {
            mBlowerControlRunnableEnable = true
            LauncherApplication.getHandler()!!.postDelayed(mDelayBlowerControlRunnable!!, 400L)
        }
    }

    fun setWindSpeedLevelStatusImmediately(level: Int) {
        try {
            Air.getInstance().controlMainBlower(level)
            UserInfoCollection.getInstance(AirConditionPresenterImpl.getInstance()!!.getContext()).setWindSpeedCollection(level, level)
            LogUtils.i(TAG, "setWindSpeedLevelStatusImmediately, level: $level")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    override fun setAirConditionTemperatureC(temper: Double) {
        mUnsetTemperatureParam = temper
        LogUtils.i(TAG, "setAirConditionTemperatureC, mTemperControlRunnableEnable: $mTemperControlRunnableEnable, temper: $temper")
        mTemperControlUpdateParamTime = System.currentTimeMillis()
        if (!mTemperControlRunnableEnable) {
            mTemperControlRunnableEnable = true
            LauncherApplication.getHandler()!!.postDelayed(mDelayTemperControlRunnable!!, 400L)
        }
    }

    override fun toggleRearBlower(open: Boolean) {
        try {
            LogUtils.i(TAG, "toggleRearBlower($open)!")
            Air.getInstance().toggleRearBlower(open)
        } catch (e: RemoteException) {
            LogUtils.e(TAG, "Control rear blower failed!")
            e.printStackTrace()
        }
    }

    override fun toggleRearSeatWalkIn(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().astSeatOneTouchMode(2.toByte())
            } else {
                Air.getInstance().astSeatOneTouchMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearSeatWalkIn, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleFrontPassengerPreset(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().astSeatOneTouchMode(1.toByte())
            } else {
                Air.getInstance().astSeatOneTouchMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleFrontPassengerPreset, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearLeftPassengerPreset(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearLeftSeatOneMode(1.toByte())
            } else {
                Air.getInstance().rearLeftSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearLeftPassengerPreset, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearLeftPassengerPreset1(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearLeftSeatOneMode(2.toByte())
            } else {
                Air.getInstance().rearLeftSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearLeftPassengerPreset1, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearLeftPassengerPreset2(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearLeftSeatOneMode(3.toByte())
            } else {
                Air.getInstance().rearLeftSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearLeftPassengerPreset2, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearRightPassengerPreset(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearRightSeatOneMode(1.toByte())
            } else {
                Air.getInstance().rearRightSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearRightPassengerPreset, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearRightPassengerPreset1(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearRightSeatOneMode(2.toByte())
            } else {
                Air.getInstance().rearRightSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearRightPassengerPreset1, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    override fun toggleRearRightPassengerPreset2(open: Boolean): Boolean {
        var bReturn = false
        try {
            if (open) {
                Air.getInstance().rearRightSeatOneMode(3.toByte())
            } else {
                Air.getInstance().rearRightSeatOneMode(0.toByte())
            }
            LogUtils.i(TAG, "toggleRearRightPassengerPreset2, open: $open")
            bReturn = true
            return true
        } catch (e: RemoteException) {
            e.printStackTrace()
            return bReturn
        }
    }

    fun setAirConditionTemperatureCImmediately(temper: Double) {
        val temperatureIntegerPart = temper.toInt()
        val temperatureDecimalPart = ((temper - temperatureIntegerPart.toDouble()) * 10.0).toInt()
        try {
            Air.getInstance().setCentigradeTemper(temperatureIntegerPart, temperatureDecimalPart)
            UserInfoCollection.getInstance(AirConditionPresenterImpl.getInstance()!!.getContext()).setTempCollection(temper, temper)
            LogUtils.i(TAG, "setAirConditionTemperatureCImmediately, temper: $temper")
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    // Soc.SocStatusListener
    override fun onMcuUpdateProgress(i: Int) {}
    override fun onMcuUpdateState(i: Int) {}
    override fun onPowerStatus(i: Int, i1: Int) {}
    override fun onPowerErrorDetection(i: Int, i1: Int) {}

    override fun onIGNStatus(i: Int) {
        LogUtils.i(TAG, "onIGNStatus, ignStatus: $i mTouchPadEnable: $mTouchPadEnable")
        mIgnStatus = i
        if (mTouchPadEnable) {
            mPresenter.onModelChangeIgnStatus(java.lang.Boolean.valueOf(i == 2))
        } else {
            mPresenter.onModelChangeIgnStatus(false)
        }
    }

    override fun onADMStatus(i: Int) {}
    override fun onBatteryInfo(i: Int, i1: Int, i2: Int, i3: Int) {}

    override fun onAccOffStatus(b: Boolean) {
        LogUtils.i(TAG, "onAccOffStatus():$b")
        mPresenter.onModelChangeAccStatus(java.lang.Boolean.valueOf(b))
    }

    override fun onBleCurrentUserName(bytes: ByteArray?) {}

    // AirCleanStatusManager.AirCleanStatusChangeListener
    override fun onStatusChange(status: Int) {
        LogUtils.i(TAG, "onStatusChange")
        mPresenter.onModelChangeAirCleanStatus(status)
    }

    override fun onProgressChange(progress: Int) {}

    @Throws(RemoteException::class)
    fun rearBlowerControl(level: Byte) {
        LogUtils.i(TAG, "rearBlowerControl -> level:" + level.toInt())
        Air.getInstance().rearBlowerControl(level)
    }

    @Throws(RemoteException::class)
    fun driverSeatCoolerControl(isOn: Boolean) {
        LogUtils.i(TAG, "driverSeatCoolerControl")
        Air.getInstance().driverSeatCoolerControl(isOn)
    }

    @Throws(RemoteException::class)
    fun frontPassengerSeatCoolerControl(isOn: Boolean) {
        LogUtils.i(TAG, "frontPassengerSeatCoolerControl")
        Air.getInstance().frontPassengerSeatCoolerControl(isOn)
    }

    fun setAirViewProxy(mCallBack: AirStatusCallBackKu?) {
        LogUtils.i(TAG, "setAirViewProxy")
        this.mCallBack = mCallBack
    }
}
