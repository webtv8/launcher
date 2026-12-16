package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/**
 * 空调控制（2 格，宽 171）2 行布局：
 * 第 1 行 84×84 方形左右箭头调温（按压 selector 变蓝）；第 2 行（高 34）小雪花（随 A/C 开关显隐）
 * + 温度数字（32sp）+ °C（20sp）。
 * HI(>27)/LO(<17)/OFF(风量 0) 时隐藏 °C；enabled=false(IGN OFF) 时箭头/雪花置灰、文字变灰、按压无反馈。
 */
class TemperatureComponent(
    private val context: Context,
    private val gap: Int,
    private val gapInner: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var ivLeft: ImageView
    private lateinit var ivRight: ImageView
    private lateinit var ivSnow: ImageView
    private lateinit var tvTemperature: TextView
    private lateinit var tvUnit: TextView

    override fun bind(container: LinearLayout) {
        val group = BarCells.createGroup2(context)
        val arrowRow = BarCells.createRow(context, BarCells.CELL_SIZE).apply {
            // 动态间隔模型：每个 84 格前都有间隔（含组内第一个格子）
            ivLeft = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_left, BarCells.cellWidth,
                card = true, square = true, state = state, name = "temp_minus",
                startMargin = gap
            ) {
                callbackProvider()?.onTemperatureChange(-0.5)
            }
            addView(ivLeft)
            ivRight = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_right, BarCells.cellWidth,
                card = true, square = true, state = state, name = "temp_plus",
                startMargin = gapInner
            ) {
                callbackProvider()?.onTemperatureChange(0.5)
            }
            addView(ivRight)
        }
        val tempRow = BarCells.createRow(context).apply {
            ivSnow = BarCells.createRowIcon(context, R.drawable.tk_nb_icon_snow, SNOW_SIZE, SNOW_START_MARGIN)
            addView(ivSnow)
            addView(View(context).apply {
                layoutParams = LinearLayout.LayoutParams(SNOW_GAP, SNOW_GAP)
            })
            tvTemperature = BarCells.createTemperatureText(context)
            addView(tvTemperature)
            tvUnit = BarCells.createUnitText(context)
            addView(tvUnit)
        }
        group.addView(arrowRow)
        group.addView(tempRow)
        container.addView(group)
    }

    override fun render(state: BarState) {
        // 禁用置灰（IGN OFF）：箭头/雪花 filter 置灰、文字变灰、按钮 isEnabled 同步（按压不闪蓝）
        ivLeft.isEnabled = state.enabled
        ivRight.isEnabled = state.enabled
        BarCells.applyEnabledTint(ivLeft, state.enabled)
        BarCells.applyEnabledTint(ivRight, state.enabled)
        BarCells.applyEnabledTint(ivSnow, state.enabled)
        val textColor = if (state.enabled) Color.WHITE else DISABLED_TEXT_COLOR
        tvTemperature.setTextColor(textColor)
        tvUnit.setTextColor(textColor)
        ivSnow.visibility = if (state.airConditionOn) View.VISIBLE else View.INVISIBLE
        val unitVisible: Boolean
        tvTemperature.text = when {
            state.windLevel == 0 -> {
                unitVisible = false
                "OFF"
            }
            state.temperature > 27 -> {
                unitVisible = false
                "HI"
            }
            state.temperature < 17 -> {
                unitVisible = false
                "LO"
            }
            else -> {
                unitVisible = true
                String.format("%.1f", state.temperature)
            }
        }
        tvUnit.visibility = if (unitVisible) View.VISIBLE else View.GONE
    }

    companion object {
        /** 禁用态文字置灰色：#FF888888（对照旧实现 updateViewOnIgnStatusChange 置灰色值） */
        private const val DISABLED_TEXT_COLOR = -7829368

        /** 小雪花图标显示尺寸：24（素材 24×24） */
        private const val SNOW_SIZE = 24

        /** 第 2 行首图标左 margin：3 */
        private const val SNOW_START_MARGIN = 3

        /** 小雪花与温度数字间隔：6 */
        private const val SNOW_GAP = 6
    }
}
