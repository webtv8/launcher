package com.hsae.d531mc.launcher.ui.theme.manager

import android.content.Context
import android.widget.FrameLayout

/**
 * 车机管家-文件管理页。
 *
 * 当前为空白占位骨架，后续填充文件管理功能。
 */
class FileManageView(context: Context) : FrameLayout(context) {
    init {
        setPadding(PAGE_PADDING, PAGE_PADDING, PAGE_PADDING, PAGE_PADDING)
    }

    companion object {
        private const val PAGE_PADDING = 32
    }
}
