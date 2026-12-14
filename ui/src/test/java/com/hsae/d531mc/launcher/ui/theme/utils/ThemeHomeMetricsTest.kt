package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Test

/** 新主题悬浮区域、全部菜单栏与空调栏间隔校验。 */
class ThemeHomeMetricsTest {

    @Test
    fun floatingRegionAndSlotRowKeepSameGap() {
        assertEquals(86, ThemeHomeMetrics.FLOAT_TOP)
        assertEquals(1016, ThemeHomeMetrics.FLOAT_BOTTOM)
        assertEquals(930, ThemeHomeMetrics.FLOAT_HEIGHT)
        assertEquals(1032, ThemeHomeMetrics.SLOT_ROW_TOP)
        assertEquals(1134, ThemeHomeMetrics.SLOT_ROW_BOTTOM)
        assertEquals(ThemeHomeMetrics.MODE_GAP, ThemeHomeMetrics.SLOT_ROW_TOP - ThemeHomeMetrics.FLOAT_BOTTOM)
    }

    @Test
    fun screenBarsKeepExpectedGeometry() {
        assertEquals(1280, ThemeHomeMetrics.SCREEN_HEIGHT)
        assertEquals(70, ThemeHomeMetrics.CONTENT_TOP_MARGIN)
        assertEquals(1150, ThemeHomeMetrics.SCREEN_HEIGHT - ThemeHomeMetrics.AIR_BAR_HEIGHT)
        assertEquals(16, ThemeHomeMetrics.SCREEN_HEIGHT - ThemeHomeMetrics.AIR_BAR_HEIGHT -
            ThemeHomeMetrics.SLOT_ROW_BOTTOM)
    }
}
