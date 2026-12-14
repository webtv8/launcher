package com.hsae.d531mc.launcher.ui.theme.utils

/** 悬浮区域当前应显示的内容。 */
enum class FloatingContent {
    HIDDEN,
    MAP,
    CARLIFE
}

/**
 * 悬浮区域显隐策略（纯逻辑，便于 JVM 单元测试）。
 *
 * 优先级：销毁/离开桌面 → 隐藏；摄像头 → 隐藏（最高优先级）；
 * 已连接 CarLife → 显示互联界面；否则按悬浮适配开关显示悬浮高德或隐藏。
 * 选应用弹框覆盖在悬浮内容上方，不参与显隐判定。
 */
object FloatingMapPolicy {

    /** 按连接状态、生命周期与摄像头优先级解析悬浮区域内容。 */
    fun resolve(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean,
        adaptationEnabled: Boolean
    ): FloatingContent {
        if (destroyed || !homeResumed) return FloatingContent.HIDDEN
        if (cameraViewShowing) return FloatingContent.HIDDEN
        if (carlifeConnected) return FloatingContent.CARLIFE
        return if (adaptationEnabled) FloatingContent.MAP else FloatingContent.HIDDEN
    }

    /** 是否允许显示悬浮高德地图。 */
    fun shouldShow(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean,
        adaptationEnabled: Boolean
    ): Boolean = resolve(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, adaptationEnabled
    ) == FloatingContent.MAP

    /** 是否允许拉起 CarLife 互联界面。 */
    fun shouldShowCarLife(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean = false
    ): Boolean = resolve(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, true
    ) == FloatingContent.CARLIFE
}
