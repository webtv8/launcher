package com.hsae.d531mc.launcher.ui.theme.bar

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.air.view.IAirConditionView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.air.common.AirConditionPageNavigator
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarLayoutConfig
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback
import com.hsae.d531mc.launcher.ui.theme.contract.IAirConditionPopupView

/**
 * 新悬浮条适配器：实现 IAirConditionView 承接 model→view 回调写入 BarState，
 * 同时实现 IAirConditionPopupView 供 Service 挂载，点击经 BarActionCallback 转发 Presenter。
 */
class NewBarViewAdapter(
    private val presenter: IAirConditionPresenter,
    private val barView: AirConditionBarView
) : IAirConditionView, IAirConditionPopupView, BarActionCallback {

    private var viewShowing = false
    private val pageNavigator = AirConditionPageNavigator(barView.getView().context, presenter) {
        barView.currentWindLevel()
    }

    // ---- 连点乐观状态（对照旧实现 AirConditionViewImpl 的 intent + restore 机制）----
    // 乐观 pending 值：null 表示与车辆已同步；点击立即累加并刷新 UI，回调匹配后才清空
    private var pendingTemp: Double? = null
    private var pendingWind: Int? = null

    // 最近一次车辆上报的真实值，restore 兜底时回写 UI
    private var lastActualTemp: Double = 0.0
    private var lastActualWind: Int = 0

    private val restoreHandler = Handler(Looper.getMainLooper())
    private val restoreTempRunnable = Runnable {
        pendingTemp?.let {
            LogUtils.w(TAG, "restoreTemp: pending=$it not confirmed, restore to lastActual=$lastActualTemp")
            pendingTemp = null
            barView.updateState { state -> state.temperature = lastActualTemp }
        }
    }
    private val restoreWindRunnable = Runnable {
        pendingWind?.let {
            LogUtils.w(TAG, "restoreWind: pending=$it not confirmed, restore to lastActual=$lastActualWind")
            pendingWind = null
            barView.updateState { state -> state.windLevel = lastActualWind }
        }
    }

    init {
        barView.setCallback(this)
    }

    override fun getView(): View? = barView.getView()
    override fun getParams(): WindowManager.LayoutParams? = barView.getParams()
    override fun refreshTheme() = barView.refreshTheme()

    /** 车机管家修改排序/显隐后由 Service 调用，重建悬浮条布局。 */
    fun reconfigureBar(config: BarLayoutConfig) = barView.reconfigure(config)

    // ---- BarActionCallback → Presenter ----
    override fun onTemperatureChange(delta: Double) {
        val base = pendingTemp ?: normalizeTemp(barView.currentTemperature())
        // OFF 基准下按"减"不动作；数值范围 16.5(LO)~27.5(HI)，Presenter 侧映射 1.0/254.0
        if (base <= 0.0 && delta < 0) {
            LogUtils.i(TAG, "onTemperatureChange: base=$base OFF, ignore delta=$delta")
            return
        }
        val next = (base + delta).coerceIn(MIN_TEMP, MAX_TEMP)
        LogUtils.i(TAG, "onTemperatureChange: delta=$delta, base=$base, next=$next")
        pendingTemp = next
        // 乐观刷新 UI，不等车辆回调
        barView.updateState { it.temperature = next }
        presenter.onViewChangeAirConditionTemperatureC(next)
        restoreHandler.removeCallbacks(restoreTempRunnable)
        restoreHandler.postDelayed(restoreTempRunnable, RESTORE_DELAY_MS)
    }

    override fun onWindLevelChange(delta: Int) {
        // OFF(0) 按"减"保持 0；越界由本地与 Presenter 侧双重钳制
        val base = pendingWind ?: barView.currentWindLevel()
        val next = (base + delta).coerceIn(0, MAX_WIND_LEVEL)
        LogUtils.i(TAG, "onWindLevelChange: delta=$delta, base=$base, next=$next")
        pendingWind = next
        // 乐观刷新 UI，不等车辆回调
        barView.updateState { it.windLevel = next }
        presenter.onViewChangeWindSpeedLevel(next)
        restoreHandler.removeCallbacks(restoreWindRunnable)
        restoreHandler.postDelayed(restoreWindRunnable, RESTORE_DELAY_MS)
    }

    override fun onAirRecycleClick() {
        LogUtils.i(TAG, "onAirRecycleClick")
        presenter.onViewClickAirRecycle()
    }

    override fun onAirCleanClick() {
        LogUtils.i(TAG, "onAirCleanClick")
        presenter.onViewClickAirClean()
    }

    override fun onWindModeClick() {
        // -1 为 Presenter 语义"下一个模式"；风向状态为原始码 36865~36868，不可直接参与算术循环
        LogUtils.i(TAG, "onWindModeClick: current=${barView.currentWindMode()}")
        presenter.onViewChangeWindMode(-1)
    }

    override fun onAirConditionClick() {
        LogUtils.i(TAG, "onAirConditionClick")
        presenter.onViewClickAirCondition()
    }

    override fun onAirConditionLongClick() {
        LogUtils.i(TAG, "onAirConditionLongClick -> VIEW_INDEX_AC_PAGE(${IAirConditionPresenter.VIEW_INDEX_AC_PAGE})")
        pageNavigator.hideDropList()
        pageNavigator.openPage(IAirConditionPresenter.VIEW_INDEX_AC_PAGE, true, "onAirConditionLongClick")
    }

    override fun onRearBlowerClick() {
        LogUtils.i(TAG, "onRearBlowerClick: current=${barView.isRearBlowerOn()}")
        presenter.toggleRearBlower(!barView.isRearBlowerOn())
    }

    override fun onMultiVentClick() {
        LogUtils.i(TAG, "onMultiVentClick: current=${barView.isMultiVentOn()}")
        presenter.toggleMultiVent(!barView.isMultiVentOn())
    }

    override fun onSeatVentClick() {
        if (!barView.canControlSeatVent()) return
        LogUtils.i(TAG, "onSeatVentClick")
        presenter.driverSeatCoolerControlBeep(false)
    }

    override fun onSeatVentLongClick() {
        val available = barView.canControlSeatVent()
        LogUtils.i(
            TAG, "onSeatVentLongClick -> available=$available, " +
                "VIEW_INDEX_SEAT_RL_SEAT_PAGE(${IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE})"
        )
        if (!available) {
            LogUtils.w(TAG, "onSeatVentLongClick ignored: ign off or ventilation unavailable")
            return
        }
        pageNavigator.hideDropList()
        pageNavigator.openPage(IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE, false, "onSeatVentLongClick")
    }

    override fun onSeatHeatClick() {
        if (!barView.canControlSeatHeat()) return
        LogUtils.i(TAG, "onSeatHeatClick")
        presenter.onViewClickDriverSeatHeatBeep(false)
    }

    // ---- IAirConditionView：状态写入 BarState ----
    override fun updateAirConditionStatus(z: Boolean) = barView.updateState { it.airConditionOn = z }

    override fun updateAirConditionTemperatureC(d: Double) {
        // OFF 强制接受并清 pending（对照旧实现 temper<=0 强制刷新口径）
        if (d <= 0.0) {
            LogUtils.d(TAG, "updateAirConditionTemperatureC: OFF($d), clear pending")
            pendingTemp = null
            restoreHandler.removeCallbacks(restoreTempRunnable)
            lastActualTemp = d
            barView.updateState { it.temperature = d }
            return
        }
        val normalized = normalizeTemp(d)
        when {
            pendingTemp == null -> {
                lastActualTemp = normalized
                barView.updateState { it.temperature = normalized }
            }
            normalized == pendingTemp -> {
                LogUtils.i(TAG, "updateAirConditionTemperatureC: callback match pending=$normalized")
                pendingTemp = null
                restoreHandler.removeCallbacks(restoreTempRunnable)
                lastActualTemp = normalized
                barView.updateState { it.temperature = normalized }
            }
            else -> {
                // 旧指令的迟到回调：不写 UI（避免连点显示回跳），仅记录真实值供 restore 兜底
                LogUtils.d(TAG, "updateAirConditionTemperatureC: stale callback $normalized != pending $pendingTemp, skip UI")
                lastActualTemp = normalized
            }
        }
    }

    override fun updateWindSpeedLevelStatus(i: Int) {
        // OFF 强制接受并清 pending（对照旧实现 level<=0 强制刷新口径）
        if (i <= 0) {
            LogUtils.d(TAG, "updateWindSpeedLevelStatus: OFF($i), clear pending")
            pendingWind = null
            restoreHandler.removeCallbacks(restoreWindRunnable)
            lastActualWind = 0
            barView.updateState { it.windLevel = 0 }
            return
        }
        when {
            pendingWind == null -> {
                lastActualWind = i
                barView.updateState { it.windLevel = i }
            }
            i == pendingWind -> {
                LogUtils.i(TAG, "updateWindSpeedLevelStatus: callback match pending=$i")
                pendingWind = null
                restoreHandler.removeCallbacks(restoreWindRunnable)
                lastActualWind = i
                barView.updateState { it.windLevel = i }
            }
            else -> {
                LogUtils.d(TAG, "updateWindSpeedLevelStatus: stale callback $i != pending $pendingWind, skip UI")
                lastActualWind = i
            }
        }
    }

    override fun updateWindModeStatus(i: Int) = barView.updateState { it.windMode = i }

    override fun updateAirRecycleStatus(i: Int) = barView.updateState { it.airRecycle = i }

    override fun updateAirCleanStatus(i: Int) = barView.updateState { it.airClean = i }

    override fun updateViewOnIgnStatusChange(z: Boolean) = barView.updateState { it.ignOn = z }

    override fun updateViewOnAccStatusChange(z: Boolean) = barView.updateState { it.accOff = z }

    override fun onRearBlowerLevelChange(b: Byte) = barView.updateState { it.rearBlower = b > 0 }

    override fun onMultiVentStatusChange(z: Boolean) = barView.updateState { it.multiVentOn = z }

    override fun isViewShowing(): Boolean = viewShowing

    override fun setViewShowing(z: Boolean) {
        viewShowing = z
    }

    /** 温度车辆码折算到数值端点：LO(1.0)→16.5、HI(254.0)→27.5，便于连点基准计算 */
    private fun normalizeTemp(d: Double): Double = when {
        d <= 0.0 -> d
        d < NORMAL_TEMP_MIN -> MIN_TEMP
        d > NORMAL_TEMP_MAX -> MAX_TEMP
        else -> d
    }

    override fun onDestroyView() {
        pageNavigator.onDestroy()
        viewShowing = false
        pendingTemp = null
        pendingWind = null
        restoreHandler.removeCallbacks(restoreTempRunnable)
        restoreHandler.removeCallbacks(restoreWindRunnable)
    }

    override fun onBlowerOptionChange(i: Int) {
        LogUtils.d(TAG, "onBlowerOptionChange: $i")
    }

    override fun onCameraView(z: Boolean) {}

    override fun onDriverSeatStatusChange(b: Byte, b2: Byte) {
        LogUtils.d(TAG, "onDriverSeatStatusChange: option=$b, status=$b2")
        barView.updateState {
            it.driverSeatOption = b.toInt()
            it.driverSeatStatus = b2.toInt()
        }
    }
    override fun onFrontPassengerHasAPSU(z: Boolean) {}
    override fun onFrontPassengerPresetRunning() {}
    override fun onFrontPassengerPresetStopping() {}
    override fun onFrontPassengerSeated(z: Boolean) {}
    override fun onFrontPassengerWalkInRunning() {}
    override fun onHTPControlOption(b: Byte) {}
    override fun onRearLeftPassengerHasRLPSU(z: Boolean) {}
    override fun onRearLeftPassengerPreset1Running() {}
    override fun onRearLeftPassengerPreset2Running() {}
    override fun onRearLeftPassengerPresetRunning() {}
    override fun onRearLeftPassengerPresetStopping() {}
    override fun onRearLeftSeatStatusChange(b: Byte, b2: Byte) {
        barView.updateState {
            it.rearLeftSeatOption = b.toInt()
            it.rearLeftSeatStatus = b2.toInt()
        }
    }
    override fun onRearRightPassengerHasRLPSU(z: Boolean) {}
    override fun onRearRightPassengerPreset1Running() {}
    override fun onRearRightPassengerPreset2Running() {}
    override fun onRearRightPassengerPresetRunning() {}
    override fun onRearRightPassengerPresetStopping() {}
    override fun onRearRightPassengerSeated(z: Boolean) {}
    override fun onRearRightSeatStatusChange(b: Byte, b2: Byte) {
        barView.updateState {
            it.rearRightSeatOption = b.toInt()
            it.rearRightSeatStatus = b2.toInt()
        }
    }
    override fun onReversing(z: Boolean) {}
    override fun onRightSeatStatusChange(b: Byte, b2: Byte) {
        barView.updateState {
            it.frontPassengerSeatOption = b.toInt()
            it.frontPassengerSeatStatus = b2.toInt()
        }
    }
    override fun onSwitchViewPage(i: Int, i2: Int): Boolean = false
    override fun updateDriverSeatHeatStatus(i: Int) {}
    override fun updateFrontPassengerSeatHeatStatus(i: Int) {}

    companion object {
        private const val TAG = "NewBarViewAdapter"

        /** 温度数值范围下端点：LO（Presenter 映射为 1.0，<17 显示 LO） */
        private const val MIN_TEMP = 16.5

        /** 温度数值范围上端点：HI（Presenter 映射为 254.0，>27 显示 HI） */
        private const val MAX_TEMP = 27.5

        /** 正常数值温度区间（用于车辆码归一化判断） */
        private const val NORMAL_TEMP_MIN = 17.0
        private const val NORMAL_TEMP_MAX = 27.0

        /** 风量档位上限 */
        private const val MAX_WIND_LEVEL = 8

        /** restore 兜底延时：下发值未被车辆确认时回退真实值（对照旧实现 1500ms） */
        private const val RESTORE_DELAY_MS = 1500L
    }
}
