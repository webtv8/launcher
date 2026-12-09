package com.hsae.d531mc.launcher.ui.theme.view

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 通用卡片容器：竖向 [LinearLayout]，宽 match_parent（默认高 wrap_content，外部可覆盖），
 * 10% 透明白背景 + 1px 20% 透明白边框、18px 圆角，本体无 padding。
 *
 * 可选标题：[setTitle] 非空时顶部显示标题（padding 32、32px 白字）及 1px #33FFFFFF 通栏分隔条；
 * 外部 [addView] 的子元素统一路由进内容区（默认 padding 32）。
 */
class CardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    private val contentView = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(CONTENT_PADDING, CONTENT_PADDING, CONTENT_PADDING, CONTENT_PADDING)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }
    private var titleView: TextView? = null
    private var titleDivider: View? = null

    init {
        orientation = VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.parseColor(BG_COLOR))
            setStroke(STROKE_WIDTH, Color.parseColor(STROKE_COLOR))
            cornerRadius = CORNER_RADIUS
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        // 必须用 3 参数形式：1/2 参数重载内部会虚分派回本类 addView，导致 contentView 成为自己的子节点
        super.addView(contentView, 0, contentView.layoutParams)
    }

    /** 设置标题：非空时顶部显示标题与分隔条；空时移除。 */
    fun setTitle(title: CharSequence?) {
        titleView?.let { super.removeView(it) }
        titleDivider?.let { super.removeView(it) }
        titleView = null
        titleDivider = null
        if (title.isNullOrEmpty()) return
        val newTitle = TextView(context).apply {
            text = title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, TITLE_TEXT_SIZE)
            setPadding(TITLE_PADDING, TITLE_PADDING, TITLE_PADDING, TITLE_PADDING)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val newDivider = View(context).apply {
            setBackgroundColor(Color.parseColor(TITLE_DIVIDER_COLOR))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TITLE_DIVIDER_HEIGHT
            )
        }
        titleView = newTitle
        titleDivider = newDivider
        // 标题/分隔条为卡片直接子元素，置于内容区之上；同样必须用 3 参数形式，避免虚分派进内容区
        super.addView(newTitle, 0, newTitle.layoutParams)
        super.addView(newDivider, 1, newDivider.layoutParams)
    }

    /** 可选将内容区高度填满卡片；默认自适应，供带权重的滚动列表使用。 */
    fun setContentFillParent(fill: Boolean) {
        contentView.layoutParams = contentView.layoutParams.apply {
            height = if (fill) LayoutParams.MATCH_PARENT else LayoutParams.WRAP_CONTENT
        }
    }

    /** 子元素统一路由到内容区。 */
    override fun addView(child: View?) {
        contentView.addView(child)
    }

    override fun addView(child: View?, index: Int) {
        contentView.addView(child, index)
    }

    override fun addView(child: View?, params: ViewGroup.LayoutParams?) {
        contentView.addView(child, params)
    }

    override fun addView(child: View?, index: Int, params: ViewGroup.LayoutParams?) {
        contentView.addView(child, index, params)
    }

    companion object {
        // 背景：10% 白；边框：1px 20% 白；圆角 18；内容区默认 padding 32
        private const val BG_COLOR = "#1AFFFFFF"
        private const val STROKE_WIDTH = 1
        private const val STROKE_COLOR = "#33FFFFFF"
        private const val CORNER_RADIUS = 18f
        private const val CONTENT_PADDING = 32
        // 标题：padding 32、32px 白字；标题分隔条 1px 20% 白
        private const val TITLE_PADDING = 32
        private const val TITLE_TEXT_SIZE = 32f
        private const val TITLE_DIVIDER_COLOR = "#33FFFFFF"
        private const val TITLE_DIVIDER_HEIGHT = 1
    }
}
