package com.hsae.d531mc.launcher.ui.theme.view

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.AppIconSource
import com.hsae.d531mc.launcher.ui.theme.utils.BuiltinIconFactory
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyAppManager

/**
 * 通用应用图标格组件。
 *
 * 整格自包含：102×102 卡片 + 代码生成的圆角背景 + 48×48 图标 + 底部标题，
 * 外部可直接持有本组件并设置图标、标题、点击，或只传包名由 [AppIconSource]
 * 自动匹配图标/标题并走 startIconIntent 启动。
 * 第三方应用直接显示原生 app 图标；未安装或取图异常时图标区透明。
 */
class AppIconSlotView(
    context: Context,
    private val source: AppIconSource = AppIconSource.get(context)
) : FrameLayout(context) {

    private val iconView: ImageView
    private val titleView: TextView
    private var boundBean: IconBean? = null
    private var clickListener: OnClickListener? = null
    private var longClickListener: OnLongClickListener? = null

    init {
        layoutParams = LinearLayout.LayoutParams(SLOT_SIZE, SLOT_SIZE).apply {
            leftMargin = SLOT_LEFT_MARGIN
        }
        background = context.resources.getDrawable(R.drawable.tk_home_slot_card_selector)

        iconView = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ICON_SIZE, ICON_SIZE, Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = ICON_TOP_MARGIN }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        addView(iconView)

        titleView = TextView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply { bottomMargin = TITLE_BOTTOM_MARGIN }
            setTextColor(Color.WHITE)
            textSize = TITLE_TEXT_SIZE
            setSingleLine(true)
        }
        addView(titleView)

        setOnClickListener { dispatchClick() }
        setOnLongClickListener { dispatchLongClick() }
        resetToPlaceholder()
    }

    /** 只传包名：自动匹配标题与图标，点击走 startIconIntent。未匹配到则回到加号占位。 */
    fun setPackageName(packageName: String?) {
        val bean = source.find(packageName)
        if (bean == null) {
            resetToPlaceholder()
        } else {
            setIconBean(bean)
        }
    }

    /** 已有 IconBean 时跳过查找，直接绑定。 */
    fun setIconBean(bean: IconBean) {
        boundBean = bean
        titleView.text = bean.name ?: ""
        renderIcon(bean)
    }

    fun setIcon(drawable: Drawable?) {
        iconView.setImageDrawable(drawable)
    }

    fun setIcon(resId: Int) {
        iconView.setImageResource(resId)
    }

    fun setTitle(text: CharSequence?) {
        titleView.text = text ?: ""
    }

    /**
     * 外部点击监听；非空时优先于此前的包名启动逻辑，传 null 则恢复按绑定 bean 启动。
     */
    fun setClickListener(listener: View.OnClickListener?) {
        clickListener = listener
    }

    /** 外部长按监听；未设置时长按消费事件但不执行动作。 */
    fun setLongClickListener(listener: View.OnLongClickListener?) {
        longClickListener = listener
    }

    /** 恢复空槽位的加号占位：清空标题、绑定与点击监听。 */
    fun resetToPlaceholder() {
        boundBean = null
        clickListener = null
        longClickListener = null
        iconView.background = null
        iconView.setImageResource(R.drawable.tk_nb_icon_plus)
        titleView.text = ""
    }

    /** 数据源刷新后按原包名重新匹配最新 bean。 */
    fun rebind() {
        val packageName = boundBean?.packageName ?: return
        val fresh = source.find(packageName) ?: return
        boundBean = fresh
        titleView.text = fresh.name ?: ""
        renderIcon(fresh)
    }

    fun getIconView(): ImageView = iconView

    fun getTitleView(): TextView = titleView

    fun getBoundPackageName(): String? = boundBean?.packageName

    private fun dispatchClick() {
        val listener = clickListener
        if (listener != null) {
            listener.onClick(this)
            return
        }
        boundBean?.let { bean ->
            if (bean.notEnable) {
                source.start(bean)
            }
        }
    }

    private fun dispatchLongClick(): Boolean {
        val listener = longClickListener ?: return true
        listener.onLongClick(this)
        return true
    }

    private fun renderIcon(bean: IconBean) {
        iconView.background = null
        if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
            renderThirdPartyIcon(bean.packageName)
        } else if (bean.resource != 0) {
            val drawable = BuiltinIconFactory.getIcon(context, bean.resource)
            if (drawable != null) {
                iconView.setImageDrawable(drawable)
            } else {
                iconView.setImageResource(bean.resource)
            }
        } else {
            iconView.setImageResource(R.drawable.tk_nb_icon_plus)
        }
    }

    /** 第三方直接用原生 app 图标；未安装或取图异常时图标区透明（卡片背景保留）。 */
    private fun renderThirdPartyIcon(packageName: String?) {
        if (packageName.isNullOrEmpty() || !ThirdPartyAppManager.isInstalled(context, packageName)) {
            iconView.setImageDrawable(null)
            return
        }
        try {
            iconView.setImageDrawable(context.packageManager.getApplicationIcon(packageName))
        } catch (e: Exception) {
            LogUtils.e(TAG, "getApplicationIcon($packageName) failed: ${e.message}")
            iconView.setImageDrawable(null)
        }
    }

    companion object {
        private const val TAG = "AppIconSlotView"
        private const val SLOT_SIZE = 102
        private const val SLOT_LEFT_MARGIN = 16
        private const val ICON_SIZE = 48
        private const val ICON_TOP_MARGIN = 16
        private const val TITLE_BOTTOM_MARGIN = 16
        private const val TITLE_TEXT_SIZE = 14f
        private const val CARD_CORNER_RADIUS = 18f
        private const val CARD_STROKE_WIDTH = 1
        private const val CARD_BG_COLOR = "#80000000"
        private const val CARD_STROKE_COLOR = "#1FFFFFFF"

        /** 卡片背景：18px 圆角、50% 黑底、1px 12% 白描边（对应原 tk_home_slot_card_bg）。 */
        private fun slotCardBackground(): GradientDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = CARD_CORNER_RADIUS
            setColor(Color.parseColor(CARD_BG_COLOR))
            setStroke(CARD_STROKE_WIDTH, Color.parseColor(CARD_STROKE_COLOR))
        }
    }
}
