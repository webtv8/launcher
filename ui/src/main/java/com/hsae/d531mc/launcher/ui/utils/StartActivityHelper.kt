package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.core.utils.Global
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.dialog.PopupChooseToDisconnect
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.ui.air.common.Util
import com.hsae.d531mc.launcher.slideing.WidgetSlidingChoose
import com.hsae.d531mc.launcher.core.contract.BtPhoneCallListener
import com.hsae.d531mc.launcher.core.contract.BtPhoneStateListener
import com.hsae.d531mc.launcher.core.contract.PowerOffStateListener
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.PowerManager
import android.provider.Settings
import com.hsae.autosdk.air.AirProxy
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.autosdk.bt.phone.info.BTRemoteDeviceInfo
import com.hsae.autosdk.radio.RadioProxy
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.tms.TmsManager

import com.hsae.d531mc.launcher.AllMenuActivity
import com.hsae.d531mc.launcher.ui.R

import com.hsae.d531mc.launcher.ui.dialog.Su2CustomDialog
import de.greenrobot.event.EventBus
import tianshuang.globalkey.JGlobalKeyIF

class StartActivityHelper(context: Context) {
    private var airCleanEnable: Boolean = false
    private var btPairedList: List<BTRemoteDeviceInfo>? = null
    private var btRemotlist: List<BTRemoteDeviceInfo>? = null
    private var list: MutableList<IconBean>? = null
    private var mBtDialog: Su2CustomDialog? = null
    private val mBtPhoneProxy: BtPhoneProxy = BtPhoneProxy.getInstance()
    private var mCarLifeDialog: Su2CustomDialog? = null
    private var mContext: Context? = context.applicationContext
    private var mRebootDialog: Su2CustomDialog? = null
    private var map: MutableMap<String, IconBean>? = null
    private var mbDriverTalk: Boolean = false
    private var popup: PopupChooseToDisconnect? = null
    private val radioProxy: RadioProxy = RadioProxy.getInstance()
    private var usbPhotoEnable: Boolean = false
    private var usbVideoEnable: Boolean = false

    private val mHandler: Handler = Handler()

    // startIconIntent 分支用字符串缓存：图标名/包名/类名等 getString 结果只需解析一次，
    // 后续点击走 HashMap 命中（仅 UI 线程访问，无需同步）
    private val nameCache: MutableMap<Int, String> = mutableMapOf()

    private fun iconStr(resId: Int): String = nameCache.getOrPut(resId) { mContext!!.getString(resId) }

    private val mBtPhoneCallListener = object : BtPhoneCallListener {
        override fun onBtPhoneCallListener(iStatus: Int) {
            LogUtils.i(TAG, "onBtPhoneCallListener(...) -> iStatus:$iStatus")
            if (iStatus != 0 && mBtDialog != null && mBtDialog!!.isShowing) {
                LogUtils.d(TAG, "onBtPhoneCallListener(...) -> mBtDialog.dismiss()!")
                mBtDialog!!.dismiss()
            }
        }
    }

    private val mSourceChangedListener = object : LauncherPresenter.SourceChangedListener {
        override fun onSourceChanged(currentSource: String?) {
        if (currentSource != null && currentSource == LauncherUtils.SOURCE_DRIVE_TALK) {
            LogUtils.d(TAG, "SourceChangedListener() -> DRIVE_TALK!")
            mbDriverTalk = true
        } else {
            LogUtils.d(TAG, "SourceChangedListener() -> It's not driver talk mode!")
            mbDriverTalk = false
        }
        }
    }

    private val mRunnableDriverTalkDelayShowOsd = Runnable {
        if (mbDriverTalk) {
            if (isOnForground(mContext!!, mContext!!.getString(R.string.baidumap_package_name))) {
                LogUtils.i(TAG, "Runnable() -> show_map_while_drivertalk_active!")
                LauncherUtils.showTitleOsd(
                    mContext!!.resources.getString(R.string.launcher_drivertalk_title),
                    mContext!!.resources.getString(R.string.show_map_while_drivertalk_active)
                )
                return@Runnable
            } else {
                LogUtils.d(TAG, "Runnable() -> baidumap not on forground!")
                return@Runnable
            }
        }
        LogUtils.d(TAG, "Runnable() -> It's not driver talk mode!")
    }

    private val mBtPhoneStateListener = object : BtPhoneStateListener {
        override fun onBtPhoneStateChanged(bConnect: Boolean) {
            LogUtils.d(TAG, "onBtPhoneStateChanged -> bConnect:$bConnect")
            if (bConnect && mBtDialog != null && mBtDialog!!.isShowing) {
                mBtDialog!!.dismiss()
                LogUtils.i(TAG, "onBtPhoneStateChanged -> BtDialog dismiss！")
            }
        }
    }

    private val mPowerOffStateListener = object : PowerOffStateListener {
        override fun onPowerOffStateChanged(bPowerOn: Boolean) {
            LogUtils.i(TAG, "onPowerOffStateChanged() -> bPowerOn:$bPowerOn")
            if (!bPowerOn) {
                hideDialog()
            }
        }
    }

    init {
        LogUtils.i(TAG, "StartActivityHelper()")
        registerSourceChangedListener(mSourceChangedListener)
        registerBtPhoneCallListener(mBtPhoneCallListener)
        AppState.app.registerBtPhoneStateListener(mBtPhoneStateListener)
        AppState.app.registerPowerOffStateListener(mPowerOffStateListener)
    }

    fun initUsbIconEnableStatus(usbVideoEnable: Boolean, usbPhotoEnable: Boolean, airCleanEnable: Boolean) {
        this.usbVideoEnable = usbVideoEnable
        this.usbPhotoEnable = usbPhotoEnable
        this.airCleanEnable = airCleanEnable
    }

