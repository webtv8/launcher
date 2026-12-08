package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.ui.air.view.DialogManager
import com.hsae.d531mc.launcher.core.air.view.IAirCleanView
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.air.view.IAirConditionView
import com.hsae.d531mc.launcher.core.air.view.ISeatPresetsControl
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.utils.NumberUtils
import com.hsae.d531mc.launcher.core.utils.SharedPrepreferenceUtils
import com.hsae.d531mc.launcher.core.contract.AirBarStatusListener
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Message
import android.os.RemoteException
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.util.LogUtil

import com.hsae.d531mc.launcher.ui.R
class AirConditionViewImpl(context: Context, type: ViewType, container: ViewGroup?, presenter: IAirConditionPresenter, iSubViewType: Int) : IAirConditionView, IAirCleanView, View.OnClickListener, SeekBar.OnSeekBarChangeListener, View.OnTouchListener {
    private var mAirConditionViewChanged: AirConditionViewChanged? = null
    private var mBtnAir: Button? = null
    private var mBtnFrontLeftSeat: Button? = null
    private var mBtnFrontRightSeat: Button? = null
    private var mBtnHeatSeat0: Button? = null
    private var mBtnHeatSeat1: Button? = null
    private var mBtnRearLeftSeat: Button? = null
    private var mBtnRearRightSeat: Button? = null
    private var mBtnSeat: Button? = null
    private var mBtnSeat1Preset: Button? = null
    private var mBtnSeat1RearAccess: Button? = null
    private var mBtnSeat2Preset: Button? = null
    private var mBtnSeat2Preset1: Button? = null
    private var mBtnSeat2Preset2: Button? = null
    private var mBtnSeat3Preset: Button? = null
    private var mBtnSeat3Preset1: Button? = null
    private var mBtnSeat3Preset2: Button? = null
    private var mBtnWindSeat0: Button? = null
    private var mBtnWindSeat1: Button? = null
    private var mCompactViewParams: WindowManager.LayoutParams? = null
    private var mContext: Context
    private var mDrawableHeatLeft: Drawable? = null
    private var mDrawableHeatRight: Drawable? = null
    private var mDrawableWindLeft: Drawable? = null
    private var mDrawableWindRight: Drawable? = null
    private var mIvAddAirConditionTemper: ImageView? = null
    private var mIvAddBlower: ImageView? = null
    private var mIvBlowerFace: ImageView? = null
    private var mIvBlowerFaceAndFoot: ImageView? = null
    private var mIvBlowerFoot: ImageView? = null
    private var mIvBlowerFootAndDefrost: ImageView? = null
    private var mIvReduceAirConditionTemper: ImageView? = null
    private var mIvReduceBlower: ImageView? = null
    private var mIvWindDefrost: ImageView? = null
    private var mIvWindLowDirection: ImageView? = null
    private var mIvWindMidDirection: ImageView? = null
    private var mIvWindTopDirection: ImageView? = null
    private var mLlFrontLeftSeat: LinearLayout? = null
    private var mLlFrontRightSeat: LinearLayout? = null
    private var mLlRearLeftSeat: LinearLayout? = null
    private var mLlRearRightSeat: LinearLayout? = null
    private var mOnTouchListenerSeatControl: View.OnTouchListener? = null
    private lateinit var mPresent: AirConditionPresenterImpl
    private lateinit var mPresenter: IAirConditionPresenter
    private var mRlAir: RelativeLayout? = null
    private var mRlSeat: RelativeLayout? = null
    private var mRootView: View? = null
    private var mRunnableCurrent: SeekBarProgressRunnable? = null
    private var mSbBlowerSeekBar: SeekBar? = null
    private var mSbBlowerSeekBarProgressRunnable: SeekBarProgressRunnable? = null
    private var mSbTemperSeekBar: SeekBar? = null
    private var mSbTemperSeekBarProgressRunnable: SeekBarProgressRunnable? = null
    private var mSeatPresets: SeatPresets? = null
    private var mSeekBarLock: Boolean = false
    private var mSharedPreferences: SharedPreferences? = null
    private var mTvAcWindLevel: TextView? = null
    private var mTvAirConditionTemperInt: TextView? = null
    private var mTvAirConditionTemperPoint: TextView? = null
    private var mUtils: SharedPrepreferenceUtils? = null
    private val mViewType: ViewType
    private var mbAirBarShowing: Boolean = false
    private var mbClickEvent: Boolean = false
    private var mbCompactView: Boolean = false
    private var mbDelayAction: Boolean = false
    private var mbDelayUpdateTempView: Boolean = false
    private var mbDelayUpdateWindView: Boolean = false
    private var mbFrontPassengerSeated: Boolean = false
    private var mbIgnStauts: Boolean = false
    private var mbIsViewShowing: Boolean = false
    private var mbRearRightPassengerSeated: Boolean = false
    private var mbSeatNoWind: Boolean = false
    private var mbShowFullView: Boolean = false
    private var mbShowTwoRows: Boolean = false
    private var mbViewInitFinish: Boolean = false
    private var mdTemperIntent: Double = 0.toDouble()
    private var miDriverSeatOption: Int = 0
    private var miFrontSeatOption: Int = 0
    private var miWindSpeedLevel: Int = 0
    private var mivPosAngle: ImageView? = null
    private var mllWindMode: LinearLayout? = null
    private var mtvSeatDestription: TextView? = null
    private var mtvSeatName: TextView? = null
    private var mvGroupContainer: ViewGroup? = null
    private var mvSeat0HeatBlank: View? = null
    private var mvSeat0WindBlank: View? = null
    private var mvSeat1HeatBlank: View? = null
    private var mvSeat1PreSetBlank: View? = null
    private var mvSeat1RearAccessBlank: View? = null
    private var mvSeat1WindBlank: View? = null
    private var mvSeat2PreSet1Blank: View? = null
    private var mvSeat2PreSet2Blank: View? = null
    private var mvSeat2PreSetBlank: View? = null
    private var mvSeat3PreSet1Blank: View? = null
    private var mvSeat3PreSet2Blank: View? = null
    private var mvSeat3PreSetBlank: View? = null
    private val ENABLE_ANGLE_VIEW = false
    private var mWindX = 74
    private var mWindSpeedLevel = -1
    private var mTemperatureC = -1.0
    private var mWindProgressIntent = -1
    private var mTemperatureProgressIntent = -1
    private var miWindSpeed = 0
    private var mTemperIsOff = true
    private var mbyFrontPreset: Byte = -1
    private var mbyRearLeftPreset: Byte = -1
    private var mbyRearRightPreset: Byte = -1
    private var miCurrentLayout = -1
    private val mIvArryButton = arrayOfNulls<ImageView>(8)
    private val mvArryBlank = arrayOfNulls<View>(8)
    private val VIEW_LEFT_WIND = 0
    private val VIEW_LEFT_HEAT = 1
    private val VIEW_CYCLE_MODE = 2
    private val VIEW_AC_POWER = 3
    private val VIEW_AIR_CLEAN = 4
    private val VIEW_REAR_WIND = 5
    private val VIEW_RIGHT_WIND = 6
    private val VIEW_RIGHT_HEAT = 7
    private val mArryName = intArrayOf(R.string.tv_driver_seat_name, R.string.tv_f_passenger_name, R.string.tv_l_r_passenger_name, R.string.tv_r_r_passenger_name)
    private val mArryDestription = intArrayOf(R.string.tv_driver_seat_description, R.string.tv_f_passenger_description, R.string.tv_l_r_passenger_description, R.string.tv_r_r_passenger_description)
    private val mArryDestriptionLong = intArrayOf(R.string.tv_driver_seat_description_long, R.string.tv_f_passenger_description_long, R.string.tv_l_r_passenger_description_long, R.string.tv_r_r_passenger_description_long)
    private val mArrySeatState = arrayOfNulls<SeatState>(4)
    private val VIEW_DRIVER_SEAT = 0
    private val VIEW_FRONT_PASSENGER_SEAT = 1
    private val VIEW_R_L_PASSENGER_SEAT = 2
    private val VIEW_R_R_PASSENGER_SEAT = 3
    private var mbMultiVentStatus: Boolean = false

    private val mAirBarStatusListener = object : AirBarStatusListener {
        override fun onAirBarStatusListener(bShowing: Boolean) {
            LogUtils.i(TAG, "onAirBarStatusListener() -> bShowing:$bShowing,mbIsViewShowing:$mbIsViewShowing")
            mbAirBarShowing = bShowing
            if (LauncherUtils.isAvcDevice()) {
                if (bShowing) {
                    if (mllWindMode != null && mllWindMode!!.visibility != View.INVISIBLE) {
                        mllWindMode!!.visibility = View.INVISIBLE
                        return
                    }
                    return
                }
                if (mllWindMode != null && mllWindMode!!.visibility != View.VISIBLE) {
                    mllWindMode!!.visibility = View.VISIBLE
                }
            }
        }
    }

    private val ROUND_BUTTON_TEST = false
    private var miCountTest = 0

    private val mRunnableChangedBackgroundTest: Runnable = object : Runnable {
        override fun run() {
            if (miCountTest < 6) {
                mIvBlowerFace!!.setBackgroundResource(R.drawable.main_ac_wind_face_normal)
                mIvBlowerFaceAndFoot!!.setBackgroundResource(R.drawable.main_ac_wind_face_foot_normal)
                mIvBlowerFoot!!.setBackgroundResource(R.drawable.main_ac_wind_foot_normal)
                mIvBlowerFootAndDefrost!!.setBackgroundResource(R.drawable.main_ac_open_all_normal)
                mIvWindDefrost!!.visibility = View.INVISIBLE
                mIvWindTopDirection!!.setImageResource(R.color.transparent)
                mIvWindMidDirection!!.setImageResource(R.color.transparent)
                mIvWindLowDirection!!.setImageResource(R.color.transparent)
                when (miCountTest) {
                    0 -> {
                        setViewAndBlankState(2, 17)
                        setViewAndBlankState(3, 17)
                        setViewAndBlankState(4, 17)
                        setViewAndBlankState(5, 17)
                        setViewAndBlankState(2, 11)
                        setViewAndBlankState(3, 11)
                        setViewAndBlankState(4, 11)
                        setViewAndBlankState(5, 10)
                    }
                    1 -> {
                        setViewAndBlankState(2, 12)
                        setViewAndBlankState(3, 11)
                        setViewAndBlankState(4, 13)
                        setViewAndBlankState(5, 11)
                        setViewAndBlankState(2, 17)
                        setViewAndBlankState(3, 17)
                        setViewAndBlankState(4, 17)
                        setViewAndBlankState(5, 17)
                        mIvBlowerFace!!.setBackgroundResource(R.drawable.main_ac_wind_face_open)
                        mIvWindMidDirection!!.setImageResource(R.drawable.wind_body)
                    }
                    2 -> {
                        setViewAndBlankState(2, 10)
                        setViewAndBlankState(3, 15)
                        setViewAndBlankState(4, 12)
                        setViewAndBlankState(5, 10)
                        setViewAndBlankState(2, 17)
                        setViewAndBlankState(4, 17)
                        setViewAndBlankState(5, 17)
                        mIvBlowerFaceAndFoot!!.setBackgroundResource(R.drawable.main_ac_wind_face_foot_open)
                        mIvWindMidDirection!!.setImageResource(R.drawable.wind_body)
                        mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
                    }
                    3 -> {
                        setViewAndBlankState(2, 12)
                        setViewAndBlankState(3, 15)
                        setViewAndBlankState(4, 15)
                        setViewAndBlankState(5, 11)
                        setViewAndBlankState(2, 17)
                        setViewAndBlankState(5, 17)
                        mIvBlowerFoot!!.setBackgroundResource(R.drawable.main_ac_wind_foot_open)
                        mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
                    }
                    4 -> {
                        mIvBlowerFootAndDefrost!!.setBackgroundResource(R.drawable.main_ac_open_all_open)
                        mIvWindTopDirection!!.setImageResource(R.drawable.wind_face)
                        mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
                        setViewAndBlankState(5, 10)
                    }
                    5 -> {
                        mIvWindDefrost!!.visibility = View.VISIBLE
                        setViewAndBlankState(5, 11)
                    }
                }
                if (miCountTest < 4) {
                    setBtnDrawables(mBtnHeatSeat0, mDrawableHeatLeft!!, miCountTest)
                    setBtnDrawables(mBtnHeatSeat1, mDrawableHeatRight!!, miCountTest)
                    setBtnDrawables(mBtnWindSeat0, mDrawableWindLeft!!, miCountTest)
                    setBtnDrawables(mBtnWindSeat1, mDrawableWindRight!!, miCountTest)
                }
                updateAirCleanStatus(miCountTest - 1)
                setViewAndBlankState(1, miCountTest)
                setViewAndBlankState(7, miCountTest)
                setViewAndBlankState(0, miCountTest)
                setViewAndBlankState(6, miCountTest)
                miCountTest++
            } else {
                miCountTest = 0
            }
            if (mHandler != null) {
                mHandler!!.postDelayed(this, 1000L)
            }
        }
    }

    private val mRunnableDelayRefreshWind = Runnable {
        LogUtils.d(TAG, "mRunnableDelayRefreshWind() -> mWindSpeedLevel:$mWindSpeedLevel")
        mbDelayUpdateWindView = false
        updateWindSpeedLevelStatus(mWindSpeedLevel, true)
    }

    private val mRunnableDelayRefreshTemperature = Runnable {
        LogUtils.d(TAG, "mRunnableDelayRefreshTemperature() -> mTemperatureC:$mTemperatureC")
        mbDelayUpdateTempView = false
        updateAirConditionTemperatureC(mTemperatureC, true)
    }

