package com.hsae.d531mc.launcher.ui.theme.manager

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.core.event.BarLayoutChangedEvent
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarComponentType
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarLayoutConfig
import com.hsae.d531mc.launcher.ui.theme.utils.BarLayoutStore
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import com.hsae.d531mc.launcher.ui.theme.view.IOSSwitch
import de.greenrobot.event.EventBus

/**
 * 车机管家-导航栏管理页。
 *
 * 卡片「排序/显示」列出空调悬浮条的全部组件：固定项（温度/风量/A-C 开关）仅显示名称，
 * 可隐藏项右侧带 IOSSwitch；长按行拖拽排序。排序与开关写入 [BarLayoutStore]，
 * 并通过 [BarLayoutChangedEvent] 通知运行中的悬浮条即时重建。
 * 后排风扇项仅在 ku 车显示。
 */
class NavBarManageView(context: Context) : FrameLayout(context) {
    private var config: BarLayoutConfig = BarLayoutStore.load(context)
    private val rowContainer = ReorderLayout(context)

    init {
        setPadding(PAGE_PADDING, PAGE_PADDING, PAGE_PADDING, PAGE_PADDING)
        val card = CardView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
            setTitle(resources.getString(R.string.manager_nav_sort_title))
        }
        rowContainer.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        rowContainer.onOrderChanged = { order -> applyOrder(order) }
        card.addView(rowContainer)
        addView(card)
        rebuildRows()
    }

    /** 按持久化顺序重建列表行；非 ku 车不加入后排风扇行。 */
    private fun rebuildRows() {
        rowContainer.removeAllViews()
        for (type in config.order) {
            if (type == BarComponentType.REAR_BLOWER && !BarLayoutStore.isKuCar()) continue
            rowContainer.addView(createRow(type))
        }
    }

    private fun createRow(type: BarComponentType): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            tag = type
            // 行自身消费 DOWN 以建立 touch target（纯文字行否则收不到 MOVE/UP）
            isClickable = true
            setPadding(0, ITEM_PADDING, 0, ITEM_PADDING)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ITEM_MARGIN }
        }
        row.addView(TextView(context).apply {
            text = resources.getString(labelRes(type))
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, TITLE_TEXT_SIZE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (!type.fixed) {
            // 先回填状态再挂监听，避免程序化 setOpen 触发持久化
            val switch = IOSSwitch(context).apply {
                setOpen(config.isVisible(type), animate = false)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setOnStateChangedListener { open -> onVisibilityChanged(type, open) }
            }
            row.addView(switch)
        }
        return row
    }

    private fun onVisibilityChanged(type: BarComponentType, open: Boolean) {
        LogUtils.i(TAG, "visibility: $type -> $open")
        config = when (type) {
            BarComponentType.AIR_RECYCLE -> config.copy(showAirRecycle = open)
            BarComponentType.AIR_CLEAN -> config.copy(showAirClean = open)
            BarComponentType.WIND_MODE -> config.copy(showWindMode = open)
            BarComponentType.REAR_BLOWER -> config.copy(showRearBlower = open)
            else -> return
        }
        persist()
    }

    /** 拖拽后的顺序可能缺少未显示的行（如非 ku 车的后排风扇），按 enum 声明序补齐。 */
    private fun applyOrder(order: List<BarComponentType>) {
        val complete = (order + ALL_TYPES).distinct()
        LogUtils.i(TAG, "reorder: $complete")
        config = config.copy(order = complete)
        persist()
    }

    private fun persist() {
        BarLayoutStore.save(context, config)
        EventBus.getDefault().post(BarLayoutChangedEvent())
    }

    private fun labelRes(type: BarComponentType): Int = when (type) {
        BarComponentType.TEMPERATURE -> R.string.manager_nav_temp
        BarComponentType.WIND_LEVEL -> R.string.manager_nav_wind_level
        BarComponentType.AIR_RECYCLE -> R.string.manager_nav_air_recycle
        BarComponentType.AIR_CLEAN -> R.string.manager_nav_air_clean
        BarComponentType.WIND_MODE -> R.string.manager_nav_wind_mode
        BarComponentType.AIR_CONDITION_SWITCH -> R.string.manager_nav_ac_switch
        BarComponentType.REAR_BLOWER -> R.string.manager_nav_rear_blower
    }

    /**
     * 轻量竖向拖拽列表：短按/点击透传给子 View（保证 IOSSwitch 正常点击），
     * 长按 300ms 后进入拖拽，MOVE 按各子项中线换位，UP 回调最终顺序。
     * 不复用 DragGridView：其硬编码 960px/分页/WindowManager 影子面向宫格首页。
     */
    private class ReorderLayout(context: Context) : LinearLayout(context) {
        var onOrderChanged: ((List<BarComponentType>) -> Unit)? = null
        private val handler = Handler()
        private val longPressRunnable = Runnable { startDrag() }
        private var pendingRow: View? = null
        private var draggingRow: View? = null
        private var dragging = false
        private var intercepted = false

        init {
            orientation = VERTICAL
        }

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    pendingRow = rowAt(ev.x, ev.y)
                    intercepted = false
                    if (pendingRow != null) {
                        handler.removeCallbacks(longPressRunnable)
                        handler.postDelayed(longPressRunnable, LONG_PRESS_MS)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressRunnable)
                    // 长按已触发但手指没移动、尚未被父容器接管：自行消费 UP，避免开关误点击
                    if (dragging && !intercepted) {
                        finishDrag()
                        return true
                    }
                }
            }
            return super.dispatchTouchEvent(ev)
        }

        /** 长按触发后接管手势，框架会向原子 View（含 IOSSwitch）派发 CANCEL。 */
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (dragging) {
                intercepted = true
                return true
            }
            return super.onInterceptTouchEvent(ev)
        }

        override fun onTouchEvent(ev: MotionEvent): Boolean {
            if (!dragging) return super.onTouchEvent(ev)
            when (ev.action) {
                MotionEvent.ACTION_MOVE -> moveDraggingRow(ev.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> finishDrag()
            }
            return true
        }

        private fun rowAt(x: Float, y: Float): View? {
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (x >= child.left && x <= child.right && y >= child.top && y <= child.bottom) {
                    return child
                }
            }
            return null
        }

        private fun startDrag() {
            val row = pendingRow ?: return
            draggingRow = row
            dragging = true
            row.alpha = DRAG_ALPHA
            LogUtils.d(TAG, "startDrag: ${row.tag}")
        }

        private fun moveDraggingRow(y: Float) {
            val row = draggingRow ?: return
            var target = 0
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child !== row && y > child.top + child.height / 2f) {
                    target++
                }
            }
            val current = indexOfChild(row)
            if (target != current && target in 0 until childCount) {
                removeViewAt(current)
                addView(row, target)
            }
        }

        private fun finishDrag() {
            draggingRow?.alpha = 1f
            draggingRow = null
            pendingRow = null
            dragging = false
            intercepted = false
            val order = (0 until childCount).mapNotNull { getChildAt(it).tag as? BarComponentType }
            LogUtils.d(TAG, "finishDrag: $order")
            onOrderChanged?.invoke(order)
        }
    }

    companion object {
        private const val TAG = "NavBarManageView"
        private const val PAGE_PADDING = 32
        private const val ITEM_PADDING = 16
        private const val ITEM_MARGIN = 16
        private const val TITLE_TEXT_SIZE = 32f
        private const val LONG_PRESS_MS = 300L
        private const val DRAG_ALPHA = 0.6f
        private val ALL_TYPES = BarComponentType.entries.toList()
    }
}
