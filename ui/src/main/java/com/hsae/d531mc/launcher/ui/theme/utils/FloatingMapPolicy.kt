package com.hsae.d531mc.launcher.ui.theme.utils

/**
 * 悬浮区域显隐策略（纯逻辑，便于 JVM 单元测试）。
 */
object FloatingMapPolicy {

    /** 是否允许显示悬浮高德地图。 */
    fun shouldShow(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean,
        appSelectDialogShowing: Boolean,
        adaptationEnabled: Boolean
    ): Boolean {
        if (carlifeConnected) return false
        if (destroyed || !homeResumed) return false
        if (cameraViewShowing || appSelectDialogShowing) return false
        return adaptationEnabled
    }

    /** 是否允许在悬浮区域拉起 CarLife 互联界面。 */
    fun shouldShowCarLife(
        carlifeConnected: Boolean,
        homeResumed: Boolean,
        destroyed: Boolean,
        cameraViewShowing: Boolean = false,
        appSelectDialogShowing: Boolean = false
    ): Boolean = carlifeConnected && homeResumed && !destroyed &&
        !cameraViewShowing && !appSelectDialogShowing
}