    fun initData(list: MutableList<IconBean>?, map: MutableMap<String, IconBean>?) {
        LogUtils.i(TAG, "initData()")
        this.list = list
        this.map = map
        val ctx = mContext!!
        initIcon(ctx.getString(R.string.launcher_radio_name), ctx.getString(R.string.radio_package_name), ctx.getString(R.string.radio_class_name), R.drawable.su2_radio_icon_1, R.drawable.su2_radio_icon_2_nor, R.drawable.su2_radio_icon_3, false)
        initIcon(ctx.getString(R.string.su2_btphone), ctx.getString(R.string.btphone_package_name), ctx.getString(R.string.btphone_class_name), R.drawable.su2_btphone_icon_1, R.drawable.su2_btphone_icon_2_nor, R.drawable.su2_btphone_icon_3, false)
        initIcon(ctx.getString(R.string.su2_qqmusic), ctx.getString(R.string.qqmusic_package_name), ctx.getString(R.string.qqmusic_class_name), R.drawable.su2_qqmusic_icon_1, R.drawable.su2_qqmusic_icon_2_nor, R.drawable.su2_qqmusic_icon_3, true)
        initIcon(ctx.getString(R.string.su2_kaola), ctx.getString(R.string.kaola_package_name), ctx.getString(R.string.kaola_class_name), R.drawable.su2_kaola_icon_1, R.drawable.su2_kaola_icon_2_nor, R.drawable.su2_kaola_icon_3, true)
        initIcon(ctx.getString(R.string.su2_music), ctx.getString(R.string.secondary_music_package_name), null, R.drawable.su2_music_icon_1, R.drawable.su2_music_icon_2_nor, R.drawable.su2_music_icon_3, false)
        initIcon(ctx.getString(R.string.su2_video), ctx.getString(R.string.video_package_name), ctx.getString(R.string.video_class_name), R.drawable.su2_video_icon_1, R.drawable.su2_video_icon_2_nor, R.drawable.su2_video_icon_3, false)
        initIcon(ctx.getString(R.string.su2_picture), ctx.getString(R.string.image_package_name), ctx.getString(R.string.image_class_name), R.drawable.su2_picture_icon_1, R.drawable.su2_picture_icon_2_nor, R.drawable.su2_picture_icon_3, false)
        initIcon(ctx.getString(R.string.oil_consumption), ctx.getString(R.string.oil_consumption_package_name), ctx.getString(R.string.oil_consumption_class_name), R.drawable.oil_consumption_icon_1, R.drawable.oil_consumption_icon_2, R.drawable.oil_consumption_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu), ctx.getString(R.string.secondary_baidu_package_name), null, R.drawable.su2_baidu_icon_1, R.drawable.su2_baidu_icon_2_nor, R.drawable.su2_baidu_icon_3, true)
        initIcon(ctx.getString(R.string.su2_CarLife), ctx.getString(R.string.CarLife_package_name), ctx.getString(R.string.CarLife_class_name), R.drawable.su2_carlife_icon_1, R.drawable.su2_carlife_icon_2_nor, R.drawable.su2_carlife_icon_3, false)
        if (AppState.mCameraType == 2) {
            initIcon(ctx.getString(R.string.su2_Svm), ctx.getString(R.string.svm_package_name), ctx.getString(R.string.svm_class_name), R.drawable.su2_svm_icon_1, R.drawable.su2_svm_icon_2_nor, R.drawable.su2_svm_icon_3, true)
        } else {
            LogUtils.d(TAG, "initData(...) -> AppState.mCameraType != Constant.TYPE_CAR_SVM!")
        }
        initIcon(ctx.getString(R.string.su2_drive_message), ctx.getString(R.string.drive_message_package_name), null, R.drawable.su2_drive_icon_1, R.drawable.su2_drive_icon_2_nor, R.drawable.su2_drive_icon_3, true)
        initIcon(ctx.getString(R.string.su2_car_maintain), ctx.getString(R.string.car_maintain_package_name), null, R.drawable.su2_maintain_icon_1, R.drawable.su2_maintain_icon_2_nor, R.drawable.su2_maintain_icon_3, true)
        if (LauncherUtils.isBLEEnabled()) {
            initIcon(ctx.getString(R.string.su2_ble), ctx.getString(R.string.ble_package_name), null, R.drawable.su2_ble_icon_1, R.drawable.su2_ble_icon_2_nor, R.drawable.su2_ble_icon_3, false)
        }
        initIcon(ctx.getString(R.string.su2_UsrProfile), ctx.getString(R.string.UsrProfile_package_name), ctx.getString(R.string.UsrProfile_class_name), R.drawable.su2_usrprofile_icon_1, R.drawable.su2_usrprofile_icon_2_nor, R.drawable.su2_usrprofile_icon_3, false)
        initIcon(ctx.getString(R.string.su2_BlueLink), ctx.getString(R.string.BlueLink_package_name), null, R.drawable.su2_bluelink_icon_1, R.drawable.su2_bluelink_icon_2_nor, R.drawable.su2_bluelink_icon_3, true)
        initIcon(ctx.getString(R.string.ku_usm), ctx.getString(R.string.secondary_usm_package_name), null, R.drawable.icon_usm1, R.drawable.icon_usm2, R.drawable.icon_usm3, false)
        if (AppState.app.getAirSeatState() == 1) {
            initIcon(ctx.getString(R.string.air_seat_control), ctx.getString(R.string.air_seat_control_package_name), ctx.getString(R.string.air_seat_control_class_name), R.drawable.su2_seat_control_icon_1, R.drawable.su2_seat_control_icon_2_nor, R.drawable.su2_seat_control_icon_3, false)
        }
        initIcon(ctx.getString(R.string.su2_QuickGuide), ctx.getString(R.string.QuickGuide_package_name), ctx.getString(R.string.QuickGuide_class_name), R.drawable.su2_quickguide_icon_1, R.drawable.su2_quickguide_icon_2_nor, R.drawable.su2_quickguide_icon_3, false)
        initIcon(ctx.getString(R.string.su2_VideoGuide), ctx.getString(R.string.VideoGuide_package_name), ctx.getString(R.string.VideoGuide_class_name), R.drawable.su2_videoguide_icon_1, R.drawable.su2_videoguide_icon_2, R.drawable.su2_videoguide_icon_3, true)
        initIcon(ctx.getString(R.string.ku_quietmode), ctx.getString(R.string.secondary_quietmode_package_name), null, R.drawable.icon_quitemode1, R.drawable.icon_quitemode2, R.drawable.icon_quitemode3, false)
        if (LauncherUtils.isHevDevice()) {
            initIcon(ctx.getString(R.string.hev_car), ctx.getString(R.string.hev_package_name), ctx.getString(R.string.hev_class_name), R.drawable.hev_icon_1, R.drawable.hev_icon_2, R.drawable.hev_icon_3, false)
        } else {
            LogUtils.d(TAG, "isHevDevice() == false, skip HEV icon!")
        }
        if (LauncherUtils.isDriverTalkEnabled()) {
            initIcon(ctx.getString(R.string.ku_drivertalk), ctx.getString(R.string.secondary_drivertalk_package_name), null, R.drawable.icon_drivertalk1, R.drawable.icon_drivertalk2, R.drawable.icon_drivertalk3, false)
        } else {
            LogUtils.d(TAG, "initData(...) -> LauncherUtils.isDriverTalkEnabled() == false!")
        }
        initIcon(ctx.getString(R.string.su2_MyMenu), ctx.getString(R.string.secondary_mymenu_package_name), null, R.drawable.su2_mymenu_icon_1, R.drawable.su2_mymenu_icon_2_nor, R.drawable.su2_mymenu_icon_3, false)
        initIcon(ctx.getString(R.string.su2_Setting), ctx.getString(R.string.Setting_package_name), ctx.getString(R.string.Setting_class_name_test), R.drawable.su2_setting_icon_1, R.drawable.su2_setting_icon_2_nor, R.drawable.su2_setting_icon_3, false)
        appendThirdPartyIcons()
        initIcon(ctx.getString(R.string.launcher_app_list), APP_LIST_PACKAGE, null, R.drawable.su2_all_menu, R.drawable.su2_all_menu, R.drawable.su2_all_menu, false)
        initIcon(ctx.getString(R.string.su2_reboot), ctx.getString(R.string.reboot_package_name), null, R.drawable.su2_reboot_icon1, R.drawable.su2_reboot_icon2, R.drawable.su2_reboot_icon3, false)
    }


    fun initAllMenuData(list: MutableList<IconBean>?, map: MutableMap<String, IconBean>?) {
        LogUtils.i(TAG, "initAllMenuData()")
        this.list = list
        this.map = map
        val ctx = mContext!!
        initIcon(ctx.getString(R.string.launcher_radio_name), ctx.getString(R.string.radio_package_name), ctx.getString(R.string.radio_class_name), R.drawable.su2_radio_icon_1, R.drawable.su2_radio_icon_2_nor, R.drawable.su2_radio_icon_3, false)
        initIcon(ctx.getString(R.string.su2_btphone), ctx.getString(R.string.btphone_package_name), ctx.getString(R.string.btphone_class_name), R.drawable.su2_btphone_icon_1, R.drawable.su2_btphone_icon_2_nor, R.drawable.su2_btphone_icon_3, false)
        initIcon(ctx.getString(R.string.su2_qqmusic), ctx.getString(R.string.qqmusic_package_name), ctx.getString(R.string.qqmusic_class_name), R.drawable.su2_qqmusic_icon_1, R.drawable.su2_qqmusic_icon_2_nor, R.drawable.su2_qqmusic_icon_3, true)
        initIcon(ctx.getString(R.string.su2_kaola), ctx.getString(R.string.kaola_package_name), ctx.getString(R.string.kaola_class_name), R.drawable.su2_kaola_icon_1, R.drawable.su2_kaola_icon_2_nor, R.drawable.su2_kaola_icon_3, true)
        initIcon(ctx.getString(R.string.su2_my_music), ctx.getString(R.string.my_music_package_name), ctx.getString(R.string.my_music_package_name), R.drawable.su2_my_music_icon_1, R.drawable.su2_my_music_icon_2_nor, R.drawable.su2_my_music_icon_3, false)
        initIcon(ctx.getString(R.string.su2_usb_music), ctx.getString(R.string.usb_package_name), ctx.getString(R.string.usb_class_name), R.drawable.su2_usb_music_icon_1, R.drawable.su2_usb_icon_2_nor, R.drawable.su2_usb_music_icon_3, false)
        initIcon(ctx.getString(R.string.bt_music), ctx.getString(R.string.bt_package_name), ctx.getString(R.string.bt_class_name), R.drawable.su2_btmusic_icon_1, R.drawable.su2_bt_music_icon_2_nor, R.drawable.su2_btmusic_icon_3, false)
        initIcon(ctx.getString(R.string.su2_picture), ctx.getString(R.string.image_package_name), ctx.getString(R.string.image_class_name), R.drawable.su2_picture_icon_1, R.drawable.su2_picture_icon_2_nor, R.drawable.su2_picture_icon_3, false)
        initIcon(ctx.getString(R.string.oil_consumption), ctx.getString(R.string.oil_consumption_package_name), ctx.getString(R.string.oil_consumption_class_name), R.drawable.oil_consumption_icon_1, R.drawable.oil_consumption_icon_2, R.drawable.oil_consumption_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidumap), ctx.getString(R.string.baidumap_package_name), ctx.getString(R.string.baidumap_class_name), R.drawable.su2_map_menu_icon_1, R.drawable.su2_map_menu_icon_2, R.drawable.su2_map_menu_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu_menu), ctx.getString(R.string.baid_menu_package_name), ctx.getString(R.string.baid_menu_package_name), R.drawable.su2_map_icon_1, R.drawable.su2_map_icon_2, R.drawable.su2_map_icon_3, true)
        initIcon(ctx.getString(R.string.su2_duerOS), ctx.getString(R.string.DuerOS_package_name), ctx.getString(R.string.DuerOS_class_name), R.drawable.su2_dueros_icon_1, R.drawable.su2_dueros_icon_2, R.drawable.su2_dueros_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu_weather), ctx.getString(R.string.baid_weather_package_name), ctx.getString(R.string.baid_weather_package_name), R.drawable.su2_weather_icon_1, R.drawable.su2_weather_icon_2, R.drawable.su2_weather_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu_violation), ctx.getString(R.string.baid_violation_package_name), ctx.getString(R.string.baid_violation_package_name), R.drawable.su2_violation_icon_1, R.drawable.su2_violation_icon_2, R.drawable.su2_violation_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu_park), ctx.getString(R.string.baid_park_package_name), ctx.getString(R.string.baid_park_package_name), R.drawable.su2_park_icon_1, R.drawable.su2_park_icon_2, R.drawable.su2_park_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu_home), ctx.getString(R.string.baid_home_package_name), ctx.getString(R.string.baid_home_package_name), R.drawable.su2_cartohome_icon_1, R.drawable.su2_cartohome_icon_2, R.drawable.su2_cartohome_icon_3, true)
        initIcon(ctx.getString(R.string.su2_CarLife), ctx.getString(R.string.CarLife_package_name), ctx.getString(R.string.CarLife_class_name), R.drawable.su2_carlife_icon_1, R.drawable.su2_carlife_icon_2_nor, R.drawable.su2_carlife_icon_3, false)
        if (AppState.mCameraType == 2) {
            initIcon(ctx.getString(R.string.su2_Svm), ctx.getString(R.string.svm_package_name), ctx.getString(R.string.svm_class_name), R.drawable.su2_svm_icon_1, R.drawable.su2_svm_icon_2_nor, R.drawable.su2_svm_icon_3, true)
        }
        initIcon(ctx.getString(R.string.su2_drive_message), ctx.getString(R.string.drive_message_package_name), null, R.drawable.su2_drive_icon_1, R.drawable.su2_drive_icon_2_nor, R.drawable.su2_drive_icon_3, true)
        initIcon(ctx.getString(R.string.su2_car_maintain), ctx.getString(R.string.car_maintain_package_name), null, R.drawable.su2_maintain_icon_1, R.drawable.su2_maintain_icon_2_nor, R.drawable.su2_maintain_icon_3, true)
        if (LauncherUtils.isBLEEnabled()) {
            initIcon(ctx.getString(R.string.su2_ble), ctx.getString(R.string.ble_package_name), null, R.drawable.su2_ble_icon_1, R.drawable.su2_ble_icon_2_nor, R.drawable.su2_ble_icon_3, false)
        }
        initIcon(ctx.getString(R.string.su2_UsrProfile), ctx.getString(R.string.UsrProfile_package_name), ctx.getString(R.string.UsrProfile_class_name), R.drawable.su2_usrprofile_icon_1, R.drawable.su2_usrprofile_icon_2_nor, R.drawable.su2_usrprofile_icon_3, false)
        initIcon(ctx.getString(R.string.su2_BlueLink), ctx.getString(R.string.BlueLink_package_name), null, R.drawable.su2_bluelink_icon_1, R.drawable.su2_bluelink_icon_2_nor, R.drawable.su2_bluelink_icon_3, true)
        initIcon(ctx.getString(R.string.ku_usm), ctx.getString(R.string.secondary_usm_package_name), null, R.drawable.icon_usm1, R.drawable.icon_usm2, R.drawable.icon_usm3, false)
        if (AppState.app.getAirSeatState() != -1) {
            initIcon(ctx.getString(R.string.air_seat_control), ctx.getString(R.string.air_seat_control_package_name), ctx.getString(R.string.air_seat_control_class_name), R.drawable.su2_seat_control_icon_1, R.drawable.su2_seat_control_icon_2_nor, R.drawable.su2_seat_control_icon_3, false)
        }
        initIcon(ctx.getString(R.string.su2_QuickGuide), ctx.getString(R.string.QuickGuide_package_name), ctx.getString(R.string.QuickGuide_class_name), R.drawable.su2_quickguide_icon_1, R.drawable.su2_quickguide_icon_2_nor, R.drawable.su2_quickguide_icon_3, false)
        initIcon(ctx.getString(R.string.su2_VideoGuide), ctx.getString(R.string.VideoGuide_package_name), ctx.getString(R.string.VideoGuide_class_name), R.drawable.su2_videoguide_icon_1, R.drawable.su2_videoguide_icon_2, R.drawable.su2_videoguide_icon_3, true)
        initIcon(ctx.getString(R.string.su2_baidu), ctx.getString(R.string.secondary_baidu_package_name), null, R.drawable.su2_baidu_icon_1, R.drawable.su2_baidu_icon_2_nor, R.drawable.su2_baidu_icon_3, true)
        initIcon(ctx.getString(R.string.su2_music), ctx.getString(R.string.secondary_music_package_name), null, R.drawable.su2_music_icon_1, R.drawable.su2_music_icon_2_nor, R.drawable.su2_music_icon_3, false)
        initIcon(ctx.getString(R.string.su2_video), ctx.getString(R.string.video_package_name), ctx.getString(R.string.video_class_name), R.drawable.su2_video_icon_1, R.drawable.su2_video_icon_2_nor, R.drawable.su2_video_icon_3, false)
        initIcon(ctx.getString(R.string.ku_quietmode), ctx.getString(R.string.secondary_quietmode_package_name), null, R.drawable.icon_quitemode1, R.drawable.icon_quitemode2, R.drawable.icon_quitemode3, false)
        if (LauncherUtils.isHevDevice()) {
            initIcon(ctx.getString(R.string.hev_car), ctx.getString(R.string.hev_package_name), ctx.getString(R.string.hev_class_name), R.drawable.hev_icon_1, R.drawable.hev_icon_2, R.drawable.hev_icon_3, false)
        } else {
            LogUtils.d(TAG, "isHevDevice() == false, skip HEV icon!")
        }
        if (LauncherUtils.isDriverTalkEnabled()) {
            initIcon(ctx.getString(R.string.ku_drivertalk), ctx.getString(R.string.secondary_drivertalk_package_name), null, R.drawable.icon_drivertalk1, R.drawable.icon_drivertalk2, R.drawable.icon_drivertalk3, false)
        } else {
            LogUtils.d(TAG, "initAllMenuData(...) -> LauncherUtils.isDriverTalkEnabled() == false!")
        }
        initIcon(ctx.getString(R.string.su2_MyMenu), ctx.getString(R.string.secondary_mymenu_package_name), null, R.drawable.su2_mymenu_icon_1, R.drawable.su2_mymenu_icon_2_nor, R.drawable.su2_mymenu_icon_3, false)
        initIcon(ctx.getString(R.string.su2_Setting), ctx.getString(R.string.Setting_package_name), ctx.getString(R.string.Setting_class_name_test), R.drawable.su2_setting_icon_1, R.drawable.su2_setting_icon_2_nor, R.drawable.su2_setting_icon_3, false)
        appendThirdPartyIcons()
        initIcon(ctx.getString(R.string.launcher_app_list), APP_LIST_PACKAGE, null, R.drawable.su2_all_menu, R.drawable.su2_all_menu, R.drawable.su2_all_menu, false)
        initIcon(ctx.getString(R.string.su2_reboot), ctx.getString(R.string.reboot_package_name), null, R.drawable.su2_reboot_icon1, R.drawable.su2_reboot_icon2, R.drawable.su2_reboot_icon3, false)
    }

    /**
     * 在当前 list/map 末尾追加第三方应用段（内置图标在前、第三方在后）。
     * 条目缓存未就绪时为空列表，并触发一次后台扫描，完成后发 ThirdPartyAppsChangedEvent
     * 通知各页面重建。
     */
    private fun appendThirdPartyIcons() {
        val ctx = mContext ?: return
        val beans = ThirdPartyAppManager.buildIconBeans(ctx)
        if (beans.isNotEmpty()) {
            if (list != null) {
                list!!.addAll(beans)
            }
            if (map != null) {
                for (bean in beans) {
                    map!![bean.packageName!!] = bean
                }
            }
        }
        if (ThirdPartyAppManager.getEntries() == null) {
            ThirdPartyAppManager.scanAsync(ctx) {
                EventBus.getDefault().post(ThirdPartyAppsChangedEvent())
            }
        }
    }

    fun initBaiduView(map: MutableMap<String, IconBean>?): List<IconBean> {
        this.map = map
        val listtmp = ArrayList<IconBean>()
        val ctx = mContext!!
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidumap), ctx.getString(R.string.baidumap_package_name), ctx.getString(R.string.baidumap_class_name), R.drawable.su2_map_menu_icon_1, R.drawable.su2_map_menu_icon_2, R.drawable.su2_map_menu_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidu_menu), ctx.getString(R.string.baid_menu_package_name), ctx.getString(R.string.baid_menu_package_name), R.drawable.su2_map_icon_1, R.drawable.su2_map_icon_2, R.drawable.su2_map_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_duerOS), ctx.getString(R.string.DuerOS_package_name), ctx.getString(R.string.DuerOS_class_name), R.drawable.su2_dueros_icon_1, R.drawable.su2_dueros_icon_2, R.drawable.su2_dueros_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidu_weather), ctx.getString(R.string.baid_weather_package_name), ctx.getString(R.string.baid_weather_package_name), R.drawable.su2_weather_icon_1, R.drawable.su2_weather_icon_2, R.drawable.su2_weather_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidu_violation), ctx.getString(R.string.baid_violation_package_name), ctx.getString(R.string.baid_violation_package_name), R.drawable.su2_violation_icon_1, R.drawable.su2_violation_icon_2, R.drawable.su2_violation_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidu_park), ctx.getString(R.string.baid_park_package_name), ctx.getString(R.string.baid_park_package_name), R.drawable.su2_park_icon_1, R.drawable.su2_park_icon_2, R.drawable.su2_park_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_baidu_home), ctx.getString(R.string.baid_home_package_name), ctx.getString(R.string.baid_home_package_name), R.drawable.su2_cartohome_icon_1, R.drawable.su2_cartohome_icon_2, R.drawable.su2_cartohome_icon_3))
        return listtmp
    }

    fun initMusicView(map: MutableMap<String, IconBean>?): List<IconBean> {
        this.map = map
        val listtmp = ArrayList<IconBean>()
        val ctx = mContext!!
        listtmp.add(initIcon(ctx.getString(R.string.su2_my_music), ctx.getString(R.string.my_music_package_name), ctx.getString(R.string.my_music_package_name), R.drawable.su2_my_music_icon_1, R.drawable.su2_my_music_icon_2_nor, R.drawable.su2_my_music_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_usb_music), ctx.getString(R.string.usb_package_name), ctx.getString(R.string.usb_class_name), R.drawable.su2_usb_music_icon_1, R.drawable.su2_usb_icon_2_nor, R.drawable.su2_usb_music_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.bt_music), ctx.getString(R.string.bt_package_name), ctx.getString(R.string.bt_class_name), R.drawable.su2_btmusic_icon_1, R.drawable.su2_bt_music_icon_2_nor, R.drawable.su2_btmusic_icon_3))
        listtmp.add(initIcon(ctx.getString(R.string.su2_CarLife), ctx.getString(R.string.CarLife_package_name), ctx.getString(R.string.CarLife_class_name), R.drawable.su2_carlife_icon_1, R.drawable.su2_carlife_icon_2_nor, R.drawable.su2_carlife_icon_3))
        if (LauncherUtils.isHighConfigurationCar()) {
            LogUtils.d(TAG, "initMusicView(...) -> isHighConfigurationCar() == true!")
            listtmp.add(initIcon(ctx.getString(R.string.su2_qqmusic), ctx.getString(R.string.qqmusic_package_name), ctx.getString(R.string.qqmusic_class_name), R.drawable.su2_qqmusic_icon_1, R.drawable.su2_qqmusic_icon_2_nor, R.drawable.su2_qqmusic_icon_3))
            listtmp.add(initIcon(ctx.getString(R.string.su2_kaola), ctx.getString(R.string.kaola_package_name), ctx.getString(R.string.kaola_class_name), R.drawable.su2_kaola_icon_1, R.drawable.su2_kaola_icon_2_nor, R.drawable.su2_kaola_icon_3))
        } else {
            LogUtils.d(TAG, "initMusicView(...) -> isHighConfigurationCar() == false!")
        }
        return listtmp
    }

    private fun initIcon(name: String, packageName: String, className: String?, resource: Int, resource1: Int, resource2: Int): IconBean {
        val iconBean = IconBean()
        iconBean.name = name
        iconBean.packageName = packageName
        iconBean.className = className
        iconBean.resource = resource
        iconBean.resource1 = resource1
        iconBean.resource2 = resource2
        if (map != null) {
            map!![packageName] = iconBean
        }
        LogUtils.d(TAG, "initIcon" + iconBean.name)
        return iconBean
    }

    fun initIcon(name: String, packageName: String?, className: String?, resource: Int, resource1: Int, resource2: Int, optional: Boolean) {
        if (list != null && LauncherUtils.isAvcDevice() && optional) {
            LogUtils.d(TAG, "低配车型不包含次图标　：")
            return
        }
        val iconBean = IconBean()
        iconBean.name = name
        iconBean.packageName = packageName
        iconBean.className = className
        iconBean.resource = resource
        iconBean.resource1 = resource1
        iconBean.resource2 = resource2
        val ctx = mContext!!
        if (ctx.getString(R.string.su2_video) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().isVideoEnable
        } else if (ctx.getString(R.string.su2_picture) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().isPhotoEnable
        } else if (ctx.getString(R.string.su2_AirClean) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().isIgnEnable
        } else if (ctx.getString(R.string.su2_usb_music) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().hasUsbMusic
        } else if (ctx.getString(R.string.su2_my_music) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().hasMyMusic
        } else if (ctx.getString(R.string.su2_Svm) == name) {
            iconBean.notEnable = IconStatusBean.getInstance().isSvmEnable
        } else if (ctx.getString(R.string.ku_usm) == iconBean.name) {
            iconBean.notEnable = LauncherUtils.judgeToShowUsm(IconStatusBean.getInstance().isIgnEnable)
        }
        if (map != null && packageName != null) {
            map!![packageName] = iconBean
        }
        if (list != null) {
            list!!.add(iconBean)
        }
    }

    fun startSvm() {
        // tianshuang.globalkey.JGlobalKeyIF 编译桩来自 libs/tianshuang.jar，运行时由车机 framework 提供
        JGlobalKeyIF().SetIntData(1, 1)
    }

    fun createMyMenuIntent(): Intent {
        val i = Intent().setClassName(mContext!!, "com.hsae.d531mc.launcher.MyMenuActivity")
        i.flags = 270532608
        return i
    }

    fun createSecondaryMenuIntent(extra: Int): Intent {
        val intent = Intent().setClassName(mContext!!, "com.hsae.d531mc.launcher.SecondaryMenuActivity")
        intent.flags = 270532608
        intent.putExtra(LauncherUtils.SECINDARY_MENU_KEY, extra)
        return intent
    }

    fun createNewTaskIntent(packageName: String?, className: String?): Intent {
        val i = Intent()
        if (packageName != null && className != null) {
            i.flags = 270532608
            i.setClassName(packageName, className)
            if (Global.AUTHORITY == packageName) {
                i.putExtra("open_by_status_bar", false)
            }
        }
        return i
    }

    fun startIconIntent(iconBean: IconBean): Boolean {
        val ctx = mContext!!
        LogUtils.i(TAG, "startIconIntent() -> name:" + iconBean.name + ",packageName:" + iconBean.packageName + ",className:" + iconBean.className)
        try {
            // 第三方应用：直接走通用启动路径，不参与按 name 的电台/媒体特殊分发，
            // 并绕过 else 兜底里 packageName.contains("com") 前置判断（避免误入电台频率解析分支）
            if (iconBean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                return startThirdPartyApp(iconBean)
            }
            // 虚拟「应用列表」入口：打开过滤版全部菜单（第三方应用 + 地图 + CarLife）
            if (iconBean.packageName == APP_LIST_PACKAGE) {
                val intent = Intent(ctx, AllMenuActivity::class.java)
                intent.putExtra(AllMenuActivity.EXTRA_FILTER_APPS, true)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                LauncherUtils.startActivityAsCurrentUser(ctx, intent)
                return true
            }
            // 虚拟“重启”入口：不走应用启动链，直接弹确认框
            if (iconBean.packageName == iconStr(R.string.reboot_package_name)) {
                showRebootConfirmDialog()
                return true
            }
            // 2026-11-20：删除开头 updateBlStatusAndDialog(1001/1005/1006/1008) 前置判断块，
            // BlueLink 前置已在 LauncherModel 直接放行，此处拦截已无意义
            val calling = LauncherPresenter.getInstance(ctx)!!.getTmsCallState() || BtPhoneProxy.getInstance().getCallState()
            val inBtIntercept = when (iconBean.name) {
                iconStr(R.string.launcher_radio_name),
                iconStr(R.string.su2_qqmusic),
                iconStr(R.string.su2_kaola),
                iconStr(R.string.su2_music),
                iconStr(R.string.su2_usb_music),
                iconStr(R.string.su2_my_music),
                iconStr(R.string.bt_music),
                iconStr(R.string.su2_video),
                iconStr(R.string.su2_duerOS),
                iconStr(R.string.su2_baidu_home),
                iconStr(R.string.su2_baidu_weather),
                iconStr(R.string.su2_UsrProfile),
                iconStr(R.string.su2_VideoGuide) -> true
                else -> false
            }
            if (calling && inBtIntercept) {
                showCustomBtPhoneDialog()
                return false
            }
            if (mBtPhoneProxy.getCallState() && iconStr(R.string.su2_btphone) == iconBean.name) {
                LauncherUtils.startActivityAsCurrentUser(
                    ctx,
                    createNewTaskIntent(iconStr(R.string.btphone_package_name), iconStr(R.string.btphone_calling_class_name))
                )
                return true
            }
            LogUtils.i(TAG, "on item click package name is : " + iconBean.name)
            // 2026-11-20：三个内置应用并入 else-if 链保证互斥（每次点击只触发一个打开），
            // 原先独立 if 执行后会落穿主链，进入兜底分支用 className=null 的空 Intent
            // 二次 startActivity 并抛异常被吞，导致点击一次触发两次启动/无反应
            when (iconBean.name) {
                iconStr(R.string.ku_usm) -> startUsmApp()
                iconStr(R.string.ku_quietmode) -> startQuietModeApp()
                iconStr(R.string.ku_drivertalk) -> startDriverTalkApp()
                iconStr(R.string.su2_Svm) -> startSvm()
                iconStr(R.string.su2_music) -> LauncherUtils.startActivityAsCurrentUser(ctx, createSecondaryMenuIntent(0))
                iconStr(R.string.su2_MyMenu) -> LauncherUtils.startActivityAsCurrentUser(ctx, createMyMenuIntent())
                iconStr(R.string.su2_BlueLink) -> startBlueLinkApp()
                iconStr(R.string.su2_drive_message) -> startDrivingApp()
                iconStr(R.string.su2_car_maintain) -> startMaintenanceApp()
                iconStr(R.string.su2_AirClean) -> AirProxy.getInstance().openAirFresh()
                iconStr(R.string.su2_baidu) -> LauncherUtils.startActivityAsCurrentUser(ctx, createSecondaryMenuIntent(1))
                iconStr(R.string.su2_picture) -> LauncherUtils.startActivityAsCurrentUser(ctx, createNewTaskIntent(iconStr(R.string.usb_package_name), iconStr(R.string.image_class_name)))
                iconStr(R.string.su2_video) -> LauncherPresenter.getInstance(ctx)!!.callMediaPlay(1)
                iconStr(R.string.bt_music) -> return startBtMusicActivity(iconBean)
                iconStr(R.string.su2_btphone) -> return startBtPhoneActivity(iconBean)
                iconStr(R.string.su2_CarLife) -> {
                    val isSatrCarLife = getCanOpenCarLife()
                    LogUtils.d(TAG, "isSatrCarLife == $isSatrCarLife")
                    if (isSatrCarLife) {
                        LauncherPresenter.getInstance(ctx)!!.callMediaPlay(7)
                    } else {
                        showCustomCarLifeDialog()
                    }
                }
                iconStr(R.string.su2_ble) -> AutoSettings.getInstance().startSettingForPage(ctx, 7, null)
                iconStr(R.string.su2_my_music) -> LauncherPresenter.getInstance(ctx)!!.callMediaPlay(8)
                iconStr(R.string.su2_duerOS) -> mHandler.postDelayed({
                    try {
                        AutomationTest.getInstance().sendSvmToMap(7)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, 50L)
                iconStr(R.string.su2_baidu_weather) -> mHandler.postDelayed({ sendWeatherViewBroad() }, 50L)
                iconStr(R.string.su2_baidu_home) -> mHandler.postDelayed({ sendHomeViewBroad() }, 50L)
                iconStr(R.string.su2_baidu_violation) -> {
                    val intent = Intent("android.intent.action.VIEW", Uri.parse("bdmapauto://map/?action=com.baidu.mapauto.go_2_peccancy_service"))
                    intent.setPackage(iconStr(R.string.baidumap_package_name))
                    intent.flags = 268435456
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent)
                }
                iconStr(R.string.su2_baidu_park) -> {
                    val intent2 = Intent("android.intent.action.VIEW", Uri.parse("bdmapauto://map/?action=com.baidu.mapauto.go_2_parking_service"))
                    intent2.setPackage(iconStr(R.string.baidumap_package_name))
                    intent2.flags = 268435456
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent2)
                }
                iconStr(R.string.su2_qqmusic) -> {
                    val intent3 = Intent()
                    intent3.flags = 270532608
                    intent3.setClassName("com.hangsheng.qqmusic", "com.hangsheng.qqmusic.ui.activity.QQMusicActivity")
                    val bundle = Bundle()
                    bundle.putInt("intent_from", 2)
                    bundle.putBoolean(LauncherUtils.KEY_MUSIC_CONTROL, true)
                    intent3.putExtras(bundle)
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent3)
                }
                iconStr(R.string.su2_baidu_menu) -> {
                    LogUtils.d(TAG, "startIconIntent(...) -> iconBean.name:" + iconBean.name)
                    val intent4 = Intent("android.intent.action.VIEW", Uri.parse("bdmapauto://map/?action=com.baidu.mapauto.go_2_menu"))
                    intent4.setPackage(iconStr(R.string.baidumap_package_name))
                    intent4.flags = 268435456
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent4)
                    judgeShowDriverTalkOsd("su2_baidu_menu -> It's not driver talk mode!")
                }
                iconStr(R.string.air_seat_control) -> {
                    LogUtils.i(TAG, "startActivity(air_seat_control)!")
                    val intent5 = createNewTaskIntent(iconBean.packageName, iconBean.className)
                    intent5.putExtra(Util.OPEN_AIRFRESH, 5)
                    intent5.flags = 268435456
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent5)
                }
                iconStr(R.string.su2_VideoGuide) -> {
                    LogUtils.i(TAG, "startActivity(su2_VideoGuide)!")
                    val intent6 = createNewTaskIntent(iconStr(R.string.usb_package_name), iconBean.className)
                    intent6.flags = 268435456
                    LauncherUtils.startActivityAsCurrentUser(ctx, intent6)
                }
                else -> {
                    if (iconBean.packageName!!.contains("com")) {
                        LogUtils.i(TAG, "startActivity:" + iconBean.className)
                        try {
                            if (mbDriverTalk) {
                                var bShowOsd = false
                                if (iconStr(R.string.su2_baidumap) == iconBean.name) {
                                    bShowOsd = true
                                }
                                if (bShowOsd) {
                                    mHandler.removeCallbacks(mRunnableDriverTalkDelayShowOsd)
                                    mHandler.postDelayed(mRunnableDriverTalkDelayShowOsd, 1000L)
                                } else {
                                    LogUtils.d(TAG, "No need to display OSD!")
                                }
                            } else {
                                LogUtils.d(TAG, "It's not driver talk mode!")
                            }
                            if (iconStr(R.string.su2_kaola) == iconBean.name) {
                                LauncherPresenter.getInstance(ctx)!!.callMediaPlay(4)
                            } else if (iconStr(R.string.su2_usb_music) == iconBean.name) {
                                LauncherPresenter.getInstance(ctx)!!.callMediaPlay(0)
                            } else {
                                if (iconStr(R.string.oil_consumption) == iconBean.name || iconStr(R.string.oil_consumption_package_name) == iconBean.packageName) {
                                    LogUtils.d(TAG, "startIconIntent() -> getString(oil_consumption):" + iconStr(R.string.oil_consumption) + ",iconBean.name:" + iconBean.name)
                                }
                                LauncherUtils.startActivityAsCurrentUserByPermission(ctx, createNewTaskIntent(iconBean.packageName, iconBean.className), -1)
                            }
                        } catch (e: ActivityNotFoundException) {
                            LogUtils.e(TAG, "startIntent: no intent activity")
                        }
                    } else {
                        LogUtils.d(TAG, "start radio index")
                        if (!LauncherPresenter.getInstance(ctx)!!.getTmsCallState() && !BtPhoneProxy.getInstance().getCallState()) {
                            val datas = iconBean.name!!.split(" ".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                            if ("FM" == datas[0]) {
                                radioProxy.playByFrequency(3, java.lang.Float.parseFloat(datas[1]))
                                LogUtils.i(TAG, "start FM : " + datas[1])
                            } else {
                                radioProxy.playByFrequency(1, java.lang.Float.parseFloat(datas[1]))
                                LogUtils.i(TAG, "start AM : " + datas[1])
                            }
                            radioProxy.show()
                        } else {
                            showCustomBtPhoneDialog()
                            return false
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // 原版此处吞掉全部异常；2026-11-20 补异常输出，便于真机排查"点击无反应"
            LogUtils.e(TAG, "startIconIntent error:" + e.javaClass.name + ":" + e.message)
            e.printStackTrace()
        }
        return true
    }

    /** 第三方应用通用启动：pkg+cls 直启，入口缺失时兜底取 launcher 入口，失败给用户提示 */
    private fun startThirdPartyApp(iconBean: IconBean): Boolean {
        val ctx = mContext!!
        val pkg = iconBean.packageName
        if (pkg.isNullOrEmpty()) {
            showCustomDialogStartActivityError()
            return false
        }
        val cls = if (iconBean.className.isNullOrEmpty()) {
            LauncherUtils.queryActivityNameByPackage(ctx, pkg)
        } else {
            iconBean.className
        }
        try {
            if (cls != null) {
                LauncherUtils.startActivityAsCurrentUserByPermission(ctx, createNewTaskIntent(pkg, cls), -1)
            } else {
                // 无入口类名时用 getLaunchIntentForPackage 兜底
                val launchIntent = ctx.packageManager.getLaunchIntentForPackage(pkg)
                    ?: throw ActivityNotFoundException("no launcher activity for $pkg")
                LauncherUtils.startActivityAsCurrentUser(ctx, launchIntent)
            }
            return true
        } catch (e: ActivityNotFoundException) {
            LogUtils.e(TAG, "startThirdPartyApp: $pkg no activity")
        } catch (e: Exception) {
            LogUtils.e(TAG, "startThirdPartyApp error:" + e.javaClass.name + ":" + e.message)
        }
        showCustomDialogStartActivityError()
        return false
    }

    fun isOnForground(context: Context, packageName: String): Boolean {
        val activityManager = context.getSystemService("activity") as ActivityManager
        val appProcessInfoList = activityManager.runningAppProcesses ?: return false
        for (processInfo in appProcessInfoList) {
            if (processInfo.processName == packageName && processInfo.importance == 100) {
                return true
            }
        }
        return false
    }

    fun judgeShowDriverTalkOsd(s: String) {
        if (mbDriverTalk) {
            mHandler.removeCallbacks(mRunnableDriverTalkDelayShowOsd)
            mHandler.postDelayed(mRunnableDriverTalkDelayShowOsd, 1000L)
        } else {
            LogUtils.d(TAG, s)
        }
    }

    fun getCanOpenCarLife(): Boolean {
        val value = Settings.System.getInt(mContext!!.contentResolver, "CarLifeSwitch", 1)
        return value == 1
    }

    fun startBtMusicActivity(iconBean: IconBean?): Boolean {
        val a2dp1 = BtPhoneProxy.getInstance().getConnectStatus(2, 0)
        val a2dp2 = BtPhoneProxy.getInstance().getConnectStatus(2, 1)
        val btStatus = BtPhoneProxy.getInstance().getBTPowerStatus()
        LogUtils.i(TAG, "startBtMusicActivity() a2dp1 == $a2dp1,a2dp2 == $a2dp2,btStatus == $btStatus")
        if (btStatus != 1) {
            showBtNotOpenDialog(R.string.bt_not_open_dialog_content, -1)
        } else {
            if (a2dp1 == 1 || a2dp2 == 1) {
                LauncherPresenter.getInstance(mContext)!!.callMediaPlay(2)
                return true
            }
            showBtNotOpenDialog(R.string.bt_connect_music_dialog_content, 1)
        }
        return false
    }

    fun startBtPhoneActivity(iconBean: IconBean): Boolean {
        val hfp = BtPhoneProxy.getInstance().getConnectStatus(0, 0)
        val hfp1 = BtPhoneProxy.getInstance().getConnectStatus(0, 1)
        val btStatus = BtPhoneProxy.getInstance().getBTPowerStatus()
        LogUtils.i(TAG, "startBtPhoneActivity() btStatus == $btStatus")
        if (btStatus != 1) {
            showBtNotOpenDialog(R.string.bt_not_open_dialog_content, -1)
        } else {
            if (hfp == 1 || hfp1 == 1) {
                LauncherUtils.startActivityAsCurrentUser(mContext, createNewTaskIntent(iconBean.packageName, iconBean.className))
                return true
            }
            showBtNotOpenDialog(R.string.bt_connect_phone_dialog_content, 1)
        }
        return false
    }

    fun showCustomCarLifeDialog() {
        val ctx = mContext ?: return
        try {
            if (mCarLifeDialog == null) {
                mCarLifeDialog = Su2CustomDialog(ctx)
                mCarLifeDialog!!.setCanceledOnTouchOutside(true)
                if (LauncherUtils.isHighConfigurationCar()) {
                    LogUtils.i(TAG, "showCustomCarLifeDialog() -> isHighConfigurationCar()!")
                    mCarLifeDialog!!.setContentTxt(ctx.resources.getString(R.string.carlife_dialog_avnt_content))
                } else {
                    LogUtils.i(TAG, "showCustomCarLifeDialog()!")
                    mCarLifeDialog!!.setContentTxt(ctx.resources.getString(R.string.carlife_dialog_content))
                }
                mCarLifeDialog!!.setContentLeft()
                mCarLifeDialog!!.setSingleBtnTitle(ctx.resources.getString(R.string.yes))
                mCarLifeDialog!!.setOnDialogSingleBtnListener(object : Su2CustomDialog.onDiaglogSingleBtnLisenter {
                    override fun onSingleBtnClick() {}
                })
            }
            mCarLifeDialog!!.show()
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "showCustomCarLifeDialog failed: ${e.message}")
        }
    }

    fun hideDialog() {
        LogUtils.i(TAG, "hideDialog()!")
        if (mCarLifeDialog != null) {
            mCarLifeDialog!!.dismiss()
            mCarLifeDialog = null
        }
        if (mBtDialog != null) {
            mBtDialog!!.dismiss()
            mBtDialog = null
        }
        if (mRebootDialog != null) {
            mRebootDialog!!.dismiss()
            mRebootDialog = null
        }
    }

    private fun showRebootConfirmDialog() {
        LogUtils.i(TAG, "showRebootConfirmDialog: ")
        if (mRebootDialog != null && mRebootDialog!!.isShowing) {
            return
        }
        mRebootDialog = Su2CustomDialog(mContext!!)
        mRebootDialog!!.setContentTxt(mContext!!.resources.getString(R.string.reboot_dialog_content))
        mRebootDialog!!.setContentCenter()
        mRebootDialog!!.setLeftBtnTitle(mContext!!.resources.getString(R.string.certain))
        mRebootDialog!!.setRightBtnTitle(mContext!!.resources.getString(R.string.cancel))
        mRebootDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                LogUtils.i(TAG, "reboot confirmed!")
                try {
                    (mContext!!.getSystemService(Context.POWER_SERVICE) as PowerManager).reboot(null)
                } catch (e: Exception) {
                    LogUtils.e(TAG, "reboot error:" + e.javaClass.name + ":" + e.message)
                }
            }

            override fun onCenBtnClick() {}

            override fun onRightBtnClick() {
                LogUtils.i(TAG, "reboot canceled!")
            }
        })
        mRebootDialog!!.show()
    }

    private fun showCustomBtDialog(type: Int) {
        LogUtils.i(TAG, "showCustomBtDialog: ")
        mBtDialog = Su2CustomDialog(mContext!!)
        if (type == 0) {
            mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.bt_music_dialog_content))
        } else {
            mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.bt_phone_dialog_content))
        }
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setLeftBtnTitle(mContext!!.resources.getString(R.string.certain))
        mBtDialog!!.setCenBtnTitle(mContext!!.resources.getString(R.string.cancel))
        mBtDialog!!.setRightBtnTitle(mContext!!.resources.getString(R.string.btsetting))
        mBtDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                LogUtils.d(TAG, "onLeftBtnClick: yes ")
                if (type == 0) {
                    BtPhoneProxy.getInstance().connectFromLauncher(2)
                } else {
                    BtPhoneProxy.getInstance().connectFromLauncher(0)
                }
            }

            override fun onCenBtnClick() {
                LogUtils.i(TAG, "onCenBtnClick: no ")
            }

            override fun onRightBtnClick() {
                LogUtils.i(TAG, "onRightBtnClick: no ")
                startBtSetting(8, -1)
            }
        })
        mBtDialog!!.show()
    }

    private fun showCustomListNonBtDialog(type: Int) {
        LogUtils.i(TAG, "showCustomListNonBtDialog: ")
        mBtDialog = Su2CustomDialog(mContext!!)
        if (type == 0) {
            mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.bt_music_list_none_dialog_content))
        } else {
            mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.bt_phone_list_none_dialog_content))
        }
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setLeftBtnTitle(mContext!!.resources.getString(R.string.yes))
        mBtDialog!!.setRightBtnTitle(mContext!!.resources.getString(R.string.no))
        mBtDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                LogUtils.i(TAG, "onLeftBtnClick: yes ")
                startBtSetting(8, -1)
            }

            override fun onCenBtnClick() {
                LogUtils.i(TAG, "onCenBtnClick: no ")
            }

            override fun onRightBtnClick() {
                LogUtils.i(TAG, "onRightBtnClick: no ")
            }
        })
        mBtDialog!!.show()
    }

    fun showCustomDialogStartActivityError() {
        LogUtils.i(TAG, "showCustomDialogStartActivityError: ")
        mBtDialog = Su2CustomDialog(mContext!!, 774, 250)
        mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.launcher_start_activity_error))
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setCloseButtonVisible(true)
        mBtDialog!!.setBtLayoutVisible(false)
        mBtDialog!!.setSingleBtnVisible(false)
        mBtDialog!!.show()
        mBtDialog!!.setCloseDelay()
    }

    fun showCustomBtPhoneDialog() {
        LogUtils.i(TAG, "showCustomBtPhoneDialog: ")
        mBtDialog = Su2CustomDialog(mContext!!, 774, 250)
        mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.phone_calling_dialog_content))
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setCloseButtonVisible(false)
        mBtDialog!!.setBtLayoutVisible(false)
        mBtDialog!!.setSingleBtnVisible(false)
        mBtDialog!!.setCanceledOnTouchOutside(true)
        mBtDialog!!.show()
        mBtDialog!!.setCloseDelay(3000)
    }

    private fun showCustomBtCloseDialog() {
        LogUtils.i(TAG, "showCustomBtCloseDialog: ")
        mBtDialog = Su2CustomDialog(mContext!!, 774, 250)
        mBtDialog!!.setContentTxt(mContext!!.resources.getString(R.string.bt_close_dialog_content))
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setCloseButtonVisible(true)
        mBtDialog!!.setBtLayoutVisible(false)
        mBtDialog!!.setSingleBtnVisible(false)
        mBtDialog!!.show()
        mBtDialog!!.setCloseDelay()
    }

    private fun showChooseDialog() {
        popup = PopupChooseToDisconnect(mContext!!, btRemotlist)
        popup!!.setOnDialogBtnListener(object : PopupChooseToDisconnect.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                if (popup!!.isShowing) {
                    popup!!.dismiss()
                }
            }

            override fun onRightBtnClick() {
                LogUtils.i(TAG, "PopupChooseToDisconnect onRightBtnClick() ")
                startBtSetting(8, -1)
            }

            override fun onFirstLayoutClick() {
                LogUtils.i(TAG, "PopupChooseToDisconnect onFirstLayoutClick() ")
                BtPhoneProxy.getInstance().disconnectMobile(btRemotlist!![0].getMacAddress(), 2)
                if (popup!!.isShowing) {
                    popup!!.dismiss()
                }
            }

            override fun onSecondLayoutClick() {
                LogUtils.i(TAG, "PopupChooseToDisconnect onSecondLayoutClick() ")
                BtPhoneProxy.getInstance().disconnectMobile(btRemotlist!![1].getMacAddress(), 2)
                if (popup!!.isShowing) {
                    popup!!.dismiss()
                }
            }
        })
        popup!!.show()
    }

    private fun showBtNotOpenDialog(resourcesId: Int, connectStatus: Int) {
        LogUtils.i(TAG, "showBtNotOpenDialog: ")
        mBtDialog = Su2CustomDialog(mContext!!)
        mBtDialog!!.setContentTxt(mContext!!.resources.getString(resourcesId))
        mBtDialog!!.setContentCenter()
        mBtDialog!!.setLeftBtnTitle(mContext!!.resources.getString(R.string.btsetting))
        mBtDialog!!.setRightBtnTitle(mContext!!.resources.getString(R.string.cancel))
        mBtDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                startBtSetting(8, connectStatus)
            }

            override fun onCenBtnClick() {}

            override fun onRightBtnClick() {}
        })
        mBtDialog!!.show()
    }

    private fun sendWeatherViewBroad() {
        LogUtils.i(TAG, "sendWeatherViewBroad()")
        val wifiIntent = Intent(LauncherUtils.WEATHER_VIEW_ACTION)
        mContext!!.sendBroadcast(wifiIntent)
        val weatherUpdateIntent = Intent(LauncherUtils.WIFI_STATUS_ACTION)
        mContext!!.sendBroadcast(weatherUpdateIntent)
    }

    private fun sendHomeViewBroad() {
        LogUtils.i(TAG, "sendSmartHomeViewBroad()")
        val intent = Intent(LauncherUtils.IOT_VIEW_ACTION)
        mContext!!.sendBroadcast(intent)
    }

    fun sendStartTmsBroad(action: String) {
        LogUtils.i(TAG, "sendStartTmsBroad() action = $action")
        val tmsIntent = Intent(action)
        mContext!!.sendBroadcast(tmsIntent)
    }

    fun startBlueLinkApp() {
        val i = Intent("android.intent.action.MAIN")
        i.setClassName("infobank.com.tlsui", "infobank.com.tlsui.ui.HomeActivity")
        i.addFlags(872448000)
        LauncherUtils.startActivityAsCurrentUser(mContext, i)
    }

    fun startUsmApp() {
        val i = Intent("android.intent.action.MAIN")
        i.setClassName("com.sz.hsae.ku_usm", "com.sz.hsae.ku_usm.activity.MainActivity")
        i.addFlags(270532608)
        LauncherUtils.startActivityAsCurrentUser(mContext, i)
    }

    fun startQuietModeApp() {
        val i = Intent("android.intent.action.MAIN")
        i.setClassName("com.sz.hsae.ku_usm", "com.sz.hsae.ku_usm.activity.QuietModeActivity")
        i.addFlags(872448000)
        LauncherUtils.startActivityAsCurrentUser(mContext, i)
    }

    fun startDriverTalkApp() {
        if (isShowBtDialog()) {
            LogUtils.w(TAG, "startDriverTalkApp() -> Bluetooth phone! -> return!")
            return
        }
        val i = Intent("android.intent.action.MAIN")
        i.setClassName("com.sz.hsae.ku_usm", "com.sz.hsae.ku_usm.activity.DriverTalkActivity")
        i.addFlags(270532608)
        LauncherUtils.startActivityAsCurrentUser(mContext, i)
    }

    fun startDrivingApp() {
        TmsManager.getInstance().startDrivingInfo()
    }

    fun startMaintenanceApp() {
        val i = Intent("infobank.com.tlsui.maintenance_information")
        i.flags = 268468224
        LauncherUtils.startActivityAsCurrentUser(mContext, i)
    }

    fun startWidgetSlidingActivity() {
        val intent = Intent(mContext, WidgetSlidingChoose::class.java)
        intent.addFlags(270532608)
        LauncherUtils.startActivityAsCurrentUser(mContext, intent)
    }

    fun startWidgetSlidingActivity(bBeep: Boolean) {
        val intent = Intent(mContext, WidgetSlidingChoose::class.java)
        intent.addFlags(270532608)
        LauncherUtils.startActivityAsCurrentUser(mContext, intent, bBeep)
    }

    private fun startBtSetting(page: Int, connectStatus: Int) {
        if (mContext == null) {
            LogUtils.e(TAG, "startBtSetting(...) -> mContext == null！")
            return
        }
        val intent = Intent()
        intent.flags = 270532608
        intent.setClassName(
            mContext!!.resources.getString(R.string.Setting_package_name),
            mContext!!.resources.getString(R.string.Setting_class_name_test)
        )
        intent.putExtra("start_page", page)
        intent.putExtra("connected_status", connectStatus)
        LauncherUtils.startActivityAsCurrentUser(mContext, intent)
    }

    fun getIconIndex(iconBeans: List<IconBean>, iconName: String): Int {
        LogUtils.d(TAG, "getIconIndex() iconName == $iconName")
        var index = -1
        for (iconBean in iconBeans) {
            index++
            if (iconName == iconBean.name) {
                return index
            }
        }
        return -1
    }

    fun registerBtPhoneCallListener(listener: BtPhoneCallListener) {
        AppState.app.registerBtPhoneCallListener(listener)
    }

    fun unregisterBtPhoneCallListener(listener: BtPhoneCallListener) {
        AppState.app.unregisterBtPhoneCallListener(listener)
    }

    fun registerSourceChangedListener(listener: LauncherPresenter.SourceChangedListener) {
        LauncherPresenter.getInstance(mContext)!!.registerSourceChangedListener(listener)
    }

    fun unregisterSourceChangedListener() {
        LauncherPresenter.getInstance(mContext)!!.unregisterSourceChangedListener(mSourceChangedListener)
    }

    fun unregisterSourceChangedListener(listener: LauncherPresenter.SourceChangedListener) {
        LauncherPresenter.getInstance(mContext)!!.unregisterSourceChangedListener(listener)
    }

    private fun isShowBtDialog(): Boolean {
        if (!BtPhoneProxy.getInstance().getCallState() && !LauncherPresenter.getInstance(mContext)!!.getTmsCallState()) {
            return false
        }
        getInstance(mContext)?.showCustomBtPhoneDialog()
        LogUtils.i(TAG, "isShowBtDialog() == true! showCustomBtPhoneDialog()!")
        return true
    }

    fun onDestroy() {
        mHandler.removeCallbacksAndMessages(null)
        unregisterSourceChangedListener()
        unregisterBtPhoneCallListener(mBtPhoneCallListener)
        AppState.app.unregisterBtPhoneStateListener(mBtPhoneStateListener)
        AppState.app.unregisterPowerOffStateListener(mPowerOffStateListener)
        hideDialog()
        mContext = null
        instance = null
        if (popup != null) {
            popup!!.onDestroy()
            popup = null
        }
        if (list != null) {
            list!!.clear()
            list = null
        }
        if (map != null) {
            map!!.clear()
            map = null
        }
    }

    companion object {
        private const val TAG = "StartActivityHelper"
        /** 虚拟「应用列表」入口包名：不指向真实应用，点击时打开过滤版全部菜单。 */
        private const val APP_LIST_PACKAGE = "com.hsae.launcher.applist"
        private var instance: StartActivityHelper? = null

        @JvmStatic
        fun getInstance(context: Context?): StartActivityHelper? {
            LogUtils.d(TAG, "StartActivityHelper getInstance()")
            if (instance == null && context != null) {
                instance = StartActivityHelper(context)
            }
            return instance
        }
    }
}
