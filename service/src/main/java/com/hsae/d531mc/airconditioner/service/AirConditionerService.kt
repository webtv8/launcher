package com.hsae.d531mc.airconditioner.service
import com.hsae.d531mc.launcher.ui.air.view.DialogManager
import com.hsae.d531mc.launcher.core.contract.AirConditionerServiceBridge
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirCleanPresenterImpl
import com.hsae.d531mc.launcher.core.air.presenter.AirCleanStatusManager
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionSimpleViewImpl
import com.hsae.d531mc.launcher.ui.theme.bar.AirConditionBarView
import com.hsae.d531mc.launcher.ui.theme.bar.NewBarViewAdapter
import com.hsae.d531mc.launcher.ui.theme.contract.IAirConditionPopupView
import com.hsae.d531mc.launcher.ui.theme.ThemeSwitch
import com.hsae.d531mc.launcher.ui.theme.utils.BarLayoutStore
import com.hsae.d531mc.airconditioner.view.AirConditionerActivity
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.ui.air.view.Su2CustomDialog
import com.hsae.d531mc.launcher.core.air.view.IAirCleanView
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.air.common.Util
import com.hsae.d531mc.launcher.core.contract.AutoCoreStartListener
import com.hsae.d531mc.launcher.core.contract.AutoTestStatusListener
import com.hsae.d531mc.launcher.core.event.BarLayoutChangedEvent
import com.hsae.d531mc.launcher.core.contract.CameraViewListener
import com.hsae.d531mc.launcher.core.contract.PowerOffStateListener
import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Message
import android.os.RemoteException
import android.os.ServiceManager
import android.view.WindowManager
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.air.IAirManager
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.voice.VoiceProxy
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe

import com.hsae.d531mc.launcher.ui.R
import java.math.RoundingMode
import java.text.DecimalFormat

@SuppressLint("InflateParams")
class AirConditionerService : Service(), Air.AirListener, IAirCleanView, AirConditionerServiceBridge {
    private var air: Air? = null
    private var intent: Intent? = null
    private var mAcViewType: ViewType? = null
    var mAirCleanSystemState: Boolean = false
    private var mAirConditionerBinder: AirConditionerBinder? = null
    private var mAirPollutionPresenter: AirCleanPresenterImpl? = null
    private var mContext: Context? = null
    var mDiagnosisDialog: Su2CustomDialog? = null
    var mDialog: Su2CustomDialog? = null
    private var mInsideTemp: Double = 0.toDouble()
    var mInternalRecycle: Boolean = false
    var mPresenter: AirConditionPresenterImpl? = null
    private var mSharedPreferences: SharedPreferences? = null
    var mSimpleView: IAirConditionPopupView? = null
    private var mWindLevel: Int = 0
    private var mWindMode: Int = 0
    private var mWindowManager: WindowManager? = null
    private var mbAutoTestStatus: Boolean = false
    private var mbCameraShow: Boolean = false
    private var mbDiagnoseHideAirBar: Boolean = false
    private var mDialogAlreadyShown = false
    private var mSwitchViewFailCount = 0
    private var miIgnState = -1
    private val MESSAGE_SHOW_SIMPLEVIEW = 10
    private val MESSAGE_HIDE_SIMPLEVIEW = 11
    private var simpleViewShowing = false
    private var themeObserver: ContentObserver? = null
    val PM_NUM_KEY = Constant.Intent.Key.WEATHER_OF_PM_NUM

    /** 监听新主题开关，变化时重建悬浮条；去抖避免连续写入导致重复重建 */
    private val themeChangeRunnable = Runnable { rebuildPopupForTheme() }

