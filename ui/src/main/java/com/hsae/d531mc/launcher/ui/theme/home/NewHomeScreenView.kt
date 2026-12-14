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
import com.hsae.d531mc.launcher.AllMenuActivity
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.dialog.AppSelectDialog
import com.hsae.d531mc.launcher.ui.theme.AppIconSource
import com.hsae.d531mc.launcher.ui.theme.ManagerActivity
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingAdaptationStore
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingMapPolicy
import com.hsae.d531mc.launcher.ui.theme.utils.NavAppHelper
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingWindowController
import com.hsae.d531mc.launcher.ui.theme.utils.HomeBackgroundStore
import com.hsae.d531mc.launcher.ui.theme.utils.BuiltinIconFactory
import com.hsae.d531mc.launcher.ui.theme.view.AppIconSlotView
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.ui.view.BaseLauncherView
import com.hsae.d531mc.launcher.ui.view.widgetview.MusicWidgetView
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.autosdk.carlife.CarLifeProxy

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
class NewHomeScreenView(context: Context) : BaseLauncherView(context), LauncherPresenter.PhoneStateLisenter {
    private val source = AppIconSource.get(context)
    private val store = SharedHelper(context)
    private val slotViews = arrayOfNulls<AppIconSlotView>(SLOT_COUNT)
    private var root: View? = null
    private var backgroundView: ImageView? = null
    private var appSelectDialog: AppSelectDialog? = null
    private var homeResumed = false
    private var cameraViewShowing = AppState.app.isCameraViewShowing()
    private var destroyed = false
    // [定制·新主题] 音乐卡片 / Presenter / CarLife 状态
    private var musicWidget: MusicWidgetView? = null
    private var presenter: LauncherPresenter? = null
    private var startHelper: StartActivityHelper? = null
    private var isCarlifeConnected: Boolean = false
    private val cameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(z: Boolean) {
            if (destroyed) return
            LogUtils.i(TAG, "onCameraViewChanged -> showing:$z")
            cameraViewShowing = z
            if (z) {
                FloatingWindowController.hide(context)
            } else {
                // [定制] 断开 CarLife：先收起互联界面，再恢复悬浮高德地图，避免两者叠加
                try {
                    CarLifeProxy.getInstance().hide()
                    LogUtils.i(TAG, "updateMapForCarLife -> CarLifeProxy.hide()")
                } catch (e: Exception) {
                    LogUtils.e(TAG, "CarLifeProxy.hide() failed: ${e.message}")
                }
                showFloatingWindowIfAllowed()
            }
        }
    }

    init {
        mContext = context
        // [定制·新主题] 音乐卡片与 CarLife 状态依赖
        presenter = LauncherPresenter.getInstance(context.applicationContext)
        startHelper = StartActivityHelper(context.applicationContext)
        isCarlifeConnected = presenter?.isCarLifeConnected() ?: false
        presenter?.registPhoneStateLisenter(this)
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

        // [定制·新主题] 图标行：4 个槽位（全部菜单/导航/音乐/CarLife）+ 右侧横向音乐卡片。
        // 行高、底部边距沿用新主题原值，不改动任何高度。
        val slots = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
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
        // [定制·新主题] 第2/3/4格默认绑定 导航/音乐/CarLife（可被持久化设置覆盖，仍可长按编辑）
        for (i in 1 until SLOT_COUNT) {
            applyStoredSlot(i)
        }

        // [定制·新主题] 右侧横向音乐卡片：占满图标行剩余宽度，高度与槽位行一致
        musicWidget = MusicWidgetView(context).apply { useHorizontalLayout() }
        val cardLp = LinearLayout.LayoutParams(0, MUSIC_CARD_HEIGHT, 1f).apply {
            leftMargin = MUSIC_CARD_LEFT_MARGIN
            rightMargin = MUSIC_CARD_RIGHT_MARGIN
            gravity = Gravity.CENTER_VERTICAL
        }
        slots.addView(musicWidget!!.getView(), cardLp)
        musicWidget?.let { presenter?.let { p -> it.registLisenter(p) } }
    }

    /** 按持久化包名回填槽位；导航/音乐固定不可替换，其余无记录则用默认包名，末格为「+」占位。 */
    private fun applyStoredSlot(index: Int) {
        val slot = slotViews[index] ?: return
        // [定制] 全部菜单右边的导航、音乐按钮固定为默认应用，忽略持久化值，不允许替换
        val packageName = if (index == SLOT_NAV || index == SLOT_MUSIC) {
            defaultPackageForSlot(index)
        } else {
            val stored = store.getStringSharedPreferences(slotKey(index))
            if (stored.isNullOrEmpty()) defaultPackageForSlot(index) else stored
        }
        if (packageName != null) {
            slot.setPackageName(packageName)
        } else {
            slot.resetToPlaceholder()
        }
        bindSlotActions(slot, index)
    }

    /** [定制·新主题] 槽位默认包名：1=导航, 2=音乐, 3=CarLife。 */
    private fun defaultPackageForSlot(index: Int): String? = when (index) {
        // [定制] 导航格绑定「导航」应用（标题/图标均为导航），点击行为由双模式逻辑接管
        SLOT_NAV -> mContext?.getString(R.string.baid_menu_package_name)
        SLOT_MUSIC -> mContext?.getString(R.string.secondary_music_package_name)
        SLOT_CARLIFE -> mContext?.getString(R.string.carlife_package_name)
        else -> null
    }

    private fun slotKey(index: Int): String = "new_home_slot_$index"

    /**
     * [定制·新主题] 槽位点击行为：
     * - 第2格(导航)/第3格(音乐)：CarLife 已连接时走手车互联频道，未连接时打开系统原生应用；
     * - 其余槽位：保留原逻辑（空白弹选择框，否则启动应用）；长按始终弹选择框。
     */
    private fun bindSlotActions(slot: AppIconSlotView, index: Int) {
        slot.setClickListener {
            // [定制] 导航/音乐双模式
            if (index == SLOT_NAV || index == SLOT_MUSIC) {
                if (isCarlifeConnected) {
                    startCarLifeChannel(if (index == SLOT_NAV) CHANNEL_NAVIGATION else CHANNEL_MUSIC)
                } else {
                    startSystemNavOrMusic(index == SLOT_NAV)
                }
                return@setClickListener
            }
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
            // [定制] 导航、音乐按钮固定，长按不弹替换选择框
            if (index == SLOT_NAV || index == SLOT_MUSIC) {
                return@setLongClickListener true
            }
            showAppSelectDialog(index)
            true
        }
    }

    /** [定制·新主题] 通过 CarLife 手机互联打开对应频道：1=导航，4=音乐。 */
    private fun startCarLifeChannel(channel: Int) {
        val canOpen = startHelper?.getCanOpenCarLife() ?: false
        if (!canOpen) {
            startHelper?.showCustomCarLifeDialog()
            return
        }
        try {
            CarLifeProxy.getInstance().showWithChanel(channel)
        } catch (e: Exception) {
            LogUtils.e(TAG, "startCarLifeChannel($channel) failed: ${e.message}")
        }
    }

    /** [定制·新主题] CarLife 未连接时打开系统原生导航/音乐 App。 */
    private fun startSystemNavOrMusic(isNav: Boolean) {
        val ctx = mContext ?: return
        if (isNav) {
            // 导航：按「系统最后一次打开的导航 app」为默认，打开百度/高德/腾讯地图中对应的一个
            val navPkg = NavAppHelper.resolveAndRemember(ctx, store)
            LogUtils.i(TAG, "startSystemNavOrMusic -> open nav app:$navPkg")
            launchByPackage(ctx, navPkg)
            return
        }
        // 音乐：优先直达当前正在使用的系统音乐音源 App，无音源时打开系统音乐中心
        val sourceName = presenter?.getCurrentSource()
        val musicPkg = musicPackageForSource(sourceName)
        if (musicPkg != null) {
            LogUtils.i(TAG, "startSystemNavOrMusic -> open current music source:$sourceName pkg:$musicPkg")
            launchByPackage(ctx, musicPkg)
        } else {
            // 无当前音源：打开系统音乐中心（内含考拉FM/收音机/QQ音乐/酷我/酷狗等）
            val centerPkg = ctx.getString(R.string.secondary_music_package_name)
            LogUtils.i(TAG, "startSystemNavOrMusic -> open music center:$centerPkg")
            launchByPackage(ctx, centerPkg)
        }
    }

    /** 当前系统音源 -> 对应音乐 App 包名；非音乐音源或未连接返回 null。 */
    private fun musicPackageForSource(sourceName: String?): String? {
        val ctx = mContext ?: return null
        return when (sourceName) {
            LauncherUtils.SOURCE_QQ_MUSIC -> ctx.getString(R.string.qqmusic_package_name)
            LauncherUtils.SOURCE_KAOLA_FM -> ctx.getString(R.string.kaola_package_name)
            LauncherUtils.SOURCE_RADIO -> ctx.getString(R.string.radio_package_name)
            LauncherUtils.SOURCE_MY_MUSIC -> ctx.getString(R.string.my_music_package_name)
            LauncherUtils.SOURCE_USB_MUSIC -> ctx.getString(R.string.usb_package_name)
            else -> null
        }
    }

    /** 按包名启动应用：优先用图标源（可带启动 Activity），否则用系统 LaunchIntent。 */
    private fun launchByPackage(ctx: Context, pkg: String) {
        val bean = source.find(pkg)
        if (bean != null && bean.notEnable) {
            source.start(bean)
            return
        }
        try {
            val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)
            } else {
                LogUtils.e(TAG, "launchByPackage -> no launch intent for $pkg")
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "launchByPackage($pkg) failed: ${e.message}")
        }
    }

    private fun showAppSelectDialog(index: Int) {
        val ctx = mContext ?: return
        if (destroyed) return
        // [定制] 导航、音乐按钮不允许替换
        if (index == SLOT_NAV || index == SLOT_MUSIC) return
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
        // [定制·新主题] 同步 CarLife 状态并联动悬浮地图
        isCarlifeConnected = presenter?.isCarLifeConnected() ?: false
        updateMapForCarLife(isCarlifeConnected)
        showFloatingWindowIfAllowed()
    }

    /** [定制·新主题] CarLife 连接状态回调：连接时隐藏悬浮地图让位互联界面，断开时恢复。 */
    override fun onPhoneStateChanged(connected: Boolean) {
        if (destroyed) return
        isCarlifeConnected = connected
        updateMapForCarLife(connected)
    }

    /** [定制·新主题] CarLife 连接时隐藏悬浮高德地图让位互联界面，断开时恢复（高度/区域不变，仅显隐）。 */
    private fun updateMapForCarLife(connected: Boolean) {
        try {
            // 服务地图（若启用）
            AppState.app.getLauncherService()?.mapControl(!connected, true)
            // [定制] 悬浮高德地图（FloatingWindowController 广播那套）：连接时隐藏，断开时按条件恢复
            val ctx = mContext ?: return
            if (connected) {
                // [定制] CarLife 已连接：隐藏悬浮高德地图，返回桌面时在悬浮区域显示 CarLife 互联界面
                FloatingWindowController.hide(ctx)
                if (FloatingMapPolicy.shouldShowCarLife(connected, homeResumed, destroyed)) {
                    try {
                        CarLifeProxy.getInstance().show()
                        LogUtils.i(TAG, "updateMapForCarLife -> CarLifeProxy.show() on home")
                    } catch (e: Exception) {
                        LogUtils.e(TAG, "CarLifeProxy.show() failed: ${e.message}")
                    }
                }
            } else {
                // [定制] 断开 CarLife：先收起互联界面，再恢复悬浮高德地图，避免两者叠加
                try {
                    CarLifeProxy.getInstance().hide()
                    LogUtils.i(TAG, "updateMapForCarLife -> CarLifeProxy.hide()")
                } catch (e: Exception) {
                    LogUtils.e(TAG, "CarLifeProxy.hide() failed: ${e.message}")
                }
                showFloatingWindowIfAllowed()
            }
            LogUtils.i(TAG, "updateMapForCarLife -> connected:$connected, mapShow:${!connected}")
        } catch (e: Exception) {
            LogUtils.e(TAG, "updateMapForCarLife failed: ${e.message}")
        }
    }

    /** 所有恢复入口共用同一条件；弹框引用清理前始终暂停显示。 */
    private fun showFloatingWindowIfAllowed() {
        val ctx = mContext ?: return
        // [定制] 统一由 FloatingMapPolicy 判定：CarLife 已连接时悬浮区域让位互联界面，不叠加悬浮高德地图
        val allowed = FloatingMapPolicy.shouldShow(
            carlifeConnected = isCarlifeConnected,
            homeResumed = homeResumed,
            destroyed = destroyed,
            cameraViewShowing = cameraViewShowing,
            appSelectDialogShowing = appSelectDialog != null,
            adaptationEnabled = FloatingAdaptationStore.isEnabled(ctx)
        )
        if (!allowed) return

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
        // [定制·新主题] 反注册音乐卡片与 CarLife 状态监听，避免泄漏
        musicWidget?.let { w -> presenter?.let { p -> w.unRegistLisenter(p) } }
        presenter?.unRegistPhoneStateLisenter(this)
        musicWidget = null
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
        // [定制·新主题] 快捷栏固定5格：全部菜单/导航/音乐/CarLife/「+」自定义格，去掉电池等扩展槽位
        private const val SLOT_COUNT = 5
        private const val SLOT_NAV = 1
        private const val SLOT_MUSIC = 2
        private const val SLOT_CARLIFE = 3
        private const val SLOT_ADD = 4
        // [定制·新主题] CarLife 手车互联频道：1=导航, 4=音乐
        private const val CHANNEL_NAVIGATION = 1
        private const val CHANNEL_MUSIC = 4
        // [定制·新主题] 音乐卡片高度与槽位行一致，仅占右侧剩余宽度
        private const val MUSIC_CARD_HEIGHT = 102
        private const val MUSIC_CARD_LEFT_MARGIN = 12
        // 右边留 16px 间隔，与悬浮高德地图区域右边界（960-16）对齐
        private const val MUSIC_CARD_RIGHT_MARGIN = 16
        // ===== 以下高度常量保持新主题原始代码，未做任何改动 =====
        private const val CONTENT_HEIGHT = 1080
        private const val CONTENT_TOP_MARGIN = 70
        private const val SLOT_ROW_HEIGHT = 102
        private const val SLOT_ROW_BOTTOM_MARGIN = 16
    }
}
