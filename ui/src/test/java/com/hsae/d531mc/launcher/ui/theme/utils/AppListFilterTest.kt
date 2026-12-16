package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 应用列表过滤规则测试：只显示 CarLife/导航/第三方安装应用，
 * 隐藏系统其他内置图标（收音机/电话/设置/USB音乐等）。
 */
class AppListFilterTest {

    @Test
    fun showsCarlife() {
        assertTrue(AppListFilter.shouldShow("com.hsae.d531mc.carlife", false))
    }

    @Test
    fun showsNavigationApps() {
        assertTrue(AppListFilter.shouldShow("com.baidu.mapauto", false))
        assertTrue(AppListFilter.shouldShow("com.baidu.mapauto.menu", false))
        assertTrue(AppListFilter.shouldShow("com.autonavi.amapauto", false))
        assertTrue(AppListFilter.shouldShow("com.tencent.wecarnavi", false))
    }

    @Test
    fun showsAllThirdPartyApps() {
        assertTrue(AppListFilter.shouldShow("com.example.anyapp", true))
        assertTrue(AppListFilter.shouldShow("com.tencent.mm", true))
    }

    @Test
    fun hidesSystemBuiltinIcons() {
        assertFalse(AppListFilter.shouldShow("com.hsae.d531mc.launcher.radio", false))
        assertFalse(AppListFilter.shouldShow("com.hsae.d531mc.launcher.btphone", false))
        assertFalse(AppListFilter.shouldShow("com.android.settings", false))
        assertFalse(AppListFilter.shouldShow("com.hsae.d531mc.launcher.music", false))
    }

    @Test
    fun hidesUnknownAndNull() {
        assertFalse(AppListFilter.shouldShow(null, false))
        assertFalse(AppListFilter.shouldShow("", false))
        assertFalse(AppListFilter.shouldShow("com.unknown.app", false))
    }
}