    private val mThemeContentObserver = object : ContentObserver(Handler()) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            mlowHandler?.removeCallbacks(themeChangeRunnable)
            mlowHandler?.postDelayed(themeChangeRunnable, 200L)
        }
    }

    private val mCameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(bShow: Boolean) {
            LogUtils.d(TAG, "onCameraViewChanged($bShow)!")
            mbCameraShow = bShow
            if (bShow) {
                LogUtils.d(TAG, "onCameraViewChanged(...) -> Showing air bar! 1")
                postSwitchView(ViewType.SimpleView)
                return
            }
            var bRejudge = false
            if (!AppState.app.getLauncherAtFrontState() && miPowerOnState == 0) {
                LogUtils.d(TAG, "onCameraViewChanged(...) -> Showing air bar! 3")
                postSwitchView(ViewType.SimpleView)
            } else {
                bRejudge = true
            }
            if (bRejudge) {
                if (AppState.app.getEnableAirBarShow()) {
                    LogUtils.d(TAG, "onCameraViewChanged(...) -> Showing air bar! 2")
                    postSwitchView(ViewType.SimpleView)
                } else {
                    LogUtils.d(TAG, "onCameraViewChanged(...) -> Hiding air bar! getEnableAirBarShow:" + AppState.app.getEnableAirBarShow() + ",mbPowerOn:" + (miPowerOnState != 0))
                    postSwitchView(ViewType.NullView)
                }
            }
        }
    }

    private val mAutoCoreStartListener = object : AutoCoreStartListener {
        override fun onAutoCoreStartListener(bStart: Boolean) {
            LogUtils.i(TAG, "onAutoCoreStartListener() +++")
            try {
                air = Air.getInstance()
                if (air != null) {
                    air!!.unRegisterListener(this@AirConditionerService)
                    air!!.registerListener(this@AirConditionerService)
                } else {
                    LogUtils.e(TAG, "onAutoCoreStartListener() -> air == null!")
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
    }

    private val mAutoTestStatusListener = object : AutoTestStatusListener {
        override fun onAutoTestStart(bStart: Boolean) {
            LogUtils.i(TAG, "onAutoTestStart -> bStart:$bStart")
            mbAutoTestStatus = bStart
            if (bStart && mDialog != null && mDialog!!.isShowing()) {
                mDialog!!.dismiss()
                mDialogAlreadyShown = false
            }
        }
    }

    private var miPowerOnState = -1

    private val mPowerOffStateListener = object : PowerOffStateListener {
        override fun onPowerOffStateChanged(bPowerOn: Boolean) {
            LogUtils.d(TAG, "onPowerOffStateChanged() -> bPowerOn:$bPowerOn")
            miPowerOnState = if (bPowerOn) 1 else 0
            if (bPowerOn) {
                if (!AppState.app.getEnableAirBarShow()) {
                    if (!mbCameraShow) {
                        LogUtils.d(TAG, "onPowerOffStateChanged() -> Hide air bar view!")
                        postSwitchView(ViewType.NullView)
                        return
                    }
                    LogUtils.d(TAG, "onPowerOffStateChanged() -> Camera view showing!")
                    return
                }
                LogUtils.d(TAG, "onPowerOffStateChanged() -> Show air bar view! 2")
                postSwitchView(ViewType.SimpleView)
            }
        }
    }

    private val weatherReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (Constant.Intent.Action.WEATHER_BROADCAST == intent.action) {
                val bundle = intent.extras
                val pmNum = bundle!!.getInt(Constant.Intent.Key.WEATHER_OF_PM_NUM, 0)
                LogUtils.i(TAG, "weatherReceiver -> mbAutoTestStatus:$mbAutoTestStatus,pmNum:$pmNum,mDialogAlreadyShown:$mDialogAlreadyShown")
                if (!mbAutoTestStatus && !mDialogAlreadyShown && pmNum > 150 && AutoSettings.getInstance().getAirClearModeStatus() && !AirCleanStatusManager.getInstance().getToggleStatus()) {
                    if (mDialog == null) {
                        mDialog = Su2CustomDialog(mContext!!)
                        mDialog!!.setContentTxt(getString(R.string.air_quality_warnings))
                        mDialog!!.setContentCenter()
                        mDialog!!.setTipsText(getString(R.string.no_more_notif))
                        mDialog!!.setLeftBtnTitle(getString(R.string.yes))
                        mDialog!!.setRightBtnTitle(getString(R.string.no))
                        mDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
                            override fun onLeftBtnClick() {
                                if (miIgnState == 1) {
                                    VoiceProxy.getInstance().airCleanMode()
                                    try {
                                        Air.getInstance().toggleCleaningSystem(1.toByte())
                                    } catch (e: RemoteException) {
                                        e.printStackTrace()
                                    }
                                    LogUtils.d(TAG, "OnDialogBtnListener() -> start_air_cleaner!")
                                    return
                                }
                                val dialog = com.hsae.d531mc.launcher.ui.air.view.Su2CustomDialog(mContext!!, 774, 250)
                                dialog.setContentTxt(mContext!!.resources.getString(R.string.air_cleaner_mode_cannot_be_operaed))
                                dialog.setContentCenter()
                                dialog.setCloseButtonVisible(false)
                                dialog.setBtLayoutVisible(false)
                                dialog.setSingleBtnVisible(false)
                                dialog.setCanceledOnTouchOutside(true)
                                dialog.show()
                                LogUtils.d(TAG, "OnDialogBtnListener() -> show Su2CustomDialog!")
                            }

                            override fun onCenBtnClick() {}

                            override fun onRightBtnClick() {}
                        })
                        mDialog!!.setOnCheckBoxChangeListener(object : Su2CustomDialog.OnCheckBoxChangeListener {
                            override fun onCheckBoxChange(isChecked: Boolean) {
                                AutoSettings.getInstance().setAirClearModeStatus(!isChecked)
                            }
                        })
                    }
                    if (!mDialog!!.isShowing()) {
                        mDialog!!.show()
                        mDialogAlreadyShown = true
                        return
                    }
                    return
                }
                return
            }
            if ("aricondition_menu_control" == intent.action) {
                LogUtils.d(Util.TAG_AFTER, "aricondition_menu_control")
                if (intent.getBooleanExtra(Util.VIEW_SHOW, false)) {
                    switchView(ViewType.SimpleView)
                } else {
                    switchView(ViewType.NullView)
                }
            }
        }
    }

    private var mlowHandler: Handler = object : Handler() {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MESSAGE_SHOW_SIMPLEVIEW -> switchView(ViewType.SimpleView)
                else -> switchView(ViewType.NullView)
            }
        }
    }

    private val mRunnableReSwitchSimpleView: Runnable = object : Runnable {
        override fun run() {
            if (mAcViewType != ViewType.SimpleView || simpleViewShowing || mSwitchViewFailCount >= 3) {
                if (mSwitchViewFailCount >= 3) {
                    LogUtils.w(TAG, "try to shows AC SimpleView failed! -> mSwitchViewFailCount >= 3")
                    return
                }
                LogUtils.w(TAG, "try to shows AC SimpleView finished!")
                return
            }
            mSwitchViewFailCount++
            LogUtils.d(TAG, "try to shows AC SimpleView, SwitchViewFailCount=$mSwitchViewFailCount")
            if (mlowHandler != null) {
                mlowHandler.postDelayed(this, 1000L)
            }
            switchView(ViewType.SimpleView)
        }
    }

    private enum class ViewType {
        NullView,
        SimpleView
    }

    override fun onBind(intent: Intent): IBinder? {
        LogUtils.d("David", "onBind intent:" + intent.action)
        return mAirConditionerBinder
    }

    override fun onCreate() {
        super.onCreate()
        mContext = this
        EventBus.getDefault().register(this)
        air = Air.getInstance()
        mAirConditionerBinder = AirConditionerBinder()
        if (air != null) {
            try {
                air!!.registerListener(this)
            } catch (e: RemoteException) {
                e.printStackTrace()
                LogUtils.i(TAG, "ac register fail")
            }
        }
        LogUtils.i(TAG, "services has started")
        initPopup()
        this.intent = Intent(this, AirConditionerActivity::class.java)
        this.intent!!.flags = 268435456
        if (LauncherUtils.isHighConfigurationCar()) {
            mAirPollutionPresenter = AirCleanPresenterImpl.getInstance()
            mAirPollutionPresenter!!.addView(this)
        } else {
            LogUtils.d(TAG, "onCreate() -> isHighConfigurationCar() == false!")
        }
        val weatherFilter = IntentFilter()
        weatherFilter.addAction(Constant.Intent.Action.WEATHER_BROADCAST)
        weatherFilter.addAction("aricondition_menu_control")
        registerReceiver(weatherReceiver, weatherFilter)
        AppState.app.setCameraViewListener(mCameraViewListener)
        AppState.app.registerPowerOffStateListener(mPowerOffStateListener)
        AppState.app.setAirConditionerService(this)
        AppState.app.registerAutoCoreStartListener(mAutoCoreStartListener)
        AppState.app.setOnAutoTestStatusListener(mAutoTestStatusListener)
        if (mlowHandler != null) {
            mlowHandler.postDelayed({
                addServiceManager()
            }, 3000L)
        }
    }

    override fun samePorcessControlAirBar(bShow: Boolean): Boolean {
        if (mbDiagnoseHideAirBar && !AppState.app.getVRShowingStatus()) {
            LogUtils.d(TAG, "samePorcessControlAirBar(...) ->$bShow,Diagnose force hiding!")
            if (simpleViewShowing) {
                mlowHandler.sendEmptyMessage(MESSAGE_HIDE_SIMPLEVIEW)
            }
            return false
        }
        LogUtils.d(TAG, "samePorcessControlAirBar(...) -> bShowing = $bShow")
        if (bShow) {
            postSwitchView(ViewType.SimpleView)
        } else {
            postSwitchView(ViewType.NullView)
        }
        return true
    }

    fun addServiceManager(): Boolean {
        val bNeedAddService: Boolean
        try {
            // ServiceManager 已由 framework-patch.jar 提供编译桩，直接引用
            val airProxy = ServiceManager.getService("com.hsae.auto.IBINDER_AIR_MANAGER") as IBinder?
            if (airProxy != null) {
                val airBinder = IAirManager.Stub.asInterface(airProxy)
                bNeedAddService = !(airBinder != null && airBinder.asBinder().isBinderAlive)
                if (!bNeedAddService) {
                    LogUtils.i(TAG, "addServiceManager -> Not need add service!")
                } else {
                    LogUtils.i(TAG, "addServiceManager ->  AirProxy has died.")
                }
            } else {
                bNeedAddService = true
                LogUtils.i(TAG, "addServiceManager -> airProxy == null!")
            }
            if (bNeedAddService) {
                ServiceManager.addService("com.hsae.auto.IBINDER_AIR_MANAGER", mAirConditionerBinder!!)
            }
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /** 按新主题开关创建旧条或新条；两者统一实现 IAirConditionPopupView */
    private fun createPopupView(): IAirConditionPopupView {
        return if (ThemeSwitch.isEnabled(mContext!!)) {
            LogUtils.i(TAG, "createPopupView -> new theme bar")
            val bar = AirConditionBarView(mContext!!, BarLayoutStore.load(mContext!!))
            NewBarViewAdapter(mPresenter!!, bar)
        } else {
            LogUtils.i(TAG, "createPopupView -> legacy simple view")
            AirConditionSimpleViewImpl(mContext!!, mPresenter!!)
        }
    }

    /** 车机管家修改排序/显隐后，立即用最新持久化配置重建新悬浮条布局。 */
    @Subscribe
    fun onBarLayoutChanged(@Suppress("UNUSED_PARAMETER") event: BarLayoutChangedEvent) {
        (mSimpleView as? NewBarViewAdapter)?.reconfigureBar(BarLayoutStore.load(this))
    }

    private fun registerThemeObserver() {
        if (themeObserver != null || mContext == null) {
            return
        }
        val observer: ContentObserver = mThemeContentObserver
        themeObserver = observer
        mContext!!.contentResolver.registerContentObserver(
            android.provider.Settings.System.getUriFor(ThemeSwitch.KEY), false, observer
        )
    }

    private fun unregisterThemeObserver() {
        val observer = themeObserver ?: return
        mContext?.contentResolver?.unregisterContentObserver(observer)
        themeObserver = null
    }

    /** 主题开关变化：移除旧悬浮窗、重建对应实现、按原状态恢复显示 */
    private fun rebuildPopupForTheme() {
        if (mContext == null || mPresenter == null) {
            return
        }
        val wasShowing = simpleViewShowing
        if (wasShowing && mSimpleView != null) {
            try {
                mWindowManager!!.removeViewImmediate(mSimpleView!!.getView())
            } catch (e: Exception) {
                LogUtils.e(TAG, "rebuildPopupForTheme removeView failed: ${e.message}")
            }
            simpleViewShowing = false
        }
        if (mSimpleView != null) {
            mPresenter!!.removeView(mSimpleView!!)
        }
        mSimpleView = createPopupView()
        mPresenter!!.addView(mSimpleView!!)
        if (wasShowing) {
            switchView(ViewType.SimpleView)
        }
        LogUtils.i(TAG, "rebuildPopupForTheme done, enabled=${ThemeSwitch.isEnabled(mContext!!)}")
    }

    private fun initPopup() {
        LogUtils.i(TAG, "init popup")
        mWindowManager = mContext!!.getSystemService("window") as WindowManager
        mSharedPreferences = getSharedPreferences(Util.AIR_CONDITION_STATUS, 0)
        mInsideTemp = java.lang.Double.valueOf(mSharedPreferences!!.getString(Util.DISPLAY_AC_TEMP, "0")).toDouble()
        mWindMode = mSharedPreferences!!.getInt(Util.DISPLAY_AC_MODE, 0)
        mWindLevel = mSharedPreferences!!.getInt(Util.MAIN_BLOWER_LEVEL_KEY, 0)
        mPresenter = AirConditionPresenterImpl.getInstance()
        AirConditionPresenterImpl.getInstance()!!.setIgnStateChangedListener(object : AirConditionPresenterImpl.IgnStateChangedListener {
            override fun onIgnStateChangedListener(iIgnState: Int) {
                LogUtils.d(TAG, "initPopup() -> onIgnStateChangedListener() iIgnState:$iIgnState")
                miIgnState = iIgnState
            }
        })
        mSimpleView = createPopupView()
        mPresenter!!.addView(mSimpleView!!)
        registerThemeObserver()
        if (!LauncherUtils.isAvcDevice()) {
            LogUtils.d(TAG, "initPopup() -> isAvcDevice() == false!")
            switchView(ViewType.SimpleView)
        } else {
            LogUtils.d(TAG, "initPopup() -> isAvcDevice() == true!")
        }
    }

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        LogUtils.i(Util.TAG_AFTER, "onStartCommand(...) -> VIEW_KEY:" + intent.getStringExtra(Util.VIEW_KEY))
        synchronized(this) {
            if (Util.VIEW_DIAGNOSE_SHOW == intent.getStringExtra(Util.VIEW_KEY)) {
                mbDiagnoseHideAirBar = false
                AppState.app.setDiagnoseHideAirBar(false)
                if (AppState.app.getEnableAirBarShow()) {
                    postSwitchView(ViewType.SimpleView)
                }
            } else if (Util.VIEW_DIAGNOSE_HIDE == intent.getStringExtra(Util.VIEW_KEY)) {
                postSwitchView(ViewType.NullView)
                mbDiagnoseHideAirBar = true
                AppState.app.setDiagnoseHideAirBar(true)
            } else if (Util.VIEW_DIAGNOSIS == intent.getStringExtra(Util.VIEW_KEY)) {
                mDiagnosisDialog = DialogManager.getInstance().getDiagnosisDialog()
                if (!mDiagnosisDialog!!.isShowing()) {
                    mDiagnosisDialog!!.show()
                }
                LogUtils.i(Util.TAG_AFTER, "view-diagnosis")
            } else if ("add_service_manager" == intent.getStringExtra(Util.VIEW_KEY)) {
                addServiceManager()
            } else if (!mbDiagnoseHideAirBar || AppState.app.getVRShowingStatus()) {
                if (Util.VIEW_SHOW == intent.getStringExtra(Util.VIEW_KEY)) {
                    postSwitchView(ViewType.SimpleView)
                } else if (Util.VIEW_DISAPPEAR == intent.getStringExtra(Util.VIEW_KEY)) {
                    postSwitchView(ViewType.NullView)
                }
            } else {
                LogUtils.d(TAG, "onStartCommand(...) -> Diagnose force hiding!")
                if (simpleViewShowing) {
                    postSwitchView(ViewType.NullView)
                }
            }
            Unit
        }
        return 3
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
        switchView(ViewType.NullView)
        unregisterThemeObserver()
        mlowHandler.removeCallbacks(themeChangeRunnable)
        AppState.app.unregisterPowerOffStateListener(mPowerOffStateListener)
        AppState.app.removeCameraViewListener(mCameraViewListener)
        AppState.app.setAirConditionerService(null)
        AppState.app.unregisterAutoCoreStartListener(mAutoCoreStartListener)
        AppState.app.setOnAutoTestStatusListener(null)
        if (air != null) {
            try {
                air!!.unRegisterListener(this)
                LogUtils.i(TAG, "air service unregister air success")
                air = null
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
        LogUtils.i(TAG, "services onDestroy")
    }

    override fun onAirConnectedResponse(isAmplifierConnected: Boolean) {
        LogUtils.i(TAG, "onAirConnectedResponse $isAmplifierConnected")
    }

    override fun acResponse(value: Boolean, key: Int) {}
    override fun airAmplifierResponse(value: Boolean, key: Int) {}
    override fun displayStatusResponse(value: Boolean, key: Int) {}
    override fun dualResponse(value: Boolean, key: Int) {}
    override fun frontDefrostResponse(value: Boolean, key: Int) {}
    override fun internalRecycleResponse(value: Boolean, key: Int) {}
    override fun leftTemperatureResponse(value: Int, key: Int) {}
    override fun maxAcResponse(value: Boolean, key: Int) {}
    override fun modeResponse(value: Int, key: Int) {}
    override fun outerCirculationResponse(value: Boolean, key: Int) {}
    override fun rearDefrostResponse(value: Boolean, key: Int) {}
    override fun rightTemperatureResponse(value: Int, key: Int) {}
    override fun windSpeedResponse(value: Int, key: Int) {}
    override fun autoStatusResponse(value: Boolean, key: Int) {}
    override fun aqsResponse(value: Int) {}
    override fun lonResponse(value: Int) {}
    override fun outResponse(value: Int) {}

    fun cutDoubleNumber(number: Double): String {
        val df = DecimalFormat("0.0")
        df.roundingMode = RoundingMode.FLOOR
        return df.format(number)
    }

    override fun onTemperatureC(tempC: Double) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onTemperatureC is : $tempC")
    }

    override fun onTemperatureF(tempF: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onTemperatureF is : $tempF")
    }

    override fun onTemperatureSeatC(seatTempC: Double) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onTemperatureSeatC is : $seatTempC")
        mInsideTemp = seatTempC
        mSharedPreferences!!.edit().putString(Util.DISPLAY_AC_TEMP, cutDoubleNumber(seatTempC)).apply()
    }

    override fun onTemperatureSeatF(seatTempF: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onTemperatureSeatF is : $seatTempF")
    }

    override fun onDisplayAcMode(acMode: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDisplayAcMode is : $acMode")
        mWindMode = acMode
        mSharedPreferences!!.edit().putInt(Util.DISPLAY_AC_MODE, mWindMode).apply()
    }

    override fun onTemperatureUnit(tempUnit: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onTemperatureUnit is : $tempUnit")
    }

    override fun onAirCleanSystem(airCleanSystemState: Boolean) {
        mAirCleanSystemState = airCleanSystemState
        LogUtils.d(TAG, "@Junney@ AirConditionerService onAirCleanSystem is : $airCleanSystemState")
    }

    override fun onDisplayAuto(autoState: Boolean) {}

    override fun onDisplayIntake(acIntakeState: Boolean) {
        mInternalRecycle = acIntakeState
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDisplayIntake is : $acIntakeState")
    }

    override fun onDisplayAc(acState: Boolean) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDisplayAc is : $acState")
    }

    override fun onDisplayAcOperation(operation: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDisplayAc is : $operation")
    }

    override fun onFrontLedStatus(frontDefoLedState: Boolean) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onFrontLedStatus is : $frontDefoLedState")
    }

    override fun onDisplayMainBlower(mainBlower: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDisplayMainBlower is : $mainBlower")
        mWindLevel = mainBlower
        mSharedPreferences!!.edit().putInt(Util.MAIN_BLOWER_LEVEL_KEY, mainBlower).apply()
    }

    override fun onDefogState(rearDefogState: Boolean) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService onDefogState is : $rearDefogState")
    }

    override fun onDriverHeat(driver: Boolean) {}

    override fun onDriverLevel(level: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService updateDriverLevel is : $level")
    }

    override fun onRightHeat(right: Boolean) {}

    override fun onRightLevel(level: Int) {
        LogUtils.d(TAG, "@Junney@ AirConditionerService updateRightLevel is : $level")
    }

    override fun onAcSelfDiagnosis(value: Int) {}
    override fun onSensorError(value: Int) {}
    override fun onAcVariant(value: Int) {}
    override fun onAcTemperatureRange(value: Int) {}
    override fun onOptionSystem(value: Int) {}
    override fun onAcOption2(value: Int) {}

    override fun onACDiagCodeValue(status: Boolean, value: Byte) {
        mlowHandler.post(Runnable {
            var strResult = "blank"
            if (value.toInt() != 0) {
                strResult = "" + Integer.toHexString(value - 1)
            }
            DialogManager.getInstance().setDiagnosisResult(1, "$status, $strResult")
        })
    }

    override fun onSeatDiagInfo(value0: Byte, value1: Byte, value2: Byte) {
        mlowHandler.post(Runnable {
            DialogManager.getInstance().setDiagnosisResult(2, Integer.toHexString(value0.toInt()) + ", " + Integer.toHexString(value1.toInt()) + ", " + Integer.toHexString(value2.toInt()))
        })
    }

    private inner class AirConditionerBinder : IAirManager.Stub() {
        override fun isConnected(): Boolean {
            return true
        }

        override fun onMode(mode: Int) {
            LogUtils.e(Util.TAG_AFTER, "===吹脸吹脚模式==$mode")
            try {
                Air.getInstance().controlFrontMode(mode)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun onTemperature(value: Int, temper: Int, tempFloat: Int) {
            LogUtils.e(Util.TAG_AFTER, "===空调温度==--->$temper.$tempFloat")
            try {
                Air.getInstance().setCentigradeTemper(temper, tempFloat)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun onWind(speed: Int) {
            LogUtils.e(Util.TAG_AFTER, "===空调风量==$speed")
            try {
                Air.getInstance().controlMainBlower(speed)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun setViewStatus(status: Int) {
            if (mbDiagnoseHideAirBar && !AppState.app.getVRShowingStatus()) {
                LogUtils.d(TAG, "setViewStatus(...) ->$status,Diagnose force hiding!")
                if (simpleViewShowing) {
                    mlowHandler.sendEmptyMessage(MESSAGE_HIDE_SIMPLEVIEW)
                    return
                }
                return
            }
            LogUtils.d("David", "status = $status")
            if (status == 4096) {
                mlowHandler.sendEmptyMessage(MESSAGE_SHOW_SIMPLEVIEW)
            } else {
                mlowHandler.sendEmptyMessage(MESSAGE_HIDE_SIMPLEVIEW)
            }
        }

        override fun onAirStatus(status: Boolean) {
            if (status) {
                LogUtils.e(Util.TAG_AFTER, "===打开空调==")
                try {
                    Air.getInstance().toggleAutoSet(true)
                    return
                } catch (e: Exception) {
                    e.printStackTrace()
                    return
                }
            }
            LogUtils.e(Util.TAG_AFTER, "===关闭空调==")
            try {
                Air.getInstance().controlMainBlower(0)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        override fun windChange(change: Int) {
            var wind = 0
            if (change == 1) {
                wind = getWindNum(mWindLevel) + 1
                LogUtils.e(Util.TAG_AFTER, "===风量增大==$wind")
            } else if (change == 2) {
                wind = getWindNum(mWindLevel) - 1
                LogUtils.e(Util.TAG_AFTER, "===风量减小==$wind")
            }
            try {
                Air.getInstance().controlMainBlower(wind)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun frontWindScreen(status: Boolean) {
            try {
                LogUtils.e(Util.TAG_AFTER, "===打开/关闭前除霜==$status")
                Air.getInstance().toggleDefogSet(status)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun rearWindScreen(status: Boolean) {
            try {
                LogUtils.e(Util.TAG_AFTER, "===打开/关闭后除霜==$status")
                Air.getInstance().toggleRearDefogSet(status)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun internalRecycle(status: Boolean) {
            LogUtils.e(Util.TAG_AFTER, "===内外循环==$status")
            try {
                Air.getInstance().toggleIntakeSet(status)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun temperatureChange(change: Int) {
            var tem = mInsideTemp
            if (change == 1) {
                tem = mInsideTemp + 1.0
                LogUtils.e(Util.TAG_AFTER, "===温度增大==$tem")
            } else if (change == 2) {
                if (mInsideTemp <= 27.0) {
                    tem = mInsideTemp - 1.0
                } else {
                    tem = 27.0
                }
                LogUtils.e(Util.TAG_AFTER, "===温度减小==$tem")
            }
            mPresenter!!.onViewChangeAirConditionTemperatureC(tem)
        }

        override fun temperaturelimit(value: Int) {
            try {
                if (value == 1) {
                    LogUtils.e(Util.TAG_AFTER, "===温度最大==")
                    Air.getInstance().setCentigradeTemper(27, 0)
                } else if (value == 2) {
                    LogUtils.e(Util.TAG_AFTER, "===温度最小==")
                    Air.getInstance().setCentigradeTemper(17, 0)
                }
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }

        override fun nextWindMode() {
            mPresenter!!.onViewChangeWindMode(-1)
        }

        override fun getCurrentTemperature(): Double {
            LogUtils.e(Util.TAG_AFTER, "===获取温度==$mInsideTemp")
            return mInsideTemp
        }

        override fun getCurrentWind(): Int {
            val windLevel = getWindNum(mWindLevel)
            LogUtils.e(Util.TAG_AFTER, "===获取风量==$windLevel")
            return windLevel
        }

        override fun getWindDirection(): Int {
            val mode: Int
            if (36865 == mWindMode) {
                mode = 1
            } else if (36866 == mWindMode) {
                mode = 2
            } else if (36867 == mWindMode) {
                mode = 3
            } else if (36868 == mWindMode) {
                mode = 4
            } else {
                mode = 0
            }
            LogUtils.e(Util.TAG_AFTER, "===获取吹风模式==$mode")
            return mode
        }

        override fun airPurification(status: Boolean) {
            LogUtils.e(Util.TAG_AFTER, "===空气净化==$status")
            try {
                if (status) {
                    Air.getInstance().toggleCleaningSystem(1.toByte())
                } else {
                    Air.getInstance().toggleCleaningSystem(0.toByte())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        override fun tunnelModeStatus(status: Boolean) {
            LogUtils.e(Util.TAG_AFTER, "===隧道模式==$status")
        }

        override fun airFreshStatus(status: Boolean) {
            LogUtils.e(Util.TAG_AFTER, "===空气清新==$status")
            if (mAirCleanSystemState != status) {
                mPresenter!!.onViewClickAirClean()
            }
        }

        override fun openAirFresh() {
            LogUtils.e(Util.TAG_AFTER, "===打开空气清新==")
            VoiceProxy.getInstance().airCleanMode()
            try {
                Air.getInstance().toggleCleaningSystem(1.toByte())
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
            this@AirConditionerService.intent!!.putExtra(Util.OPEN_AIRFRESH, 1)
            this@AirConditionerService.intent!!.flags = 268435456
            startActivity(this@AirConditionerService.intent)
        }
    }

    private fun getWindNum(wind: Int): Int {
        when (wind) {
            39168 -> return 0
            39170 -> return 1
            39171 -> return 2
            39172 -> return 3
            39173 -> return 4
            39174 -> return 5
            39175 -> return 6
            39176 -> return 7
            39177 -> return 8
            else -> return 0
        }
    }

    private fun postSwitchView(type: ViewType) {
        if (mlowHandler != null) {
            when (type) {
                ViewType.NullView -> mlowHandler.sendEmptyMessage(MESSAGE_HIDE_SIMPLEVIEW)
                ViewType.SimpleView -> mlowHandler.sendEmptyMessage(MESSAGE_SHOW_SIMPLEVIEW)
            }
            return
        }
        switchView(type)
    }

    @Synchronized
    private fun switchView(type: ViewType) {
        LogUtils.i(TAG, "switchView: $type")
        mAcViewType = type
        when (type) {
            ViewType.NullView -> {
                if (simpleViewShowing) {
                    mWindowManager!!.removeViewImmediate(mSimpleView!!.getView())
                    simpleViewShowing = false
                    AppState.app.setAirBarShowing(false)
                } else {
                    LogUtils.w(TAG, "switchView(...) -> Already hide AC SimpleView!")
                }
            }
            ViewType.SimpleView -> {
                if (!simpleViewShowing) {
                    try {
                        mWindowManager!!.addView(mSimpleView!!.getView(), mSimpleView!!.getParams())
                        mSimpleView!!.getView()!!.bringToFront()
                        simpleViewShowing = true
                        if (mSwitchViewFailCount != 0) {
                            mSwitchViewFailCount = 0
                            if (mlowHandler != null) {
                                mlowHandler.removeCallbacks(mRunnableReSwitchSimpleView)
                            }
                            LogUtils.d(TAG, "switchView(...) -> Finish delay adding view!")
                        }
                        AppState.app.setAirBarShowing(true)
                    } catch (e: Exception) {
                        LogUtils.e(TAG, "air condition switch to Simple View fault:" + e.toString() + "\ntry again after 1 second")
                        if (mlowHandler != null) {
                            mlowHandler.postDelayed(mRunnableReSwitchSimpleView, 1000L)
                        }
                    }
                } else {
                    LogUtils.w(TAG, "switchView(...) -> Already show AC SimpleView!")
                }
            }
            else -> LogUtils.w(TAG, "switchView(...) -> default!")
        }
    }

    override fun updateAirCleanStatus(status: Int) {}

    override fun updateAirPollutionStatus(city: String, pmNum: Int) {
        LogUtils.d(TAG, "updateAirPollutionStatus,city=$city pmValue=$pmNum")
    }

    override fun updateAirQualityCondition(status: Int) {}

    override fun showAirQualityWarning(tipsTitle: String, tips: String) {}

    companion object {
        private const val TAG = "AIR_SERVICES"
    }
}
