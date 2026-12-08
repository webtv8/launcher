package com.hsae.d531mc.launcher.ui
import com.hsae.d531mc.launcher.core.utils.ActivityManagerUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.view.BaseLauncherView
import com.hsae.d531mc.launcher.core.utils.Global
import com.hsae.d531mc.launcher.ui.HomeScreenView
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.view.clock.LauncherDigitalClockReceiver
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.receiver.MapAutoStartedReveiver
import com.hsae.d531mc.launcher.ui.theme.ThemeSwitch
import com.hsae.d531mc.launcher.ui.theme.home.NewHomeScreenView
import com.hsae.d531mc.launcher.core.event.HomeBackgroundChangedEvent
import com.hsae.d531mc.launcher.core.event.ThemeChangeEvent
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyAppManager
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.core.event.UserChangedEvent
import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityManagerNative
import android.app.backup.BackupManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.RemoteException
import android.os.SystemProperties
import android.provider.Settings
import android.util.Log
import android.view.ViewGroup
import com.hsae.autosdk.hmi.Hmi
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.core.utils.LanguageManager.LanguageReceiver
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode
import java.util.Locale

class LauncherActivity : Activity() {
    private var carMode: String? = null
    private var clockReceiver: LauncherDigitalClockReceiver? = null
    private var currentView: BaseLauncherView? = null
    private var disDialog: Handler? = null
    private var isStart: Boolean = false
    private var languageReceiver: LanguageReceiver? = null
    private var mAutoCoreReceiver: BroadcastReceiver? = null
    var mFirstPage: ViewGroup? = null
    var mLastPage: ViewGroup? = null
    private var mapAutoStartedReveiver: MapAutoStartedReveiver? = null
    private var thirdPartyPackageReceiver: BroadcastReceiver? = null
    private var mbShowing: Boolean = false
    private var runnable: Runnable? = null
    private var finishInit: Boolean = false
    private var isCreate: Boolean = false
    private var viewStarted: Boolean = false
    private var viewResumed: Boolean = false
    private val START_ACTION = "com.baidu.mapauto.launch_end"
    private val disDiaLog_Time = 10000
    private val mHandler: Handler = Handler()
    private val activityStatus = ACTIVITY_NOTRESUME
    private val mSettingsContentObserver: SettingsContentObserver = object : SettingsContentObserver(Handler()) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            themeTag = LauncherUtils.getThemeTag(this@LauncherActivity)
            EventBus.getDefault().post(ThemeChangeEvent(true))
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (currentView != null) {
            LogUtils.d("LauncherActivity", "onWindowFocusChanged(...) -> hasFocus:$hasFocus, time == " + System.currentTimeMillis())
            currentView!!.onWindowFocusChanged(hasFocus)
        }
        AppState.app.setHomeFocus(hasFocus)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LogUtils.i("LauncherActivity", "Launcher onCreate()+++")
        window.addFlags(256)
        window.addFlags(512)
        window.attributes.setTitle("LauncherActivity")
        requestWindowFeature(1)
        registAutoMapStartReceiver()
        registerThirdPartyPackageReceiver()
        startAirConditionService()
        carMode = Build.DEVICE
        LogUtils.d("LauncherActivity", "carMode : $carMode")
        LauncherUtils.setCarMode(carMode!!)
        mSettingsContentObserver.register(contentResolver)
        EventBus.getDefault().register(this)
        val languageManager = LanguageManager.getInstance()
        languageReceiver = languageManager.LanguageReceiver()
        registLanguageReceiver()
        currentView = createCurrentView()
        setContentView(currentView!!.getRootView())
        isStart = true
        themeTag = LauncherUtils.getThemeTag(this)
        currentView!!.refreshIcons(themeTag)
    }

    private fun registAutoMapStartReceiver() {
        mapAutoStartedReveiver = MapAutoStartedReveiver(this)
        val intentFilter = IntentFilter(START_ACTION)
        intentFilter.addAction("start.baidu.map")
        registerReceiver(mapAutoStartedReveiver, intentFilter)
    }

    /** 动态注册包安装/卸载/替换广播：重扫第三方应用并发事件刷新各页面 */
    private fun registerThirdPartyPackageReceiver() {
        thirdPartyPackageReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action
                val pkg = intent.data?.schemeSpecificPart
                LogUtils.i("LauncherActivity", "third-party package receiver action:$action, pkg:$pkg")
                // 覆盖安装时 REMOVED 与 REPLACED 成对出现，REMOVED 带 EXTRA_REPLACING，去重
                if (Intent.ACTION_PACKAGE_REMOVED == action && intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                    return
                }
                ThirdPartyAppManager.invalidate()
                ThirdPartyAppManager.scanAsync(this@LauncherActivity) {
                    EventBus.getDefault().post(ThirdPartyAppsChangedEvent())
                }
            }
        }
        val filter = IntentFilter()
        filter.addDataScheme("package")
        filter.addAction(Intent.ACTION_PACKAGE_ADDED)
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED)
        registerReceiver(thirdPartyPackageReceiver, filter)
    }

    private fun createCurrentView(): BaseLauncherView {
        return if (ThemeSwitch.isEnabled(this)) {
            LogUtils.i(TAG, "createCurrentView -> new home screen")
            NewHomeScreenView(this)
        } else {
            HomeScreenView(this)
        }
    }

    /** 启动空调悬浮条服务（新旧主屏共用；服务幂等，重复启动只走 onStartCommand） */
    private fun startAirConditionService() {
        applicationContext.startService(Intent(Constant.Intent.Action.AIR_CONDITION_SERVICE))
        LogUtils.i(TAG, "startAirConditionService")
    }

    /** 新主题开关变化后立即重建主屏，并补齐已发生的生命周期，保持状态连续 */
    private fun rebuildCurrentView() {
        val old = currentView ?: return
        old.onDestroy()
        val newView = createCurrentView()
        currentView = newView
        setContentView(newView.getRootView())
        if (viewStarted) newView.onStart()
        if (viewResumed) {
            newView.onResume()
        }
        newView.refreshIcons(themeTag)
        LogUtils.i(TAG, "rebuildCurrentView -> themeEnabled=${ThemeSwitch.isEnabled(this)}")
    }

    fun startBaiduMap() {
        if (currentView is HomeScreenView) {
            (currentView as HomeScreenView).startBaiduMap()
        } else {
            LogUtils.w(TAG, "startBaiduMap skipped: currentView is not HomeScreenView")
        }
    }

    private fun resetDialog() {
        LogUtils.d("LauncherActivity", "resetDialog()")
        disDialog = Handler()
        disDialog!!.postDelayed(runnable!!, disDiaLog_Time.toLong())
    }

    private fun initLanguage() {
        val lanValue = SystemProperties.get("persist.sys.languageType", "-1")
        LogUtils.i("LauncherActivity", "lanValue : $lanValue")
        if (lanValue.equals("0", ignoreCase = true)) {
            setLanguageContent("zh")
            setLanguage(Locale.CHINA)
        } else if (lanValue.equals("1", ignoreCase = true)) {
            setLanguageContent("en")
            setLanguage(Locale.CANADA)
        }
    }

    private fun setLanguageContent(lan: String) {
        val uri = Uri.parse("content://com.hsae.d531mc.systemsetting/haseSettingsTable")
        val bundle = Bundle()
        bundle.putCharSequence("value", lan)
        contentResolver.call(uri, "putValue", Global.LANGUAGE_SET, bundle)
    }

    private fun setLanguage(locale: Locale) {
        try {
            // ActivityManagerNative/IActivityManager 已由 framework-patch.jar 提供编译桩，直接引用（与原版一致）
            val am = ActivityManagerNative.getDefault()
            val config = am.configuration
            config.locale = locale
            try { config.javaClass.getField("userSetLocale").setBoolean(config, true) } catch (e: Exception) { LogUtils.w(TAG, "userSetLocale failed: " + e.message) }
            am.updateConfiguration(config)
            BackupManager.dataChanged("com.android.providers.settings")
        } catch (e: RemoteException) {
        }
    }

    override fun onResume() {
        super.onResume()
        LogUtils.i("LauncherActivity", "onResume: ")
        mbShowing = true
        if (currentView != null) {
            currentView!!.onResume()
        }
        viewResumed = true
        if (isStart) {
            Hmi.getInstance().initLauncher()
            isStart = false
        }
        AppState.app.setHomeShowing(true)
    }

    override fun onPause() {
        super.onPause()
        LogUtils.i("LauncherActivity", "onPause: ")
        AppState.app.setHomePause()
        mbShowing = false
        if (currentView != null) {
            currentView!!.onPause()
        }
        viewResumed = false
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i("LauncherActivity", "onStop: ")
        AppState.app.setHomeShowing(false)
        currentView!!.onStop()
        viewStarted = false
    }

    override fun onStart() {
        super.onStart()
        LogUtils.i("LauncherActivity", "onStart: ")
        LogUtils.d("LauncherActivity", "onStart time == " + System.currentTimeMillis())
        if (currentView != null) {
            currentView!!.onStart()
        }
        viewStarted = true
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i("LauncherActivity", "onDestroy: ")
        EventBus.getDefault().unregister(this)
        if (mapAutoStartedReveiver != null) {
            mapAutoStartedReveiver!!.onDestroy()
        }
        unregisterReceiver(mapAutoStartedReveiver)
        if (thirdPartyPackageReceiver != null) {
            unregisterReceiver(thirdPartyPackageReceiver)
            thirdPartyPackageReceiver = null
        }
        if (currentView != null) {
            currentView!!.onDestroy()
        }
        themeHandler.removeCallbacksAndMessages(null)
        mSettingsContentObserver.unregister(contentResolver)
        unregisterReceiver(languageReceiver)
        AppState.app.homePageDestroy()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.i("LauncherActivity", "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            currentView!!.refreshIcons(themeTag)
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.i(TAG, "onThirdPartyAppsChanged")
        // 新主题不直接订阅 EventBus；路由扫描完成事件以刷新共享数据源和已打开的选择弹窗。
        (currentView as? NewHomeScreenView)?.refreshIcons(themeTag)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onHomeBackgroundChanged(msg: HomeBackgroundChangedEvent) {
        LogUtils.i(TAG, "onHomeBackgroundChanged")
        (currentView as? NewHomeScreenView)?.refreshBackground()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onUserChanged(event: UserChangedEvent) {
        LogUtils.i("LauncherActivity", "onUserChanged(...) -> CurUserId:" + event.curUserId)
        ActivityManagerUtils.getInstance().finishAllActivity()
        currentView!!.refreshIcons(LauncherUtils.getThemeTag(this))
    }

    private abstract inner class SettingsContentObserver(handler: Handler) : ContentObserver(handler) {
        fun register(contentResolver: ContentResolver) {
            LogUtils.d("LauncherActivity", "register: ")
            contentResolver.registerContentObserver(Settings.System.getUriFor("ThemeTag"), false, this)
            contentResolver.registerContentObserver(Settings.System.getUriFor(ThemeSwitch.KEY), false, this)
        }

        fun unregister(contentResolver: ContentResolver) {
            LogUtils.d("LauncherActivity", "unregister: ")
            contentResolver.unregisterContentObserver(this)
        }

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            LogUtils.i(TAG, "SettingsContentObserver onChange: $uri")
            if (uri != null && uri.toString().contains(ThemeSwitch.KEY)) {
                themeHandler.removeCallbacks(themeRebuildRunnable)
                themeHandler.postDelayed(themeRebuildRunnable, 200L)
            }
        }
    }

    private val themeHandler: Handler = Handler()
    private val themeRebuildRunnable = Runnable { rebuildCurrentView() }

    private fun registLanguageReceiver() {
        LogUtils.d("LauncherActivity", "registLanguageReceiver() ")
        val intentFilter = IntentFilter("android.intent.action.LOCALE_CHANGED")
        registerReceiver(languageReceiver, intentFilter)
    }

    private fun getTopComponentInfo(): String {
        val topcmpName: ComponentName?
        val manager = applicationContext.getSystemService("activity") as ActivityManager
        val runningTaskInfos = manager.getRunningTasks(1)
        if (runningTaskInfos == null) {
            return ""
        }
        topcmpName = runningTaskInfos[0].topActivity ?: return ""
        Log.d("LauncherActivity", "getTopComponentInfo() -> pkg : " + topcmpName.packageName + ", class : " + topcmpName.className)
        return topcmpName.className
    }

    override fun onBackPressed() {
        LogUtils.w("LauncherActivity", "Launcher does not allow finished!")
    }

    companion object {
        private const val ACTIVITY_NOTRESUME = 2
        private const val ACTIVITY_ONRESUME = 1
        private const val AVM_ACTIVITY_NAME = "com.hsae.d531mc.vm.avm.AvmNewActivity"
        private const val CAR_CONFIG_TABLE = "car_config"
        private const val HIGH_CONFIG_VALUE = 1
        private const val HIGH_LOW_CONFIG = "hlc"
        const val HOME_PAPER_NUMBER = "home_paper_number"
        private const val LAUNCHER_ACTIVITY = "com.hsae.d531mc.launcher.ui.LauncherActivity"
        const val LAUNCHER_TO_AVM = "launcher_to_avm"
        const val TAG = "LauncherActivity"

        private var instance: LauncherActivity? = null
        var themeTag = 0

        @JvmStatic
        fun getInstance(): LauncherActivity? = instance
    }
}
