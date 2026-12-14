package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 导航地图选择逻辑测试：验证「最后打开的导航 app 作为默认」。 */
class NavAppHelperTest {

    private val supported = listOf("com.baidu.mapauto", "com.autonavi.amapauto", "com.tencent.wecarnavi")
    private val allInstalled = supported.toSet()

    @Test
    fun picksMostRecentInstalledNavApp() {
        // 最近任务是高德（前台），应选中高德
        assertEquals("com.autonavi.amapauto", NavAppHelper.pickFromRecent(
            listOf("com.autonavi.amapauto", "com.baidu.mapauto"), allInstalled, supported))
        // 最近任务是腾讯
        assertEquals("com.tencent.wecarnavi", NavAppHelper.pickFromRecent(
            listOf("com.tencent.wecarnavi"), allInstalled, supported))
    }

    @Test
    fun skipsUninstalledAndNonNavPackages() {
        // 最近前台是微信（非导航），下一个是已安装的高德 -> 选高德
        assertEquals("com.autonavi.amapauto", NavAppHelper.pickFromRecent(
            listOf("com.tencent.mm", "com.autonavi.amapauto"), allInstalled, supported))
        // 最近是未安装的高德 -> 跳过，选已安装百度
        val onlyBaidu = setOf("com.baidu.mapauto")
        assertEquals("com.baidu.mapauto", NavAppHelper.pickFromRecent(
            listOf("com.autonavi.amapauto", "com.baidu.mapauto"), onlyBaidu, supported))
    }

    @Test
    fun returnsNullWhenNoNavAppRecent() {
        assertNull(NavAppHelper.pickFromRecent(listOf("com.tencent.mm"), allInstalled, supported))
        assertNull(NavAppHelper.pickFromRecent(emptyList(), allInstalled, supported))
    }

    @Test
    fun rememberedPackageIsUsedWhenValid() {
        assertEquals("com.tencent.wecarnavi", NavAppHelper.resolveRemembered(
            "com.tencent.wecarnavi", allInstalled, supported, "com.baidu.mapauto"))
    }

    @Test
    fun rememberedPackageFallsBackWhenInvalidOrUninstalled() {
        // 记住的包名已卸载 -> 回退默认百度
        assertEquals("com.baidu.mapauto", NavAppHelper.resolveRemembered(
            "com.tencent.wecarnavi", setOf("com.baidu.mapauto"), supported, "com.baidu.mapauto"))
        // 记住的包名不受支持 -> 回退默认
        assertEquals("com.baidu.mapauto", NavAppHelper.resolveRemembered(
            "com.other.map", allInstalled, supported, "com.baidu.mapauto"))
        // 记忆为空 -> 默认
        assertEquals("com.baidu.mapauto", NavAppHelper.resolveRemembered(null, allInstalled, supported, "com.baidu.mapauto"))
    }

    @Test
    fun fallsBackToAnyInstalledWhenDefaultMissing() {
        // 默认百度未安装，但有高德 -> 选高德
        val installedWithoutBaidu = setOf("com.autonavi.amapauto")
        assertEquals("com.autonavi.amapauto", NavAppHelper.resolveRemembered(
            null, installedWithoutBaidu, supported, "com.baidu.mapauto"))
    }
}
