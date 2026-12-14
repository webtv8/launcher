package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.R
import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.SystemClock
import android.os.UserHandle
import android.provider.Settings
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.support.v4.app.NotificationCompat
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.vehicle.Vehicle

import com.hsae.d531mc.launcher.ui.R as AppR
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

object LauncherUtils {
    const val ALL_MENU_SQL_FLAG = "all_menu_sql_flag"
    const val ALL_MENU_TABLE_NAEM = "item_position"
    const val AUDIO_INFO_TYPE = 2
    const val AUDIO_PLAY_STATUS_TYPE = 0
    const val AUTO_PROGRESS_TYPE = 1
    const val AVC_MODE = "epoch_su2_imx6d"
    const val AVNT_MODE = "epoch_su2_imx6q"
    const val BT_STATUS_TYPE = 0
    const val CALL_INFO_TYPE = 1
    const val CALL_STATUS_TYPE = 4
    const val CALL_TIME_TYPE = 2
    const val CAN_CONNECT_CARLIFE = "canConnectCarLife"
    const val CARLIFE_CONNECT_MODE = "carLifeConnectMode"
    const val CLICK_DELAY_TIME = 200

    private const val CUT_FLAG = "-#-"
    private const val CUT_PRIORITY_FLAG = "-&-"

    const val DB_NAME = "Launcher.db"
    const val DB_VERSION = 26
    const val DEBUG = false
    const val DRIVINIG_ACTION = "infobank.com.action.launch_driving_information"
    const val FIRST_ICON = "first_icon"
    const val FIRST_POSITION = "first_position"
    const val FIRST_TITLE = "first_title"
    const val FIRST_WIDGET_INDEX = 0
    const val FOUR_ICON = "four_icon"
    const val FOUR_POSITION = "four_position"
    const val FOUR_TITLE = "four_title"
    const val SLOT5_TITLE = "slot5_title"
    const val SLOT6_TITLE = "slot6_title"
    const val SLOT7_TITLE = "slot7_title"
    const val SLOT8_TITLE = "slot8_title"

    /** 主页快捷栏第 5~8 槽（列数 6/8 时动态启用）的标题持久化键 */
    val EXTRA_SLOT_TITLE_KEYS = arrayOf(SLOT5_TITLE, SLOT6_TITLE, SLOT7_TITLE, SLOT8_TITLE)
    const val INIT_DB_LIST = 100
    const val IOT_VIEW_ACTION = "com.baidu.che.codriver.action.SMART_HOME"
    const val KEY_MUSIC_CONTROL = "key_music_play"
    const val LAST_MUSIC_ARTIST = "last_music_artist"
    const val LAST_MUSIC_BITMAP = "last_music_bitmap"
    const val LAST_MUSIC_CURRENT_TIME = "last_music_current_time"
    const val LAST_MUSIC_NAME = "last_music_name"
    const val LAST_MUSIC_PLAY_STATUS = "last_music_paly_status"
    const val LAST_MUSIC_TOTAL_TIME = "last_music_total_time"
    const val LAST_RADIO_NUMBER = "last_radio_number"
    const val LAST_RADIO_TYPE = "last_radio_type"
    const val LAST_SOURCE = "last_source"
    const val METHOD_GET_VALUE = "getValue"
    const val METHOD_PUT_VALUE = "putValue"
    const val MY_MENU_ICON_SQL_FLAG = "my_menu_icon_sql_flag"
    const val MY_MENU_ICON_TABLE_NAEM = "my_menu_grid_list"
    const val MY_MENU_RADIO_TABLE_NAEM = "my_menu_radio_grid_list"

    private const val OSD_NO_TITLE_ID = -98
    private const val OSD_TITLE_ID = -99

