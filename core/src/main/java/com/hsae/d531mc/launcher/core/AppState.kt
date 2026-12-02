package com.hsae.d531mc.launcher.core

import com.hsae.d531mc.launcher.core.contract.AppApi
/**
 * 全局状态的 core 入口。真实实现由 app 模块的 LauncherApplication 在 onCreate 中绑定，
 * ui/service/core 只依赖本对象，不再直接引用 app 模块。
 */
object AppState {
    @Volatile
    private var api: AppApi? = null

    val isReady: Boolean get() = api != null

    fun bind(impl: AppApi) {
        api = impl
    }

    fun unbind(impl: AppApi) {
        if (api === impl) api = null
    }

    private fun requireApi(): AppApi = api ?: error("AppState is not bound: LauncherApplication.onCreate has not run")

    val app: AppApi get() = requireApi()

    const val CURRENT_HOME_PAGE_LOCATION = "home_page_location"
    const val DRIVERTALK_WIDGET_FRONT = "drivertalk_widget_front"
    const val MAP_ACTIVITY_CONTROL = false
    const val MUSIC_WIDGET_FRONT = "music_widget_front"
    const val NO_USED_LOCAL_CACHE = false
    const val SECOND_MENU_RETURN_ALLMENU = 2
    const val SECOND_MENU_RETURN_HOME = 1
    const val SECOND_MENU_RETURN_MYMENU = 3

    fun getHandler() = api?.getHandler()
    fun getChildHandler() = api?.getChildHandler()

    var mUserId: Int = 0

    var mCameraType: Int = 2

    var mDayNightMode: Int = 0

    var HOME_PAGE_FRONT: Int = 1

    var ALL_MENU_FRONT: Int = 2

    var MY_MENU_FRONT: Int = 3

    var SECOND_MENU_FRONT: Int = 4

    var BAIDU_MENU_FRONT: Int = 5
}
