package com.hsae.d531mc.launcher.ui.theme.manager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import com.hsae.d531mc.launcher.core.event.HomeBackgroundChangedEvent
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.ThemeSwitch
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingAdaptationStore
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingWindowController
import com.hsae.d531mc.launcher.ui.theme.utils.HomeBackgroundStore
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import com.hsae.d531mc.launcher.ui.theme.view.IOSSwitch
import de.greenrobot.event.EventBus

/**
 * 车机管家-桌面管理页。
 *
 * 「切换新界面」开关复用 ThemeSwitch（与全部菜单弹窗同一设定值）；
 * 「自定义背景」开关打开后显示预览图（左）与上传按钮（右）一行：有已上传图片则直接恢复背景（不弹上传框），
 * 没有则经宿主弹出扫码上传框（HTTP 服务见 HomeUploadServer）；关闭仅停用（首页恢复默认背景），保留已上传图片。
 */
class DesktopManageView(context: Context, private val onUploadClick: () -> Unit) : FrameLayout(context) {
    private var customBgSwitch: IOSSwitch? = null
    private var uploadRow: LinearLayout? = null
    private var previewView: ImageView? = null
    // 程序化回拨开关时屏蔽回调，避免误清已存储背景
    private var suppressSwitchCallback = false

    init {
        addView(buildCard())
        applyStoredState()
    }

    private fun buildCard(): View {
        val card = CardView(context)
        card.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        )

        // 项1：切换新界面（复用 ThemeSwitch）
        val themeSwitch = IOSSwitch(context).apply {
            setOpen(ThemeSwitch.isEnabled(context), animate = false)
            setOnStateChangedListener { open ->
                LogUtils.i(TAG, "theme switch -> $open")
                ThemeSwitch.setEnabled(context, open)
            }
        }
        card.addView(createSettingItem(R.string.theme_switch_to_new, R.string.manager_desktop_sub_theme, themeSwitch))

        card.addView(createDivider())

        // 项2：自定义背景
        val bgSwitch = IOSSwitch(context)
        customBgSwitch = bgSwitch
        card.addView(createSettingItem(R.string.manager_desktop_custom_bg, R.string.manager_desktop_sub_bg, bgSwitch))

