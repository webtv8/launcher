package com.hsae.d531mc.launcher.ui.utils
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
/**
 * 主页底部快捷栏槽位管理（列数 4/6/8 切换）。
 *
 * home_shortcut.xml 仅保留容器 ll_select_home_style_cute_bg（被 home_screen.xml 与
 * home_sliding_choose.xml 各自 include）；全部槽位（含第 1 槽）由本类动态生成，
 * 两处宿主分别持有 ShortcutBarHelper 实例、分别注入列数，可重复调用（列数切换时重建）。
 *
 * 槽位结构：第 1 槽固定"全部菜单"入口（isFixedAllMenu，不可编辑）；
 * 第 2~N 槽可编辑、可持久化。每槽两套主题变体：
 * 主题0/2 竖排（图标+标题）、主题1 other 变体（图标+标题，默认 GONE）。
 *
 * 图标显式尺寸（分主题计算，等比 4/列数，顶部对齐，弃用 scaleX/scaleY 与背景拉伸）：
 * 主题0/2 原图标 200×214 → 宽 slotW×200/214、高 slotW（即 214×4/cols，与槽宽基准同值）；
 * 主题1 原图标 214×220 → 宽 slotW、高 slotW×220/214。
 * 文字按原版比例位于图标底部预留带内（主题0 marginTop=176×slotW/214、主题1=160×slotW/214），
 * 4 列时全部还原固有尺寸，存量行为不变。
 */
class ShortcutBarHelper(private val context: Context) {

    class Slot(
        val container: LinearLayout,
        val normalItem: ViewGroup,
        val normalIcon: ImageView,
        val normalTitle: TextView,
        val otherItem: ViewGroup,
        val otherIcon: ImageView,
        val otherTitle: TextView,
        val isFixedAllMenu: Boolean
    )

    var slots: List<Slot> = ArrayList()
        private set

    private val generatedViews = ArrayList<LinearLayout>()

    companion object {
        const val BASE_SLOT_WIDTH = 214
        const val SLOT_GAP = 12
        const val SLOT_HEIGHT = 220

        /** 主题0/2 原图标 200×214 */
        const val BASE_ICON_W_THEME0 = 200
        const val BASE_ICON_H_THEME0 = 214

        /** 主题1 原图标 214×220 */
        const val BASE_ICON_W_THEME1 = 214
        const val BASE_ICON_H_THEME1 = 220
        const val BASE_NORMAL_TITLE_MARGIN = 176
        const val BASE_OTHER_TITLE_MARGIN = 160

        fun slotWidth(columns: Int): Int = when (columns) {
            6 -> 142
            8 -> 103
            else -> 214
        }

        /** 主题0/2 图标宽：200×4/cols（基准槽宽 214 → 200） */
        fun normalIconWidth(slotWidth: Int): Int = slotWidth * BASE_ICON_W_THEME0 / BASE_SLOT_WIDTH

        /** 主题0/2 图标高：214×4/cols（与槽宽基准同值 214，故等于 slotWidth） */
        fun normalIconHeight(slotWidth: Int): Int = slotWidth * BASE_ICON_H_THEME0 / BASE_SLOT_WIDTH

        /** 主题1 图标高：220×4/cols（宽即槽宽 slotW=214×4/cols） */
        fun otherIconHeight(slotWidth: Int): Int = slotWidth * BASE_ICON_H_THEME1 / BASE_SLOT_WIDTH

        fun normalTitleMarginTop(slotWidth: Int): Int =
            BASE_NORMAL_TITLE_MARGIN * slotWidth / BASE_SLOT_WIDTH

        fun otherTitleMarginTop(slotWidth: Int): Int =
            BASE_OTHER_TITLE_MARGIN * slotWidth / BASE_SLOT_WIDTH
    }

    /**
     * 按列数生成全部槽位（第 1 槽固定全部菜单 + 第 2~N 槽可编辑）。
     * 可重复调用（列数切换时先移除旧槽再重建）。
     */
    fun apply(container: LinearLayout, columns: Int): List<Slot> {
        val width = slotWidth(columns)
        for (v in generatedViews) {
            container.removeView(v)
        }
        generatedViews.clear()

        val list = ArrayList<Slot>()
        for (i in 0 until columns) {
            val slot = buildSlot(width, columns)
            container.addView(slot)
            generatedViews.add(slot)
            list.add(
                Slot(
                    slot, slot.getChildAt(0) as ViewGroup,
                    (slot.getChildAt(0) as ViewGroup).getChildAt(0) as ImageView,
                    (slot.getChildAt(0) as ViewGroup).getChildAt(1) as TextView,
                    slot.getChildAt(1) as ViewGroup,
                    (slot.getChildAt(1) as ViewGroup).getChildAt(0) as ImageView,
                    (slot.getChildAt(1) as ViewGroup).getChildAt(1) as TextView,
                    i == 0
                )
            )
        }
        slots = list
        return list
    }

    /** 生成单槽：主题0/2 竖排变体（图标显式尺寸 200×214 等比）+ 主题1 other 变体（214×220 等比） */
    private fun buildSlot(width: Int, columns: Int): LinearLayout {
        val scale = GridColumnsManager.getScale(columns)
        val slot = LinearLayout(context)
        slot.orientation = LinearLayout.VERTICAL
        slot.gravity = Gravity.CENTER_HORIZONTAL
        val slotLp = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.FILL_PARENT)
        slotLp.rightMargin = SLOT_GAP
        slot.layoutParams = slotLp

        // 主题0/2 变体：竖排 图标（显式尺寸、顶部对齐）+ 标题（带内比例 marginTop）
        val normalItem = RelativeLayout(context)
        normalItem.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val icon = ImageView(context)
        icon.layoutParams = ViewGroup.LayoutParams(
            normalIconWidth(width), normalIconHeight(width)
        )
        val title = TextView(context)
        title.textSize = GridColumnsManager.textSize(scale)
        title.gravity = Gravity.CENTER
        title.setSingleLine(true)
        val titleLp = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        titleLp.topMargin = normalTitleMarginTop(width)
        titleLp.addRule(RelativeLayout.CENTER_HORIZONTAL)
        title.layoutParams = titleLp
        normalItem.addView(icon)
        normalItem.addView(title)

        // 主题1 变体：图标（214×220 等比，防 background 水平拉伸）+ 标题（默认 GONE）
        val otherItem = RelativeLayout(context)
        otherItem.gravity = Gravity.CENTER_HORIZONTAL
        otherItem.visibility = View.GONE
        val otherLp = LinearLayout.LayoutParams(width, SLOT_HEIGHT)
        otherItem.layoutParams = otherLp
        val iconOther = ImageView(context)
        iconOther.setImageResource(R.drawable.public_second_icon_selector)
        iconOther.layoutParams = ViewGroup.LayoutParams(width, otherIconHeight(width))
        val titleOther = TextView(context)
        titleOther.textSize = GridColumnsManager.textSize(scale)
        titleOther.gravity = Gravity.CENTER
        titleOther.setSingleLine(true)
        val titleOtherLp = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        titleOtherLp.topMargin = otherTitleMarginTop(width)
        titleOtherLp.addRule(RelativeLayout.CENTER_HORIZONTAL)
        titleOther.layoutParams = titleOtherLp
        otherItem.addView(iconOther)
        otherItem.addView(titleOther)

        slot.addView(normalItem)
        slot.addView(otherItem)
        return slot
    }
}
