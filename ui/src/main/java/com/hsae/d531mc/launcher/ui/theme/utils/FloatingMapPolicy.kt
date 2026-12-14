package com.hsae.d531mc.launcher.ui.theme.utils

/**
 * 悬浮高德地图显隐判定（纯逻辑，便于在 JVM 上做单元测试）。
 *
 * 桌面恢复悬浮地图的条件：首页处于前台、未销毁、摄像头视图未显示、选应用弹框未弹出、
 * 悬浮适配开关打开，且 **百度 CarLife 未连接**（连接后该区域让位给 CarLife 互联界面）。
 */
object FloatingMapPolicy {

    /** 是否允许发送“显示悬浮地图”广播。 */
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

    /** CarLife 连接后是否需要在悬浮区域拉起互联界面。 */
    fun shouldShowCarLife(carlifeConnected: Boolean, homeResumed: Boolean, destroyed: Boolean): Boolean =
        carlifeConnected && homeResumed && !destroyed
}
