package com.hsae.d531mc.launcher.ui.theme.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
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
import com.hsae.d531mc.launcher.ui.theme.utils.CarLifeChannelPolicy
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingAdaptationStore
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingContent
import com.hsae.d531mc.launcher.ui.theme.utils.FloatingMapPolicy
import com.hsae.d531mc.launcher.ui.theme.utils.NavAppHelper
import com.hsae.d531mc.launcher.ui.theme.utils.ThemeHomeMetrics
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
 * 新主题主屏：满屏背景层 + 960×1080 内容区，底部一行 5 个快捷槽位与横向音乐卡片。
 *
 * 槽位依次为：全部菜单、导航、音乐、CarLife、自定义「+」格。
 * 导航/音乐在 CarLife 已连接时打开互联频道，未连接时打开系统导航/音乐应用。
 * 返回桌面时悬浮区域按 CarLife 连接状态显示互联界面或悬浮高德地图。
 */
class NewHomeScreenView(context: Context) : BaseLauncherView(context), LauncherPresenter.PhoneStateLisenter {
    private val source = AppIconSource.get(context)
    private val store = SharedHelper(context)
    private val slotViews = arrayOfNulls<AppIconSlotView>(SLOT_COUNT)
    private var root: View? = null
    private var backgroundView: ImageView? = null
    private var appSelectDialog: AppSelectDialog? = null
    private var appSelectFallbackHide = false
    private var homeResumed = false
    private var cameraViewShowing = AppState.app.isCameraViewShowing()
    private var destroyed = false
    private val mainHandler = Handler(Looper.getMainLooper())
    // [定制·新主题] 音乐卡片 / Presenter / CarLife 状态
    private var musicWidget: MusicWidgetView? = null
    private var presenter: LauncherPresenter? = null
    private var startHelper: StartActivityHelper? = null
    private var isCarlifeConnected: Boolean = false
    private val cameraViewListener = object : CameraViewListener {
        override fun onCameraViewChanged(z: Boolean) {
            if (destroyed) return
            LogUtils.i(TAG, "onCameraViewChanged -> showing:$z")
            // 摄像头回调来自 Binder 线程，切换到主线程再更新视图与弹框
            mainHandler.post {
                if (destroyed) return@post
                cameraViewShowing = z
                if (z) {
                    destroyAppSelectDialog()
                }
                isCarlifeConnected = presenter?.refreshCarLifeConnection() ?: isCarlifeConnected
                syncFloatingArea()
            }
        }
    }

