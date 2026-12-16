package com.hsae.d531mc.launcher.ui.theme.utils

import com.hsae.d531mc.launcher.ui.theme.bar.component.BarLayoutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 空调栏按比例布局测试：按钮增减时格宽等比缩放，条始终铺满 960 且不过扁。 */
class BarLayoutConfigTest {

    @Test
    fun layoutAlwaysFillsBarWidth() {
        for (cells in 5..BarLayoutConfig.MAX_VISIBLE_CELLS) {
            val layout = BarLayoutConfig.computeCellLayout(cells)
            val total = cells * layout.cellWidth + cells * layout.gap + layout.endGap
            assertEquals("格数=$cells 应铺满 960", BarLayoutConfig.BAR_WIDTH, total)
        }
    }

    @Test
    fun cellWidthShrinksAsButtonsGrow() {
        val few = BarLayoutConfig.computeCellLayout(6).cellWidth
        val many = BarLayoutConfig.computeCellLayout(12).cellWidth
        assertTrue("按钮增多时格宽应变窄: $few -> $many", many < few)
    }

    @Test
    fun cellWidthNeverExceedsLimit() {
        for (cells in 1..BarLayoutConfig.MAX_VISIBLE_CELLS) {
            val layout = BarLayoutConfig.computeCellLayout(cells)
            assertTrue("格宽不应超过上限: ${layout.cellWidth}", layout.cellWidth <= BarLayoutConfig.MAX_CELL_WIDTH)
        }
    }

    @Test
    fun gapsStayPositive() {
        for (cells in 5..BarLayoutConfig.MAX_VISIBLE_CELLS) {
            val layout = BarLayoutConfig.computeCellLayout(cells)
            assertTrue("间隔应为正: ${layout.gap}", layout.gap > 0)
            assertTrue("末尾间隔应为正: ${layout.endGap}", layout.endGap > 0)
        }
    }
}
