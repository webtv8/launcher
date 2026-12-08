package com.hsae.d531mc.launcher.ui.theme.home

import android.content.Context
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.contract.CameraViewListener
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.AllMenuActivity
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.dialog.AppSelectDialog
import com.hsae.d531mc.launcher.ui.theme.AppIconSource
import com.hsae.d531mc.launcher.ui.theme.ManagerActivity
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingAdaptationStore
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingWindowController
import com.hsae.d531mc.launcher.ui.theme.utils.HomeBackgroundStore
import com.hsae.d531mc.launcher.ui.theme.utils.BuiltinIconFactory
import com.hsae.d531mc.launcher.ui.theme.view.AppIconSlotView
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.view.BaseLauncherView

/**
 * 新主题主屏：满屏背景层 + 960×1080 内容区，底部固定 8 格一排。
 *
 * 界面全部由代码生成，不再依赖布局 XML；尺寸沿用原设计的 px 值。
 * 每个格子由 [AppIconSlotView] 封装，外部可通过 [getSlot] / [getSlots]
 * 拿到格子组件，设置图标、标题、点击，或只传包名自动匹配应用图标与标题。
 * 背景层图片由代码统一设置：无自定义图片时使用默认 su2_first_bg；
 * 后续自定义上传功能加载图片后调用 [setHomeBackground] 即可替换，传 null 或调用
 * [resetHomeBackground] 恢复默认。
 * 第 1 格为「全部菜单」入口，图标由 [BuiltinIconFactory] 从 theme 0 资源裁切生成，
 * 单击打开全部菜单，长按打开车机管家 [com.hsae.d531mc.launcher.ui.theme.ManagerActivity]；
 * 第 2~8 格默认为空白占位，可由外部设置应用包名后显示图标。
 */
