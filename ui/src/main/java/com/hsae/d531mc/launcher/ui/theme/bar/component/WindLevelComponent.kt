package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/**
 * 风量控制（2 格，宽 171）2 行布局：
 * 第 1 行 84×84 方形减/加号调风量（按压 selector 变蓝）；第 2 行（高 34）小风扇 + 风量点阵。
 * 点阵 8 个点（8×12、圆角 r4、点间隔 6），与 fan 间隔 6；
 * 打开态主题蓝 R.color.tk_nb_theme_blue，关闭态 22% 透明白，第 N 档点亮前 N 个点；
 * enabled=false(IGN OFF) 时加减/风扇图标置灰、点阵全灭、按压无反馈。
 */
class WindLevelComponent(
    private val context: Context,
    private val gap: Int,
    private val gapInner: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var ivMinus: ImageView
    private lateinit var ivPlus: ImageView
    private lateinit var ivFan: ImageView
    private val dots = mutableListOf<View>()
    private val dotOn: GradientDrawable
    private val dotOff: GradientDrawable

    init {
        dotOn = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = CORNER_RADIUS
            setColor(context.resources.getColor(R.color.tk_nb_theme_blue))
        }
        dotOff = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = CORNER_RADIUS
            setColor(Color.parseColor(DOT_OFF_COLOR))
        }
    }

    override fun bind(container: LinearLayout) {
        val group = BarCells.createGroup2(context)
        val buttonRow = BarCells.createRow(context, BarCells.CELL_SIZE).apply {
            // 动态间隔模型：每个 84 格前都有间隔（含组内第一个格子）
            ivMinus = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_minus, BarCells.cellWidth,
                card = true, square = true, state = state, name = "wind_minus",
                startMargin = gap
            ) {
                callbackProvider()?.onWindLevelChange(-1)
            }
            addView(ivMinus)
            ivPlus = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_plus, BarCells.cellWidth,
                card = true, square = true, state = state, name = "wind_plus",
                startMargin = gapInner
            ) {
                callbackProvider()?.onWindLevelChange(1)
            }
            addView(ivPlus)
        }
        val levelRow = BarCells.createRow(context).apply {
            ivFan = BarCells.createRowIcon(context, R.drawable.tk_nb_icon_fan, FAN_SIZE, FAN_START_MARGIN)
            addView(ivFan)
            addView(View(context).apply {
                layoutParams = LinearLayout.LayoutParams(FAN_GAP, FAN_GAP)
            })
            addView(buildDotsRow())
        }
        group.addView(buttonRow)
        group.addView(levelRow)
        container.addView(group)
    }

    private fun buildDotsRow(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        repeat(DOTS) { i ->
            addView(View(context).apply {
                layoutParams = LinearLayout.LayoutParams(DOT_WIDTH, DOT_HEIGHT).apply {
                    if (i > 0) marginStart = DOTS_GAP
                }
                background = dotOff
                dots.add(this)
            })
        }
    }

    override fun render(state: BarState) {
        // 禁用置灰（IGN OFF）：加减/风扇图标置灰、点阵全灭、按钮 isEnabled 同步（按压不闪蓝）；恢复按风量点亮
        ivMinus.isEnabled = state.enabled
        ivPlus.isEnabled = state.enabled
        BarCells.applyEnabledTint(ivMinus, state.enabled)
        BarCells.applyEnabledTint(ivPlus, state.enabled)
        BarCells.applyEnabledTint(ivFan, state.enabled)
        val lit = if (state.enabled) state.windLevel.coerceIn(0, DOTS) else 0
        dots.forEachIndexed { i, v -> v.background = if (i < lit) dotOn else dotOff }
    }

    companion object {
        private const val DOTS = 8
        private const val DOT_WIDTH = 8
        private const val DOT_HEIGHT = 12
        private const val CORNER_RADIUS = 4f
        private const val DOTS_GAP = 6
        /** 小风扇图标显示尺寸：24（素材 24×24） */
        private const val FAN_SIZE = 24
        /** 第 2 行首图标左 margin：3 */
        private const val FAN_START_MARGIN = 3
        /** 小风扇与点阵间隔：6 */
        private const val FAN_GAP = 6
        /** 关闭态：22% 透明度白色 */
        private const val DOT_OFF_COLOR = "#38FFFFFF"
    }
}
