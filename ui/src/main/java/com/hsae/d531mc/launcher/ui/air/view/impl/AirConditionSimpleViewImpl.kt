package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.air.view.IAirConditionView
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.utils.NumberUtils
import com.hsae.d531mc.launcher.core.utils.SharedPrepreferenceUtils
import com.hsae.d531mc.launcher.core.contract.HomeViewChangedListener
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Message
import android.os.RemoteException
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.tms.TmsListener
import com.hsae.autosdk.tms.TmsManager
import com.hsae.autosdk.viewmontior.ViewMontiorProxy

import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.contract.IAirConditionPopupView
class AirConditionSimpleViewImpl(context: Context, presenter: IAirConditionPresenter) : IAirConditionPopupView, View.OnClickListener, View.OnTouchListener {
    private var mContext: Context
    private var mIvAirCondition: ImageView? = null
    private var mIvAirPurificationStatus: ImageView? = null
    private var mIvBlowerMode: ImageView? = null
    private var mIvCycleMode: ImageView? = null
    private var mIvLeftSeat: ImageView? = null
    private var mIvRightSeat: ImageView? = null
    private var mIvWindLevel: ImageView? = null
    private var mLlAirConditionTemperLayout: LinearLayout? = null
    private lateinit var mPresenter: IAirConditionPresenter
    private var mRlRootLayout: RelativeLayout? = null
    private var mRootView: View? = null
    private var mTmsManager: TmsManager? = null
    private var mTvAcWindLevel: TextView? = null
    private var mTvAirConditionTemperInt: TextView? = null
    private var mTvAirConditionTemperPoint: TextView? = null
    private var mUtils: SharedPrepreferenceUtils? = null
    private var mViewParams: WindowManager.LayoutParams? = null
    private var mbBackgroundOpaque: Boolean = false
    private var mbReversing: Boolean = false
    private var mbViewShowing: Boolean = false
    private var mbWindModeRunning: Boolean = false
    private var mbyDriverSeatCurrent: Byte = 0
    private var mbyFrontPassengeSeatCurrent: Byte = 0
    private var mbMultiVentStatus: Boolean = false

    private val mbHomeViewChangedListener = object : HomeViewChangedListener {
        override fun onHomeViewChanged(bShow: Boolean) {
            var i = R.drawable.popup_bg_opaque
            LogUtils.i(TAG, "onHomeViewChanged -> bShow:$bShow mbBackgroundOpaque:$mbBackgroundOpaque,CameraView:" + AppState.app.isCameraViewShowing())
            if (AppState.app.isCameraViewShowing()) {
                if (!mbBackgroundOpaque) {
                    mbBackgroundOpaque = true
                    if (!mbBackgroundOpaque) {
                        i = R.drawable.popup_bg
                    }
                    mRlRootLayout!!.setBackgroundResource(i)
                    return
                }
                return
            }
            if (bShow && mbBackgroundOpaque) {
                mbBackgroundOpaque = false
                if (!mbBackgroundOpaque) {
                    i = R.drawable.popup_bg
                }
                mRlRootLayout!!.setBackgroundResource(i)
            }
        }

        override fun onHomeViewFocusChanged(bFocus: Boolean) {}

        override fun onHomeViewPaused() {}
    }

    private var mIsIgnOn = false
    private var miWindSpeedLevel = -1
    private var mTemper = -2.0
    private var miWindSpeed = 0
    private var mbNeedHideSeatIcon = true
    private val SEAT_OPTION_INVALID = -1
    private val SEAT_OPTION_DEFAULT = 0
    private val SEAT_OPTION_HEAT = 1
    private val SEAT_OPTION_VENT = 2
    private val ROUND_BUTTON_TEST = false
    private var miCountTest = 0