    const val PHONE_RECORD_TYPE = 3
    const val SECINDARY_MENU_BAIDU = 1
    const val SECINDARY_MENU_KEY = "SecondaryMenu"
    const val SECINDARY_MENU_MUSIC = 0
    const val SECOND_ICON = "second_icon"
    const val SECOND_POSITION = "second_position"
    const val SECOND_TITLE = "second_title"
    const val SECOND_WIDGET_INDEX = 1
    const val SELECTOR_FIRST_DATA = "selector_first_data"
    const val SELECTOR_SECOND_DATA = "selector_second_data"
    const val SLIDING_ICON = 1
    const val SLIDING_RADIO = 0
    const val SLIDING_STYLE = "sliding_style"
    const val SOURCE_BT_MUSIC = "BT_MUSIC"
    const val SOURCE_BT_MUSIC_TYPE = 2
    const val SOURCE_BT_PHONE = "BT_PHONE"
    const val SOURCE_CARLIFE_MUSIC = "CARLIFE_MUSIC"
    const val SOURCE_CARLIFE_MUSIC_TYPE = 7
    const val SOURCE_DRIVE_TALK = "DRIVE_TALK"
    const val SOURCE_EMPTY = "EMPTY"
    const val SOURCE_EMPTY_TYPE = 6
    const val SOURCE_KAOLA_FM = "KAOLA_FM"
    const val SOURCE_KAOLA_FM_TYPE = 4
    const val SOURCE_MY_MUSIC = "MY_MUSIC"
    const val SOURCE_MY_MUSIC_TYPE = 8
    const val SOURCE_MY_VIDEO = "MY_VIDEO"
    const val SOURCE_MY_VIDEO_TYPE = 9
    const val SOURCE_QQ_MUSIC = "QQ_MUSIC"
    const val SOURCE_QQ_MUSIC_TYPE = 3
    const val SOURCE_RADIO = "RADIO"
    const val SOURCE_RADIO_TYPE = 5
    const val SOURCE_USB_MUSIC = "USB_MUSIC"
    const val SOURCE_USB_MUSIC_TYPE = 0
    const val SOURCE_USB_VIDEO = "USB_VIDEO"
    const val SOURCE_USB_VIDEO_TYPE = 1
    const val SOURCE_VOICE = "VOICE"
    const val SOURCE_VOICE_TYPE = 10
    const val SP_NAME = "LAUNCHER_SP"

    private const val TAG = "LauncherUtils"

    const val THEME_TAG_FIRST_STYLE = 0
    const val THEME_TAG_SECOND_STYLE = 1
    const val THEME_TAG_THIRD_STYLE = 2
    const val THIRD_ICON = "third_icon"
    const val THIRD_POSITION = "third_position"
    const val THIRD_TITLE = "third_title"
    const val USE_CLICK_DELAY = true
    const val VALUE = "value"
    const val WEATHER_VIEW_ACTION = "com.baidu.car.action.IMITATE_WEATHER"
    const val WIDGET_BLPHONE = 5
    const val WIDGET_CARLIFE = 3
    const val WIDGET_CLOCK = 4
    const val WIDGET_DRIVEMSG = 2
    const val WIDGET_DRIVER_TALK = 6
    const val WIDGET_MUSIC = 0
    const val WIDGET_WEATHER = 1
    const val WIFI_STATUS_ACTION = "com.hkmc.intent.action.request_weather_update"

    var VERSION: String = Build.DISPLAY
    var START_SVM_TAG: String = "SVM"

    val CONTENT_URI = android.net.Uri.parse("content://com.hsae.d531mc.systemsetting/haseSettingsTable")

    private var carMode: String = "epoch_su2_imx6q"
    private var miSMKOption = -1

    @JvmStatic
    fun translucentStatusBar(activity: Activity) {
        val window = activity.window
        val mContentView = activity.findViewById<ViewGroup>(R.id.content)
        val mChildView = mContentView.getChildAt(0)
        if (mChildView != null) {
            mChildView.fitsSystemWindows = true
        }
        window.addFlags(67108864)
        window.addFlags(134217728)
    }

    @JvmStatic
    fun collapseStatusBar(mContext: Context) {
        val statusBarManager = mContext.getSystemService("statusbar") as? android.app.StatusBarManager ?: return
        statusBarManager.collapsePanels()
    }

    @JvmStatic
    fun collapseStatusBar2(mContext: Context) {
        val statusBarManager = mContext.getSystemService("statusbar") as? android.app.StatusBarManager ?: return
        statusBarManager.collapsePanels()
    }