class NewHomeScreenView(context: Context) : BaseLauncherView(context) {
    private val source = AppIconSource.get(context)
    private val store = SharedHelper(context)
    private val slotViews = arrayOfNulls<AppIconSlotView>(SLOT_COUNT)
    private var root: View? = null
    private var backgroundView: ImageView? = null
    private var appSelectDialog: AppSelectDialog? = null
    private var homeResumed = false
    private var cameraViewShowing = AppState.app.isCameraViewShowing()
    private var destroyed = false
    private val cameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(z: Boolean) {
            if (destroyed) return
            LogUtils.i(TAG, "onCameraViewChanged -> showing:$z")
            cameraViewShowing = z
            if (z) {
                FloatingWindowController.hide(context)
            } else {
                showFloatingWindowIfAllowed()
            }
        }
    }

    init {
        mContext = context
        initView(context)
        AppState.app.setCameraViewListener(cameraViewListener)
    }

    private fun initView(context: Context) {
        val frame = FrameLayout(context).apply {
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
        }
        root = frame
        // 根视图交给 Activity.setContentView 挂载，不能先 addView 到自身，否则会触发“child already has a parent”

        backgroundView = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        frame.addView(backgroundView)
        resetHomeBackground()
        applyStoredBackground()

        val content = RelativeLayout(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, CONTENT_HEIGHT
            ).apply { topMargin = CONTENT_TOP_MARGIN }
        }
        frame.addView(content)

        val slots = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.LEFT
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT, SLOT_ROW_HEIGHT
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                bottomMargin = SLOT_ROW_BOTTOM_MARGIN
            }
        }
        content.addView(slots)

        for (i in 0 until SLOT_COUNT) {
            val slot = AppIconSlotView(context, source)
            slotViews[i] = slot
            slots.addView(slot)
        }

        slotViews[0]?.let { slot ->
            val allMenuIcon = BuiltinIconFactory.getIcon(context, R.drawable.su2_all_menu)
            if (allMenuIcon != null) {
                slot.setIcon(allMenuIcon)
            } else {
                slot.setIcon(R.drawable.su2_all_menu)
            }
            slot.setTitle(context.resources.getString(R.string.launcher_all_menu))
            slot.setClickListener { openAllMenu(context) }
            slot.setLongClickListener {
                openManager(context)
                true
            }
        }
        for (i in 1 until SLOT_COUNT) {
            applyStoredSlot(i)
        }
    }

    /** 按持久化包名回填槽位；无记录则恢复空白，并挂上点击/长按行为。 */
    private fun applyStoredSlot(index: Int) {
        val slot = slotViews[index] ?: return
        val packageName = store.getStringSharedPreferences(slotKey(index))
        if (packageName != null) {
            slot.setPackageName(packageName)
        } else {
            slot.resetToPlaceholder()
        }
        bindSlotActions(slot, index)
    }

    private fun slotKey(index: Int): String = "new_home_slot_$index"

    /** 第 1 格保持「全部菜单」原行为；第 2~8 格：空白点击弹选择框，否则启动应用；长按始终弹选择框。 */
    private fun bindSlotActions(slot: AppIconSlotView, index: Int) {
        slot.setClickListener {
            val packageName = slot.getBoundPackageName()
            if (packageName == null) {
                showAppSelectDialog(index)
            } else {
                val bean = source.find(packageName)
                if (bean != null && bean.notEnable) {
                    source.start(bean)
                }
            }
        }
        slot.setLongClickListener {
            showAppSelectDialog(index)
            true
        }
    }

    private fun showAppSelectDialog(index: Int) {
        val ctx = mContext ?: return
        if (destroyed) return
        destroyAppSelectDialog()
        val dialog = AppSelectDialog(ctx)
        dialog.setOnAppSelectedListener { bean ->
            LogUtils.d(TAG, "slot $index selected: ${bean.packageName}")
            val slot = slotViews[index] ?: return@setOnAppSelectedListener
            slot.setPackageName(bean.packageName)
            // setPackageName 未命中时会走 resetToPlaceholder 清空监听，需重新挂接
            bindSlotActions(slot, index)
            val packageName = bean.packageName
            if (!packageName.isNullOrEmpty()) {
                store.setStringSharedPreferences(slotKey(index), packageName, true)
            }
        }
        dialog.setOnDismissListener {
            // 旧弹框的异步关闭回调不得清掉新弹框，也不得恢复悬浮窗。
            if (appSelectDialog === dialog) {
                appSelectDialog = null
                dialog.onDestroy()
                showFloatingWindowIfAllowed()
            }
        }
        appSelectDialog = dialog
        try {
            if (FloatingAdaptationStore.isEnabled(ctx)) {
                FloatingWindowController.hide(ctx)
            }
            dialog.show()
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "showAppSelectDialog failed: ${e.stackTraceToString()}")
            destroyAppSelectDialog()
            showFloatingWindowIfAllowed()
        }
    }

    /** 先解除引用与关闭回调，避免替换弹框或销毁首页时恢复悬浮窗。 */
    private fun destroyAppSelectDialog() {
        val dialog = appSelectDialog
        appSelectDialog = null
        dialog?.setOnDismissListener(null)
        dialog?.onDestroy()
    }

    /** 外部入口：按索引取格子组件（0 为全部菜单，1~7 可设置应用包名）。 */
    fun getSlot(index: Int): AppIconSlotView? = slotViews.getOrNull(index)

    /** 外部入口：取全部格子组件。 */
    fun getSlots(): List<AppIconSlotView> = slotViews.filterNotNull()

    /** 自定义背景入口：传入上传后的图片；传 null 恢复默认背景。 */
    fun setHomeBackground(drawable: Drawable?) {
        if (drawable != null) backgroundView?.setImageDrawable(drawable) else resetHomeBackground()
    }

    /** 恢复默认满屏背景 su2_first_bg。 */
    fun resetHomeBackground() {
        backgroundView?.setImageResource(R.drawable.su2_first_bg)
    }

    /** 按持久化路径回填自定义背景；无记录或加载失败则保持默认背景。 */
    private fun applyStoredBackground() {
        val ctx = mContext ?: return
        if (!HomeBackgroundStore.isEnabled(ctx)) return
        val path = HomeBackgroundStore.getStoredPath(ctx) ?: return
        val bitmap = HomeBackgroundStore.loadBitmap(ctx, path) ?: return
        setHomeBackground(BitmapDrawable(resources, bitmap))
    }

    /** 自定义背景变化后刷新：启用且有存储路径则应用，否则恢复默认。 */
    fun refreshBackground() {
        val ctx = mContext ?: return
        if (HomeBackgroundStore.isEnabled(ctx) && HomeBackgroundStore.getStoredPath(ctx) != null) {
            applyStoredBackground()
        } else {
            resetHomeBackground()
        }
    }

    /** 图标数据刷新后，按持久化的包名重新匹配图标与标题。 */
    override fun refreshIcons(theme: Int) {
        source.refresh()
        appSelectDialog?.refreshApps()
        for (i in 1 until SLOT_COUNT) {
            applyStoredSlot(i)
        }
        for (slot in slotViews) {
            slot?.rebind()
        }
    }

    private fun openAllMenu(context: Context) {
        LogUtils.d(TAG, "openAllMenu")
        val intent = Intent(context, AllMenuActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    /** 长按「全部菜单」打开车机管家。 */
    private fun openManager(context: Context) {
        LogUtils.d(TAG, "openManager")
        val intent = Intent(context, ManagerActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    override fun getRootView(): View = root ?: this

    override fun onResume() {
        super.onResume()
        if (destroyed) return
        homeResumed = true
        cameraViewShowing = AppState.app.isCameraViewShowing()
        showFloatingWindowIfAllowed()
    }

    /** 所有恢复入口共用同一条件；弹框引用清理前始终暂停显示。 */
    private fun showFloatingWindowIfAllowed() {
        val ctx = mContext ?: return
        if (destroyed || !homeResumed || cameraViewShowing || appSelectDialog != null) return
        if (!FloatingAdaptationStore.isEnabled(ctx)) return

        // 区域四边内缩 16px；w、h 按广播协议传屏幕终点坐标。
        val x = FLOATING_PADDING
        val y = CONTENT_TOP_MARGIN + FLOATING_PADDING
        val w = FLOATING_AREA_WIDTH - FLOATING_PADDING
        val h = CONTENT_TOP_MARGIN + CONTENT_HEIGHT - SLOT_ROW_HEIGHT -
            SLOT_ROW_BOTTOM_MARGIN - FLOATING_PADDING
        FloatingWindowController.show(ctx, x, y, w, h)
    }

    override fun onPause() {
        homeResumed = false
        super.onPause()
        val ctx = mContext ?: return
        if (!FloatingAdaptationStore.isEnabled(ctx)) return

        FloatingWindowController.hide(ctx)
    }

    override fun onDestroy() {
        if (destroyed) return
        homeResumed = false
        destroyed = true
        AppState.app.removeCameraViewListener(cameraViewListener)
        FloatingWindowController.hide(context)
        for (slot in slotViews) {
            slot?.setClickListener(null)
            slot?.setLongClickListener(null)
        }
        destroyAppSelectDialog()
        AppState.app.setMapWindowTouchable(true)
        backgroundView = null
        root = null
    }

    companion object {
        private const val TAG = "NewHomeScreenView"
        private const val FLOATING_AREA_WIDTH = 960
        private const val FLOATING_PADDING = 16
        private const val SLOT_COUNT = 8
        private const val CONTENT_HEIGHT = 1080
        private const val CONTENT_TOP_MARGIN = 70
        private const val SLOT_ROW_HEIGHT = 102
        private const val SLOT_ROW_BOTTOM_MARGIN = 16
    }
}