    init {
        mContext = context
        // [定制·新主题] 音乐卡片与 CarLife 状态依赖
        presenter = LauncherPresenter.getInstance(context.applicationContext)
        startHelper = StartActivityHelper(context.applicationContext)
        isCarlifeConnected = presenter?.refreshCarLifeConnection() ?: false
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
                FrameLayout.LayoutParams.MATCH_PARENT, ThemeHomeMetrics.CONTENT_HEIGHT
            ).apply { topMargin = ThemeHomeMetrics.CONTENT_TOP_MARGIN }
        }
        frame.addView(content)

        // 图标行：5 个槽位 + 右侧横向音乐卡片
        val slots = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT, ThemeHomeMetrics.SLOT_ROW_HEIGHT
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                bottomMargin = ThemeHomeMetrics.SLOT_ROW_BOTTOM_MARGIN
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
        // 第 5 格固定为「应用列表」快捷入口（CarLife/导航/第三方）
        slotViews[SLOT_APP_LIST]?.let { slot ->
            val appListIcon = BuiltinIconFactory.getIcon(context, R.drawable.su2_all_menu)
            if (appListIcon != null) {
                slot.setIcon(appListIcon)
            } else {
                slot.setIcon(R.drawable.su2_all_menu)
            }
            slot.setTitle(context.resources.getString(R.string.launcher_app_list))
            slot.setClickListener { openAppList(context) }
        }
        // 第 2~4 格按默认或持久化包名绑定（第 5 格已固定为应用列表）
        for (i in 1 until SLOT_APP_LIST) {
            applyStoredSlot(i)
        }

        // 横向音乐卡片占满图标行剩余宽度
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

    /** 槽位默认包名：1=导航, 2=音乐, 3=CarLife。 */
    private fun defaultPackageForSlot(index: Int): String? = when (index) {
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
            if (index == SLOT_NAV || index == SLOT_MUSIC) {
                // 点击时实时刷新连接状态，避免悬浮/后台期间状态缓存滞后导致走错分支
                val connected = currentCarLifeConnected()
                val channel = CarLifeChannelPolicy.channelForSlot(index, connected)
                if (channel != null) {
                    startCarLifeChannel(channel)
                } else {
                    startSystemNavOrMusic(index == SLOT_NAV)
                }
                return@setClickListener
            }
            if (CarLifeChannelPolicy.shouldShowCarlife(index, currentCarLifeConnected())) {
                if (!destroyed && !cameraViewShowing && appSelectDialog == null) {
                    mContext?.let { FloatingWindowController.hide(it) }
                    showCarLife()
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
            if (index == SLOT_NAV || index == SLOT_MUSIC) {
                return@setLongClickListener true
            }
            showAppSelectDialog(index)
            true
        }
    }

    /**
     * 实时读取 CarLife 互联状态：主动向引擎查询并同步缓存。
     * 用于按钮点击等需要最新状态的场景，避免悬浮/后台期间状态滞后。
     */
    private fun currentCarLifeConnected(): Boolean {
        val connected = try {
            presenter?.refreshCarLifeConnection() ?: isCarlifeConnected
        } catch (e: Throwable) {
            LogUtils.e(TAG, "refreshCarLifeConnection failed: ${e.message}")
            isCarlifeConnected
        }
        isCarlifeConnected = connected
        return connected
    }

    /**
     * 通过 CarLife 手机互联打开对应频道：1=导航，4=音乐。
     *
     * CarLife 悬浮界面在前台时主屏会 onPause，但槽位位于悬浮区域外仍可点击，
     * 因此这里不能以 homeResumed 作为拦截条件，只拦截摄像头/弹框/销毁状态。
     */
    private fun startCarLifeChannel(channel: Int) {
        if (destroyed || cameraViewShowing || appSelectDialog != null) {
            LogUtils.i(TAG, "startCarLifeChannel($channel) ignored by state")
            return
        }
        val canOpen = try {
            startHelper?.getCanOpenCarLife() ?: false
        } catch (e: Throwable) {
            LogUtils.e(TAG, "getCanOpenCarLife failed: ${e.message}")
            false
        }
        if (!canOpen) {
            try {
                startHelper?.showCustomCarLifeDialog()
            } catch (e: Throwable) {
                LogUtils.e(TAG, "showCustomCarLifeDialog failed: ${e.message}")
            }
            return
        }
        try {
            mContext?.let { FloatingWindowController.hide(it) }
            CarLifeProxy.getInstance().showWithChanel(channel)
        } catch (e: Throwable) {
            LogUtils.e(TAG, "startCarLifeChannel($channel) failed: ${e.message}")
        }
    }

    /** CarLife 未连接时打开系统原生导航/音乐 App。 */
    private fun startSystemNavOrMusic(isNav: Boolean) {
        val ctx = mContext ?: return
        if (isNav) {
            val navPkg = NavAppHelper.resolveAndRemember(ctx, store)
            LogUtils.i(TAG, "startSystemNavOrMusic -> open nav app:$navPkg")
            launchByPackage(ctx, navPkg)
            return
        }
        val sourceName = presenter?.getCurrentSource()
        val sourcePkg = musicPackageForSource(sourceName)?.takeIf { NavAppHelper.isInstalled(ctx, it) }
        val targetPkg = sourcePkg ?: ctx.getString(R.string.secondary_music_package_name)
        LogUtils.i(TAG, "startSystemNavOrMusic -> source:$sourceName pkg:$targetPkg")
        launchByPackage(ctx, targetPkg)
    }

    /** 当前系统音源对应的音乐 App 包名，非音乐音源返回 null。 */
    private fun musicPackageForSource(sourceName: String?): String? {
        val ctx = mContext ?: return null
        return when (sourceName) {
            LauncherUtils.SOURCE_QQ_MUSIC -> ctx.getString(R.string.qqmusic_package_name)
            LauncherUtils.SOURCE_KAOLA_FM -> ctx.getString(R.string.kaola_package_name)
            LauncherUtils.SOURCE_RADIO -> ctx.getString(R.string.radio_package_name)
            LauncherUtils.SOURCE_MY_MUSIC -> ctx.getString(R.string.my_music_package_name)
            LauncherUtils.SOURCE_USB_MUSIC -> ctx.getString(R.string.usb_package_name)
            LauncherUtils.SOURCE_BT_MUSIC -> ctx.getString(R.string.bt_package_name)
            else -> null
        }
    }

    /** 按包名启动应用：优先走图标源启动 Activity，未命中时用系统 LaunchIntent。 */
    private fun launchByPackage(ctx: Context, pkg: String) {
        val bean = source.find(pkg)
        if (bean != null && bean.notEnable) {
            try {
                if (source.start(bean)) return
            } catch (e: Throwable) {
                LogUtils.e(TAG, "source.start($pkg) failed: ${e.message}")
            }
        }
        try {
            val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
            if (intent == null) {
                LogUtils.e(TAG, "launchByPackage -> no launch intent for $pkg")
                return
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            LogUtils.e(TAG, "launchByPackage($pkg) failed: ${e.message}")
        } catch (e: SecurityException) {
            LogUtils.e(TAG, "launchByPackage($pkg) denied: ${e.message}")
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "launchByPackage($pkg) error: ${e.message}")
        }
    }

    private fun showAppSelectDialog(index: Int) {
        val ctx = mContext ?: return
        if (destroyed || cameraViewShowing) return
        if (index == SLOT_NAV || index == SLOT_MUSIC) return
        destroyAppSelectDialog()

        val overlayTypes = intArrayOf(
            WindowManager.LayoutParams.TYPE_SYSTEM_DIALOG,
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        )
        for (type in overlayTypes) {
            val dialog = createAppSelectDialogSafely(ctx, index, type) ?: continue
            appSelectDialog = dialog
            if (tryShowDialog(dialog)) return
            destroyAppSelectDialog()
        }

        // 系统悬浮窗口不可用时先隐藏悬浮内容，关闭弹框后再按状态恢复
        appSelectFallbackHide = true
        syncFloatingArea()
        val dialog = createAppSelectDialogSafely(ctx, index, WindowManager.LayoutParams.TYPE_APPLICATION)
        if (dialog != null) {
            appSelectDialog = dialog
            if (tryShowDialog(dialog)) return
            destroyAppSelectDialog()
        }
        appSelectFallbackHide = false
        syncFloatingArea()
    }

    private fun createAppSelectDialogSafely(ctx: Context, index: Int, windowType: Int): AppSelectDialog? {
        return try {
            createAppSelectDialog(ctx, index, windowType)
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "createAppSelectDialog($windowType) failed: ${e.message}")
            null
        }
    }

    private fun createAppSelectDialog(ctx: Context, index: Int, windowType: Int): AppSelectDialog {
        val dialog = AppSelectDialog(ctx, windowType)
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
            if (appSelectDialog === dialog) {
                val needRestore = appSelectFallbackHide
                appSelectDialog = null
                appSelectFallbackHide = false
                dialog.onDestroy()
                if (needRestore) {
                    syncFloatingArea()
                }
            }
        }
        return dialog
    }

    private fun tryShowDialog(dialog: AppSelectDialog): Boolean {
        return try {
            dialog.show()
            true
        } catch (e: WindowManager.BadTokenException) {
            LogUtils.e(TAG, "showAppSelectDialog bad token: ${e.message}")
            false
        } catch (e: SecurityException) {
            LogUtils.e(TAG, "showAppSelectDialog denied: ${e.message}")
            false
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "showAppSelectDialog failed: ${e.message}")
            false
        }
    }

    /** 先解除引用与关闭回调，避免替换弹框或销毁首页时恢复悬浮窗。 */
    private fun destroyAppSelectDialog() {
        val dialog = appSelectDialog
        appSelectDialog = null
        appSelectFallbackHide = false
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
        for (i in 1 until SLOT_APP_LIST) {
            applyStoredSlot(i)
        }
        for (slot in slotViews) {
            slot?.rebind()
        }
    }

    /** 全部菜单：原版完整应用列表（系统内置图标 + 第三方）。 */
    private fun openAllMenu(context: Context) {
        LogUtils.d(TAG, "openAllMenu")
        val intent = Intent(context, AllMenuActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    /** 应用列表（第5格）：复用全部菜单 UI，仅显示 CarLife/导航/第三方安装应用。 */
    private fun openAppList(context: Context) {
        LogUtils.d(TAG, "openAppList -> 应用列表模式（CarLife/导航/第三方）")
        val intent = Intent(context, AllMenuActivity::class.java)
        intent.putExtra(AllMenuActivity.EXTRA_FILTER_APPS, true)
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
        isCarlifeConnected = presenter?.refreshCarLifeConnection() ?: false
        syncFloatingArea()
    }

    /** CarLife 连接状态回调：连接时让位互联界面，断开时恢复悬浮地图。 */
    override fun onPhoneStateChanged(connected: Boolean) {
        if (destroyed) return
        LogUtils.i(TAG, "onPhoneStateChanged -> connected:$connected")
        isCarlifeConnected = connected
        syncFloatingArea()
    }

    /**
     * 统一按连接状态、悬浮开关、摄像头和弹框状态刷新悬浮区域内容。
     *
     * 摄像头画面优先：无论主屏是否前台，都同时隐藏悬浮高德与 CarLife，
     * 画面关闭后按当前连接状态恢复；选应用弹框覆盖在悬浮内容上方，不改变显隐。
     */
    private fun syncFloatingArea() {
        val ctx = mContext ?: return
        val content = FloatingMapPolicy.resolve(
            carlifeConnected = isCarlifeConnected,
            homeResumed = homeResumed,
            destroyed = destroyed,
            cameraViewShowing = cameraViewShowing,
            adaptationEnabled = FloatingAdaptationStore.isEnabled(ctx)
        )
        // 新主题悬浮区域由外部悬浮高德/CarLife 承载，统一关闭旧主题百度地图悬浮窗，避免残留遮挡
        try {
            AppState.app.getLauncherService()?.mapControl(false, true)
        } catch (e: Throwable) {
            LogUtils.e(TAG, "mapControl failed: ${e.message}")
        }
        LogUtils.i(TAG, "syncFloatingArea -> content:$content, connected:$isCarlifeConnected, " +
            "resumed:$homeResumed, camera:$cameraViewShowing, dialog:${appSelectDialog != null}, " +
            "dialogFallback:$appSelectFallbackHide")

        if (destroyed) {
            hideFloatingMap(ctx)
            hideCarLife()
            return
        }
        if (cameraViewShowing || appSelectFallbackHide) {
            hideFloatingMap(ctx)
            hideCarLife()
            return
        }
        if (!homeResumed) {
            hideFloatingMap(ctx)
            return
        }
        when (content) {
            FloatingContent.CARLIFE -> {
                hideFloatingMap(ctx)
                showCarLife()
            }
            FloatingContent.MAP -> {
                hideCarLife()
                showFloatingMap(ctx)
            }
            FloatingContent.HIDDEN -> {
                hideFloatingMap(ctx)
                hideCarLife()
            }
        }
    }

    /** 恢复 CarLife 当前界面（不主动切频道，避免每次回到桌面都跳回导航/音乐频道）。 */
    private fun showCarLife() {
        if (!currentCarLifeConnected()) return
        try {
            CarLifeProxy.getInstance().show()
            LogUtils.i(TAG, "CarLifeProxy.show()")
        } catch (e: Throwable) {
            LogUtils.e(TAG, "showCarLife failed: ${e.message}")
        }
    }

    /** 将 CarLife 界面移到后台，保持手机互联连接。 */
    private fun hideCarLife() {
        try {
            CarLifeProxy.getInstance().hide()
            LogUtils.i(TAG, "CarLifeProxy.hide()")
        } catch (e: Throwable) {
            LogUtils.e(TAG, "hideCarLife failed: ${e.message}")
        }
    }

    private fun hideFloatingMap(ctx: Context) {
        try {
            FloatingWindowController.hide(ctx)
        } catch (e: Throwable) {
            LogUtils.e(TAG, "hideFloatingMap failed: ${e.message}")
        }
    }

    /** 按新主题悬浮区域向高德下发显示区域；w、h 为右、下终点坐标。 */
    private fun showFloatingMap(ctx: Context) {
        try {
            FloatingWindowController.show(
                ctx,
                ThemeHomeMetrics.FLOAT_LEFT,
                ThemeHomeMetrics.FLOAT_TOP,
                ThemeHomeMetrics.FLOAT_RIGHT,
                ThemeHomeMetrics.FLOAT_BOTTOM
            )
        } catch (e: Throwable) {
            LogUtils.e(TAG, "showFloatingMap failed: ${e.message}")
        }
    }

    override fun onPause() {
        homeResumed = false
        super.onPause()
        if (destroyed) return
        // 离开桌面只收起悬浮高德；CarLife 窗口由其自身生命周期管理
        syncFloatingArea()
    }

    override fun onDestroy() {
        if (destroyed) return
        homeResumed = false
        destroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        AppState.app.removeCameraViewListener(cameraViewListener)
        hideFloatingMap(context)
        hideCarLife()
        // 反注册音乐卡片与 CarLife 状态监听
        musicWidget?.let { w -> presenter?.let { p -> w.unRegistLisenter(p) } }
        presenter?.unRegistPhoneStateLisenter(this)
        musicWidget = null
        for (slot in slotViews) {
            slot?.setClickListener(null)
            slot?.setLongClickListener(null)
        }
        destroyAppSelectDialog()
        startHelper?.let {
            try {
                it.onDestroy()
            } catch (e: Throwable) {
                LogUtils.e(TAG, "startHelper destroy failed: ${e.message}")
            }
        }
        startHelper = null
        AppState.app.setMapWindowTouchable(true)
        backgroundView = null
        root = null
    }

    companion object {
        private const val TAG = "NewHomeScreenView"
        // 快捷栏固定 5 格：全部菜单/导航/音乐/CarLife/「+」自定义格
        private const val SLOT_COUNT = 5
        private const val SLOT_NAV = 1
        private const val SLOT_MUSIC = 2
        private const val SLOT_CARLIFE = 3
        private const val SLOT_ADD = 4
        /** 第 5 格固定为「应用列表」快捷入口（CarLife/导航/第三方）。 */
        private const val SLOT_APP_LIST = 4
        // CarLife 手车互联频道：1=导航, 4=音乐（与 CarLifeChannelPolicy 同源）
        private const val CHANNEL_NAVIGATION = CarLifeChannelPolicy.CHANNEL_NAVIGATION
        private const val CHANNEL_MUSIC = CarLifeChannelPolicy.CHANNEL_MUSIC
        // 音乐卡片高度与槽位行一致
        private const val MUSIC_CARD_HEIGHT = 102
        private const val MUSIC_CARD_LEFT_MARGIN = 12
        // 右边留 16px 间隔，与悬浮高德地图区域右边界（960-16）对齐
        private const val MUSIC_CARD_RIGHT_MARGIN = 16
    }
}