    private val ENABLE_SHOW_TIPS = false
    private var miDefaultSeatPage = 1

    private val mRunnableShowRootView = Runnable {
        if (mRootView != null) {
            LogUtils.d(TAG, "onCameraView -> set mRootView VISIBLE!")
            mRootView!!.visibility = View.VISIBLE
        }
    }

    private val mRunnableDelayRestoreTemperature = Runnable {
        LogUtils.i(TAG, "mRunnableDelayRestoreTemperature -> Current Temperature:" + AirConditionPresenterImpl.getInstance()!!.getCurrentTemper() + ",mTemperatureC:$mTemperatureC,mdTemperIntent:$mdTemperIntent")
        var bRestore = false
        if ((mTemperatureProgressIntent != -1 && AirConditionPresenterImpl.getInstance()!!.getCurrentTemper() != mdTemperIntent) || mTemperatureC != AirConditionPresenterImpl.getInstance()!!.getCurrentTemper()) {
            bRestore = true
        }
        if (bRestore) {
            updateAirConditionTemperatureC(AirConditionPresenterImpl.getInstance()!!.getCurrentTemper(), true)
        }
        mTemperatureProgressIntent = -1
    }

    private val mRunnableDelayRestoreWindLevel = Runnable {
        LogUtils.i(TAG, "mRunnableDelayRestoreWindLevel -> Current WindLevel:" + AirConditionPresenterImpl.getInstance()!!.getCurrentWindLevel() + ",mWindSpeedLevel:$mWindSpeedLevel,mWindProgressIntent:$mWindProgressIntent")
        var bRestore = false
        if ((mWindProgressIntent != -1 && AirConditionPresenterImpl.getInstance()!!.getCurrentWindLevel() != mWindProgressIntent) || mWindSpeedLevel != AirConditionPresenterImpl.getInstance()!!.getCurrentWindLevel()) {
            bRestore = true
        }
        if (bRestore) {
            updateWindSpeedLevelStatus(AirConditionPresenterImpl.getInstance()!!.getCurrentWindLevel(), true)
        }
        mWindProgressIntent = -1
    }

    private val mHandlerCallback: Handler.Callback = object : Handler.Callback {
        override fun handleMessage(msg: Message): Boolean {
            when (msg.what) {
                MSG_UPDATE_SEAT0 -> LogUtils.d(TAG, "handleMessage -> Driver side msg.arg1:" + msg.arg1 + ",msg.arg2:" + msg.arg2)
                MSG_UPDATE_SEAT1 -> LogUtils.d(TAG, "handleMessage -> Passenger side msg.arg1:" + msg.arg1 + ",msg.arg2:" + msg.arg2)
            }
            return false
        }
    }

    private var mHandler: Handler = Handler(mHandlerCallback)

    private var preSeat = 0
    private var miImageViewWidth = -1
    private var miImageViewHeight = -1
    private var miBtnWidth = -1
    private var miBtnHeight = -1

    private val mRunnableDelayAction = Runnable {
        mbDelayAction = false
    }

    private val TEST_SEAT_PRESET = false

    interface AirConditionViewChanged {
        fun onAirConditionViewChanged(i: Int)
    }

    enum class ViewType {
        FullView,
        CompactView
    }

    inner class SeekBarProgressRunnable(var mSeekBar: SeekBar) : Runnable {
        private var mIsAdd = true

        fun setIncrease(increase: Boolean) {
            mIsAdd = increase
        }

        fun getSeekBar(): SeekBar {
            return mSeekBar
        }

        override fun run() {
            LogUtils.i(TAG, "automatic" + (if (mIsAdd) " increment " else " decrement ") + "loop...")
            val progress = mSeekBar.getProgress() + (if (mIsAdd) 1 else -1)
            this@AirConditionViewImpl.onProgressChanged(mSeekBar, progress, true)
            if (progress > 0 && progress < mSeekBar.getMax()) {
                AppState.getHandler()!!.postDelayed(this, 100L)
            }
        }
    }

