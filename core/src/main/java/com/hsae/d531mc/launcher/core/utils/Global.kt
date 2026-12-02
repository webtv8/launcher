package com.hsae.d531mc.launcher.core.utils
import android.net.Uri

object Global {
    const val ARKAMYS = "arkamys"
    const val AUTHORITY = "com.hsae.d531mc.systemsetting"
    const val AUTO_ADJUST_BRIGHTNESS = "autoAdjustBrightness"
    const val AUTO_MODEL = "autoModel"
    const val BEEP_SWITCH = "beepSwitch"
    const val BRIGHTNESS_ADJUST = "brightnessAdjust"
    const val BT_CLICKE_ENABLED = "btClickEnable"
    const val BT_SWITCH = "btSwitch"
    const val COMPASS_SHOW = "compassShow"
    const val CONTENT_ITEM_TYPE = "vnd.android.cursor.item/com.hsae.d531_17mc_systemsetting"
    const val CONTENT_TYPE = "vnd.android.cursor.dir/com.hsae.d531_17mc_systemsetting"
    const val CONTRAST_ADJUST = "contrastAdjust"
    const val DAY_BRIGHTNESS_ADJUST = "dayBrightnessAdjust"

    // 原版保留该非常规命名常量（历史上与 DAY_BRIGHTNESS_ADJUST 并存）
    const val DAY_Brightness_adjust = "daybrightnessAdjust"
    const val DAY_NIGHT_PATTERN = "day_night_pattern"
    const val DEFAULT_SORT_ORDER = "_id asc"
    const val EQ_MODE = "eqMode"
    const val GPS_SYNC = "gpsSync"
    const val HIGH_SPEED_VOLUMN_SWITCH = "highSpeedVolumnSwitch"
    const val ID = "_id"
    const val ITEM = 1
    const val ITEM_ID = 2
    const val ITEM_WALL = 3
    const val ITEM_WALL_ID = 4
    const val LANGUAGE_SET = "languageSet"
    const val METHOD_GET_VALUE = "getValue"
    const val METHOD_GET_VALUE_WALL = "getValueWall"
    const val METHOD_PUT_VALUE = "putValue"
    const val METHOD_PUT_VALUE_WALL = "putValueWall"
    const val NAME = "name"
    const val NIGHT_BRIGHTNESS_ADJUST = "nightBrightnessAdjust"
    const val NIGHT_Brightness_adjust = "nightbrightnessAdjust"
    const val OUTSIDE_WEATHER_TEST = false
    const val SETTINGS_PAGE_INDEX = "settingsPageIndex"
    const val SOUND_EFFECT_ADJUST_BALANCE_FB = "soundEffectAdjustBalanceFB"
    const val SOUND_EFFECT_ADJUST_BALANCE_LR = "soundEffectAdjustBalanceLR"
    const val SOUND_EFFECT_ADJUST_HIGH = "soundEffectAdjustHigh"
    const val SOUND_EFFECT_ADJUST_HIGH_SPEED_VOLUMN = "soundEffectAdjustHighSpeed"
    const val SOUND_EFFECT_ADJUST_LOW = "soundEffectAdjustLow"
    const val TCU_FLOW_LACK = "tcuFlowLack"
    const val TCU_HOTSPOT = "tcuHotspot"
    const val TCU_NAME = "tcu_name"
    const val TCU_PSW = "tcu_psw"
    const val TCU_PSW_VISIBLE = "tcuPswVisible"
    const val TIME_DISPLAY = "timeDisplay"
    const val TIME_FORMAT = "timeFormat"
    const val TRIAL_WATCH_VEDIO = "trialWatchVedio"
    const val TestSwitch = "switch"
    const val VALUE = "value"
    const val VOLUMN_ADJEST_FR = "volumnAdjustFR"
    const val VOLUMN_ADJUST_BLUE = "volumnAdjustBlue"
    const val VOLUMN_ADJUST_NAVI = "volumnAdjustNavi"
    const val VOLUMN_ADJUST_SYSTEM = "volumnAdjustSystem"
    const val WALLPAPER_SET = "wallpaperSet"
    const val WIFI_SWITCH = "wifiSwitch"
    const val WV_DISCLAIMER = "wvDisclaimer"

    val CONTENT_URI: Uri = Uri.parse("content://com.hsae.d531mc.systemsetting/haseSettingsTable")
    val WALL_CONTENT_URI: Uri = Uri.parse("content://com.hsae.d531mc.systemsetting/haseSettingsTableWallPaper")
}
