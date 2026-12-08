package com.hsae.d531mc.launcher.ui.theme.bar

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.theme.bar.component.AirCleanComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.AirConditionSwitchComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.AirRecycleComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarCells
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarLayoutConfig
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarComponentType
import com.hsae.d531mc.launcher.ui.theme.bar.component.MultiVentComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.RearBlowerComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.SeatControlComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.TemperatureComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.WindLevelComponent
import com.hsae.d531mc.launcher.ui.theme.bar.component.WindModeComponent
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback
import com.hsae.d531mc.launcher.ui.theme.utils.BarLayoutStore

/**
 * 新空调悬浮条：960×130 容器，控制项拆分为 component/ 下独立组件，
 * 经 BarLayoutConfig 配置显示/隐藏与排序（reconfigure 运行时切换），
 * 温度/风量/A/C 开关 3 项固定显示不可隐藏。
 * 间隔动态计算：显示 84 格数 N 满足 84×N + M×(N+1) = 960，条始终铺满、无尾部补空格；
 * 余数分摊给前 r 个格子的间隔。所有组件顶部网格对齐（1 格图标与 2 行组件第一行同一顶线）。
 * 背景固定 50% 黑，不参与主题切换；IGN OFF 时整条变暗，
 * 各组件按 BarState.enabled 渲染禁用置灰态（只有 IGN OFF 才禁用）。
 */
class AirConditionBarView(
    private val context: Context,
    private var config: BarLayoutConfig = BarLayoutConfig()
) {

    private var callback: BarActionCallback? = null
    private val state = BarState()
    private val root: LinearLayout
    private var components: List<BarComponent> = emptyList()

    /**
     * 组件工厂注册表：入参为（首格间隔，次格间隔），单格组件只使用首格间隔；
     * 新增组件 = BarComponentType 加 enum 项 + 组件类 + 这里一行注册，rebuild 主体不动。
     */
    private val componentFactories: Map<BarComponentType, (Int, Int) -> BarComponent> = mapOf(
        BarComponentType.TEMPERATURE to { outer, inner ->
            TemperatureComponent(context, outer, inner, state, { callback })
        },
        BarComponentType.WIND_LEVEL to { outer, inner ->
            WindLevelComponent(context, outer, inner, state, { callback })
        },
        BarComponentType.AIR_RECYCLE to { outer, _ ->
            AirRecycleComponent(context, outer, state, { callback })
        },
        BarComponentType.AIR_CLEAN to { outer, _ ->
            AirCleanComponent(context, outer, state, { callback })
        },
        BarComponentType.WIND_MODE to { outer, _ ->
            WindModeComponent(context, outer, state, { callback })
        },
        BarComponentType.AIR_CONDITION_SWITCH to { outer, _ ->
            AirConditionSwitchComponent(context, outer, state, { callback })
        },
        BarComponentType.REAR_BLOWER to { outer, _ ->
            RearBlowerComponent(context, outer, state, { callback })
        },
        BarComponentType.MULTI_VENT to { outer, _ ->
            MultiVentComponent(context, outer, state, { callback })
        },
        BarComponentType.SEAT_CONTROL to { outer, inner ->
            SeatControlComponent(context, outer, inner, state, { callback })
        }
    )

    init {
        root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setBackgroundColor(Color.parseColor("#80000000"))
            setPadding(0, BarCells.BAR_PADDING, 0, BarCells.BAR_PADDING)
            layoutParams = LinearLayout.LayoutParams(BAR_WIDTH, BarCells.BAR_HEIGHT)
        }
        rebuild()
        renderState()
    }

    /**
     * 按配置归一化后的顺序重建组件并重新挂入容器：
     * 动态间隔 = (960 - 84×N) / (N+1)，余数分摊给前 r 个格子的间隔，
     * 末尾补一个基础间隔宽的空白 View（吸收右端间隔），总宽恰为 960。
     */
    private fun rebuild() {
        root.removeAllViews()
        val visible = config.copy(
            showMultiVent = config.showMultiVent && BarLayoutStore.isMultiVentCar(),
            showSeatControl = config.showSeatControl && state.seatControlSupported
        ).normalized()
        val cellCount = visible.sumOf { it.cellCount }
        val space = BAR_WIDTH - cellCount * BarCells.CELL_SIZE
        val gapCount = cellCount + 1
        val baseGap = space / gapCount
        val remainder = space % gapCount
        LogUtils.i(
            TAG, "rebuild: visible=$visible, cells=$cellCount, " +
                "gap=$baseGap, remainder=$remainder"
        )
        var cursor = 0
        components = visible.map { type ->
            val outer = gapAt(cursor, baseGap, remainder)
            val inner = gapAt(cursor + 1, baseGap, remainder)
            cursor += type.cellCount
            componentFactories.getValue(type)(outer, inner)
        }
        components.forEach { it.bind(root) }
        // 末尾间隔：基础间隔宽空白（余数已分摊给前 r 个格子间隔，总宽恰为 960）
        root.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(baseGap, BarCells.CELL_SIZE)
        })
    }

    /** 第 cellIndex 个 84 格前的间隔：前 remainder 个格子各 +1px 分摊余数 */
    private fun gapAt(cellIndex: Int, baseGap: Int, remainder: Int): Int =
        baseGap + if (cellIndex < remainder) 1 else 0

    private fun renderState() {
        components.forEach { it.render(state) }
        // 只有 IGN OFF 才禁用（ACC 不参与视觉判定）
        val disabled = !state.ignOn
        root.alpha = if (disabled) BarCells.DISABLED_ALPHA else 1f
    }

    fun updateState(block: (BarState) -> Unit) {
        val seatControlSupported = state.seatControlSupported
        block(state)
        if (seatControlSupported != state.seatControlSupported) rebuild()
        renderState()
    }

    fun setCallback(callback: BarActionCallback) {
        LogUtils.i(TAG, "setCallback: ${callback.javaClass.simpleName}")
        this.callback = callback
    }

    /** 运行时切换显示/隐藏与排序并重建布局；状态仍写入共享 BarState，重建后按最新状态渲染 */
    fun reconfigure(config: BarLayoutConfig) {
        this.config = config
        rebuild()
        renderState()
        LogUtils.i(TAG, "reconfigure: $config")
    }

    fun currentTemperature(): Double = state.temperature

    fun currentWindLevel(): Int = state.windLevel

    fun currentWindMode(): Int = state.windMode

    fun isRearBlowerOn(): Boolean = state.rearBlower

    fun isMultiVentOn(): Boolean = state.multiVentOn

    fun canControlSeatVent(): Boolean = state.enabled && state.seatVentAvailable

    fun canControlSeatHeat(): Boolean = state.enabled && state.seatHeatAvailable

    fun refreshTheme() {
        LogUtils.d(TAG, "refreshTheme")
        renderState()
    }

    fun getView(): View = root

    fun getParams(): WindowManager.LayoutParams = WindowManager.LayoutParams().apply {
        format = -3
        flags = 8651112
        width = BAR_WIDTH
        height = BarCells.BAR_HEIGHT
        gravity = 80
        type = 2019
    }

    companion object {
        private const val TAG = "AirConditionBarView"
        private const val BAR_WIDTH = 960
    }
}
