package com.hsae.d531mc.launcher.ui.theme.view

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import com.hsae.d531mc.launcher.ui.R

/**
 * iOS 风格开关：滑轨 80×40（r20 圆角），白色圆点直径 36、上下居中、左右 margin 3；
 * 关在滑轨左、开在滑轨右，点击切换带滑动动画。
 * 开/关背景色可通过 [setOnColor] / [setOffColor] 自定义，状态变化通过 [setOnStateChangedListener] 回调。
 */
class IOSSwitch(context: Context) : FrameLayout(context) {
    private val trackDrawable = GradientDrawable().apply { cornerRadius = TRACK_RADIUS }
    private val dot: View
    private var onColor = context.resources.getColor(ON_COLOR)
    private var offColor = Color.parseColor(OFF_COLOR)
    private var stateChangedListener: ((Boolean) -> Unit)? = null

    var isOpen = false
        private set

    init {
        background = trackDrawable
        dot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
            layoutParams = FrameLayout.LayoutParams(DOT_SIZE, DOT_SIZE, Gravity.CENTER_VERTICAL)
            // 关闭态：圆点贴左，x = 左 margin
            translationX = DOT_MARGIN.toFloat()
        }
        addView(dot)
        trackDrawable.setColor(offColor)
        setOnClickListener { setOpen(!isOpen) }
    }

    /** 强制固定滑轨尺寸，避免父容器按子圆点测量成 36×36。 */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(TRACK_WIDTH, TRACK_HEIGHT)
        val dotSpec = MeasureSpec.makeMeasureSpec(DOT_SIZE, MeasureSpec.EXACTLY)
        dot.measure(dotSpec, dotSpec)
    }

    /** 设置开关状态；animate=true 时圆点带滑动动画，状态变化触发回调。 */
    fun setOpen(open: Boolean, animate: Boolean = true) {
        if (open == isOpen) return
        isOpen = open
        trackDrawable.setColor(if (open) onColor else offColor)
        // 开：x = 右 margin 位置；关：x = 左 margin 位置
        val targetX = (if (open) TRACK_WIDTH - DOT_SIZE - DOT_MARGIN else DOT_MARGIN).toFloat()
        if (animate) {
            ObjectAnimator.ofFloat(dot, "translationX", dot.translationX, targetX).apply {
                duration = ANIM_DURATION
                start()
            }
        } else {
            dot.translationX = targetX
        }
        stateChangedListener?.invoke(open)
    }

    /** 自定义打开态滑轨背景色。 */
    fun setOnColor(color: Int) {
        onColor = color
        if (isOpen) trackDrawable.setColor(color)
    }

    /** 自定义关闭态滑轨背景色。 */
    fun setOffColor(color: Int) {
        offColor = color
        if (!isOpen) trackDrawable.setColor(color)
    }

    /** 状态变化回调。 */
    fun setOnStateChangedListener(listener: ((Boolean) -> Unit)?) {
        stateChangedListener = listener
    }

    companion object {
        // 滑轨 80×40、r20；圆点 36、左右 margin 3；动画 150ms
        private const val TRACK_WIDTH = 80
        private const val TRACK_HEIGHT = 40
        private const val TRACK_RADIUS = 20f
        private const val DOT_SIZE = 36
        private const val DOT_MARGIN = 3
        // 打开态：主题蓝（colors.xml 的 tk_nb_theme_blue）
        private val ON_COLOR = R.color.tk_nb_theme_blue
        private const val OFF_COLOR = "#FFCCCCCC"
        private const val ANIM_DURATION = 150L
    }
}
