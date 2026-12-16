package com.hsae.d531mc.launcher.ui.theme.bar.component

/**
 * 悬浮条组件类型：cellCount 为该组件占用的 84 格数（温度/风量为 2 行组件占 2 格），
 * fixed=true 表示固定显示不可隐藏（温度/风量/A/C 开关）。
 * 新增组件：加 enum 项 + 组件类 + AirConditionBarView 工厂注册表一行注册。
 */
enum class BarComponentType(
    val cellCount: Int,
    val fixed: Boolean
) {
    TEMPERATURE(2, true),
    WIND_LEVEL(2, true),
    AIR_RECYCLE(1, false),
    AIR_CLEAN(1, false),
    WIND_MODE(1, false),
    AIR_CONDITION_SWITCH(1, true),
    REAR_BLOWER(1, false),
    MULTI_VENT(1, false),
    SEAT_CONTROL(2, false)
}

/**
 * 悬浮条布局配置：order 为组件排列顺序（固定项也参与任意排序，仅不可隐藏），
 * 其余字段为可隐藏项的显示开关；默认全显示、按 enum 声明序排列。
 * 后续接入设置界面/持久化后，经 AirConditionBarView.reconfigure 应用。
 */
data class BarLayoutConfig(
    val order: List<BarComponentType> = BarComponentType.entries.toList(),
    val showAirRecycle: Boolean = true,
    val showAirClean: Boolean = true,
    val showWindMode: Boolean = true,
    val showRearBlower: Boolean = true,
    val showMultiVent: Boolean = true,
    val showSeatControl: Boolean = true
) {

    /** 组件是否显示：固定项恒显，其余按 show 开关 */
    fun isVisible(type: BarComponentType): Boolean = when (type) {
        BarComponentType.AIR_RECYCLE -> showAirRecycle
        BarComponentType.AIR_CLEAN -> showAirClean
        BarComponentType.WIND_MODE -> showWindMode
        BarComponentType.REAR_BLOWER -> showRearBlower
        BarComponentType.MULTI_VENT -> showMultiVent
        BarComponentType.SEAT_CONTROL -> showSeatControl
        else -> true
    }

    /**
     * 归一化为"最终参与布局"的组件列表：
     * 1. 按 order 顺序去重，过滤掉隐藏项；
     * 2. 补齐缺失的固定 3 项（按 enum 声明序追加尾部）；
     * 3. 可见格数超 [MAX_VISIBLE_CELLS] 时按 order 优先级从尾部截掉非固定项（正常由未来设置界面保证上限）。
     */
    fun normalized(): List<BarComponentType> {
        val ordered = order.distinct()
        val missingFixed = BarComponentType.entries.filter { it.fixed && it !in ordered }
        var visible = (ordered + missingFixed).filter { isVisible(it) }
        var cells = visible.sumOf { it.cellCount }
        if (cells > MAX_VISIBLE_CELLS) {
            val overflow = visible.reversed().filter { !it.fixed }
            for (type in overflow) {
                if (cells <= MAX_VISIBLE_CELLS) break
                visible = visible - type
                cells -= type.cellCount
            }
        }
        return visible
    }

    companion object {
        /** 可见格数上限：全部 9 类组件共 12 格，格宽按比例缩放可全部容纳，不再截断右侧按钮 */
        const val MAX_VISIBLE_CELLS = 12

        /** 条总宽度 px */
        const val BAR_WIDTH = 960
        /** 固定间隔 px */
        const val GAP = 3
        /** 格宽上限 px */
        const val MAX_CELL_WIDTH = 100

        /**
         * 按可见格数等比计算布局：格宽随按钮增减缩放，间隔固定，条始终铺满 [BAR_WIDTH]。
         * 格宽超过上限时超出空间回填间隔，避免按钮过扁。
         */
        fun computeCellLayout(cellCount: Int): CellLayout {
            var gap = GAP
            var cellWidth = (BAR_WIDTH - (cellCount + 1) * gap) / cellCount
            if (cellWidth > MAX_CELL_WIDTH) {
                cellWidth = MAX_CELL_WIDTH
                gap = (BAR_WIDTH - cellCount * cellWidth) / (cellCount + 1)
            }
            val remainder = BAR_WIDTH - (cellCount + 1) * gap - cellCount * cellWidth
            return CellLayout(cellWidth, gap, gap + remainder)
        }
    }
}

/** 空调栏布局参数：格宽、间隔、末尾间隔（吸收取整余数，保证总宽恰为 960）。 */
data class CellLayout(val cellWidth: Int, val gap: Int, val endGap: Int)
