package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils

/**
 * 悬浮条共享单元格工厂：按主题规则固定格子尺寸（84×84、左 margin 3）与卡片样式
 * （1dp 12% 白描边、18 圆角、10% 白背景），供各组件复用。
 */
object BarCells {
    const val DISABLED_ALPHA = 0.5f
    const val BAR_HEIGHT = 130

    /** 格子基准尺寸与高度：84（高度固定，宽度按可见格数动态调整） */
    const val CELL_SIZE = 84

    /** 当前格宽：由 AirConditionBarView.rebuild 按可见格数等比计算，默认取基准值 */
    @JvmStatic
    var cellWidth: Int = CELL_SIZE

    /** 固定间隔：3（格宽变化时间隔恒定，避免按钮稀疏或被截断） */
    const val CELL_MARGIN = 3

    /** 2 格组件宽度：84*2+3=171 */
    const val GROUP2_WIDTH = CELL_SIZE * 2 + CELL_MARGIN

    /** 条上下 padding：6 */
    const val BAR_PADDING = 6

    /** 2 行组件第二行行高：130-6*2-84=34（第一行方形按钮占 84），图标经 CENTER_INSIDE 自适应缩放 */
    const val ROW_HEIGHT = (BAR_HEIGHT - BAR_PADDING * 2) - CELL_SIZE

    /** 卡片描边：1dp 12% 白 */
    private const val CARD_STROKE_COLOR = "#1FFFFFFF"

    /** 卡片背景：10% 白 */
    private const val CARD_BG_COLOR = "#1AFFFFFF"

    /** 禁用态图标置灰色：#FF888888（对照旧实现 updateViewOnIgnStatusChange 置灰色值） */
    private const val DISABLED_TINT_COLOR = "#FF888888"

    private const val TAG = "BarCells"
    private val isAvc = LauncherUtils.isAvcDevice()

    /** AVC / 非 AVC 图标映射入口；当前素材共用一套，后续按 isAvc 指向不同资源即可 */
    fun barIcon(normal: Int): Int = if (isAvc) normal else normal

    /** 单格占位参数（宽按可见格数等比、高固定 84，左 margin 为间隔） */
    fun cellParams(gap: Int = CELL_MARGIN): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(cellWidth, CELL_SIZE).apply { marginStart = gap }

    /** 图标卡片背景：18 圆角、10% 白底、1dp 12% 白描边 */
    fun iconCardBackground(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 18f
        setColor(Color.parseColor(CARD_BG_COLOR))
        setStroke(1, Color.parseColor(CARD_STROKE_COLOR))
    }

