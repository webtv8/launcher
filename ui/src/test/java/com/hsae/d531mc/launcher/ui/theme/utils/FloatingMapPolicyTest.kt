package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 悬浮高德地图显隐策略测试：模拟 Android 4.4.2 车机上的各种状态切换，
 * 验证“CarLife 连接时一定不显示悬浮高德地图、断开后恢复显示”。
 */
class FloatingMapPolicyTest {

    private fun show(
        carlifeConnected: Boolean = false,
        homeResumed: Boolean = true,
        destroyed: Boolean = false,
        cameraViewShowing: Boolean = false,
        appSelectDialogShowing: Boolean = false,
        adaptationEnabled: Boolean = true
    ) = FloatingMapPolicy.shouldShow(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, appSelectDialogShowing, adaptationEnabled
    )

    /** 未连接 CarLife 且在前台：显示悬浮高德地图。 */
    @Test
    fun showsMapWhenCarlifeDisconnectedOnHome() {
        assertTrue(show())
    }

    /** 已连接 CarLife：无论首页是否前台、适配开关如何，都不显示悬浮高德地图。 */
    @Test
    fun hidesMapWhenCarlifeConnected() {
        assertFalse(show(carlifeConnected = true))
        assertFalse(show(carlifeConnected = true, homeResumed = false))
        assertFalse(show(carlifeConnected = true, adaptationEnabled = false))
        assertFalse(show(carlifeConnected = true, cameraViewShowing = true))
    }

    /** 断开 CarLife 后恢复显示（模拟 onPhoneStateChanged(false)）。 */
    @Test
    fun restoresMapAfterCarlifeDisconnected() {
        assertFalse(show(carlifeConnected = true))
        assertTrue(show(carlifeConnected = false))
    }

    /** 首页不在前台（打开了第三方应用/全部菜单）：不显示。 */
    @Test
    fun hidesMapWhenHomePaused() {
        assertFalse(show(homeResumed = false))
    }

    @Test
    fun hidesMapWhenCameraOrDialogOrDestroyed() {
        assertFalse(show(cameraViewShowing = true))
        assertFalse(show(appSelectDialogShowing = true))
        assertFalse(show(destroyed = true))
    }

    @Test
    fun respectsAdaptationSwitch() {
        assertFalse(show(adaptationEnabled = false))
    }

    /** CarLife 连接且回到桌面时才拉起互联界面，其他情况不主动 show。 */
    @Test
    fun showsCarlifeOnlyWhenConnectedAndResumed() {
        assertTrue(FloatingMapPolicy.shouldShowCarLife(true, true, false))
        assertFalse(FloatingMapPolicy.shouldShowCarLife(true, false, false))
        assertFalse(FloatingMapPolicy.shouldShowCarLife(true, true, true))
        assertFalse(FloatingMapPolicy.shouldShowCarLife(false, true, false))
    }

    /** 摄像头视图或选应用弹框显示时隐藏 CarLife 互联界面。 */
    @Test
    fun hidesCarlifeWhenCameraOrDialogShows() {
        assertFalse(FloatingMapPolicy.shouldShowCarLife(
            true, true, false, cameraViewShowing = true))
        assertFalse(FloatingMapPolicy.shouldShowCarLife(
            true, true, false, appSelectDialogShowing = true))
    }

    /** 摄像头与弹框优先级最高：连接 CarLife 时也隐藏，关闭后按连接状态恢复。 */
    @Test
    fun cameraHasHighestPriority() {
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = true, cameraViewShowing = true))
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = false, cameraViewShowing = true))
        assertEquals(FloatingContent.CARLIFE, resolve(carlifeConnected = true, cameraViewShowing = false))
        assertEquals(FloatingContent.MAP, resolve(carlifeConnected = false, cameraViewShowing = false))
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = true, appSelectDialogShowing = true))
    }

    @Test
    fun resolvesCarlifeBeforeAdaptationSwitch() {
        assertEquals(FloatingContent.CARLIFE, resolve(carlifeConnected = true, adaptationEnabled = false))
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = false, adaptationEnabled = false))
    }

    /** 摄像头/弹框关闭后恢复到出现前内容：未连接恢复高德，已连接恢复 CarLife。 */
    @Test
    fun restoresContentBeforeCameraAfterCameraHidden() {
        assertEquals(FloatingContent.MAP, resolve(cameraViewShowing = false))
        assertEquals(FloatingContent.HIDDEN, resolve(cameraViewShowing = true))
        assertEquals(FloatingContent.MAP, resolve(cameraViewShowing = false))

        assertEquals(FloatingContent.CARLIFE, resolve(carlifeConnected = true))
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = true, cameraViewShowing = true))
        assertEquals(FloatingContent.CARLIFE, resolve(carlifeConnected = true))

        assertEquals(FloatingContent.HIDDEN, resolve(appSelectDialogShowing = true))
        assertEquals(FloatingContent.MAP, resolve(appSelectDialogShowing = false))
    }

    /** 摄像头显示期间 CarLife 断开，关闭摄像头后按当前状态回落到悬浮高德。 */
    @Test
    fun cameraExitFallsBackWhenCarlifeDisconnected() {
        assertEquals(FloatingContent.HIDDEN, resolve(carlifeConnected = true, cameraViewShowing = true))
        assertEquals(FloatingContent.MAP, resolve(carlifeConnected = false, cameraViewShowing = false))
    }

    /** 旧主题摄像头/弹框遮挡判断与策略解析保持一致。 */
    @Test
    fun obstructionMatchesResolve() {
        assertTrue(FloatingMapPolicy.isObstructed(cameraViewShowing = true, appSelectDialogShowing = false))
        assertTrue(FloatingMapPolicy.isObstructed(cameraViewShowing = false, appSelectDialogShowing = true))
        assertFalse(FloatingMapPolicy.isObstructed(cameraViewShowing = false, appSelectDialogShowing = false))
        assertEquals(FloatingContent.HIDDEN, resolve(cameraViewShowing = true))
    }

    private fun resolve(
        carlifeConnected: Boolean = false,
        homeResumed: Boolean = true,
        destroyed: Boolean = false,
        cameraViewShowing: Boolean = false,
        appSelectDialogShowing: Boolean = false,
        adaptationEnabled: Boolean = true
    ) = FloatingMapPolicy.resolve(
        carlifeConnected, homeResumed, destroyed,
        cameraViewShowing, appSelectDialogShowing, adaptationEnabled
    )
}