    internal inner class OnTouchListenerSeatControl : View.OnTouchListener {
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            if (!mbIgnStauts) {
                LogUtils.w(TAG, "onTouch -> mbIgnStauts == false -> return!!!")
            } else if (mbDelayAction) {
                LogUtils.w(TAG, "onTouch -> mbDelayAction == true -> return!")
            } else {
                if (miBtnWidth == -1 || miBtnHeight == -1) {
                    miBtnWidth = mContext.getResources().getDimension(R.dimen.air_panel_round_iv_bg_width).toInt()
                    miBtnHeight = mContext.getResources().getDimension(R.dimen.air_panel_round_iv_bg_height).toInt()
                    LogUtils.d(TAG, "onTouch -> miBtnWidth:$miBtnWidth,miBtnHeight:$miBtnHeight")
                }
                if (event.getX() < 0.0f || event.getX() > miBtnWidth || event.getY() < 0.0f || event.getY() > miBtnHeight) {
                    LogUtils.d(TAG, "onTouch -> event.getX() == " + event.getX() + "，event.getY() == " + event.getY() + " -> return!")
                } else if (1 == event.getAction()) {
                    var bBeep = false
                    when (v.getId()) {
                        R.id.seat_wind_left, R.id.btn_seat0_wind -> {
                            startDelayAction(true)
                            mPresenter.driverSeatCoolerControlBeep(true)
                        }
                        R.id.seat_heating_left, R.id.btn_seat0_heat -> {
                            startDelayAction(true)
                            mPresenter.onViewClickDriverSeatHeatBeep(true)
                        }
                        R.id.seat_heating_right, R.id.btn_seat1_heat -> {
                            startDelayAction(true)
                            mPresenter.onViewClickFrontPassengerSeatHeatBeep(true)
                        }
                        R.id.seat_wind_right, R.id.btn_seat1_wind -> {
                            startDelayAction(true)
                            mPresenter.frontPassengerSeatCoolerControlBeep(true)
                        }
                        R.id.btn_seat1_presets -> {
                            startDelayAction(true)
                            if (mArrySeatState[3]!!.getBackRestAngle() == 40) {
                                DialogManager.getInstance().getTipsDialog(mHandler, mContext.getString(R.string.air_condition_passenger_seat_sleep_mode_invalid))
                                LogUtils.i(TAG, "onTouch(btn_seat1_presets) -> Show tips sleep mode!")
                            } else if (mbFrontPassengerSeated) {
                                DialogManager.getInstance().getTipsDialog(mHandler, mContext.getString(R.string.air_condition_passenger_seat_occupied))
                                LogUtils.i(TAG, "onTouch(btn_seat1_presets) -> Show tips has passengers!")
                            } else if (mBtnSeat1Preset != null) {
                                mPresenter.toggleFrontPassengerPreset(true)
                                LogUtils.d(TAG, "onTouch(btn_seat1_presets) -> toggleFrontPassengerPreset(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat1_presets) -> mBtnSeat1Preset == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat1_rear_access -> {
                            startDelayAction(true)
                            if (mbFrontPassengerSeated) {
                                DialogManager.getInstance().getTipsDialog(mHandler, mContext.getString(R.string.air_condition_passenger_seat_occupied))
                                LogUtils.i(TAG, "onTouch(btn_seat1_rear_access) -> Show tips!")
                            } else if (mBtnSeat1RearAccess != null) {
                                mPresenter.toggleRearSeatWalkIn(true)
                                LogUtils.d(TAG, "onTouch(btn_seat1_rear_access) -> toggleRearSeatWalkIn(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat1_rear_access) -> mBtnSeat1RearAccess == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat2_presets -> {
                            startDelayAction(true)
                            if (mBtnSeat2Preset != null) {
                                mPresenter.toggleRearLeftPassengerPreset(true)
                                LogUtils.d(TAG, "onTouch(btn_seat2_presets) -> toggleRearLeftPassengerPreset(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat2_presets) -> mBtnSeat2Preset == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat2_preset1 -> {
                            startDelayAction(true)
                            if (mBtnSeat2Preset1 != null) {
                                mPresenter.toggleRearLeftPassengerPreset1(true)
                                LogUtils.d(TAG, "onTouch(btn_seat2_preset1) -> toggleRearLeftPassengerPreset1(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat2_preset1) -> mBtnSeat2Preset1 == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat2_preset2 -> {
                            startDelayAction(true)
                            if (mBtnSeat2Preset2 != null) {
                                mPresenter.toggleRearLeftPassengerPreset2(true)
                                LogUtils.d(TAG, "onTouch(btn_seat2_preset2) -> toggleRearLeftPassengerPreset2(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat2_preset2) -> mBtnSeat2Preset2 == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat3_presets -> {
                            startDelayAction(true)
                            if (mBtnSeat3Preset != null) {
                                mPresenter.toggleRearRightPassengerPreset(true)
                                LogUtils.d(TAG, "onTouch(btn_seat3_presets) -> toggleRearRightPassengerPreset(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat3_presets) -> mBtnSeat3Preset == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat3_preset1 -> {
                            startDelayAction(true)
                            if (mBtnSeat3Preset1 != null) {
                                mPresenter.toggleRearRightPassengerPreset1(true)
                                LogUtils.d(TAG, "onTouch(btn_seat3_preset1) -> toggleRearRightPassengerPreset1(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat3_preset1) -> mBtnSeat3Preset1 == null!")
                            }
                            bBeep = true
                        }
                        R.id.btn_seat3_preset2 -> {
                            startDelayAction(true)
                            if (mBtnSeat3Preset2 != null) {
                                mPresenter.toggleRearRightPassengerPreset2(true)
                                LogUtils.d(TAG, "onTouch(btn_seat3_preset2) -> toggleRearRightPassengerPreset2(true)!")
                            } else {
                                LogUtils.w(TAG, "onTouch(btn_seat3_preset2) -> mBtnSeat3Preset2 == null!")
                            }
                            bBeep = true
                        }
                        else -> LogUtils.w(TAG, "onTouch -> v.getId():" + v.getId())
                    }
                    if (bBeep) {
                        AutoSettings.getInstance().SetBeepAction()
                    }
                }
            }
            return true
        }
    }

    internal inner class SeatState {
        private var bHighlight: Boolean = false
        private var iBackRestAngle: Int = 0
        private var iBaffleAngle: Int = 0
        private var iDrawableAngle: Int = 0
        private var iHeatVentLevel: Int = 0

        fun getHeatVentLevel(): Int = iHeatVentLevel

        fun setHeatVentLevel(iHeatVentLevel: Int) {
            this.iHeatVentLevel = iHeatVentLevel
        }

        fun getBackRestAngle(): Int = iBackRestAngle

        fun setBackRestAngle(iSeatPosition: Int) {
            iBackRestAngle = iSeatPosition
        }

        fun getBaffleAngle(): Int = iBaffleAngle

        fun setBaffleAngle(iSeatPosition: Int) {
            iBaffleAngle = iSeatPosition
        }

        fun getDrawableAngle(): Int = iDrawableAngle

        fun setDrawableAngle(iDrawableAngle: Int) {
            this.iDrawableAngle = iDrawableAngle
        }

        fun getHighlight(): Boolean = bHighlight

        fun setHighlight(bHighlight: Boolean) {
            this.bHighlight = bHighlight
        }

        override fun toString(): String {
            return "SeatState{iHeatVentLevel=$iHeatVentLevel, iBackRestAngle=$iBackRestAngle, iBaffleAngle=$iBaffleAngle, iDrawableAngle=$iDrawableAngle, bHighlight=$bHighlight}"
        }
    }

    init {
        LogUtils.d(TAG, "AirConditionViewImpl +++ -> TimeMillis()：" + System.currentTimeMillis())
        this.mContext = context
        this.mViewType = type
        this.mPresenter = presenter
        this.mPresent = presenter as AirConditionPresenterImpl
        this.mvGroupContainer = container
        this.mUtils = SharedPrepreferenceUtils(this.mContext)
        this.mSharedPreferences = context.getSharedPreferences(Constant.SP.NAME, 0)
        for (i in 0 until 4) {
            mArrySeatState[i] = SeatState()
        }
        try {
            if (ViewType.FullView == type) {
                inflaterViewByType(container, iSubViewType)
            } else if (ViewType.CompactView == type) {
                mRootView = LayoutInflater.from(this.mContext).inflate(R.layout.view_compact_air_condition_control, container, true)
                initParams()
                mbCompactView = true
            }
            initViewAndRefresh()
            if (mPresenter != null) {
                onBlowerOptionChange((mPresenter as AirConditionPresenterImpl).getBlowerOptionValue())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        LogUtils.d(TAG, "AirConditionViewImpl --- -> TimeMillis()：" + System.currentTimeMillis())
    }

    private val mRunnableOpenAirCondition = Runnable {
        LogUtils.i(TAG, "mRunnableOpenAirCondition() -> Open air condition! onViewChangeWindSpeedLevel(1)!")
        mPresenter.onViewChangeWindSpeedLevel(1)
    }

    private fun initViewAndRefresh() {
        if (mOnTouchListenerSeatControl == null) {
            mOnTouchListenerSeatControl = OnTouchListenerSeatControl()
        }
        initView()
        if (mbShowFullView) {
            initAvnTView()
        }
        if (mbCompactView) {
            mllWindMode = mRootView!!.findViewById(R.id.linear_layout_blower_mode_group) as LinearLayout
        }
        AppState.app.registerAirBarStatusListener(mAirBarStatusListener)
        if (mPresenter != null) {
            mbIgnStauts = (mPresenter as AirConditionPresenterImpl).getIgnCurrentStatus()
            miDriverSeatOption = (mPresenter as AirConditionPresenterImpl).getDrivierSeatOptionValue()
            miFrontSeatOption = (mPresenter as AirConditionPresenterImpl).getFrontPassengerSeatOptionValue()
            LogUtils.i(TAG, "initViewAndRefresh(...) -> DriverSeatOption:$miDriverSeatOption, FrontSeatOption:$miFrontSeatOption")
            if (LauncherUtils.isMultiVentCar()) {
                onHTPControlOption((mPresenter as AirConditionPresenterImpl).getMultiVentOptionValue().toByte())
            } else {
                setViewAndBlankState(5, 11)
            }
            changedSeatOptionStaus(mBtnHeatSeat0, mBtnWindSeat0, miDriverSeatOption, true)
            changedSeatOptionStaus(mvSeat0HeatBlank, mvSeat0WindBlank, miDriverSeatOption, true)
            changedSeatOptionStaus(mIvArryButton[1], mIvArryButton[0], miDriverSeatOption, !mbShowTwoRows)
            changedSeatOptionStaus(mvArryBlank[1], mvArryBlank[0], miDriverSeatOption, !mbShowTwoRows)
            changedSeatOptionStaus(mBtnHeatSeat1, mBtnWindSeat1, miFrontSeatOption, true)
            changedSeatOptionStaus(mvSeat1HeatBlank, mvSeat1WindBlank, miFrontSeatOption, true)
            changedSeatOptionStaus(mIvArryButton[7], mIvArryButton[6], miFrontSeatOption, !mbShowTwoRows)
            changedSeatOptionStaus(mvArryBlank[7], mvArryBlank[6], miFrontSeatOption, !mbShowTwoRows)
            return
        }
        LogUtils.e(TAG, "initViewAndRefresh(...) -> mPresenter == null！")
    }

    private fun inflaterViewByType(container: ViewGroup?, iViewType: Int) {
        when (iViewType) {
            1 -> {
                LogUtils.i(TAG, "inflaterViewByType(...) -> VIEW_TYPE_TWO_ROW！")
                mRootView = LayoutInflater.from(mContext).inflate(R.layout.view_full_air_all, container, false)
                miCurrentLayout = R.layout.view_full_air_all
                mbSeatNoWind = false
                mbShowFullView = false
                mbShowTwoRows = true
            }
            2 -> {
                LogUtils.i(TAG, "inflaterViewByType(...) -> VIEW_TYPE_TWO_TAB!")
                mRootView = LayoutInflater.from(mContext).inflate(R.layout.view_full_air_condition_control, container, false)
                miCurrentLayout = R.layout.view_full_air_condition_control
                mbShowFullView = true
            }
            else -> {
                LogUtils.i(TAG, "inflaterViewByType(...) -> default : VIEW_TYPE_ONE_ROW!")
                mRootView = LayoutInflater.from(mContext).inflate(R.layout.view_full_air_nowind, container, false)
                miCurrentLayout = R.layout.view_full_air_nowind
                mbSeatNoWind = true
                mbShowFullView = false
            }
        }
    }

    fun getView(): View? {
        return mRootView
    }

    private fun initView() {
        mDrawableHeatLeft = mContext.getResources().getDrawable(R.drawable.seat_heat_left_level)
        mDrawableHeatRight = mContext.getResources().getDrawable(R.drawable.seat_heat_right_level)
        mDrawableWindLeft = mContext.getResources().getDrawable(R.drawable.seat_wind_left_level)
        mDrawableWindRight = mContext.getResources().getDrawable(R.drawable.seat_wind_right_level)
        mIvArryButton[2] = mRootView!!.findViewById(R.id.air_cycle_mode) as ImageView
        mIvArryButton[2]!!.setOnClickListener(this)
        mIvArryButton[3] = mRootView!!.findViewById(R.id.air_ac) as ImageView
        mIvArryButton[3]!!.setOnClickListener(this)
        mIvArryButton[4] = mRootView!!.findViewById(R.id.air_purification) as ImageView
        mIvArryButton[4]!!.setOnClickListener(this)
        if (!mbShowFullView) {
            LogUtils.d(TAG, "initView() -> mbShowFullView = false!  Finding seat imageView!")
            mIvArryButton[1] = mRootView!!.findViewById(R.id.seat_heating_left) as ImageView
            mIvArryButton[7] = mRootView!!.findViewById(R.id.seat_heating_right) as ImageView
            mvArryBlank[1] = mRootView!!.findViewById(R.id.v_heating_left_blank)
            mvArryBlank[7] = mRootView!!.findViewById(R.id.v_heating_right_blank)
            mIvArryButton[1]!!.setOnTouchListener(mOnTouchListenerSeatControl)
            mIvArryButton[7]!!.setOnTouchListener(mOnTouchListenerSeatControl)
            mIvArryButton[0] = mRootView!!.findViewById(R.id.seat_wind_left) as ImageView
            mIvArryButton[6] = mRootView!!.findViewById(R.id.seat_wind_right) as ImageView
            mvArryBlank[0] = mRootView!!.findViewById(R.id.v_wind_left_blank)
            mvArryBlank[6] = mRootView!!.findViewById(R.id.v_wind_right_blank)
            mIvArryButton[0]!!.setOnTouchListener(mOnTouchListenerSeatControl)
            mIvArryButton[6]!!.setOnTouchListener(mOnTouchListenerSeatControl)
        }
        mTvAirConditionTemperInt = mRootView!!.findViewById(R.id.main_ac_temp_text) as TextView
        mTvAirConditionTemperPoint = mRootView!!.findViewById(R.id.main_ac_temp_point) as TextView
        mIvAddAirConditionTemper = mRootView!!.findViewById(R.id.main_ac_add_temp_btn) as ImageView
        mIvAddAirConditionTemper!!.setOnTouchListener(this)
        mIvReduceAirConditionTemper = mRootView!!.findViewById(R.id.main_ac_reduce_temp_btn) as ImageView
        mIvReduceAirConditionTemper!!.setOnTouchListener(this)
        mSbTemperSeekBar = mRootView!!.findViewById(R.id.seekbar_left) as SeekBar
        mSbTemperSeekBarProgressRunnable = SeekBarProgressRunnable(mSbTemperSeekBar!!)
        mSbTemperSeekBar!!.setOnSeekBarChangeListener(this)
        mTvAcWindLevel = mRootView!!.findViewById(R.id.main_ac_wind_text) as TextView
        mIvAddBlower = mRootView!!.findViewById(R.id.main_ac_wind_add_btn) as ImageView
        mIvAddBlower!!.setOnTouchListener(this)
        mIvReduceBlower = mRootView!!.findViewById(R.id.main_ac_wind_reduce_btn) as ImageView
        mIvReduceBlower!!.setOnTouchListener(this)
        mSbBlowerSeekBar = mRootView!!.findViewById(R.id.seekbar_right) as SeekBar
        mSbBlowerSeekBarProgressRunnable = SeekBarProgressRunnable(mSbBlowerSeekBar!!)
        mSbBlowerSeekBar!!.setOnSeekBarChangeListener(this)
        mIvBlowerFace = mRootView!!.findViewById(R.id.main_ac_wind_face) as ImageView
        mIvBlowerFace!!.setOnClickListener(this)
        mIvBlowerFoot = mRootView!!.findViewById(R.id.main_ac_wind_foot) as ImageView
        mIvBlowerFoot!!.setOnClickListener(this)
        mIvBlowerFaceAndFoot = mRootView!!.findViewById(R.id.main_ac_wind_face_foot) as ImageView
        mIvBlowerFaceAndFoot!!.setOnClickListener(this)
        mIvBlowerFootAndDefrost = mRootView!!.findViewById(R.id.main_ac_wind_icon_all) as ImageView
        mIvBlowerFootAndDefrost!!.setOnClickListener(this)
        mIvWindDefrost = mRootView!!.findViewById(R.id.iv_windDefrost) as ImageView
        mIvWindTopDirection = mRootView!!.findViewById(R.id.iv_windTop) as ImageView
        mIvWindMidDirection = mRootView!!.findViewById(R.id.iv_windMid) as ImageView
        mIvWindLowDirection = mRootView!!.findViewById(R.id.iv_windBelow) as ImageView
        mIvArryButton[5] = mRootView!!.findViewById(R.id.iv_wind_speed) as ImageView
        mIvArryButton[5]!!.setOnClickListener(this)
        if (LauncherUtils.isMultiVentCar()) {
            LogUtils.i(TAG, "initView() -> multi vent car, use main_ac_mutilvent_level!")
            mIvArryButton[5]!!.setImageResource(R.drawable.main_ac_mutilvent_level)
        }
        mvArryBlank[2] = mRootView!!.findViewById(R.id.v_air_cycle_mode_blank)
        mvArryBlank[3] = mRootView!!.findViewById(R.id.v_air_ac_blank)
        mvArryBlank[4] = mRootView!!.findViewById(R.id.v_air_purification_blank)
        mvArryBlank[5] = mRootView!!.findViewById(R.id.v_wind_speed_blank)
    }

    private fun initAvnTView() {
        LogUtils.d(TAG, "initAvnTView(...) +++")
        mBtnAir = mRootView!!.findViewById(R.id.btn_air_view1) as Button
        mBtnSeat = mRootView!!.findViewById(R.id.btn_seat_view2) as Button
        mRlAir = mRootView!!.findViewById(R.id.rl_air_view1) as RelativeLayout
        mRlSeat = mRootView!!.findViewById(R.id.rl_seat_view2) as RelativeLayout
        mBtnAir!!.setOnClickListener(this)
        mBtnSeat!!.setOnClickListener(this)
        mBtnAir!!.setSelected(true)
        mBtnFrontLeftSeat = mRootView!!.findViewById(R.id.btn_seat_front_left) as Button
        mBtnFrontRightSeat = mRootView!!.findViewById(R.id.btn_seat_front_right) as Button
        mBtnRearLeftSeat = mRootView!!.findViewById(R.id.btn_seat_rear_left) as Button
        mBtnRearRightSeat = mRootView!!.findViewById(R.id.btn_seat_rear_right) as Button
        mBtnFrontLeftSeat!!.setSelected(true)
        mBtnFrontLeftSeat!!.setOnClickListener(this)
        mBtnFrontRightSeat!!.setOnClickListener(this)
        mBtnRearLeftSeat!!.setOnClickListener(this)
        mBtnRearRightSeat!!.setOnClickListener(this)
        mLlFrontLeftSeat = mRootView!!.findViewById(R.id.ll_front_left_icon_view) as LinearLayout
        mLlFrontRightSeat = mRootView!!.findViewById(R.id.ll_front_right_icon_view) as LinearLayout
        mLlRearLeftSeat = mRootView!!.findViewById(R.id.ll_rear_left_icon_view) as LinearLayout
        mLlRearRightSeat = mRootView!!.findViewById(R.id.ll_rear_right_icon_view) as LinearLayout
        mBtnWindSeat0 = mRootView!!.findViewById(R.id.btn_seat0_wind) as Button
        mBtnHeatSeat0 = mRootView!!.findViewById(R.id.btn_seat0_heat) as Button
        mBtnWindSeat1 = mRootView!!.findViewById(R.id.btn_seat1_wind) as Button
        mBtnHeatSeat1 = mRootView!!.findViewById(R.id.btn_seat1_heat) as Button
        if (mBtnWindSeat0 == null) {
            LogUtils.e(TAG, "initAvnTView(...) -> mBtnWindSeat0 == null")
        }
        if (mOnTouchListenerSeatControl == null) {
            LogUtils.e(TAG, "initAvnTView(...) -> mOnTouchListenerSeatControl == null")
            mOnTouchListenerSeatControl = OnTouchListenerSeatControl()
        }
        mBtnWindSeat0!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnHeatSeat0!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnWindSeat1!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnHeatSeat1!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat1RearAccess = mRootView!!.findViewById(R.id.btn_seat1_rear_access) as Button
        mBtnSeat1Preset = mRootView!!.findViewById(R.id.btn_seat1_presets) as Button
        mBtnSeat2Preset = mRootView!!.findViewById(R.id.btn_seat2_presets) as Button
        mBtnSeat2Preset1 = mRootView!!.findViewById(R.id.btn_seat2_preset1) as Button
        mBtnSeat2Preset2 = mRootView!!.findViewById(R.id.btn_seat2_preset2) as Button
        mBtnSeat3Preset = mRootView!!.findViewById(R.id.btn_seat3_presets) as Button
        mBtnSeat3Preset1 = mRootView!!.findViewById(R.id.btn_seat3_preset1) as Button
        mBtnSeat3Preset2 = mRootView!!.findViewById(R.id.btn_seat3_preset2) as Button
        mBtnSeat1RearAccess!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat1Preset!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat2Preset!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat2Preset1!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat2Preset2!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat3Preset!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat3Preset1!!.setOnTouchListener(mOnTouchListenerSeatControl)
        mBtnSeat3Preset2!!.setOnTouchListener(mOnTouchListenerSeatControl)
        initBlankViewSeat(mRootView!!)
        mtvSeatName = mRootView!!.findViewById(R.id.tv_seat_name) as TextView
        mtvSeatDestription = mRootView!!.findViewById(R.id.tv_seat_description) as TextView
        mtvSeatDestription!!.text = mContext.getString(R.string.tv_f_passenger_description_long)
        mSeatPresets = mRootView!!.findViewById(R.id.seat_preset_main_area) as SeatPresets
        mivPosAngle = mRootView!!.findViewById(R.id.iv_position_angle) as ImageView
        mArrySeatState[0]!!.setDrawableAngle(R.drawable.center_seat_position_angle_level)
        mArrySeatState[0]!!.setBackRestAngle(80)
        mArrySeatState[1]!!.setDrawableAngle(R.drawable.center_seat_position_angle_level)
        mArrySeatState[1]!!.setBackRestAngle(80)
        mArrySeatState[2]!!.setDrawableAngle(R.drawable.center_seat_position_angle_level)
        mArrySeatState[2]!!.setBackRestAngle(70)
        mArrySeatState[3]!!.setDrawableAngle(R.drawable.center_seat_position_angle_level)
        mArrySeatState[3]!!.setBackRestAngle(70)
        if (mPresent != null) {
            onSwitchViewPage(mPresent.getCurrentViewType(), mPresent.getCurrentSeatIndex())
        } else {
            setSeatIconView(1)
        }
    }

    private fun initBlankViewSeat(rootView: View) {
        mvSeat0HeatBlank = rootView.findViewById(R.id.v_seat0_heat_blank)
        mvSeat0WindBlank = rootView.findViewById(R.id.v_seat0_wind_blank)
        mvSeat1HeatBlank = rootView.findViewById(R.id.v_seat1_heat_blank)
        mvSeat1WindBlank = rootView.findViewById(R.id.v_seat1_wind_blank)
        mvSeat1PreSetBlank = rootView.findViewById(R.id.v_seat1_presets_blank)
        mvSeat1RearAccessBlank = rootView.findViewById(R.id.v_seat1_rear_access_blank)
        mvSeat2PreSetBlank = rootView.findViewById(R.id.v_seat2_presets_blank)
        mvSeat2PreSet1Blank = rootView.findViewById(R.id.v_seat2_presets1_blank)
        mvSeat2PreSet2Blank = rootView.findViewById(R.id.v_seat2_presets2_blank)
        mvSeat3PreSetBlank = rootView.findViewById(R.id.v_seat3_presets_blank)
        mvSeat3PreSet1Blank = rootView.findViewById(R.id.v_seat3_presets1_blank)
        mvSeat3PreSet2Blank = rootView.findViewById(R.id.v_seat3_presets2_blank)
    }

    private fun initParams() {
        mCompactViewParams = WindowManager.LayoutParams()
        mCompactViewParams!!.format = -3
        mCompactViewParams!!.width = -1
        mCompactViewParams!!.height = 640
        mCompactViewParams!!.type = 2002
        mCompactViewParams!!.gravity = 80
    }

    override fun updateDriverSeatHeatStatus(level: Int) {
        LogUtils.d(TAG, "updateDriverSeatHeatStatus(...) -> level:$level")
        if (mIvArryButton[1] == null) {
            LogUtils.w(TAG, "updateDriverSeatHeatStatus(...) -> mIvArryButton[VIEW_LEFT_HEAT] == null！")
            return
        }
        if (38144 == level || 38145 == level || 38146 == level || 38147 == level || 2 == level || level == 0) {
        }
    }

    override fun updateFrontPassengerSeatHeatStatus(level: Int) {
        LogUtils.d(TAG, "updateFrontPassengerSeatHeatStatus(...) -> level:$level")
        if (mIvArryButton[7] == null) {
            LogUtils.w(TAG, "updateFrontPassengerSeatHeatStatus(...) -> mIvArryButton[VIEW_RIGHT_HEAT] == null！")
            return
        }
        if (38144 == level || 38145 == level || 38146 == level || 38147 == level || 2 == level || level == 0) {
        }
    }

    override fun updateAirRecycleStatus(status: Int) {
        when (status) {
            0 -> setViewAndBlankState(2, 10)
            1 -> setViewAndBlankState(2, 12)
            2 -> setViewAndBlankState(2, 11)
        }
    }

    override fun updateAirConditionStatus(isOn: Boolean) {
        LogUtils.i(TAG, "updateAirConditionStatus -> airConditionStatus: $isOn")
        if (isOn) {
            setViewAndBlankState(3, 12)
        } else {
            setViewAndBlankState(3, 11)
        }
    }

    override fun updateAirCleanStatus(status: Int) {
        if (mIvArryButton[4] == null) {
            LogUtils.w(TAG, "updateAirCleanStatus -> mIvArryButton[VIEW_AIR_CLEAN] == null! status:$status")
            return
        }
        LogUtils.i(TAG, "updateAirCleanStatus -> status:$status")
        var iViewType = 100
        when (status) {
            -1 -> iViewType = 10
            0 -> {
                setViewAndBlankState(4, 11)
                iViewType = 17
            }
            1 -> {
                setViewAndBlankState(4, 13)
                iViewType = 17
            }
            2 -> {
                setViewAndBlankState(4, 12)
                iViewType = 17
            }
        }
        if (iViewType != 100) {
            setViewAndBlankState(4, iViewType)
        } else {
            LogUtils.d(TAG, "updateAirCleanStatus -> VIEW_INVALID!")
        }
    }

    override fun updateWindModeStatus(mode: Int) {
        LogUtils.i(TAG, "updateWindModeStatus( -> mode:$mode")
        mIvBlowerFace!!.setBackgroundResource(R.drawable.main_ac_wind_face_normal)
        mIvBlowerFaceAndFoot!!.setBackgroundResource(R.drawable.main_ac_wind_face_foot_normal)
        mIvBlowerFoot!!.setBackgroundResource(R.drawable.main_ac_wind_foot_normal)
        mIvBlowerFootAndDefrost!!.setBackgroundResource(R.drawable.main_ac_open_all_normal)
        mIvWindDefrost!!.visibility = View.INVISIBLE
        mIvWindTopDirection!!.setImageResource(R.color.transparent)
        mIvWindMidDirection!!.setImageResource(R.color.transparent)
        mIvWindLowDirection!!.setImageResource(R.color.transparent)
        if (36865 == mode) {
            mIvBlowerFace!!.setBackgroundResource(R.drawable.main_ac_wind_face_open)
            mIvWindMidDirection!!.setImageResource(R.drawable.wind_body)
            return
        }
        if (36866 == mode) {
            mIvBlowerFaceAndFoot!!.setBackgroundResource(R.drawable.main_ac_wind_face_foot_open)
            mIvWindMidDirection!!.setImageResource(R.drawable.wind_body)
            mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
        } else if (36867 == mode) {
            mIvBlowerFoot!!.setBackgroundResource(R.drawable.main_ac_wind_foot_open)
            mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
        } else {
            if (36868 == mode) {
                mIvBlowerFootAndDefrost!!.setBackgroundResource(R.drawable.main_ac_open_all_open)
                mIvWindTopDirection!!.setImageResource(R.drawable.wind_face)
                mIvWindLowDirection!!.setImageResource(R.drawable.wind_foot)
                mIvWindDefrost!!.visibility = View.VISIBLE
                return
            }
            if (36869 == mode) {
                mIvWindTopDirection!!.setImageResource(R.drawable.wind_face)
                mIvWindDefrost!!.visibility = View.VISIBLE
            }
        }
    }

    override fun updateWindSpeedLevelStatus(level: Int) {
        var level = level
        var bForceUpdate = false
        if (level <= 0) {
            LogUtils.d(TAG, "updateWindSpeedLevelStatus -> AirCondition off! mWindProgressIntent = -1!")
            mWindProgressIntent = -1
            level = 0
            mbDelayUpdateWindView = false
            bForceUpdate = true
        } else {
            LogUtils.i(TAG, "updateWindSpeedLevelStatus -> mWindProgressIntent: $mWindProgressIntent, level: $level")
        }
        if (level == mWindProgressIntent) {
            mWindProgressIntent = -1
        } else if (mWindProgressIntent >= 0) {
            LogUtils.e(TAG, "updateWindSpeedLevelStatus, blocked")
            return
        }
        if (bForceUpdate || mWindSpeedLevel != level) {
            mWindSpeedLevel = level
            if (mHandler != null) {
                mHandler!!.removeCallbacks(mRunnableDelayRestoreWindLevel)
                mHandler!!.removeCallbacks(mRunnableDelayRefreshWind)
                if (mbDelayUpdateWindView) {
                    LogUtils.d(TAG, "updateWindSpeedLevelStatus() -> postDelayed!")
                    mHandler!!.postDelayed(mRunnableDelayRefreshWind, 200L)
                } else {
                    mRunnableDelayRefreshWind!!.run()
                }
            }
        }
    }

    fun updateWindSpeedLevelStatus(level: Int, forceUpdate: Boolean) {
        if (!forceUpdate && mSeekBarLock) {
            LogUtils.e(TAG, "update wind speed level status fail, because the status is locked")
            return
        }
        miWindSpeedLevel = level
        mSbBlowerSeekBar!!.setProgress(level)
        mTvAcWindLevel!!.text = level.toString()
    }

    override fun updateAirConditionTemperatureC(temperCurrent: Double) {
        var bForceUpdate = false
        if (temperCurrent > 0.0) {
            var progress = ((temperCurrent - 16.5) * 2.0).toInt()
            if (progress > 22) {
                progress = 22
            } else if (progress < 0) {
                progress = 0
            }
            LogUtils.i(TAG, "updateAirConditionTemperatureC: mTemperatureProgressIntent: $mTemperatureProgressIntent, currentProgress: $progress, temperCurrent: $temperCurrent, mTemperatureC: $mTemperatureC")
            if (progress == mTemperatureProgressIntent) {
                mTemperatureProgressIntent = -1
            } else if (mTemperatureProgressIntent >= 0) {
                LogUtils.e(TAG, "updateAirConditionTemperatureC: blocked")
                return
            }
        } else {
            mTemperatureProgressIntent = -1
            mbDelayUpdateTempView = false
            bForceUpdate = true
            LogUtils.d(TAG, "updateAirConditionTemperatureC -> AirCondition off! mTemperatureProgressIntent = -1!")
        }
        if (bForceUpdate || mTemperatureC != temperCurrent) {
            mTemperatureC = temperCurrent
            if (mHandler != null) {
                mHandler!!.removeCallbacks(mRunnableDelayRestoreTemperature)
                mHandler!!.removeCallbacks(mRunnableDelayRefreshTemperature)
                if (mbDelayUpdateTempView) {
                    LogUtils.d(TAG, "updateAirConditionTemperatureC() -> postDelayed!")
                    mHandler!!.postDelayed(mRunnableDelayRefreshTemperature, 200L)
                    return
                }
                mRunnableDelayRefreshTemperature!!.run()
                return
            }
            return
        }
        LogUtils.d(TAG, "updateAirConditionTemperatureC() -> mTemperatureC == temperCurrent!")
    }

    fun updateAirConditionTemperatureC(temper: Double, forceUpdate: Boolean) {
        if (!forceUpdate && mSeekBarLock) {
            LogUtils.e(TAG, "update air condition temperature fail, because the status is locked")
            return
        }
        mTemperIsOff = false
        mSbTemperSeekBar!!.setProgress(((temper - 16.5) * 2.0).toInt())
        LogUtils.d(TAG, "updateAirConditionTemperatureC(temper,forceUpdate) -> iSetProgerss：" + (if (mSbTemperSeekBar != null) Integer.valueOf(mSbTemperSeekBar!!.getProgress()) else "NULL"))
        if (temper < 0.0) {
            mTemperIsOff = true
            mTvAirConditionTemperInt!!.setText(R.string.off)
            mTvAirConditionTemperPoint!!.visibility = View.GONE
        } else if (temper < 17.0) {
            mTvAirConditionTemperInt!!.setText(R.string.low)
            mTvAirConditionTemperPoint!!.visibility = View.GONE
        } else if (temper > 27.0) {
            mTvAirConditionTemperInt!!.setText(R.string.hi)
            mTvAirConditionTemperPoint!!.visibility = View.GONE
        } else {
            mTvAirConditionTemperInt!!.text = temper.toInt().toString()
            mTvAirConditionTemperPoint!!.visibility = View.VISIBLE
            mTvAirConditionTemperPoint!!.text = NumberUtils.cutDoubleNumber(temper).substring(2)
        }
    }

    override fun updateAirPollutionStatus(city: String, pmNum: Int) {}

    override fun updateAirQualityCondition(status: Int) {}

    override fun showAirQualityWarning(tipsTitle: String, tips: String) {}

    override fun updateViewOnIgnStatusChange(isOn: Boolean) {
        LogUtils.d(TAG, "updateViewOnIgnStatusChange():$isOn")
        mbIgnStauts = isOn
        mSbTemperSeekBar!!.setEnabled(isOn)
        mSbBlowerSeekBar!!.setEnabled(isOn)
        mIvAddAirConditionTemper!!.setEnabled(isOn)
        mIvReduceAirConditionTemper!!.setEnabled(isOn)
        mIvAddBlower!!.setEnabled(isOn)
        mIvReduceBlower!!.setEnabled(isOn)
        try {
            mIvArryButton[2]!!.setEnabled(isOn)
            mIvArryButton[3]!!.setEnabled(isOn)
            mIvArryButton[4]!!.setEnabled(isOn)
            mIvArryButton[5]!!.setEnabled(isOn)
            mIvBlowerFace!!.setEnabled(isOn)
            mIvBlowerFoot!!.setEnabled(isOn)
            mIvBlowerFaceAndFoot!!.setEnabled(isOn)
            mIvBlowerFootAndDefrost!!.setEnabled(isOn)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        if (isOn) {
            mTvAirConditionTemperInt!!.setTextColor(-1)
            mTvAirConditionTemperPoint!!.setTextColor(-1)
            mTvAcWindLevel!!.setTextColor(-1)
            setViewNormal(mIvReduceBlower, true)
            setViewNormal(mIvAddBlower, true)
            setViewNormal(mIvAddAirConditionTemper, true)
            setViewNormal(mIvReduceAirConditionTemper, true)
            return
        }
        mbViewInitFinish = false
        setViewAndBlankState(1, 10)
        setViewAndBlankState(7, 10)
        setViewAndBlankState(0, 10)
        setViewAndBlankState(6, 10)
        setViewAndBlankState(2, 10)
        setViewAndBlankState(3, 10)
        setViewAndBlankState(4, 10)
        setViewAndBlankState(5, 10)
        mIvBlowerFace!!.setBackgroundResource(R.drawable.main_ac_wind_face_normal)
        mIvBlowerFaceAndFoot!!.setBackgroundResource(R.drawable.main_ac_wind_face_foot_normal)
        mIvBlowerFoot!!.setBackgroundResource(R.drawable.main_ac_wind_foot_normal)
        mIvBlowerFootAndDefrost!!.setBackgroundResource(R.drawable.main_ac_open_all_normal)
        mIvWindDefrost!!.visibility = View.INVISIBLE
        mIvWindTopDirection!!.setImageResource(R.color.transparent)
        mIvWindMidDirection!!.setImageResource(R.color.transparent)
        mIvWindLowDirection!!.setImageResource(R.color.transparent)
        mTvAirConditionTemperInt!!.setTextColor(-7829368)
        mTvAirConditionTemperPoint!!.setTextColor(-7829368)
        mTvAcWindLevel!!.setTextColor(-7829368)
        setViewNormal(mIvReduceBlower, false)
        setViewNormal(mIvAddBlower, false)
        setViewNormal(mIvAddAirConditionTemper, false)
        setViewNormal(mIvReduceAirConditionTemper, false)
        AppState.getHandler()!!.removeCallbacks(mSbTemperSeekBarProgressRunnable!!)
        AppState.getHandler()!!.removeCallbacks(mSbBlowerSeekBarProgressRunnable!!)
    }

    override fun updateViewOnAccStatusChange(isOff: Boolean) {}

    override fun onFrontPassengerHasAPSU(bHas: Boolean) {
        LogUtils.i(TAG, "onFrontPassengerHasAPSU -> bHas:$bHas")
        mbyFrontPreset = if (bHas) 1.toByte() else 0.toByte()
        if (mBtnSeat1Preset == null || mBtnSeat1RearAccess == null || mvSeat1PreSetBlank == null || mvSeat1RearAccessBlank == null) {
            LogUtils.w(TAG, "onRearLeftPassengerHasRLPSU() -> mBtnSeat1Preset == null || mBtnSeat1RearAccess == null || mvSeat1PreSetBlank == null || mvSeat1RearAccessBlank == null!")
            return
        }
        mBtnSeat1Preset!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mBtnSeat1RearAccess!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mvSeat1PreSetBlank!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mvSeat1RearAccessBlank!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
    }

    override fun onFrontPassengerPresetRunning() {
        LogUtils.i(TAG, "onFrontPassengerPresetRunning -> mbFrontPassengerSeated:$mbFrontPassengerSeated")
        mArrySeatState[1]!!.setBackRestAngle(80)
        mArrySeatState[1]!!.setHighlight(true)
        if (preSeat == 1) {
            setFrontPassengerState(mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onFrontPassengerWalkInRunning() {
        LogUtils.i(TAG, "onFrontPassengerWalkInRunning -> mbFrontPassengerSeated:$mbFrontPassengerSeated")
        mArrySeatState[1]!!.setBackRestAngle(100)
        mArrySeatState[1]!!.setHighlight(true)
        if (preSeat == 1) {
            setFrontPassengerState(mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onFrontPassengerPresetStopping() {
        if (mBtnSeat1Preset == null || mBtnSeat1RearAccess == null) {
            LogUtils.w(TAG, "onFrontPassengerPresetStopping() -> mBtnSeat1Preset == null || mBtnSeat1RearAccess == null!")
            return
        }
        mArrySeatState[1]!!.setBackRestAngle(80)
        mArrySeatState[1]!!.setHighlight(false)
        if (preSeat == 1) {
            setFrontPassengerState(mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onFrontPassengerSeated(bSeated: Boolean) {
        mbFrontPassengerSeated = bSeated
        frontPassengerSeatKeyEnable()
    }

    override fun onRearLeftPassengerHasRLPSU(bHas: Boolean) {
        LogUtils.i(TAG, "onRearLeftPassengerHasRLPSU -> bHas:$bHas")
        mbyRearLeftPreset = if (bHas) 1.toByte() else 0.toByte()
        if (mBtnSeat2Preset == null || mBtnSeat2Preset1 == null || mBtnSeat2Preset2 == null) {
            LogUtils.w(TAG, "onRearLeftPassengerHasRLPSU() -> mBtnSeat2Preset == null || mBtnSeat2Preset1 == null || mBtnSeat2Preset2 == null!")
            return
        }
        mBtnSeat2Preset!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mBtnSeat2Preset1!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mBtnSeat2Preset2!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
    }

    override fun onRearLeftPassengerPresetRunning() {
        if (mBtnSeat2Preset != null) {
            mBtnSeat2Preset!!.setSelected(true)
        }
        if (mBtnSeat2Preset1 != null) {
            mBtnSeat2Preset1!!.setSelected(false)
        }
        if (mBtnSeat2Preset2 != null) {
            mBtnSeat2Preset2!!.setSelected(false)
        }
        mArrySeatState[2]!!.setBackRestAngle(70)
        mArrySeatState[2]!!.setHighlight(true)
        if (preSeat == 2) {
            setRearPassengerState(false, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
    }

    override fun onRearLeftPassengerPreset1Running() {
        if (mBtnSeat2Preset != null) {
            mBtnSeat2Preset!!.setSelected(false)
        }
        if (mBtnSeat2Preset1 != null) {
            mBtnSeat2Preset1!!.setSelected(true)
        }
        if (mBtnSeat2Preset2 != null) {
            mBtnSeat2Preset2!!.setSelected(false)
        }
        mArrySeatState[2]!!.setBackRestAngle(50)
        mArrySeatState[2]!!.setHighlight(true)
        if (preSeat == 2) {
            setRearPassengerState(false, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
    }

    override fun onRearLeftPassengerPreset2Running() {
        if (mBtnSeat2Preset != null) {
            mBtnSeat2Preset!!.setSelected(false)
        }
        if (mBtnSeat2Preset1 != null) {
            mBtnSeat2Preset1!!.setSelected(false)
        }
        if (mBtnSeat2Preset2 != null) {
            mBtnSeat2Preset2!!.setSelected(true)
        }
        mArrySeatState[2]!!.setBackRestAngle(40)
        mArrySeatState[2]!!.setHighlight(true)
        if (preSeat == 2) {
            setRearPassengerState(false, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
    }

    override fun onRearLeftPassengerPresetStopping() {
        if (mBtnSeat2Preset == null || mBtnSeat2Preset1 == null || mBtnSeat2Preset2 == null) {
            LogUtils.w(TAG, "onRearLeftPassengerHasRLPSU() -> mBtnSeat2Preset == null || mBtnSeat2Preset1 == null || mBtnSeat2Preset2 == null!")
            return
        }
        mBtnSeat2Preset!!.setSelected(false)
        mBtnSeat2Preset1!!.setSelected(false)
        mBtnSeat2Preset2!!.setSelected(false)
        mArrySeatState[2]!!.setBackRestAngle(70)
        mArrySeatState[2]!!.setHighlight(false)
        if (preSeat == 2) {
            setRearPassengerState(false, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
    }

    override fun onRearLeftSeatStatusChange(options: Byte, status: Byte) {
        LogUtils.i(TAG, "onRearLeftSeatStatusChange -> options:" + options.toInt() + ",status:" + status.toInt())
        when (options.toInt()) {
            1, 2, 3, 4, 5, 6 -> mArrySeatState[2]!!.setHeatVentLevel(status.toInt())
            else -> mArrySeatState[2]!!.setHeatVentLevel(2)
        }
        if (preSeat == 2) {
            setRearPassengerState(false, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        } else {
            LogUtils.d(TAG, "onRearLeftSeatStatusChange -> preSeat == $preSeat")
        }
    }

    override fun onRearRightPassengerHasRLPSU(bHas: Boolean) {
        LogUtils.i(TAG, "onRearRightPassengerHasRLPSU -> bHas:$bHas")
        mbyRearRightPreset = if (bHas) 1.toByte() else 0.toByte()
        if (mBtnSeat3Preset == null || mBtnSeat3Preset1 == null || mBtnSeat3Preset2 == null) {
            LogUtils.w(TAG, "onRearRightPassengerHasRLPSU() -> mBtnSeat3Preset == null || mBtnSeat3Preset1 == null || mBtnSeat3Preset2 == null!")
            return
        }
        mBtnSeat3Preset!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mBtnSeat3Preset1!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
        mBtnSeat3Preset2!!.setVisibility(if (bHas) View.VISIBLE else View.GONE)
    }

    override fun onRearRightPassengerPresetRunning() {
        if (mBtnSeat3Preset != null) {
            mBtnSeat3Preset!!.setSelected(true)
        }
        if (mBtnSeat3Preset1 != null) {
            mBtnSeat3Preset1!!.setSelected(false)
        }
        if (mBtnSeat3Preset2 != null) {
            mBtnSeat3Preset2!!.setSelected(false)
        }
        mArrySeatState[3]!!.setBackRestAngle(70)
        mArrySeatState[3]!!.setHighlight(true)
        if (preSeat == 3) {
            setRearPassengerState(true, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onRearRightPassengerPreset1Running() {
        if (mBtnSeat3Preset != null) {
            mBtnSeat3Preset!!.setSelected(false)
        }
        if (mBtnSeat3Preset1 != null) {
            mBtnSeat3Preset1!!.setSelected(true)
        }
        if (mBtnSeat3Preset2 != null) {
            mBtnSeat3Preset2!!.setSelected(false)
        }
        mArrySeatState[3]!!.setBackRestAngle(50)
        mArrySeatState[3]!!.setHighlight(true)
        if (preSeat == 3) {
            setRearPassengerState(true, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onRearRightPassengerPreset2Running() {
        if (mBtnSeat3Preset != null) {
            mBtnSeat3Preset!!.setSelected(false)
        }
        if (mBtnSeat3Preset1 != null) {
            mBtnSeat3Preset1!!.setSelected(false)
        }
        if (mBtnSeat3Preset2 != null) {
            mBtnSeat3Preset2!!.setSelected(true)
        }
        mArrySeatState[3]!!.setBackRestAngle(40)
        mArrySeatState[3]!!.setHighlight(true)
        if (preSeat == 3) {
            setRearPassengerState(true, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onRearRightPassengerPresetStopping() {
        if (mBtnSeat3Preset == null || mBtnSeat3Preset1 == null || mBtnSeat3Preset2 == null) {
            LogUtils.w(TAG, "onRearRightPassengerPresetStopping() -> mBtnSeat3Preset == null || mBtnSeat3Preset1 == null || mBtnSeat3Preset2 == null!")
            return
        }
        mBtnSeat3Preset!!.setSelected(false)
        mBtnSeat3Preset1!!.setSelected(false)
        mBtnSeat3Preset2!!.setSelected(false)
        mArrySeatState[3]!!.setBackRestAngle(70)
        mArrySeatState[3]!!.setHighlight(false)
        if (preSeat == 3) {
            setRearPassengerState(true, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        }
        frontPassengerSeatKeyEnable()
    }

    override fun onRearRightPassengerSeated(bSeated: Boolean) {
        LogUtils.i(TAG, "onRearRightPassengerSeated -> bSeated:$bSeated")
        mbRearRightPassengerSeated = bSeated
    }

    override fun onRearRightSeatStatusChange(options: Byte, status: Byte) {
        LogUtils.d(TAG, "onRearRightSeatStatusChange -> options:" + options.toInt() + ",status:" + status.toInt())
        when (options.toInt()) {
            1, 2, 3, 4, 5, 6 -> mArrySeatState[3]!!.setHeatVentLevel(status.toInt())
            else -> mArrySeatState[3]!!.setHeatVentLevel(2)
        }
        if (preSeat == 3) {
            setRearPassengerState(true, mArrySeatState[preSeat]!!.getBackRestAngle(), mArrySeatState[preSeat]!!.getBaffleAngle(), mArrySeatState[preSeat]!!.getHeatVentLevel(), mArrySeatState[preSeat]!!.getHighlight())
        } else {
            LogUtils.d(TAG, "onRearRightSeatStatusChange -> preSeat == $preSeat")
        }
    }

    override fun onBlowerOptionChange(option: Int) {
        LogUtil.i(TAG, "onBlowerOptionChange -> option:$option")
        if (LauncherUtils.isMultiVentCar()) {
            return
        }
        if (option == 1) {
            setViewAndBlankState(5, 17)
        } else {
            setViewAndBlankState(5, 15)
        }
    }

    override fun onRearBlowerLevelChange(level: Byte) {
        if (LauncherUtils.isMultiVentCar()) {
            return
        }
        if (mIvArryButton[5] == null || mIvArryButton[5]!!.getDrawable() == null) {
            LogUtils.w(TAG, "onRearBlowerLevelChange -> mIvArryButton[VIEW_REAR_WIND] == null!")
            return
        }
        miWindSpeed = level.toInt() and 255
        LogUtils.i(TAG, "onRearBlowerLevelChange -> MSG_UPDATE_WIND_SPEED miWindSpeed:$miWindSpeed")
        if (mIvArryButton[5] != null) {
            if (miWindSpeed <= 0) {
                if (mIvArryButton[5] != null && mIvArryButton[5]!!.getDrawable()!!.getLevel() != 11) {
                    setViewAndBlankState(5, 11)
                    return
                }
                return
            }
            if (mIvArryButton[5] != null && mIvArryButton[5]!!.getDrawable()!!.getLevel() != 12) {
                setViewAndBlankState(5, 12)
                return
            }
            return
        }
        LogUtils.e(TAG, "onRearBlowerLevelChange -> mIvArryButton[VIEW_REAR_WIND] == null!")
    }

    override fun onMultiVentStatusChange(bIsOpen: Boolean) {
        if (!LauncherUtils.isMultiVentCar()) {
            return
        }
        LogUtils.i(TAG, "onMultiVentStatusChange(...) -> bIsOpen:$bIsOpen")
        mbMultiVentStatus = bIsOpen
        AirUtils.setImageViewState(mIvArryButton[5], if (bIsOpen) AirUtils.VIEW_SHOW_OPEN else AirUtils.VIEW_SHOW_NOMAL)
    }

    override fun onHTPControlOption(byOption: Byte) {
        if (!LauncherUtils.isMultiVentCar()) {
            return
        }
        LogUtils.i(TAG, "onHTPControlOption(...) -> byOption:" + byOption.toInt())
        AirUtils.setImageViewState(mIvArryButton[5], if (byOption.toInt() and 0x4 == 0x4) AirUtils.VIEW_VISIBLE else AirUtils.VIEW_GONE)
    }

    override fun onDriverSeatStatusChange(options: Byte, status: Byte) {
        LogUtils.i(TAG, "onDriverSeatStatusChange -> Driver side options:" + options.toInt() + ",status:" + status.toInt())
        changedSeatOptionStaus(mBtnHeatSeat0, mBtnWindSeat0, options.toInt(), true)
        changedSeatOptionStaus(mvSeat0HeatBlank, mvSeat0WindBlank, options.toInt(), true)
        changedBtnSeatLevelStaus(mBtnHeatSeat0, mBtnWindSeat0, mDrawableHeatLeft, mDrawableWindLeft, status.toInt())
        changedSeatOptionStaus(mIvArryButton[1], mIvArryButton[0], options.toInt(), !mbShowTwoRows)
        changedSeatOptionStaus(mvArryBlank[1], mvArryBlank[0], options.toInt(), !mbShowTwoRows)
        changedIvSeatLevelStaus(mIvArryButton[1], mIvArryButton[0], status.toInt())
        when (options.toInt()) {
            1, 2, 3, 4, 5, 6 -> mArrySeatState[0]!!.setHeatVentLevel(status.toInt())
            else -> mArrySeatState[0]!!.setHeatVentLevel(2)
        }
        if (preSeat == 0) {
            setDriverSeatState(mArrySeatState[preSeat]!!.getHeatVentLevel())
        } else {
            LogUtils.d(TAG, "onDriverSeatStatusChange -> preSeat == $preSeat")
        }
    }

    override fun onRightSeatStatusChange(options: Byte, status: Byte) {
        LogUtils.i(TAG, "onRightSeatStatusChange -> Passenger side options:" + options.toInt() + ",status:" + status.toInt())
        changedSeatOptionStaus(mBtnHeatSeat1, mBtnWindSeat1, options.toInt(), true)
        changedSeatOptionStaus(mvSeat1HeatBlank, mvSeat1WindBlank, options.toInt(), true)
        changedBtnSeatLevelStaus(mBtnHeatSeat1, mBtnWindSeat1, mDrawableHeatRight, mDrawableWindRight, status.toInt())
        changedSeatOptionStaus(mIvArryButton[7], mIvArryButton[6], options.toInt(), !mbShowTwoRows)
        changedSeatOptionStaus(mvArryBlank[7], mvArryBlank[6], options.toInt(), !mbShowTwoRows)
        changedIvSeatLevelStaus(mIvArryButton[7], mIvArryButton[6], status.toInt())
        when (options.toInt()) {
            1, 2, 3, 4, 5, 6 -> mArrySeatState[1]!!.setHeatVentLevel(status.toInt())
            else -> mArrySeatState[1]!!.setHeatVentLevel(2)
        }
        if (preSeat == 1) {
            setFrontPassengerState(mArrySeatState[preSeat]!!.getBackRestAngle(), status.toInt(), mArrySeatState[preSeat]!!.getHighlight())
        } else {
            LogUtils.d(TAG, "onRightSeatStatusChange -> preSeat == $preSeat")
        }
    }

    override fun onSwitchViewPage(iViewType: Int, iIndex: Int): Boolean {
        if (ViewType.FullView != mViewType) {
            LogUtils.w(TAG, "onSwitchViewPage -> mViewType != ViewType.FullView!")
            return true
        }
        if (mRlSeat == null || mRlAir == null || mBtnAir == null || mBtnSeat == null) {
            LogUtils.w(TAG, "onSwitchViewPage -> mRlSeat == null || mRlAir == null || mBtnAir == null || mBtnSeat == null!")
            return true
        }
        LogUtils.i(TAG, "onSwitchViewPage -> iViewType:$iViewType,iIndex:$iIndex")
        if (iViewType != IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL) {
            return false
        }
        var bChanged = false
        if (iIndex == IAirConditionPresenter.VIEW_INDEX_LEFT_SEAT_PAGE) {
            miDefaultSeatPage = 0
            bChanged = true
        } else if (iIndex == IAirConditionPresenter.VIEW_INDEX_RIGHT_SEAT_PAGE) {
            miDefaultSeatPage = 1
            bChanged = true
        } else if (iIndex == IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE) {
            miDefaultSeatPage = 2
            bChanged = true
        } else if (iIndex == IAirConditionPresenter.VIEW_INDEX_SEAT_RR_SEAT_PAGE) {
            miDefaultSeatPage = 3
            bChanged = true
        } else if (iIndex == IAirConditionPresenter.VIEW_INDEX_SEAT_DEFAULT_PAGE) {
            bChanged = true
        }
        if (bChanged) {
            setSeatIconView(miDefaultSeatPage)
            setTextViewTextSize(mBtnAir, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_normal_textSize).toInt())
            setTextViewTextSize(mBtnSeat, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_selected_textSize).toInt())
            mRlSeat!!.visibility = View.VISIBLE
            mRlAir!!.visibility = View.GONE
            mBtnAir!!.setSelected(false)
            mBtnSeat!!.setSelected(true)
            return true
        }
        setTextViewTextSize(mBtnAir, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_selected_textSize).toInt())
        setTextViewTextSize(mBtnSeat, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_normal_textSize).toInt())
        mRlSeat!!.visibility = View.GONE
        mRlAir!!.visibility = View.VISIBLE
        mBtnAir!!.setSelected(true)
        mBtnSeat!!.setSelected(false)
        return true
    }

    override fun setViewShowing(bShowing: Boolean) {
        LogUtils.i(TAG, "setViewShowing($bShowing) -> mbAirBarShowing:$mbAirBarShowing")
        mbIsViewShowing = bShowing
        if (mbIsViewShowing && !mbAirBarShowing && mllWindMode != null && mllWindMode!!.visibility != View.VISIBLE) {
            mllWindMode!!.visibility = View.VISIBLE
        }
        if (!bShowing) {
            startDelayAction(false)
        }
    }

    override fun isViewShowing(): Boolean {
        return mbIsViewShowing
    }

    override fun onDestroyView() {
        AppState.app.unregisterAirBarStatusListener(mAirBarStatusListener)
    }

    override fun onCameraView(bShowing: Boolean) {
        LogUtils.d(TAG, "onAirBarStatusListener() -> bShowing:$bShowing,mbIsViewShowing:$mbIsViewShowing")
        if (LauncherUtils.isAvcDevice() && !bShowing && !mbAirBarShowing && mbIsViewShowing && mllWindMode != null && mllWindMode!!.visibility != View.VISIBLE) {
            mllWindMode!!.visibility = View.VISIBLE
            LogUtils.i(TAG, "onCameraView -> Set wind mode view Visible!")
        }
    }

    override fun onReversing(bReversing: Boolean) {}

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        v.onTouchEvent(event)
        when (v.getId()) {
            R.id.main_ac_add_temp_btn -> {
                if (!mIvAddAirConditionTemper!!.isHovered()) {
                    return handleSeekBarButtonTouchEvent(v, true, event, mSbTemperSeekBarProgressRunnable!!)
                }
                mIvAddAirConditionTemper!!.setSelected(false)
                AppState.getHandler()!!.removeCallbacks(mSbTemperSeekBarProgressRunnable!!)
            }
            R.id.main_ac_reduce_temp_btn -> {
                if (!mIvReduceAirConditionTemper!!.isHovered()) {
                    return handleSeekBarButtonTouchEvent(v, false, event, mSbTemperSeekBarProgressRunnable!!)
                }
                mIvReduceAirConditionTemper!!.setSelected(false)
                AppState.getHandler()!!.removeCallbacks(mSbTemperSeekBarProgressRunnable!!)
            }
            R.id.main_ac_wind_add_btn -> {
                if (!mIvAddBlower!!.isHovered()) {
                    return handleSeekBarButtonTouchEvent(v, true, event, mSbBlowerSeekBarProgressRunnable!!)
                }
                mIvAddBlower!!.setSelected(false)
                AppState.getHandler()!!.removeCallbacks(mSbBlowerSeekBarProgressRunnable!!)
            }
            R.id.main_ac_wind_reduce_btn -> {
                if (!mIvReduceBlower!!.isHovered()) {
                    return handleSeekBarButtonTouchEvent(v, false, event, mSbBlowerSeekBarProgressRunnable!!)
                }
                mIvReduceBlower!!.setSelected(false)
                AppState.getHandler()!!.removeCallbacks(mSbBlowerSeekBarProgressRunnable!!)
            }
        }
        if (!mbClickEvent) {
            return true
        }
        if (event.getAction() != 1 && event.getAction() != 3 && event.getAction() != 4) {
            return true
        }
        mbClickEvent = false
        if (mRunnableCurrent != null) {
            LogUtils.i(TAG, "onTouch() -> onStopTrackingTouch!")
            AppState.getHandler()!!.removeCallbacks(mRunnableCurrent!!)
            onStopTrackingTouch(mRunnableCurrent!!.getSeekBar())
            return true
        }
        LogUtils.w(TAG, "onTouch() -> mRunnableCurrent == null!")
        return true
    }

    override fun onClick(v: View) {
        when (v.getId()) {
            R.id.seat_wind_left, R.id.btn_seat0_wind -> mPresent.driverSeatCoolerControlBeep(false)
            R.id.seat_heating_left, R.id.btn_seat0_heat -> mPresenter.onViewClickDriverSeatHeatBeep(false)
            R.id.air_cycle_mode -> mPresenter.onViewClickAirRecycle()
            R.id.air_ac -> mPresenter.onViewClickAirCondition()
            R.id.air_purification -> mPresenter.onViewClickAirClean()
            R.id.iv_wind_speed -> {
                if (LauncherUtils.isMultiVentCar()) {
                    try {
                        Air.getInstance().multiVentControl(!mbMultiVentStatus)
                    } catch (e: RemoteException) {
                        e.printStackTrace()
                    }
                    return
                }
                if (mIvArryButton[5] != null && mIvArryButton[5]!!.getDrawable() != null) {
                    if (mIvArryButton[5]!!.getDrawable()!!.getLevel() == 12) {
                        LogUtils.i(TAG, "onClick(iv_wind_speed) -> Set rear wind：false")
                        mPresent.toggleRearBlower(false)
                    } else {
                        LogUtils.i(TAG, "onClick(iv_wind_speed) -> Set rear wind：true")
                        mPresent.toggleRearBlower(true)
                    }
                } else {
                    LogUtils.w(TAG, "onClick(iv_wind_speed) -> mIvArryButton[VIEW_REAR_WIND] == null || mIvArryButton[VIEW_REAR_WIND].getDrawable() == null!")
                }
            }
            R.id.seat_heating_right, R.id.btn_seat1_heat -> mPresenter.onViewClickFrontPassengerSeatHeatBeep(false)
            R.id.seat_wind_right, R.id.btn_seat1_wind -> mPresent.frontPassengerSeatCoolerControlBeep(false)
            R.id.main_ac_wind_face -> mPresenter.onViewChangeWindMode(36865)
            R.id.main_ac_wind_face_foot -> mPresenter.onViewChangeWindMode(36866)
            R.id.main_ac_wind_foot -> mPresenter.onViewChangeWindMode(36867)
            R.id.main_ac_wind_icon_all -> mPresenter.onViewChangeWindMode(36868)
            R.id.btn_air_view1 -> {
                setTextViewTextSize(mBtnAir, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_selected_textSize).toInt())
                setTextViewTextSize(mBtnSeat, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_normal_textSize).toInt())
                mRlAir!!.visibility = View.VISIBLE
                mRlSeat!!.visibility = View.GONE
                mBtnAir!!.setSelected(true)
                mBtnSeat!!.setSelected(false)
                if (miWindSpeedLevel <= 0) {
                    AppState.getHandler()!!.removeCallbacks(mRunnableOpenAirCondition)
                    AppState.getHandler()!!.postDelayed(mRunnableOpenAirCondition, 400L)
                }
            }
            R.id.btn_seat_view2 -> {
                setTextViewTextSize(mBtnAir, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_normal_textSize).toInt())
                setTextViewTextSize(mBtnSeat, mContext.getResources().getDimension(R.dimen.air_panel_tab_btn_selected_textSize).toInt())
                mRlSeat!!.visibility = View.VISIBLE
                mRlAir!!.visibility = View.GONE
                mBtnAir!!.setSelected(false)
                mBtnSeat!!.setSelected(true)
            }
            R.id.btn_seat_front_left -> try {
                miDefaultSeatPage = 0
                setSeatIconView(0)
            } catch (e: Exception) {
                e.printStackTrace()
                return
            }
            R.id.btn_seat_rear_left -> try {
                miDefaultSeatPage = 2
                setSeatIconView(2)
            } catch (e: Exception) {
                e.printStackTrace()
                return
            }
            R.id.btn_seat_front_right -> try {
                miDefaultSeatPage = 1
                setSeatIconView(1)
            } catch (e: Exception) {
                e.printStackTrace()
                return
            }
            R.id.btn_seat_rear_right -> try {
                miDefaultSeatPage = 3
                setSeatIconView(3)
            } catch (e: Exception) {
                e.printStackTrace()
                return
            }
        }
    }

    override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
        var progress = progress
        when (seekBar.getId()) {
            R.id.seekbar_left -> {
                LogUtils.i(TAG, "onProgressChanged -> temperature progressCurrent:$progress,fromUser:$fromUser")
                updateAirConditionTemperatureC(seekBarProgressToTemperatureC(progress), true)
                judgetToDisableTemperetureButton(seekBarProgressToTemperatureC(progress))
                if (fromUser) {
                    if (progress > 22) {
                        mTemperatureProgressIntent = 22
                    } else if (progress < 0) {
                        mTemperatureProgressIntent = 0
                    } else {
                        mTemperatureProgressIntent = progress
                    }
                }
                if (mHandler != null) {
                    mHandler!!.removeCallbacks(mRunnableDelayRefreshTemperature)
                    mHandler!!.removeCallbacks(mRunnableDelayRestoreTemperature)
                }
            }
            R.id.seekbar_right -> {
                LogUtils.i(TAG, "onProgressChanged -> wind level progressCurrent:$progress,fromUser:$fromUser")
                if (progress < 1 && fromUser) {
                    progress = 1
                } else if (progress > 8 && fromUser) {
                    progress = 8
                }
                updateWindSpeedLevelStatus(progress, true)
                judgetToDisableBlowerButton(progress)
                if (fromUser) {
                    mWindProgressIntent = progress
                }
                if (mHandler != null) {
                    mHandler!!.removeCallbacks(mRunnableDelayRefreshWind)
                    mHandler!!.removeCallbacks(mRunnableDelayRestoreWindLevel)
                }
            }
        }
    }

    override fun onStartTrackingTouch(seekBar: SeekBar) {
        mSeekBarLock = true
        when (seekBar.getId()) {
            R.id.seekbar_left -> mHandler!!.removeCallbacks(mRunnableDelayRestoreTemperature)
            R.id.seekbar_right -> mHandler!!.removeCallbacks(mRunnableDelayRestoreWindLevel)
        }
    }

    override fun onStopTrackingTouch(seekBar: SeekBar) {
        mSeekBarLock = false
        val progress = seekBar.getProgress()
        when (seekBar.getId()) {
            R.id.seekbar_left -> {
                mdTemperIntent = seekBarProgressToTemperatureC(progress)
                mPresenter.onViewChangeAirConditionTemperatureC(mdTemperIntent)
                if (mdTemperIntent < 17.0) {
                    mdTemperIntent = 1.0
                } else if (mdTemperIntent > 27.0) {
                    mdTemperIntent = 254.0
                }
                LogUtils.i(TAG, "onStopTrackingTouch: mTemperatureC=$mTemperatureC, temperatureIntent=$mdTemperIntent")
                mHandler!!.removeCallbacks(mRunnableDelayRestoreTemperature)
                mHandler!!.postDelayed(mRunnableDelayRestoreTemperature, 1500L)
                mHandler!!.removeCallbacks(mRunnableDelayRefreshTemperature)
                mbDelayUpdateTempView = true
                AutoSettings.getInstance().SetBeepAction()
            }
            R.id.seekbar_right -> {
                mWindProgressIntent = progress
                LogUtils.i(TAG, "onStopTrackingTouch: mWindSpeedLevel=$mWindSpeedLevel, mWindProgressIntent=$mWindProgressIntent")
                mPresenter.onViewChangeWindSpeedLevel(progress)
                mHandler!!.removeCallbacks(mRunnableDelayRestoreWindLevel)
                mHandler!!.postDelayed(mRunnableDelayRestoreWindLevel, 1500L)
                mHandler!!.removeCallbacks(mRunnableDelayRefreshWind)
                mbDelayUpdateWindView = true
                AutoSettings.getInstance().SetBeepAction()
            }
        }
    }

    private fun judgetToDisableBlowerButton(iLevel: Int) {
        LogUtils.d(TAG, "judgetToDisableBlowerButton() -> mWindSpeedLevel:$mWindSpeedLevel")
        if (iLevel <= 1) {
            setViewNormal(mIvReduceBlower, false)
            setViewNormal(mIvAddBlower, true)
        } else if (iLevel < 8) {
            setViewNormal(mIvReduceBlower, true)
            setViewNormal(mIvAddBlower, true)
        } else {
            setViewNormal(mIvReduceBlower, true)
            setViewNormal(mIvAddBlower, false)
        }
    }

    private fun judgetToDisableTemperetureButton(dTemperatureC: Double) {
        LogUtils.d(TAG, "judgetToDisableTemperetureButton() -> mTemperatureC:$dTemperatureC")
        if (dTemperatureC < 17.0) {
            setViewNormal(mIvAddAirConditionTemper, true)
            setViewNormal(mIvReduceAirConditionTemper, false)
        } else if (dTemperatureC > 27.0) {
            setViewNormal(mIvAddAirConditionTemper, false)
            setViewNormal(mIvReduceAirConditionTemper, true)
        } else {
            setViewNormal(mIvAddAirConditionTemper, true)
            setViewNormal(mIvReduceAirConditionTemper, true)
        }
    }

    private fun setViewNormal(view: View?, bNormal: Boolean): Boolean {
        if (view == null) {
            LogUtils.e(TAG, "setViewNormal -> view == null!")
            return false
        }
        if (!bNormal) {
            if (view.isHovered()) {
                return true
            }
            view.setHovered(true)
            return true
        }
        if (!view.isHovered()) {
            return false
        }
        view.setHovered(false)
        return false
    }

    private fun seekBarProgressToTemperatureC(progress: Int): Double {
        var progress = progress
        if (progress > 22) {
            progress = 22
        }
        return (progress * 0.5) + 16.5
    }

    fun handleSeekBarButtonTouchEvent(view: View, isAdd: Boolean, motionEvent: MotionEvent, runnable: SeekBarProgressRunnable): Boolean {
        runnable.setIncrease(isAdd)
        if (motionEvent.getAction() == 0) {
            mSeekBarLock = true
            view.setSelected(true)
            val progress = runnable.getSeekBar().getProgress()
            if (progress <= 0 && mTemperIsOff) {
                val id = runnable.getSeekBar().getId()
                if (id == R.id.seekbar_left) {
                    updateAirConditionTemperatureC(mSharedPreferences!!.getFloat(Constant.SP.Key.FLOAT_AIR_CONDITION_TEMPERATURE_C, 17.0f).toDouble(), true)
                } else {
                    var levelMode = mSharedPreferences!!.getInt(Constant.SP.Key.INT_WIND_SPEED_LEVEL, 39170)
                    if (levelMode < 39170 || levelMode > 39177) {
                        levelMode = 39170
                    }
                    updateWindSpeedLevelStatus(NumberUtils.windLevelModeToLevel(levelMode), true)
                }
            } else {
                onProgressChanged(runnable.getSeekBar(), (if (isAdd) 1 else -1) + progress, true)
            }
            AppState.getHandler()!!.postDelayed(runnable, 800L)
            mbClickEvent = true
            mRunnableCurrent = runnable
        } else if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3 || motionEvent.getAction() == 4) {
            mSeekBarLock = false
            view.setSelected(false)
            AppState.getHandler()!!.removeCallbacks(runnable)
            onStopTrackingTouch(runnable.getSeekBar())
            mbClickEvent = false
        }
        return true
    }

    private fun setPostionAngleBg(iSeatIndex: Int, iAngle: Int) {
        if (mivPosAngle == null) {
            LogUtils.w(TAG, "setPostionAngleBg -> mivPosAngle == null!")
            return
        }
        when (iAngle) {
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_40_SLEEPING -> {}
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_50_LEISURE -> {}
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_70_S -> {}
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_80_S -> {}
            100 -> {}
        }
        if (iSeatIndex == 0) {
            AirUtils.setImageViewState(mivPosAngle, 15)
            return
        }
        if (iSeatIndex > 0 && iSeatIndex < 4) {
            try {
                mivPosAngle!!.setImageDrawable(mContext.getResources().getDrawable(mArrySeatState[iSeatIndex]!!.getDrawableAngle()))
            } catch (e: Resources.NotFoundException) {
                e.printStackTrace()
            }
            AirUtils.setImageViewState(mivPosAngle, 15)
            return
        }
        LogUtils.w(TAG, "setPostionAngleBg -> iSeatIndex < 0 || iSeatIndex > 3!")
    }

    private fun setDriverSeatState(iLevel: Int) {
        var iLevel2: Int
        if (mSeatPresets == null) {
            LogUtils.w(TAG, "setDriverSeatState -> mSeatPresets == null return!!!")
            return
        }
        when (iLevel) {
            0, 2 -> iLevel2 = 0
            3 -> iLevel2 = 1
            4 -> iLevel2 = 2
            5 -> iLevel2 = 3
            6 -> iLevel2 = 5
            7 -> iLevel2 = 6
            8 -> iLevel2 = 7
            else -> iLevel2 = -1
        }
        mSeatPresets!!.setFrontSeatState(true, 80, iLevel2, false)
        setPostionAngleBg(0, 80)
    }

    private fun setFrontPassengerState(iBackrestAngle: Int, iLevel: Int, bHighlight: Boolean) {
        var iLevel2: Int
        if (mSeatPresets == null) {
            LogUtils.w(TAG, "setFrontPassengerState -> mSeatPresets == null return!!!")
            return
        }
        when (iLevel) {
            0, 2 -> iLevel2 = 0
            3 -> iLevel2 = 1
            4 -> iLevel2 = 2
            5 -> iLevel2 = 3
            6 -> iLevel2 = 5
            7 -> iLevel2 = 6
            8 -> iLevel2 = 7
            else -> iLevel2 = -1
        }
        mSeatPresets!!.setFrontSeatState(false, iBackrestAngle, iLevel2, bHighlight)
        setPostionAngleBg(1, iBackrestAngle)
    }

    private fun setRearPassengerState(bRight: Boolean, iBackrestAngle: Int, iBaffleAngle: Int, iLevel: Int, bHighlight: Boolean) {
        var iLevel2: Int
        if (mSeatPresets == null) {
            LogUtils.w(TAG, "setRearPassengerState -> mSeatPresets == null return!!!")
            return
        }
        when (iLevel) {
            0, 2 -> iLevel2 = 0
            3 -> iLevel2 = 1
            4 -> iLevel2 = 2
            5 -> iLevel2 = 3
            6 -> iLevel2 = 5
            7 -> iLevel2 = 6
            8 -> iLevel2 = 7
            else -> iLevel2 = -1
        }
        mSeatPresets!!.setRearSeatState(bRight, iBackrestAngle, iBaffleAngle, iLevel2, bHighlight)
        setPostionAngleBg(if (bRight) 2 else 3, iBackrestAngle)
    }

    private fun setSeatDestription(iIndex: Int) {
        if (mtvSeatName == null || mtvSeatDestription == null) {
            LogUtils.w(TAG, "setSeatDestription -> mtvSeatName == null || mtvSeatDestription == null!")
        } else if (iIndex >= 0 && iIndex < 4) {
            mtvSeatName!!.text = mContext.getString(mArryName[iIndex])
            mtvSeatDestription!!.text = mContext.getString(mArryDestriptionLong[iIndex])
        } else {
            LogUtils.w(TAG, "setSeatDestription -> iIndex < 0 || iIndex >= 4!")
        }
    }

    private fun setSeatIconView(nowSeat: Int) {
        if (preSeat == nowSeat) {
            LogUtils.i(TAG, "setSeatIconView -> preSeat == nowSeat : $nowSeat  return!")
            return
        }
        LogUtils.i(TAG, "setSeatIconView -> preSeat:$preSeat,nowSeat:$nowSeat")
        when (preSeat) {
            0 -> {
                setTextViewTextSize(mBtnFrontLeftSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_normal_textSize).toInt())
                mBtnFrontLeftSeat!!.setSelected(false)
                mLlFrontLeftSeat!!.visibility = View.GONE
                LogUtils.d(TAG, "setSeatIconView -> mLlFrontLeftSeat clear!")
            }
            1 -> {
                setTextViewTextSize(mBtnFrontRightSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_normal_textSize).toInt())
                mBtnFrontRightSeat!!.setSelected(false)
                mLlFrontRightSeat!!.visibility = View.GONE
                LogUtils.d(TAG, "setSeatIconView -> mLlFrontRightSeat clear!")
            }
            2 -> {
                setTextViewTextSize(mBtnRearLeftSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_normal_textSize).toInt())
                mBtnRearLeftSeat!!.setSelected(false)
                mLlRearLeftSeat!!.visibility = View.GONE
                LogUtils.d(TAG, "setSeatIconView -> mLlRearLeftSeat clear!")
            }
            3 -> {
                setTextViewTextSize(mBtnRearRightSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_normal_textSize).toInt())
                mBtnRearRightSeat!!.setSelected(false)
                mLlRearRightSeat!!.visibility = View.GONE
                LogUtils.d(TAG, "setSeatIconView -> mLlRearRightSeat clear!")
            }
        }
        when (nowSeat) {
            0 -> {
                setTextViewTextSize(mBtnFrontLeftSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_selected_textSize).toInt())
                mBtnFrontLeftSeat!!.setSelected(true)
                mLlFrontLeftSeat!!.visibility = View.VISIBLE
            }
            1 -> {
                setTextViewTextSize(mBtnFrontRightSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_selected_textSize).toInt())
                mBtnFrontRightSeat!!.setSelected(true)
                mLlFrontRightSeat!!.visibility = View.VISIBLE
            }
            2 -> {
                setTextViewTextSize(mBtnRearLeftSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_selected_textSize).toInt())
                mBtnRearLeftSeat!!.setSelected(true)
                mLlRearLeftSeat!!.visibility = View.VISIBLE
            }
            3 -> {
                setTextViewTextSize(mBtnRearRightSeat, mContext.getResources().getDimension(R.dimen.air_panel_seat_btn_selected_textSize).toInt())
                mBtnRearRightSeat!!.setSelected(true)
                mLlRearRightSeat!!.visibility = View.VISIBLE
            }
        }
        setSeatDestription(nowSeat)
        when (nowSeat) {
            0 -> {
                LogUtils.d(TAG, "setSeatIconView -> VIEW_DRIVER_SEAT!")
                setDriverSeatState(mArrySeatState[nowSeat]!!.getHeatVentLevel())
            }
            1 -> {
                LogUtils.d(TAG, "setSeatIconView -> VIEW_FRONT_PASSENGER_SEAT!")
                setFrontPassengerState(mArrySeatState[nowSeat]!!.getBackRestAngle(), mArrySeatState[nowSeat]!!.getHeatVentLevel(), mArrySeatState[nowSeat]!!.getHighlight())
            }
            2, 3 -> {
                LogUtils.d(TAG, "setSeatIconView -> VIEW_REAR_PASSENGER_SEAT!")
                setRearPassengerState(nowSeat == 3, mArrySeatState[nowSeat]!!.getBackRestAngle(), mArrySeatState[nowSeat]!!.getBaffleAngle(), mArrySeatState[nowSeat]!!.getHeatVentLevel(), mArrySeatState[nowSeat]!!.getHighlight())
            }
        }
        preSeat = nowSeat
    }

    private fun setBtnDrawables(mBtn: Button?, id: Int) {
        if (mBtn == null) {
            LogUtils.e(TAG, "setBtnDrawables -> mBtn == null!")
            return
        }
        val drawable = mContext.getResources().getDrawable(id)
        drawable.setBounds(0, 0, drawable.getMinimumWidth(), drawable.getMinimumHeight())
        mBtn.setCompoundDrawables(null, drawable, null, null)
    }

    private fun setBtnDrawables(mBtn: Button?, drawable: Drawable?, iLevel: Int) {
        if (mBtn == null || drawable == null) {
            LogUtils.e(TAG, "setBtnDrawables -> mBtn == null || drawable == null!")
            return
        }
        drawable.setLevel(iLevel)
        drawable.setBounds(0, 0, drawable.getMinimumWidth(), drawable.getMinimumHeight())
        mBtn.setCompoundDrawables(null, drawable, null, null)
    }

    private fun changedBtnSeatLevelStaus(btnHeatSeat: Button?, btnWindSeat: Button?, drawableHeat: Drawable?, drawableWind: Drawable?, iLevel: Int) {
        LogUtils.i(TAG, "changedBtnSeatLevelStaus -> iLevel:$iLevel")
        var bCloseWindSeat = false
        var bCloseHeatSeat = false
        when (iLevel) {
            0, 2 -> {
                bCloseWindSeat = true
                bCloseHeatSeat = true
            }
            3 -> {
                setBtnDrawables(btnWindSeat, drawableWind, 1)
                bCloseHeatSeat = true
            }
            4 -> {
                setBtnDrawables(btnWindSeat, drawableWind, 2)
                bCloseHeatSeat = true
            }
            5 -> {
                setBtnDrawables(btnWindSeat, drawableWind, 3)
                bCloseHeatSeat = true
            }
            6 -> {
                setBtnDrawables(btnHeatSeat, drawableHeat, 1)
                bCloseWindSeat = true
            }
            7 -> {
                setBtnDrawables(btnHeatSeat, drawableHeat, 2)
                bCloseWindSeat = true
            }
            8 -> {
                setBtnDrawables(btnHeatSeat, drawableHeat, 3)
                bCloseWindSeat = true
            }
        }
        if (bCloseWindSeat) {
            setBtnDrawables(btnWindSeat, drawableWind, 0)
        }
        if (bCloseHeatSeat) {
            setBtnDrawables(btnHeatSeat, drawableHeat, 0)
        }
    }

    private fun changedIvSeatLevelStaus(ivHeatSeat: ImageView?, ivWindSeat: ImageView?, iLevel: Int) {
        if (!mbIgnStauts) {
            LogUtils.w(TAG, "changedIvSeatLevelStaus -> Ign off! iLevel:$iLevel")
            AirUtils.setImageViewState(ivWindSeat, 10)
            AirUtils.setImageViewState(ivHeatSeat, 10)
            return
        }
        LogUtils.i(TAG, "changedIvSeatLevelStaus -> iLevel:$iLevel")
        var bCloseWindSeat = false
        var bCloseHeatSeat = false
        when (iLevel) {
            0, 2 -> {
                bCloseWindSeat = true
                bCloseHeatSeat = true
            }
            3 -> {
                AirUtils.setImageViewState(ivWindSeat, 1)
                bCloseHeatSeat = true
            }
            4 -> {
                AirUtils.setImageViewState(ivWindSeat, 2)
                bCloseHeatSeat = true
            }
            5 -> {
                AirUtils.setImageViewState(ivWindSeat, 3)
                bCloseHeatSeat = true
            }
            6 -> {
                AirUtils.setImageViewState(ivHeatSeat, 1)
                bCloseWindSeat = true
            }
            7 -> {
                AirUtils.setImageViewState(ivHeatSeat, 2)
                bCloseWindSeat = true
            }
            8 -> {
                AirUtils.setImageViewState(ivHeatSeat, 3)
                bCloseWindSeat = true
            }
        }
        if (bCloseWindSeat) {
            AirUtils.setImageViewState(ivWindSeat, 0)
        }
        if (bCloseHeatSeat) {
            AirUtils.setImageViewState(ivHeatSeat, 0)
        }
    }

    private fun changedSeatOptionStaus(vHeatSeat: View?, vWindSeat: View?, iOption: Int, bVGone: Boolean) {
        LogUtils.i(TAG, "changedSeatOptionStaus -> iOption:$iOption,btnHeatSeat.getId:" + (if (vHeatSeat != null) vHeatSeat.getId() else -1))
        when (iOption) {
            0 -> {
                if (bVGone) {
                    AirUtils.setViewState(vHeatSeat, 15)
                    AirUtils.setViewState(vWindSeat, 15)
                } else {
                    AirUtils.setViewState(vHeatSeat, 16)
                    AirUtils.setViewState(vWindSeat, 16)
                }
            }
            1, 2 -> {
                AirUtils.setViewState(vHeatSeat, 17)
                AirUtils.setViewState(vWindSeat, 15)
            }
            3, 4 -> {
                AirUtils.setViewState(vHeatSeat, 15)
                AirUtils.setViewState(vWindSeat, 17)
            }
            5, 6 -> {
                AirUtils.setViewState(vHeatSeat, 17)
                AirUtils.setViewState(vWindSeat, 17)
            }
            7 -> {
                AirUtils.setViewState(vHeatSeat, 15)
                AirUtils.setViewState(vWindSeat, 15)
            }
            else -> LogUtils.w(TAG, "changedSeatOptionStaus -> default!")
        }
    }

    private fun setViewAndBlankState(iType: Int, iState: Int) {
        if (mIvArryButton[iType] == null) {
            LogUtils.e(TAG, "setViewAndBlankState -> mIvArryButton[$iType] == null!")
        }
        when (iState) {
            15 -> {
                if (mIvArryButton[iType]!!.getVisibility() != View.GONE) {
                    mIvArryButton[iType]!!.setVisibility(View.GONE)
                    if (mvArryBlank[iType] != null) {
                        mvArryBlank[iType]!!.setVisibility(View.GONE)
                    } else {
                        LogUtils.d(TAG, "setViewAndBlankState -> View.GONE! mvArryBlank[iType] == null!")
                    }
                    LogUtils.d(TAG, "setViewAndBlankState -> View.GONE! iView.getId:" + mIvArryButton[iType]!!.getId())
                }
            }
            16 -> {
                if (mIvArryButton[iType]!!.getVisibility() != View.INVISIBLE) {
                    mIvArryButton[iType]!!.setVisibility(View.INVISIBLE)
                    if (mvArryBlank[iType] != null) {
                        mvArryBlank[iType]!!.setVisibility(View.INVISIBLE)
                    } else {
                        LogUtils.d(TAG, "setViewAndBlankState -> View.INVISIBLE! mvArryBlank[iType] == null!")
                    }
                    LogUtils.d(TAG, "setViewAndBlankState -> View.INVISIBLE! iView.getId:" + mIvArryButton[iType]!!.getId())
                }
            }
            17 -> {
                if (mIvArryButton[iType]!!.getVisibility() != View.VISIBLE) {
                    mIvArryButton[iType]!!.setVisibility(View.VISIBLE)
                    if (mvArryBlank[iType] != null) {
                        mvArryBlank[iType]!!.setVisibility(View.VISIBLE)
                    } else {
                        LogUtils.d(TAG, "setViewAndBlankState -> View.VISIBLE! mvArryBlank[iType] == null!")
                    }
                    LogUtils.d(TAG, "setViewAndBlankState -> View.VISIBLE! iView.getId:" + mIvArryButton[iType]!!.getId())
                }
            }
            else -> {
                AirUtils.setImageViewState(mIvArryButton[iType], iState)
                LogUtils.w(TAG, "setViewAndBlankState -> default!")
            }
        }
    }

    private fun startDelayAction(bStart: Boolean) {
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableDelayAction)
            if (bStart) {
                mbDelayAction = true
                mHandler!!.postDelayed(mRunnableDelayAction, 250L)
            } else {
                mbDelayAction = false
            }
        }
    }

    fun setAirConditionViewChanged(airConditionViewChanged: AirConditionViewChanged?) {
        mAirConditionViewChanged = airConditionViewChanged
    }

    private fun setTextViewTextSize(tView: TextView?, iSize: Int) {
        if (tView != null) {
            LogUtils.d(TAG, "setTextViewTextSize -> tView:" + tView.getId() + ",iSize:$iSize")
            tView.setTextSize(iSize.toFloat())
        } else {
            LogUtils.w(TAG, "setTextViewTextSize -> tView == null!")
        }
    }

    private fun frontPassengerSeatKeyEnable() {
        val bRRSleepMode = mArrySeatState[3]!!.getHighlight() && mArrySeatState[3]!!.getBackRestAngle() == 40
        if (mBtnSeat1Preset == null || mBtnSeat1RearAccess == null) {
            LogUtils.w(TAG, "frontPassengerSeatKeyEnable mBtnSeat1Preset/mBtnSeat1RearAccess == null -> return! bFPSeated:$mbFrontPassengerSeated,bRRSleepMode:$bRRSleepMode")
            return
        }
        LogUtils.i(TAG, "frontPassengerSeatKeyEnable -> bSeated:$mbFrontPassengerSeated,bRRSleepMode:$bRRSleepMode")
        if (mbFrontPassengerSeated) {
            if (mBtnSeat1RearAccess!!.getAlpha() == 1.0f) {
                mBtnSeat1RearAccess!!.setAlpha(0.3f)
            }
        } else if (mBtnSeat1RearAccess!!.getAlpha() != 1.0f) {
            mBtnSeat1RearAccess!!.setAlpha(1.0f)
        }
        if (mbFrontPassengerSeated || bRRSleepMode) {
            if (mBtnSeat1Preset!!.getAlpha() == 1.0f) {
                mBtnSeat1Preset!!.setAlpha(0.3f)
            }
        } else if (mBtnSeat1Preset!!.getAlpha() != 1.0f) {
            mBtnSeat1Preset!!.setAlpha(1.0f)
        }
        var byFPSeatSate: Byte = -1
        if (!mbFrontPassengerSeated && mArrySeatState[1]!!.getHighlight()) {
            if (!bRRSleepMode && mArrySeatState[1]!!.getBackRestAngle() == 80) {
                byFPSeatSate = 1.toByte()
            } else if (mArrySeatState[1]!!.getBackRestAngle() == 100) {
                byFPSeatSate = 2.toByte()
            }
        }
        when (byFPSeatSate.toInt()) {
            1 -> {
                if (!mBtnSeat1Preset!!.isSelected()) {
                    mBtnSeat1Preset!!.setSelected(true)
                }
                if (mBtnSeat1RearAccess!!.isSelected()) {
                    mBtnSeat1RearAccess!!.setSelected(false)
                }
            }
            2 -> {
                if (mBtnSeat1Preset!!.isSelected()) {
                    mBtnSeat1Preset!!.setSelected(false)
                }
                if (!mBtnSeat1RearAccess!!.isSelected()) {
                    mBtnSeat1RearAccess!!.setSelected(true)
                }
            }
            else -> {
                if (mBtnSeat1Preset!!.isSelected()) {
                    mBtnSeat1Preset!!.setSelected(false)
                }
                if (mBtnSeat1RearAccess!!.isSelected()) {
                    mBtnSeat1RearAccess!!.setSelected(false)
                }
            }
        }
    }

    companion object {
        private const val MSG_UPDATE_SEAT0 = 8
        private const val MSG_UPDATE_SEAT1 = 9
        private const val MSG_UPDATE_WIND_SPEED = 1
        private const val SP_BACK_WIND_LEVEL_MAIN = "BackWindLevelMain"
        private val TAG = AirConditionViewImpl::class.java.getSimpleName()
    }
}
