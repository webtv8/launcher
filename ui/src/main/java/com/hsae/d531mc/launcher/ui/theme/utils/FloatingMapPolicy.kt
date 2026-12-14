package com.hsae.d531mc.launcher.ui.theme.utils

/** 悬浮区域当前应显示的内容。 */
enum class FloatingContent {
    HIDDEN,
    MAP,
    CARLIFE
}

/** 悬浮区域显隐策略（纯逻辑，便于 JVM 单元测试）。 */
object FloatingMapPolicy {

    /** 按连接状态、生命周期与摄像头/弹框优先级解析悬浮区域内容。 */
    fun resolve(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean,
        appSelectDialogShowing: Boolean,
        adaptationEnabled: Boolean
    ): FloatingContent {
        if (destroyed || !homeResumed) return FloatingContent.HIDDEN
        if (cameraViewShowing || appSelectDialogShowing) return FloatingContent.HIDDEN
        if (carlifeConnected) return FloatingContent.CARLIFE
        return if (adaptationEnabled) FloatingContent.MAP else FloatingContent.HIDDEN
    }

    /** 是否允许显示悬浮高德地图。 */
    fun shouldShow(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean,
        appSelectDialogShowing: Boolean,
        adaptationEnabled: Boolean
    ): Boolean = resolve(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, appSelectDialogShowing, adaptationEnabled
    ) == FloatingContent.MAP

    /** 是否允许在悬浮区域拉起 CarLife 互联界面。 */
    fun shouldShowCarLife(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean = false,
        appSelectDialogShowing: Boolean = false
    ): Boolean = resolve(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, appSelectDialogShowing, true
    ) == FloatingContent.CARLIFE
}