    @JvmStatic
    fun hideStatusBar(win: Window) {
        win.decorView.systemUiVisibility = 4
    }

    @JvmStatic
    fun disableStatusBar(mContext: Context) {
        val statusBarManager = mContext.getSystemService("statusbar") as? android.app.StatusBarManager ?: return
        statusBarManager.disable(65536)
    }

    @JvmStatic
    fun queryActivityNameByPackage(ctx: Context, pkgName: String): String? {
        val mainIntent = Intent("android.intent.action.MAIN", null)
        mainIntent.addCategory("android.intent.category.LAUNCHER")
        mainIntent.setPackage(pkgName)
        val manager = ctx.packageManager
        val infos = manager.queryIntentActivities(mainIntent, 0)
        return if (infos.size > 0) {
            infos[0].activityInfo.name
        } else null
    }

    @JvmStatic
    fun isTopApp(context: Context, packageName: String): Boolean {
        val am = context.applicationContext.getSystemService("activity") as ActivityManager
        val list = am.runningAppProcesses ?: return false
        if (list.size == 0) {
            return false
        }
        for (process in list) {
            if (process.importance == 100 && process.processName == packageName) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun isTopApps(context: Context, packageNames: Array<String>?): Boolean {
        val am = context.applicationContext.getSystemService("activity") as ActivityManager
        val list = am.runningAppProcesses ?: return false
        if (list.size == 0 || packageNames == null) {
            return false
        }
        for (process in list) {
            if (process.importance == 100) {
                for (pkg in packageNames) {
                    if (process.processName == pkg) {
                        return true
                    }
                }
                return false
            }
        }
        return false
    }

    @JvmStatic
    fun getFrontActivityFullName(context: Context): String {
        val activityManager = context.applicationContext.getSystemService("activity") as ActivityManager
        return activityManager.getRunningTasks(1)[0].topActivity!!.className
    }

    @JvmStatic
    fun isTopActivity(context: Context, activity: Activity): Boolean {
        return isTopApp(context, activity.packageName) &&
            getFrontActivityFullName(context) == activity.javaClass.name
    }

    @JvmStatic
    fun getCarMode(): String = carMode

    @JvmStatic
    fun setCarMode(carmode: String) {
        carMode = carmode
    }

    @JvmStatic
    fun isAvcDevice(): Boolean {
        val bAvcCar = Soc.getInstance().isAVCDevice()
        LogUtils.d(TAG, "isAvcDevice() == $bAvcCar")
        return bAvcCar
    }

    @JvmStatic
    fun isAvntDevice(): Boolean {
        val bAvntCar = Soc.getInstance().isAVNTDevice()
        LogUtils.d(TAG, "isAvntDevice() == $bAvntCar")
        return bAvntCar
    }

    @JvmStatic
    fun isAdasDevice(): Boolean {
        val bAdasCar = Soc.getInstance().isAdasDevice()
        LogUtils.d(TAG, "isAdasDevice() == $bAdasCar")
        return bAdasCar
    }

    @JvmStatic
    @Synchronized
    fun isNuflCar(): Boolean {
        val bNuCar = Soc.getInstance().isNuCar()
        LogUtils.d(TAG, "isNuflCar() == $bNuCar")
        return bNuCar
    }

    @JvmStatic
    fun isKuCar(): Boolean {
        val bKuCar = Soc.getInstance().isKuCar()
        LogUtils.d(TAG, "isKuCar() == $bKuCar")
        return bKuCar
    }

    @JvmStatic
    fun isMultiVentCar(): Boolean {
        val bMultiVentCar = Soc.getInstance().isNx4cCar() || Soc.getInstance().isHevCar()
        LogUtils.d(TAG, "isMultiVentCar() == $bMultiVentCar")
        return bMultiVentCar
    }

    @JvmStatic
    fun isHevDevice(): Boolean {
        val bHevDevice = Soc.getInstance().isHevCar()
        LogUtils.d(TAG, "isHevDevice() == $bHevDevice")
        return bHevDevice
    }

    @JvmStatic
    fun setSMKOption(iSMKOption: Int) {
        miSMKOption = iSMKOption
    }

    @JvmStatic
    @Synchronized
    fun getSMKOption(): Int {
        if (miSMKOption == -1) {
            miSMKOption = Vehicle.getInstance().getConfig(4)
        }
        val iReturn = miSMKOption
        LogUtils.i(TAG, "getSMKOption: $iReturn")
        return iReturn
    }

    @JvmStatic
    fun isDriverTalkEnabled(): Boolean = isKuCar()

    @JvmStatic
    fun isBLEEnabled(): Boolean {
        var bEnabled = true
        if (isNuflCar() && isAvcDevice() && getSMKOption() != 1) {
            bEnabled = false
        }
        LogUtils.d(TAG, "isBLEEnabled() -> bEnabled:$bEnabled")
        return bEnabled
    }

    @JvmStatic
    fun isHighConfigurationCar(): Boolean = !isAvcDevice()

    @JvmStatic
    fun setThemeTag(mContext: Context, tag: Int) {
        Settings.System.putInt(mContext.contentResolver, "ThemeTag", tag)
    }

    @JvmStatic
    fun getThemeTag(mContext: Context): Int {
        return Settings.System.getInt(mContext.contentResolver, "ThemeTag", 0)
    }

    @JvmStatic
    fun changeBitmapToCoding(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 50, baos)
        return Base64.encodeToString(baos.toByteArray(), 0)
    }

    @JvmStatic
    fun changeCodingtoBitmap(values: String): Bitmap {
        val bais = ByteArrayInputStream(Base64.decode(values.toByteArray(), 0))
        return BitmapFactory.decodeStream(bais)
    }

    @JvmStatic
    fun rsBlur(context: Context, source: Bitmap): Bitmap {
        val renderScript = RenderScript.create(context)
        Log.i(TAG, "scale size:" + source.width + "*" + source.height)
        val input = Allocation.createFromBitmap(renderScript, source)
        val output = Allocation.createTyped(renderScript, input.type)
        val scriptIntrinsicBlur = ScriptIntrinsicBlur.create(renderScript, Element.U8_4(renderScript))
        scriptIntrinsicBlur.setInput(input)
        scriptIntrinsicBlur.forEach(output)
        output.copyTo(source)
        renderScript.destroy()
        return source
    }

    @JvmStatic
    fun isAppAlive(context: Context, packageName: String): Boolean {
        val activityManager = context.getSystemService("activity") as ActivityManager
        val processInfos = activityManager.runningAppProcesses ?: return false
        for (i in processInfos.indices) {
            if (processInfos[i].processName == packageName) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun startActivityAsCurrentUser(context: Context?, intent: Intent): Boolean {
        if (context == null) {
            return false
        }
        startActivityAsCurrentUser(context, intent, false)
        return true
    }

    @JvmStatic
    fun startActivityAsCurrentUser(context: Context?, intent: Intent, bBeep: Boolean): Boolean {
        if (context == null) {
            return false
        }
        // Context#startActivityAsUser 由 libs/framework-patch.jar 编译桩直调，
        // 运行时由车机 framework 提供实现（反射桥 HiddenApiBridge 已退役，
        // 此前反射 invoke 失败会导致点击图标无反应）
        // [定制] 外部应用统一在顶部悬浮地图区域内以自由窗口显示，不遮挡快捷键行与空调栏
        if (!FloatingAppWindow.startActivityAsUser(context, intent)) {
            context.startActivityAsUser(intent, UserHandle.CURRENT)
        }
        if (bBeep) {
            AutoSettings.getInstance().SetBeepAction()
        }
        return true
    }

    @JvmStatic
    fun startActivityAsCurrentUserByPermission(context: Context?, intent: Intent, iType: Int): Boolean {
        return startActivityAsCurrentUserByPermission(context, intent, iType, false)
    }

    @JvmStatic
    fun startActivityAsCurrentUserByPermission(context: Context?, intent: Intent?, iTypeIn: Int, bBeep: Boolean): Boolean {
        if (context == null || intent == null) {
            return false
        }
        startActivityAsCurrentUser(context, intent, bBeep)
        return true
    }

    @JvmStatic
    fun startActivityByPermission(context: Context?, intent: Intent?, iTypeIn: Int): Boolean {
        if (context == null || intent == null) {
            return false
        }
        context.startActivity(intent)
        return true
    }

    @JvmStatic
    fun sendBroadcastAsCurrentUser(context: Context?, intent: Intent): Boolean {
        if (context == null) {
            return false
        }
        // Context#sendBroadcastAsUser 由 framework-patch 编译桩直调（反射桥已退役），
        // 与原版 Java 行为对齐：无降级兜底，异常需真机排查
        context!!.sendBroadcastAsUser(intent, UserHandle.CURRENT)
        return true
    }

    @JvmStatic
    fun bindServiceAsCurrentUser(context: Context?, service: Intent, conn: ServiceConnection, flagsr: Int): Boolean {
        if (context != null) {
            // Context#bindServiceAsUser 由 framework-patch 编译桩直调（反射桥已退役）
            return context.bindServiceAsUser(service, conn, flagsr, UserHandle.CURRENT)
        }
        return false
    }

    @JvmStatic
    fun showNoTitleOsd(context: Context, text: String) {
        Log.d(TAG, "MyApplication----showNoTitleOsd: text=$text")
        val notifyManager = context.getSystemService("notification") as NotificationManager
        val builder = NotificationCompat.Builder(context)
            .setSmallIcon(AppR.drawable.ic_launcher)
            .setContentTitle(text + CUT_PRIORITY_FLAG)
            .setContentText(text)
            .setTicker(text)
        notifyManager.notify(OSD_NO_TITLE_ID, builder.build())
    }

    @JvmStatic
    fun showTitleOsd(context: Context, titleText: String, text: String) {
        Log.i(TAG, "LauncherUtils---showTitleOsd---titleText:$titleText---text:$text")
        val notifyManager = context.getSystemService("notification") as NotificationManager
        val builder = NotificationCompat.Builder(context)
            .setSmallIcon(AppR.drawable.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(text)
            .setTicker(titleText + CUT_PRIORITY_FLAG + CUT_FLAG + text)
        notifyManager.notify(OSD_TITLE_ID, builder.build())
    }

    @JvmStatic
    fun showNoTitleOsd(iStringId: Int) {
        Soc.getInstance().showOSD(iStringId)
    }

    @JvmStatic
    fun showNoTitleOsd(strContent: String) {
        Soc.getInstance().showNoTitleOsd(strContent, -1)
    }

    @JvmStatic
    fun showTitleOsd(strTitleText: String, strText: String) {
        Soc.getInstance().showContainTitleOsd(strTitleText, strText, -1)
    }

    @JvmStatic
    fun judgeToShowUsm(bIgnOn: Boolean): Boolean {
        val bShowUsm: Boolean = if (bIgnOn) {
            if (Soc.getInstance().isSu2Car()) {
                LogUtils.d(TAG, "judgeToShowUsm() -> isSu2Car() == true! Not showing USM!")
                false
            } else {
                true
            }
        } else {
            false
        }
        LogUtils.d(TAG, "judgeToShowUsm() -> bShowUsm : $bShowUsm")
        return bShowUsm
    }

    @JvmStatic
    fun isDelayTimeOut(iLastClickTime: LongArray?): Boolean {
        return isDelayTimeOut(iLastClickTime, CLICK_DELAY_TIME)
    }

    @JvmStatic
    fun isDelayTimeOut(jArr: LongArray?, i: Int): Boolean {
        if (jArr == null) {
            LogUtils.w(TAG, "USE_CLICK_DELAY -> true,iLastClickTime -> null")
            return true
        }
        val jElapsedRealtime = SystemClock.elapsedRealtime()
        if (jElapsedRealtime - jArr[0] > i) {
            LogUtils.d(TAG, "isDelayTimeOut -> iCurrentTime:$jElapsedRealtime,iLastClickTime:${jArr[0]},return true!")
            jArr[0] = jElapsedRealtime
            return true
        }
        LogUtils.d(TAG, "isDelayTimeOut -> iCurrentTime:$jElapsedRealtime,iLastClickTime:${jArr[0]},return false!")
        return false
    }
}
