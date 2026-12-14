package com.hsae.d531mc.launcher.ui.theme.utils

/**
 * 新主题桌面布局尺寸（px，屏幕 960×1280）。
 *
 * 统一悬浮地图、CarLife、摄像头画面与桌面栏位之间的上下间隔。
 */
object ThemeHomeMetrics {
    const val SCREEN_WIDTH = 960
    const val STATUS_BAR_HEIGHT = 70
    const val CONTENT_HEIGHT = 1080
    const val CONTENT_TOP_MARGIN = 70
    const val SLOT_ROW_HEIGHT = 102
    const val SLOT_ROW_BOTTOM_MARGIN = 16
    const val AIR_BAR_HEIGHT = 130
    const val SCREEN_HEIGHT = STATUS_BAR_HEIGHT + CONTENT_HEIGHT + AIR_BAR_HEIGHT
    const val FLOATING_PADDING = 16
    const val MODE_GAP = 16

    const val FLOAT_LEFT = FLOATING_PADDING
    const val FLOAT_TOP = CONTENT_TOP_MARGIN + FLOATING_PADDING
    const val FLOAT_RIGHT = SCREEN_WIDTH - FLOATING_PADDING
    const val SLOT_ROW_BOTTOM = CONTENT_TOP_MARGIN + CONTENT_HEIGHT - SLOT_ROW_BOTTOM_MARGIN
    const val SLOT_ROW_TOP = SLOT_ROW_BOTTOM - SLOT_ROW_HEIGHT
    const val FLOAT_BOTTOM = SLOT_ROW_TOP - MODE_GAP
    const val FLOAT_HEIGHT = FLOAT_BOTTOM - FLOAT_TOP

    const val CAMERA_WINDOW_X = 0
    const val CAMERA_WINDOW_WIDTH = SCREEN_WIDTH
    const val CAMERA_WINDOW_TOP = FLOAT_TOP
    const val CAMERA_WINDOW_BOTTOM = SLOT_ROW_BOTTOM
    const val CAMERA_WINDOW_HEIGHT = CAMERA_WINDOW_BOTTOM - CAMERA_WINDOW_TOP
}