        // 预览图（左）与上传按钮（右）：一左一右一行，开关打开时整行显示
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ITEM_MARGIN }
        }
        val preview = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(PREVIEW_WIDTH, PREVIEW_HEIGHT)
        }
        previewView = preview
        row.addView(preview)
        // 中间撑开，实现一左一右
        row.addView(Space(context), LinearLayout.LayoutParams(0, 1, 1f))
        val button = createPrimaryButton(R.string.manager_desktop_upload).apply {
            setOnClickListener {
                LogUtils.d(TAG, "upload button click")
                onUploadClick()
            }
        }
        row.addView(button)
        uploadRow = row
        card.addView(row)

        bgSwitch.setOnStateChangedListener { open -> handleCustomBgChanged(open) }

        card.addView(createDivider())

        // 项3：悬浮适配（独立持久化开关状态）
        val floatingSwitch = IOSSwitch(context).apply {
            setOpen(FloatingAdaptationStore.isEnabled(context), animate = false)
            setOnStateChangedListener { open ->
                LogUtils.i(TAG, "floating adaptation switch -> $open")
                FloatingAdaptationStore.setEnabled(context, open)
                if (!open) FloatingWindowController.hide(context)
            }
        }
        card.addView(createSettingItem(
            R.string.manager_desktop_floating_adaptation,
            R.string.manager_desktop_sub_floating_adaptation,
            floatingSwitch
        ).apply {
            setOnClickListener { floatingSwitch.setOpen(!floatingSwitch.isOpen) }
        })
        return card
    }

    /** 分隔线：1px 高 90% 透明白，上下 margin 16。 */
    private fun createDivider(): View = View(context).apply {
        setBackgroundColor(Color.parseColor(DIVIDER_COLOR))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, DIVIDER_HEIGHT
        ).apply {
            topMargin = ITEM_MARGIN
            bottomMargin = ITEM_MARGIN
        }
    }

    /** 设置项：左侧主/副标题两行，右侧开关；下 margin 16。 */
    private fun createSettingItem(titleRes: Int, subtitleRes: Int, switch: IOSSwitch): View {
        val titles = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        titles.addView(TextView(context).apply {
            text = resources.getString(titleRes)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, TITLE_TEXT_SIZE)
        })
        titles.addView(TextView(context).apply {
            text = resources.getString(subtitleRes)
            setTextColor(Color.parseColor(SUBTITLE_COLOR))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, SUBTITLE_TEXT_SIZE)
        })

        val item = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ITEM_MARGIN }
            addView(titles, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ))
            // IOSSwitch 默认 LayoutParams 为 FrameLayout 的，接入 LinearLayout 需覆盖
            switch.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addView(switch)
        }
        return item
    }

    /** 统一主按钮样式：白字 32px、r18、padding 16、tk_nb_theme_blue 蓝底。 */
    private fun createPrimaryButton(textRes: Int): TextView {
        return TextView(context).apply {
            text = resources.getString(textRes)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, TITLE_TEXT_SIZE)
            setPadding(BUTTON_PADDING, BUTTON_PADDING, BUTTON_PADDING, BUTTON_PADDING)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = BUTTON_RADIUS
                setColor(resources.getColor(R.color.tk_nb_theme_blue))
            }
        }
    }

    private fun handleCustomBgChanged(open: Boolean) {
        if (suppressSwitchCallback) return
        LogUtils.i(TAG, "custom bg switch -> $open")
        if (open) {
            uploadRow?.visibility = View.VISIBLE
            HomeBackgroundStore.setEnabled(context, true)
            val path = HomeBackgroundStore.getStoredPath(context)
            if (path != null) {
                // 之前上传过：直接恢复背景，不弹上传框
                showPreview(path)
                EventBus.getDefault().post(HomeBackgroundChangedEvent())
            } else {
                // 没上传过：直接弹上传框
                onUploadClick()
            }
        } else {
            // 关闭仅停用，不清除已上传图片
            uploadRow?.visibility = View.GONE
            previewView?.visibility = View.GONE
            HomeBackgroundStore.setEnabled(context, false)
            EventBus.getDefault().post(HomeBackgroundChangedEvent())
        }
    }

    /** 按持久化状态回填：开关按 enabled 回显，启用且有图时显示预览。 */
    private fun applyStoredState() {
        val enabled = HomeBackgroundStore.isEnabled(context)
        if (enabled) {
            // 回填不触发上传流程，屏蔽开关回调
            suppressSwitchCallback = true
            customBgSwitch?.setOpen(true, animate = false)
            suppressSwitchCallback = false
            uploadRow?.visibility = View.VISIBLE
            showPreview(HomeBackgroundStore.getStoredPath(context))
        }
    }

    /** 开关开、但上传流程失败（无 IP/端口占用）时回拨关闭态。 */
    fun rollbackCustomBg() {
        suppressSwitchCallback = true
        customBgSwitch?.setOpen(false)
        suppressSwitchCallback = false
        uploadRow?.visibility = View.GONE
        previewView?.visibility = View.GONE
        HomeBackgroundStore.setEnabled(context, false)
        EventBus.getDefault().post(HomeBackgroundChangedEvent())
    }

    /** 显示/刷新 150×200 预览图；path 为空则隐藏。 */
    fun showPreview(path: String?) {
        val preview = previewView ?: return
        if (path.isNullOrEmpty()) {
            preview.visibility = View.GONE
            preview.setImageDrawable(null)
            return
        }
        val bitmap: Bitmap? = HomeBackgroundStore.loadBitmap(context, path, PREVIEW_DECODE_WIDTH)
        if (bitmap == null) {
            preview.visibility = View.GONE
            return
        }
        preview.setImageDrawable(BitmapDrawable(resources, bitmap))
        preview.visibility = View.VISIBLE
    }

    companion object {
        private const val TAG = "DesktopManageView"
        private const val ITEM_MARGIN = 16
        private const val BUTTON_PADDING = 16
        // 主标题/按钮 32px；副标题 24px 90% 透明白
        private const val TITLE_TEXT_SIZE = 32f
        private const val SUBTITLE_TEXT_SIZE = 24f
        private const val SUBTITLE_COLOR = "#E6FFFFFF"
        private const val DIVIDER_COLOR = "#E6FFFFFF"
        private const val DIVIDER_HEIGHT = 1
        private const val BUTTON_RADIUS = 18f
        // 预览图 150×200（与背景 960×1280 同为 3:4）
        private const val PREVIEW_WIDTH = 150
        private const val PREVIEW_HEIGHT = 200
        private const val PREVIEW_DECODE_WIDTH = 150
    }
}