    private var mRunnableChangedBackgroundTest: Runnable = object : Runnable {
        override fun run() {
            if (miCountTest < 9) {
                when (miCountTest) {
                    0 -> {
                        mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_disable)
                        mIvAirCondition!!.setImageResource(R.drawable.popup_air_condition_close)
                        mIvCycleMode!!.setImageResource(R.drawable.internal_mode_disable)
                        mIvCycleMode!!.visibility = View.VISIBLE
                    }
                    1 -> {
                        mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_white)
                        mIvAirCondition!!.setImageResource(R.drawable.popup_air_condition_open)
                        mIvCycleMode!!.setImageResource(R.drawable.internal_mode)
                    }
                    2 -> {
                        mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_yellow)
                        mIvCycleMode!!.setImageResource(R.drawable.internal_mode_gray)
                    }
                    3 -> {
                        mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_green)
                        mIvCycleMode!!.visibility = View.GONE
                    }
                }
                updateWindModeStatus(36865 + miCountTest)
                miCountTest++
            } else {
                miCountTest = 0
            }
            if (mHandler != null) {
                mHandler!!.postDelayed(this, 1000L)
            }
        }
    }

    private var miWindModeEffective = -1
    private var mbyOptionDriver: Byte = -1
    private var mbyOptionRightSeatDriver: Byte = -1

    private val mRunnableOpenAirCondition = Runnable {
        LogUtils.i(TAG, "mRunnableOpenAirCondition() -> Open air condition! onViewChangeWindSpeedLevel(1)!")
        mPresenter.onViewChangeWindSpeedLevel(1)
    }

    private var mHandler: Handler = Handler()

    val mTmsListener: TmsListener = object : TmsListener() {
        override fun onFullMapShowStatusChange(showing: Boolean) {
            LogUtils.i(TAG, "--pgj---air--showing $showing")
            AppState.getHandler()!!.post {
                mbBackgroundOpaque = showing
                mRlRootLayout!!.setBackgroundResource(if (mbBackgroundOpaque) R.drawable.popup_bg_opaque else R.drawable.popup_bg)
            }
        }
    }

    init {
        mbyDriverSeatCurrent = (-1).toByte()
        mbyFrontPassengeSeatCurrent = (-1).toByte()
        this.mContext = context
        this.mPresenter = presenter
        mRootView = LayoutInflater.from(this.mContext).inflate(R.layout.view_simple_air_condition_control, null as ViewGroup?)
        this.mbyDriverSeatCurrent = (-1).toByte()
        this.mbyFrontPassengeSeatCurrent = (-1).toByte()
        initView()
        initParams()
        judgeSeatOption()
        mTmsManager = TmsManager.getInstance()
        mUtils = SharedPrepreferenceUtils(this.mContext)
        try {
            mTmsManager!!.registerCallback(mTmsListener)
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        AppState.app.registerHomeViewChangedListener(mbHomeViewChangedListener)
    }

    private fun judgeSeatOption() {
        if (mPresenter != null) {
            mbyOptionDriver = (mPresenter as AirConditionPresenterImpl).getDrivierSeatOptionValue().toByte()
            LogUtils.i(TAG, "judgeSeatOption() -> mbyOptionDriver:" + mbyOptionDriver.toInt())
            setDriverSeatListener(mbyOptionDriver)
            mbyOptionRightSeatDriver = (mPresenter as AirConditionPresenterImpl).getFrontPassengerSeatOptionValue().toByte()
            LogUtils.i(TAG, "judgeSeatOption() -> mbyOptionRightSeatDriver:" + mbyOptionRightSeatDriver.toInt())
            setRightSeatSeatListener(mbyOptionRightSeatDriver)
            onBlowerOptionChange((mPresenter as AirConditionPresenterImpl).getBlowerOptionValue())
            if (LauncherUtils.isMultiVentCar()) {
                onHTPControlOption((mPresenter as AirConditionPresenterImpl).getMultiVentOptionValue().toByte())
            }
            miWindModeEffective = (mPresenter as AirConditionPresenterImpl).getWindModeValue()
            return
        }
        LogUtils.d(TAG, "judgeSeatOption() -> mPresenter == null!")
    }

    private fun setDriverSeatListener(byOption: Byte) {
        LogUtils.i(TAG, "setDriverSeatListener(" + byOption.toInt() + ")!mbNeedHideSeatIcon:$mbNeedHideSeatIcon")
        if (mIvLeftSeat == null) {
            LogUtils.w(TAG, "setDriverSeatListener(...) -> mIvLeftSeat == null!mbNeedHideSeatIcon:$mbNeedHideSeatIcon")
        }
        when (byOption.toInt()) {
            0 -> {
                if (!mbNeedHideSeatIcon) {
                    if (mIvLeftSeat != null && mIvLeftSeat!!.visibility == View.VISIBLE) {
                        setDriverHeatAndVentSelected()
                    }
                } else {
                    AirUtils.setImageViewState(mIvLeftSeat, 15)
                    (mPresenter as AirConditionPresenterImpl).saveDriverSeatOption()
                    LogUtils.i(TAG, "setDriverSeatListener(OPTION_INIT) -> VIEW_GONE")
                }
                mbyDriverSeatCurrent = (-1).toByte()
            }
            1, 2 -> setDriverOnlyHeatControl()
            3, 4 -> setDriverOnlyVentControl()
            5, 6 -> setDriverHeatAndVentSelected()
            else -> {
                AirUtils.setImageViewState(mIvLeftSeat, 15)
                mbyDriverSeatCurrent = (-1).toByte()
                (mPresenter as AirConditionPresenterImpl).saveDriverSeatOption()
                LogUtils.i(TAG, "setDriverSeatListener(default) -> VIEW_GONE")
            }
        }
    }

    private fun setDriverHeatAndVentSelected() {
        if (mbyDriverSeatCurrent != 0.toByte()) {
            AirUtils.setImageViewState(mIvLeftSeat, 17)
            mIvLeftSeat!!.setOnClickListener(null)
            mIvLeftSeat!!.setOnTouchListener(this)
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvLeftSeat, 11)
                LogUtils.i(TAG, "setDriverHeatAndVentSelected(...) -> setImageViewState(mIvLeftSeat, VIEW_SHOW_NOMAL)!")
            } else {
                LogUtils.d(TAG, "setDriverHeatAndVentSelected(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvLeftSeat, mbyOptionDriver.toInt())
            }
            mbyDriverSeatCurrent = 0.toByte()
            return
        }
        LogUtils.d(TAG, "setDriverHeatAndVentSelected(...) -> mbyDriverSeatCurrent == SEAT_OPTION_INVALID! " + mbyDriverSeatCurrent.toInt())
    }

    private fun setDriverOnlyVentControl() {
        if (mbyDriverSeatCurrent != 2.toByte()) {
            AirUtils.setImageViewState(mIvLeftSeat, 17)
            mIvLeftSeat!!.setOnTouchListener(null)
            mIvLeftSeat!!.setOnClickListener { v ->
                if (mPresenter != null) {
                    mPresenter.driverSeatCoolerControlBeep(false)
                }
            }
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvLeftSeat, 0)
                LogUtils.i(TAG, "setDriverOnlyVentControl(...) -> setImageViewState(mIvLeftSeat, VIEW_SHOW_LEVEL_0)!")
            } else {
                LogUtils.d(TAG, "setDriverOnlyVentControl(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvLeftSeat, mbyOptionDriver.toInt())
            }
            mbyDriverSeatCurrent = 2.toByte()
            return
        }
        LogUtils.d(TAG, "setDriverOnlyVentControl(...) -> mbyDriverSeatCurrent == SEAT_OPTION_VENT!")
    }

    private fun setDriverOnlyHeatControl() {
        if (mbyDriverSeatCurrent != 1.toByte()) {
            AirUtils.setImageViewState(mIvLeftSeat, 17)
            mIvLeftSeat!!.setOnTouchListener(null)
            mIvLeftSeat!!.setOnClickListener { v ->
                if (mPresenter != null) {
                    mPresenter.onViewClickDriverSeatHeatBeep(false)
                }
            }
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvLeftSeat, 4)
                LogUtils.i(TAG, "setDriverOnlyHeatControl(...) -> setImageViewState(mIvLeftSeat, VIEW_SHOW_LEVEL_4)!")
            } else {
                LogUtils.d(TAG, "setDriverOnlyHeatControl(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvLeftSeat, mbyOptionDriver.toInt())
            }
            mbyDriverSeatCurrent = 1.toByte()
            return
        }
        LogUtils.d(TAG, "setDriverOnlyHeatControl(...) -> mbyDriverSeatCurrent == SEAT_OPTION_HEAT!")
    }

    private fun setRightSeatSeatListener(byOption: Byte) {
        LogUtils.i(TAG, "setRightSeatSeatListener(" + byOption.toInt() + ")!mbNeedHideSeatIcon:$mbNeedHideSeatIcon")
        if (mIvRightSeat == null) {
            LogUtils.w(TAG, "setRightSeatSeatListener(...) -> mIvRightSeat == null!mbNeedHideSeatIcon:$mbNeedHideSeatIcon")
        }
        when (byOption.toInt()) {
            0 -> {
                if (!mbNeedHideSeatIcon) {
                    if (mIvRightSeat != null && mIvRightSeat!!.visibility == View.VISIBLE) {
                        setFrontPassengeHeatAndVentSelected()
                    }
                } else {
                    AirUtils.setImageViewState(mIvRightSeat, 15)
                    (mPresenter as AirConditionPresenterImpl).saveFrontPassengerSeatOption()
                    LogUtils.i(TAG, "setRightSeatSeatListener(OPTION_INIT) -> VIEW_GONE")
                }
                mbyFrontPassengeSeatCurrent = (-1).toByte()
            }
            1, 2 -> setFrontPassengeOnlyHeatControl()
            3, 4 -> setFrontPassengeOnlyVentControl()
            5, 6 -> setFrontPassengeHeatAndVentSelected()
            else -> {
                AirUtils.setImageViewState(mIvRightSeat, 15)
                mbyFrontPassengeSeatCurrent = (-1).toByte()
                (mPresenter as AirConditionPresenterImpl).saveFrontPassengerSeatOption()
                LogUtils.i(TAG, "setRightSeatSeatListener(default) -> VIEW_GONE")
            }
        }
    }

    private fun setFrontPassengeHeatAndVentSelected() {
        if (mbyFrontPassengeSeatCurrent != 0.toByte()) {
            AirUtils.setImageViewState(mIvRightSeat, 17)
            mIvRightSeat!!.setOnClickListener(null)
            mIvRightSeat!!.setOnTouchListener(this)
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvRightSeat, 11)
                LogUtils.i(TAG, "setFrontPassengeHeatAndVentSelected() -> setImageViewState(mIvRightSeat, VIEW_SHOW_NOMAL)!")
            } else {
                LogUtils.d(TAG, "setFrontPassengeHeatAndVentSelected(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvRightSeat, mbyOptionRightSeatDriver.toInt())
            }
            mbyFrontPassengeSeatCurrent = 0.toByte()
            return
        }
        LogUtils.d(TAG, "setFrontPassengeHeatAndVentSelected() -> mbyFrontPassengeSeatCurrent == SEAT_OPTION_DEFAULT! " + mbyFrontPassengeSeatCurrent.toInt())
    }

    private fun setFrontPassengeOnlyVentControl() {
        if (mbyFrontPassengeSeatCurrent != 2.toByte()) {
            AirUtils.setImageViewState(mIvRightSeat, 17)
            mIvRightSeat!!.setOnTouchListener(null)
            mIvRightSeat!!.setOnClickListener { v ->
                if (mPresenter != null) {
                    mPresenter.frontPassengerSeatCoolerControlBeep(false)
                }
            }
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvRightSeat, 0)
                LogUtils.i(TAG, "setFrontPassengeOnlyVentControl() -> setImageViewState(mIvRightSeat, VIEW_SHOW_LEVEL_0)!")
            } else {
                LogUtils.d(TAG, "setFrontPassengeOnlyVentControl(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvRightSeat, mbyOptionRightSeatDriver.toInt())
            }
            mbyFrontPassengeSeatCurrent = 2.toByte()
            return
        }
        LogUtils.d(TAG, "setFrontPassengeOnlyVentControl() -> mbyFrontPassengeSeatCurrent == SEAT_OPTION_VENT!")
    }

    private fun setFrontPassengeOnlyHeatControl() {
        if (mbyFrontPassengeSeatCurrent != 1.toByte()) {
            AirUtils.setImageViewState(mIvRightSeat, 17)
            mIvRightSeat!!.setOnTouchListener(null)
            mIvRightSeat!!.setOnClickListener { v ->
                if (mPresenter != null) {
                    mPresenter.onViewClickFrontPassengerSeatHeatBeep(false)
                }
            }
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvRightSeat, 4)
                LogUtils.i(TAG, "setFrontPassengeOnlyHeatControl(...) -> setImageViewState(mIvRightSeat, VIEW_SHOW_LEVEL_4)!")
            } else {
                LogUtils.d(TAG, "setFrontPassengeOnlyHeatControl(...) -> mIsIgnOn = false!")
                setSeatDisableState(mIvRightSeat, mbyOptionRightSeatDriver.toInt())
            }
            mbyFrontPassengeSeatCurrent = 1.toByte()
            return
        }
        LogUtils.d(TAG, "setFrontPassengeOnlyHeatControl() -> mbyFrontPassengeSeatCurrent == SEAT_OPTION_HEAT!")
    }

    override fun getView(): View? {
        return mRootView
    }

    override fun getParams(): WindowManager.LayoutParams? {
        return mViewParams
    }

    /** 旧条不参与新主题切换，保持原有外观与行为 */
    override fun refreshTheme() {}

    private fun initView() {
        mRlRootLayout = mRootView!!.findViewById(R.id.layout_pop) as RelativeLayout
        mLlAirConditionTemperLayout = mRootView!!.findViewById(R.id.ll_temPopText) as LinearLayout
        mTvAirConditionTemperInt = mRootView!!.findViewById(R.id.popup_inside_temp) as TextView
        mTvAirConditionTemperPoint = mRootView!!.findViewById(R.id.popup_inside_temp_point) as TextView
        mTvAcWindLevel = mRootView!!.findViewById(R.id.popup_wind_level_num) as TextView
        mIvLeftSeat = mRootView!!.findViewById(R.id.popup_seat_heat_left) as ImageView
        mIvRightSeat = mRootView!!.findViewById(R.id.popup_seat_heat_right) as ImageView
        mIvAirCondition = mRootView!!.findViewById(R.id.popup_air_condition) as ImageView
        mIvAirCondition!!.setOnClickListener(this)
        mIvCycleMode = mRootView!!.findViewById(R.id.popup_cycle_mode) as ImageView
        mIvCycleMode!!.setOnClickListener(this)
        mIvBlowerMode = mRootView!!.findViewById(R.id.popup_wind_mode) as ImageView
        mIvBlowerMode!!.setOnClickListener(this)
        mIvAirPurificationStatus = mRootView!!.findViewById(R.id.popup_air_clean) as ImageView
        mIvAirPurificationStatus!!.setOnClickListener(this)
        mRlRootLayout!!.setOnTouchListener(this)
        mIvWindLevel = mRootView!!.findViewById(R.id.popup_back_wind_mode) as ImageView
        mIvWindLevel!!.isEnabled = false
        mIvWindLevel!!.setOnClickListener(this)
        if (LauncherUtils.isMultiVentCar()) {
            LogUtils.i(TAG, "initView() -> multi vent car, use air_multi_vent_selector!")
            mIvWindLevel!!.setImageResource(R.drawable.air_multi_vent_selector)
        }
        mbBackgroundOpaque = ViewMontiorProxy.getInstance().AhdOrSvmIsShow()
        mRlRootLayout!!.setBackgroundResource(if (mbBackgroundOpaque) R.drawable.popup_bg_opaque else R.drawable.popup_bg)
        mRootView!!.findViewById<View>(R.id.popup_left_blank).setOnTouchListener(this)
        mRootView!!.findViewById<View>(R.id.popup_right_blank).setOnTouchListener(this)
    }

    private fun initParams() {
        mViewParams = WindowManager.LayoutParams()
        mViewParams!!.format = -3
        mViewParams!!.flags = 8651112
        mViewParams!!.width = -1
        mViewParams!!.height = -1
        mViewParams!!.gravity = 80
        mViewParams!!.type = 2019
    }

    override fun updateDriverSeatHeatStatus(level: Int) {
        LogUtils.i(TAG, "updateDriverSeatHeatStatus, driverSeatHeatStatus: $level")
        if (38144 != level && 38145 != level && 38146 != level && 38147 != level && 2 != level && level == 0) {
        }
    }

    override fun updateFrontPassengerSeatHeatStatus(level: Int) {
        LogUtils.i(TAG, "updateFrontPassengerSeatHeatStatus, frontPassengerSeatHeatStatus: $level")
        if (38144 != level && 38145 != level && 38146 != level && 38147 != level && 2 != level && level == 0) {
        }
    }

    override fun updateAirRecycleStatus(status: Int) {
        if (mIvCycleMode == null) {
            LogUtils.w(TAG, "updateAirRecycleStatus(...) -> mIvCycleMode == null!")
        }
        when (status) {
            0 -> mIvCycleMode!!.setImageResource(R.drawable.internal_mode_disable)
            1 -> mIvCycleMode!!.setImageResource(R.drawable.internal_mode)
            2 -> mIvCycleMode!!.setImageResource(R.drawable.internal_mode_gray)
        }
    }

    override fun updateAirConditionStatus(isOn: Boolean) {
        if (mIvAirCondition == null) {
            LogUtils.w(TAG, "updateAirConditionStatus(...) -> mIvAirCondition == null!")
            return
        }
        mIvAirCondition!!.setImageResource(if (isOn) R.drawable.popup_air_condition_open else R.drawable.popup_air_condition_close)
        if (mIsIgnOn) {
            if (miWindSpeedLevel > 0) {
                if (!mbWindModeRunning) {
                    LogUtils.i(TAG, "updateAirConditionStatus(...) -> miWindSpeedLevel > 0 ：setWindModeRunning($miWindModeEffective)!")
                    setWindModeRunning(miWindModeEffective)
                    return
                }
                return
            }
            LogUtils.i(TAG, "updateAirConditionStatus(...) -> miWindSpeedLevel <= 0 ：setWindModeNormal($miWindModeEffective)!")
            setWindModeNormal(miWindModeEffective)
            return
        }
        LogUtils.i(TAG, "updateAirConditionStatus(...) -> setWindModeDisabled($miWindModeEffective)!")
        setWindModeDisabled(miWindModeEffective)
    }

    override fun updateAirCleanStatus(status: Int) {
        if (mIvAirPurificationStatus == null) {
            LogUtils.w(TAG, "updateAirCleanStatus(...) -> mIvAirPurificationStatus == null! status:$status")
        }
        LogUtils.i(TAG, "updateAirCleanStatus(...) -> status:$status")
        when (status) {
            -1 -> mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_disable)
            0 -> mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_white)
            1 -> mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_yellow)
            2 -> mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_green)
        }
    }

    private fun blowerModeTest() {
        LogUtils.i(TAG, "blowerModeTest() +++")
        if (miWindModeEffective < 36864) {
            miWindModeEffective = 36864
        }
        miWindModeEffective++
        if (miWindModeEffective > 36868) {
            miWindModeEffective = 36865
        }
        updateWindModeStatus(miWindModeEffective)
    }

    private fun setWindModeDisabled(iMode: Int): Boolean {
        if (mIvBlowerMode == null) {
            LogUtils.e(TAG, "setWindModeDisabled(...) -> mIvBlowerMode == null!")
            return false
        }
        if (mIvBlowerMode!!.isEnabled) {
            mIvBlowerMode!!.isEnabled = false
        }
        mbWindModeRunning = false
        var bEffective = false
        when (iMode) {
            36865 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_mode_disable)
                bEffective = true
            }
            36866 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode_disable)
                bEffective = true
            }
            36867 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_foot_mode_disable)
                bEffective = true
            }
            36868 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_window_mode_disable)
                bEffective = true
            }
            36869 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_front_defog_led_disable)
                bEffective = true
            }
            else -> {
                LogUtils.d(TAG, "setWindModeDisabled(...) -> default!")
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode_disable)
            }
        }
        if (!bEffective) {
            return false
        }
        LogUtils.i(TAG, "setWindModeDisabled(...) -> iMode:$iMode")
        return true
    }

    private fun setWindModeNormal(iMode: Int): Boolean {
        if (mIvBlowerMode == null) {
            LogUtils.e(TAG, "setWindModeNormal(...) -> mIvBlowerMode == null!")
            return false
        }
        if (!mIvBlowerMode!!.isEnabled) {
            mIvBlowerMode!!.isEnabled = true
        }
        mbWindModeRunning = false
        var bEffective = false
        when (iMode) {
            36865 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_mode_normal)
                bEffective = true
            }
            36866 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode_normal)
                bEffective = true
            }
            36867 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_foot_mode_normal)
                bEffective = true
            }
            36868 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_window_mode_normal)
                bEffective = true
            }
            36869 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_front_defog_led_normal)
                bEffective = true
            }
            else -> {
                LogUtils.d(TAG, "setWindModeNormal(...) -> default!")
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode_normal)
            }
        }
        if (!bEffective) {
            return false
        }
        LogUtils.i(TAG, "setWindModeNormal(...) -> iMode:$iMode")
        return true
    }

    private fun setWindModeRunning(iMode: Int): Boolean {
        if (mIvBlowerMode == null) {
            LogUtils.e(TAG, "setWindModeRunning(...) -> mIvBlowerMode == null!")
            return false
        }
        if (!mIvBlowerMode!!.isEnabled) {
            mIvBlowerMode!!.isEnabled = true
        }
        mbWindModeRunning = true
        var bEffective = false
        when (iMode) {
            36865 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_mode)
                bEffective = true
            }
            36866 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode)
                bEffective = true
            }
            36867 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_foot_mode)
                bEffective = true
            }
            36868 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_window_mode)
                bEffective = true
            }
            36869 -> {
                mIvBlowerMode!!.setImageResource(R.drawable.popup_front_defog_led)
                bEffective = true
            }
            else -> {
                LogUtils.d(TAG, "setWindModeRunning(...) -> default!")
                mIvBlowerMode!!.setImageResource(R.drawable.popup_wind_face_foot_mode)
            }
        }
        if (!bEffective) {
            return false
        }
        LogUtils.i(TAG, "setWindModeRunning(...) -> iMode:$iMode")
        return true
    }

    override fun updateWindModeStatus(mode: Int) {
        if (mIvBlowerMode == null) {
            LogUtils.e(TAG, "updateWindModeStatus(...) -> mIvBlowerMode == null!")
            return
        }
        var bEffective = false
        if (mIsIgnOn) {
            if (miWindSpeedLevel > 0) {
                if (mode != 36864) {
                    LogUtils.i(TAG, "updateWindModeStatus(...) -> mode != OFF && miWindSpeedLevel > 0！mode：$mode")
                    bEffective = setWindModeRunning(mode)
                } else {
                    LogUtils.i(TAG, "updateWindModeStatus(...) -> mode == OFF && miWindSpeedLevel > 0！miWindModeEffective：$miWindModeEffective")
                    setWindModeRunning(miWindModeEffective)
                }
            } else if (mode != 36864) {
                LogUtils.i(TAG, "updateWindModeStatus(...) -> setWindModeNormal($mode)!")
                bEffective = setWindModeNormal(mode)
            } else {
                LogUtils.i(TAG, "updateWindModeStatus(...) -> setWindModeNormal($miWindModeEffective)!")
                setWindModeNormal(miWindModeEffective)
            }
        } else if (mode != 36864) {
            LogUtils.i(TAG, "updateWindModeStatus(...) -> setWindModeDisabled(...) -> mode != OFF！mode：$mode")
            bEffective = setWindModeDisabled(mode)
        } else {
            LogUtils.i(TAG, "updateWindModeStatus(...) -> setWindModeDisabled(...) -> mode == OFF！miWindModeEffective：$miWindModeEffective")
            setWindModeDisabled(miWindModeEffective)
        }
        if (bEffective) {
            miWindModeEffective = mode
        }
    }

    override fun updateWindSpeedLevelStatus(level: Int) {
        if (mTvAcWindLevel == null) {
            LogUtils.e(TAG, "updateWindSpeedLevelStatus(...) -> mTvAcWindLevel == null!")
            return
        }
        val iWindLevel = if (level < 0) 0 else level
        if (miWindSpeedLevel != iWindLevel) {
            miWindSpeedLevel = iWindLevel
            LogUtils.i(TAG, "updateWindSpeedLevelStatus(...) -> miWindSpeedLevel:$miWindSpeedLevel")
            mTvAcWindLevel!!.text = miWindSpeedLevel.toString()
            if (mIsIgnOn) {
                if (miWindSpeedLevel > 0) {
                    if (!mbWindModeRunning) {
                        LogUtils.i(TAG, "updateWindSpeedLevelStatus(...) -> setWindModeRunning($miWindModeEffective)!")
                        setWindModeRunning(miWindModeEffective)
                        return
                    }
                    return
                }
                LogUtils.i(TAG, "updateWindSpeedLevelStatus(...) -> setWindModeNormal($miWindModeEffective)!")
                setWindModeNormal(miWindModeEffective)
                return
            }
            LogUtils.i(TAG, "updateWindSpeedLevelStatus(...) -> setWindModeDisabled($miWindModeEffective)!")
            setWindModeDisabled(miWindModeEffective)
            return
        }
        LogUtils.i(TAG, "updateWindSpeedLevelStatus(...) -> miWindSpeedLevel ==iWindLevel ：$miWindSpeedLevel")
    }

    override fun updateAirConditionTemperatureC(temper: Double) {
        if (mTemper == temper) {
            LogUtils.w(TAG, "updateAirConditionTemperatureC, mTemper: $temper,return!")
            return
        }
        LogUtils.i(TAG, "updateAirConditionTemperatureC, airConditionTemperatureC: $temper")
        mTemper = temper
        changedAirConditionTemperShow(temper)
    }

    private fun changedAirConditionTemperShow(temper: Double) {
        if (temper < 0.0) {
            mTvAirConditionTemperInt!!.setTextSize(AppState.app.appContext.resources.getDimension(R.dimen.simple_view_three_letter_text_size))
            mTvAirConditionTemperInt!!.setText(R.string.off)
            mLlAirConditionTemperLayout!!.visibility = View.GONE
            return
        }
        if (temper < 17.0) {
            mTvAirConditionTemperInt!!.setText(R.string.low)
            mLlAirConditionTemperLayout!!.visibility = View.GONE
        } else if (temper > 27.0) {
            mTvAirConditionTemperInt!!.setText(R.string.hi)
            mLlAirConditionTemperLayout!!.visibility = View.GONE
        } else {
            mTvAirConditionTemperInt!!.text = temper.toInt().toString()
            mLlAirConditionTemperLayout!!.visibility = View.VISIBLE
            mTvAirConditionTemperPoint!!.text = NumberUtils.cutDoubleNumber(temper).substring(2)
        }
        mTvAirConditionTemperInt!!.setTextSize(AppState.app.appContext.resources.getDimension(R.dimen.simple_view_two_letter_text_size))
    }

    override fun updateViewOnIgnStatusChange(isOn: Boolean) {
        LogUtils.i(TAG, "updateViewOnIgnStatusChange, ignStatus: $isOn")
        mIsIgnOn = isOn
        mIvLeftSeat!!.isEnabled = isOn
        mIvCycleMode!!.isEnabled = isOn
        mIvAirCondition!!.isEnabled = isOn
        mIvBlowerMode!!.isEnabled = isOn
        mIvAirPurificationStatus!!.isEnabled = isOn
        mIvRightSeat!!.isEnabled = isOn
        if (isOn) {
            mTvAirConditionTemperInt!!.setTextColor(-1)
            mTvAirConditionTemperPoint!!.setTextColor(-1)
            mTvAcWindLevel!!.setTextColor(-1)
            if (mIvWindLevel != null) {
                mIvWindLevel!!.isEnabled = true
                return
            }
            return
        }
        if (mIvWindLevel != null) {
            mIvWindLevel!!.isEnabled = false
            mIvWindLevel!!.isSelected = false
        }
        setSeatDisableState(mIvLeftSeat, mbyOptionDriver.toInt())
        setSeatDisableState(mIvRightSeat, mbyOptionRightSeatDriver.toInt())
        mIvCycleMode!!.setImageResource(R.drawable.internal_mode_disable)
        mIvAirCondition!!.setImageResource(R.drawable.popup_air_condition_disable)
        mIvAirPurificationStatus!!.setImageResource(R.drawable.popup_air_clean_disable)
        setWindModeDisabled(miWindModeEffective)
        mTvAirConditionTemperInt!!.setTextColor(-7829368)
        mTvAirConditionTemperPoint!!.setTextColor(-7829368)
        mTvAcWindLevel!!.setTextColor(-7829368)
    }

    override fun updateViewOnAccStatusChange(isOff: Boolean) {
        LogUtils.i(TAG, "updateViewOnAccStatusChange(...):$isOff")
        if (!isOff) {
            mbNeedHideSeatIcon = true
        }
    }

    private fun setSeatDisableState(iView: ImageView?, iOption: Int) {
        when (iOption) {
            1, 2 -> {
                LogUtils.i(TAG, "setSeatDisableState(...) -> VIEW_SHOW_CUSTOM_0")
                AirUtils.setImageViewState(iView, 18)
            }
            3, 4 -> {
                LogUtils.i(TAG, "setSeatDisableState(...) -> VIEW_SHOW_CUSTOM_1")
                AirUtils.setImageViewState(iView, 19)
            }
            else -> {
                LogUtils.i(TAG, "setSeatDisableState(...) -> VIEW_SHOW_DISABLED")
                AirUtils.setImageViewState(iView, 10)
            }
        }
    }

    override fun onFrontPassengerHasAPSU(bHas: Boolean) {}
    override fun onFrontPassengerPresetRunning() {}
    override fun onFrontPassengerWalkInRunning() {}
    override fun onFrontPassengerPresetStopping() {}
    override fun onFrontPassengerSeated(bSeated: Boolean) {}
    override fun onRearLeftPassengerHasRLPSU(bHas: Boolean) {}
    override fun onRearLeftPassengerPresetRunning() {}
    override fun onRearLeftPassengerPreset1Running() {}
    override fun onRearLeftPassengerPreset2Running() {}
    override fun onRearLeftPassengerPresetStopping() {}
    override fun onRearLeftSeatStatusChange(options: Byte, status: Byte) {}
    override fun onRearRightPassengerHasRLPSU(bHas: Boolean) {}
    override fun onRearRightPassengerPresetRunning() {}
    override fun onRearRightPassengerPreset1Running() {}
    override fun onRearRightPassengerPreset2Running() {}
    override fun onRearRightPassengerPresetStopping() {}
    override fun onRearRightPassengerSeated(bSeated: Boolean) {}
    override fun onRearRightSeatStatusChange(options: Byte, status: Byte) {}

    override fun onBlowerOptionChange(option: Int) {
        LogUtils.i(TAG, "onBlowerOptionChange(...) -> option:$option")
        if (LauncherUtils.isMultiVentCar()) {
            return
        }
        if (option == 1) {
            AirUtils.setImageViewState(mIvWindLevel, 17)
        } else {
            AirUtils.setImageViewState(mIvWindLevel, 15)
        }
    }

    override fun onRearBlowerLevelChange(level: Byte) {
        miWindSpeed = level.toInt() and 255
        LogUtils.i(TAG, "onRearBlowerLevelChange(...) -> miWindSpeed:$miWindSpeed")
        if (LauncherUtils.isMultiVentCar()) {
            return
        }
        if (mIvWindLevel != null) {
            if (miWindSpeed <= 0) {
                if (mIvWindLevel!!.isSelected) {
                    mIvWindLevel!!.isSelected = false
                    return
                }
                return
            } else {
                if (!mIvWindLevel!!.isSelected) {
                    mIvWindLevel!!.isSelected = true
                    return
                }
                return
            }
        }
        LogUtils.w(TAG, "onRearBlowerLevelChange(...) -> mIvWindLevel == null!")
    }

    override fun onMultiVentStatusChange(bIsOpen: Boolean) {
        if (!LauncherUtils.isMultiVentCar()) {
            return
        }
        LogUtils.i(TAG, "onMultiVentStatusChange(...) -> bIsOpen:$bIsOpen")
        mbMultiVentStatus = bIsOpen
        if (mIvWindLevel != null) {
            mIvWindLevel!!.isSelected = bIsOpen
        }
    }

    override fun onHTPControlOption(byOption: Byte) {
        if (!LauncherUtils.isMultiVentCar()) {
            return
        }
        LogUtils.i(TAG, "onHTPControlOption(...) -> byOption:" + byOption.toInt())
        if (mIvWindLevel == null) {
            return
        }
        mIvWindLevel!!.visibility = if (byOption.toInt() and 0x4 == 0x4) View.VISIBLE else View.GONE
    }

    override fun onDriverSeatStatusChange(options: Byte, status: Byte) {
        if (mbyOptionDriver != options || (mbNeedHideSeatIcon && (options.toInt() == 0 || options.toInt() == 7))) {
            LogUtils.i(TAG, "onDriverSeatStatusChange(...) -> iOption:" + options.toInt() + ",iStatus:" + status.toInt())
            mbyOptionDriver = options
            setDriverSeatListener(options)
        } else {
            LogUtils.i(TAG, "onDriverSeatStatusChange(...) -> mbyOptionDriver == options ： " + mbyOptionDriver.toInt() + ",iStatus:" + status.toInt())
        }
        val iViewStatus = AirUtils.getSeatStateFormMessage(options.toInt(), status.toInt())
        LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> SEAT_CONTROL_SWITCHING_PAGE = true!")
        if (iViewStatus != 100) {
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvLeftSeat, iViewStatus)
                return
            }
            LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> mIsIgnOn = false!")
            return
        }
        LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> MSG_UPDATE_SEAT0 iStatus is Invalid:" + status.toInt())
    }

    override fun onRightSeatStatusChange(options: Byte, status: Byte) {
        if (mbyOptionRightSeatDriver != options || (mbNeedHideSeatIcon && (options.toInt() == 0 || options.toInt() == 7))) {
            LogUtils.i(TAG, "onRightSeatStatusChange(...) -> iOption:" + options.toInt() + ",iStatus:" + status.toInt())
            mbyOptionRightSeatDriver = options
            setRightSeatSeatListener(options)
        } else {
            LogUtils.i(TAG, "onRightSeatStatusChange(...) -> mbyOptionDriver == options ： " + mbyOptionDriver.toInt() + ",iStatus:" + status.toInt())
        }
        val iViewStatus = AirUtils.getSeatStateFormMessage(options.toInt(), status.toInt())
        LogUtils.d(TAG, "onRightSeatStatusChange(...) -> SEAT_CONTROL_SWITCHING_PAGE = true!")
        if (iViewStatus != 100) {
            if (mIsIgnOn) {
                AirUtils.setImageViewState(mIvRightSeat, iViewStatus)
                return
            }
            LogUtils.d(TAG, "onDriverSeatStatusChange(...) -> mIsIgnOn = false!")
            return
        }
        LogUtils.d(TAG, "onRightSeatStatusChange(...) -> MSG_UPDATE_SEAT1 iStatus is Invalid:" + status.toInt())
    }

    override fun onSwitchViewPage(iViewType: Int, iIndex: Int): Boolean {
        return false
    }

    override fun setViewShowing(bShowing: Boolean) {
        mbViewShowing = bShowing
    }

    override fun isViewShowing(): Boolean {
        return mbViewShowing
    }

    override fun onDestroyView() {
        AppState.app.unregisterHomeViewChangedListener(mbHomeViewChangedListener)
    }

    override fun onCameraView(bShowing: Boolean) {
        mbBackgroundOpaque = bShowing
        mRlRootLayout!!.setBackgroundResource(if (mbBackgroundOpaque) R.drawable.popup_bg_opaque else R.drawable.popup_bg)
        LogUtils.i(TAG, "SVM onCameraView is SVM showing=$bShowing")
    }

    override fun onReversing(bReversing: Boolean) {
        LogUtils.i(TAG, "onReversing(...) -> mbReversing:$mbReversing")
        mbReversing = bReversing
    }

    override fun onClick(v: View) {
        val intent = Intent()
        intent.action = "android.intent.action.HIDE_DROP_LIST"
        mContext.sendBroadcast(intent)
        if (!mIsIgnOn) {
            LogUtils.w(TAG, "onClick(...) -> mIsIgnOn = false return!")
        }
        when (v.id) {
            R.id.layout_pop -> {
                LogUtils.i(TAG, "onClick(...) -> layout_pop!")
                if (judgeOpenAirConditionPage(true)) {
                    mPresenter.onSwitchViewPage(10, 20, false)
                }
            }
            R.id.popup_left_blank -> LogUtils.w(TAG, "onTouch(popup_left_blank)!")
            R.id.popup_seat_heat_left -> {
                LogUtils.d(TAG, "onClick(...) -> popup_seat_heat_left!")
                if (judgeOpenAirConditionPage(false)) {
                    LogUtils.i(TAG, "onClick(...) -> SWITCHING_PAGE onSwitchViewPage(VIEW_INDEX_LEFT_SEAT_PAGE)!")
                    mPresenter.onSwitchViewPage(10, 21, false)
                }
            }
            R.id.popup_cycle_mode -> {
                LogUtils.i(TAG, "onClick(...) -> popup_cycle_mode!")
                mPresenter.onViewClickAirRecycle()
            }
            R.id.popup_air_condition -> {
                LogUtils.i(TAG, "onClick(...) -> popup_air_condition!")
                mPresenter.onViewClickAirCondition()
            }
            R.id.popup_wind_mode -> {
                LogUtils.i(TAG, "onClick(...) -> popup_wind_mode!")
                mPresenter.onViewChangeWindMode(-1)
            }
            R.id.popup_air_clean -> {
                LogUtils.i(TAG, "onClick(...) -> popup_air_clean!")
                mPresenter.onViewClickAirClean()
            }
            R.id.popup_back_wind_mode -> {
                LogUtils.i(TAG, "onClick(...) -> popup_back_wind_mode!")
                if (LauncherUtils.isMultiVentCar()) {
                    try {
                        Air.getInstance().multiVentControl(!mbMultiVentStatus)
                    } catch (e: RemoteException) {
                        e.printStackTrace()
                    }
                    return
                }
                if (mIvWindLevel != null) {
                    if (mIvWindLevel!!.isSelected) {
                        mPresenter.toggleRearBlower(false)
                    } else {
                        mPresenter.toggleRearBlower(true)
                    }
                } else {
                    LogUtils.w(TAG, "onClick(iv_wind_speed) -> mIvWindSpeed == null!")
                }
            }
            R.id.popup_seat_heat_right -> {
                LogUtils.d(TAG, "onClick(...) -> popup_seat_heat_right!")
                if (judgeOpenAirConditionPage(false)) {
                    LogUtils.i(TAG, "onClick(...) -> SWITCHING_PAGE onSwitchViewPage(VIEW_INDEX_RIGHT_SEAT_PAGE)!")
                    mPresenter.onSwitchViewPage(10, 22, false)
                }
            }
            R.id.popup_right_blank -> LogUtils.w(TAG, "onTouch(popup_right_blank)!")
        }
    }

    private fun judgeOpenAirConditionPage(bEnableAC: Boolean): Boolean {
        LogUtils.i(TAG, "judgeOpenAirConditionPage(...) -> miWindSpeedLevel:$miWindSpeedLevel,bEnableAC:$bEnableAC")
        var bOpenAC = false
        if (miWindSpeedLevel <= 0 && bEnableAC) {
            AppState.getHandler()!!.removeCallbacks(mRunnableOpenAirCondition)
            AppState.getHandler()!!.postDelayed(mRunnableOpenAirCondition, 400L)
            bOpenAC = true
        }
        AutoSettings.getInstance().SetBeepAction()
        if (!isAhdOrSvmIsShow()) {
            return true
        }
        if (!bOpenAC) {
            LogUtils.i(TAG, "judgeOpenAirConditionPage(...) -> showNoTitleOsd(...)!")
            LauncherUtils.showNoTitleOsd(mContext.resources.getString(R.string.hsae_camera_screen_toast))
        }
        LogUtils.d(TAG, "judgeOpenAirConditionPage(...) -> isAhdOrSvmIsShow() == true!")
        return false
    }

    private fun isAhdOrSvmIsShow(): Boolean {
        if (ViewMontiorProxy.getInstance().isReversing()) {
            LogUtils.i(TAG, "isAhdOrSvmIsShow() -> isReversing() = true!")
            return true
        }
        if (ViewMontiorProxy.getInstance().AhdOrSvmIsShow()) {
            LogUtils.i(TAG, "isAhdOrSvmIsShow() -> AhdOrSvmIsShow() = true!")
            if (!ViewMontiorProxy.getInstance().closeAndAndSvm()) {
                LogUtils.i(TAG, "isAhdOrSvmIsShow() -> can not enter air conditioner screen, because the ViewMonitor is more important")
                return true
            }
            LogUtils.d(TAG, "isAhdOrSvmIsShow() -> close ViewMonitor and enter air conditioner screen, because ViewMonitor is not important")
        }
        return false
    }

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        if (event.action == 0) {
            onClick(v)
            return true
        }
        return true
    }

    private fun setWindSpeed() {
        if (miWindSpeed == 0) {
            miWindSpeed = mUtils!!.getIntSharedPreferences(SP_BACK_WIND_LEVEL)
        } else {
            miWindSpeed = 0
        }
        try {
            AirConditionPresenterImpl.getInstance()!!.rearBlowerControl(miWindSpeed.toByte())
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
    }

    companion object {
        private const val MSG_UPDATE_SEAT0 = 8
        private const val MSG_UPDATE_SEAT1 = 9
        private const val MSG_UPDATE_WIND_SPEED = 1
        private const val SP_BACK_WIND_LEVEL = "BackWindLevel"
        private val TAG = AirConditionSimpleViewImpl::class.java.getSimpleName()
    }
}
