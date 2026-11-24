package com.hsae.d531mc.launcher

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
import com.hsae.autosdk.vcrm.VcrmManager
import com.hsae.d531mc.launcher.LanguageManager.LanguageReceiver
import com.hsae.d531mc.launcher.eventtools.ThemeChangeEvent
import com.hsae.d531mc.launcher.eventtools.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.eventtools.UserChangedEvent
import com.hsae.d531mc.launcher.model.impl.LauncherModel
import com.hsae.d531mc.launcher.receiver.MapAutoStartedReveiver
import com.hsae.d531mc.launcher.utils.Global
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.ThirdPartyAppManager
import com.hsae.d531mc.launcher.view.BaseLauncherView
import com.hsae.d531mc.launcher.view.clock.LauncherDigitalClockReceiver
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
    private var mAutoCoreReceiver: LauncherModel.AutoCoreReceiver? = null
    var mFirstPage: ViewGroup? = null
    var mLastPage: ViewGroup? = null
    private var mapAutoStartedReveiver: MapAutoStartedReveiver? = null
    private var thirdPartyPackageReceiver: BroadcastReceiver? = null
    private var mbShowing: Boolean = false
    private var runnable: Runnable? = null
    private var finishInit: Boolean = false
    private var isCreate: Boolean = false
    private val START_ACTION = "com.baidu.mapauto.launch_end"
    private val disDiaLog_Time = 10000
    private val mHandler: Handler = Handler()
    private val activityStatus = ACTIVITY_NOTRESUME
    private val mSettingsContentObserver: SettingsContentObserver = object : SettingsContentObserver(Handler()) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            try {
                VcrmManager.getVcrmManager().setUtilizationInfo(311, "1")
                Log.i("VCRM", "LauncherActivity===Theme changed===")
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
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
        LauncherApplication.getInstance()!!.setHomeFocus(hasFocus)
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
        carMode = Build.DEVICE
        LogUtils.d("LauncherActivity", "carMode : $carMode")
        LauncherUtils.setCarMode(carMode!!)
        mSettingsContentObserver.register(contentResolver)
        EventBus.getDefault().register(this)
        val languageManager = LanguageManager.getInstance()
        languageReceiver = languageManager.LanguageReceiver()
        registLanguageReceiver()
        currentView = HomeScreenView(this)
        setContentView((currentView as HomeScreenView).getRootView())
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

    fun startBaiduMap() {
        (currentView as HomeScreenView).startBaiduMap()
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
        if (isStart) {
            Hmi.getInstance().initLauncher()
            isStart = false
        }
        LauncherApplication.getInstance()!!.setHomeShowing(true)
    }

    override fun onPause() {
        super.onPause()
        LogUtils.i("LauncherActivity", "onPause: ")
        LauncherApplication.getInstance()!!.setHomePause()
        mbShowing = false
        if (currentView != null) {
            currentView!!.onPause()
        }
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i("LauncherActivity", "onStop: ")
        LauncherApplication.getInstance()!!.setHomeShowing(false)
        VcrmManager.getVcrmManager().setUtilizationInfoEnd(132)
        currentView!!.onStop()
    }

    override fun onStart() {
        super.onStart()
        LogUtils.i("LauncherActivity", "onStart: ")
        LogUtils.d("LauncherActivity", "onStart time == " + System.currentTimeMillis())
        VcrmManager.getVcrmManager().setUtilizationInfoStart(132)
        if (currentView != null) {
            currentView!!.onStart()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i("LauncherActivity", "onDestroy: ")
        EventBus.getDefault().unregister(this)
        if (mapAutoStartedReveiver != null) {
            mapAutoStartedReveiver!!.onDestory()
        }
        unregisterReceiver(mapAutoStartedReveiver)
        if (thirdPartyPackageReceiver != null) {
            unregisterReceiver(thirdPartyPackageReceiver)
            thirdPartyPackageReceiver = null
        }
        if (currentView != null) {
            currentView!!.onDestory()
        }
        mSettingsContentObserver.unregister(contentResolver)
        unregisterReceiver(languageReceiver)
        LauncherApplication.getInstance()!!.homePageDestory()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.i("LauncherActivity", "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            currentView!!.refreshIcons(themeTag)
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onUserChanged(event: UserChangedEvent) {
        LogUtils.i("LauncherActivity", "onUserChanged(...) -> CurUserId:" + event.curUserId)
        ActivityManagerUtils.getInstance().finishAllActivity()
        currentView!!.refreshIcons(LauncherUtils.getThemeTag(this))
    }

    private abstract class SettingsContentObserver(handler: Handler) : ContentObserver(handler) {
        fun register(contentResolver: ContentResolver) {
            LogUtils.d("LauncherActivity", "register: ")
            contentResolver.registerContentObserver(Settings.System.getUriFor("ThemeTag"), false, this)
        }

        fun unregister(contentResolver: ContentResolver) {
            LogUtils.d("LauncherActivity", "unregister: ")
            contentResolver.unregisterContentObserver(this)
        }

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
        }
    }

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
        private const val LAUNCHER_ACTIVITY = "com.hsae.d531mc.launcher.LauncherActivity"
        const val LAUNCHER_TO_AVM = "launcher_to_avm"
        const val TAG = "LauncherActivity"

        private var instance: LauncherActivity? = null
        var themeTag = 0

        @JvmStatic
        fun getInstance(): LauncherActivity? = instance
    }
}