    /**
     * 激活态图标卡片背景：18 圆角、主题底色（默认 tk_nb_theme_blue，个别组件如净化用绿色）、
     * 1dp 12% 白描边。开关类打开态与点击类按压态共用。
     */
    fun iconCardBackground(
        context: Context,
        active: Boolean,
        activeColorRes: Int = R.color.tk_nb_theme_blue
    ): GradientDrawable =
        if (active) GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18f
            setColor(context.resources.getColor(activeColorRes))
            setStroke(1, Color.parseColor(CARD_STROKE_COLOR))
        } else iconCardBackground()

    /** 图标置灰/恢复：enabled=false 加灰色 filter，true 清除（IGN/ACC 禁用态统一入口） */
    fun applyEnabledTint(view: ImageView, enabled: Boolean) {
        if (enabled) view.clearColorFilter()
        else view.setColorFilter(Color.parseColor(DISABLED_TINT_COLOR))
    }

    /**
     * 开关类 1 格图标统一渲染：enabled=false 强制普通卡片背景并置灰；
     * enabled=true 按 active 高亮（打开态主题底色卡片，activeColorRes 可覆盖）并恢复原色。
     */
    fun renderSwitchCard(
        icon: ImageView,
        context: Context,
        active: Boolean,
        enabled: Boolean,
        activeColorRes: Int = R.color.tk_nb_theme_blue
    ) {
        icon.background = if (enabled) iconCardBackground(context, active, activeColorRes) else iconCardBackground()
        applyEnabledTint(icon, enabled)
    }

    /**
     * 点击类按压效果：卡片背景使用 tk_nb_bar_card_selector（按压变主题蓝）。
     * 禁用态（IGN OFF）按压不闪蓝由 selector 的 state_enabled 首项保证，
     * render 时同步 view.isEnabled 即可，无需代码控制背景。
     */

    fun createGroup(context: Context, weight: Float): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, BAR_HEIGHT, weight)
    }

    /**
     * 2 格组件容器：宽随内部格子与动态间隔决定（由调用方经组件内布局自然形成），
     * 垂直顶部对齐容纳上下两行（顶部网格对齐），行内容水平居中。
     * 容器自身不带 margin：组间距由组内第一个格子的动态间隔承担（新动态间隔模型）。
     */
    fun createGroup2(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, BAR_HEIGHT
        )
    }

    /** 2 行组件内部行：水平排列，高度可指定（默认第二行 ROW_HEIGHT，按钮行传 CELL_SIZE） */
    fun createRow(context: Context, height: Int = ROW_HEIGHT): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, height
        )
    }

    fun createIcon(
        context: Context,
        resId: Int,
        state: BarState,
        name: String,
        gap: Int = CELL_MARGIN,
        onClick: (() -> Unit)? = null
    ): ImageView =
        ImageView(context).apply {
            setImageResource(barIcon(resId))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            background = iconCardBackground()
            layoutParams = cellParams(gap)
            if (onClick != null) {
                // IGN OFF 时所有控制禁用（与旧条 onClick 入口 mIsIgnOn 门禁口径一致）
                setOnClickListener {
                    LogUtils.i(TAG, "$name clicked, ignOn=${state.ignOn}")
                    if (state.ignOn) onClick()
                    else LogUtils.w(TAG, "$name ignored: ign off")
                }
            }
        }

    /**
     * 2 行组件内的图标：行高默认 34（第二行），square=true 时 84×84 方形（按钮行）。
     * card=true 套用按压 selector 卡片背景（点击类按钮）；card=false 为纯状态小图标（雪花/风扇）。
     * onClick 非 null 时与 createIcon 一致施加 IGN 门禁；按压反馈由 selector + isEnabled 控制。
     * name 为按钮标识，点击日志用。
     */
    fun createRowIcon(
        context: Context,
        resId: Int,
        width: Int,
        startMargin: Int = CELL_MARGIN,
        card: Boolean = false,
        square: Boolean = false,
        state: BarState? = null,
        name: String = "",
        onClick: (() -> Unit)? = null
    ): ImageView =
        ImageView(context).apply {
            setImageResource(barIcon(resId))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            if (card) background = context.resources.getDrawable(R.drawable.tk_nb_bar_card_selector)
            layoutParams = LinearLayout.LayoutParams(width, if (square) CELL_SIZE else ROW_HEIGHT).apply {
                marginStart = startMargin
            }
            if (onClick != null && state != null) {
                setOnClickListener {
                    LogUtils.i(TAG, "$name clicked, ignOn=${state.ignOn}")
                    if (state.ignOn) onClick()
                    else LogUtils.w(TAG, "$name ignored: ign off")
                }
            }
        }

    /** 温度数字文本：32sp 白色 */
    fun createTemperatureText(context: Context): TextView = TextView(context).apply {
        gravity = Gravity.CENTER
        textSize = 32f
        setTextColor(Color.WHITE)
        includeFontPadding = false
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    /** 温度单位 °C 文本：20sp 白色 */
    fun createUnitText(context: Context): TextView = TextView(context).apply {
        text = context.resources.getString(R.string.widget_weather_temperature_C)
        gravity = Gravity.CENTER
        textSize = 20f
        setTextColor(Color.WHITE)
        includeFontPadding = false
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = 2 }
    }
}
