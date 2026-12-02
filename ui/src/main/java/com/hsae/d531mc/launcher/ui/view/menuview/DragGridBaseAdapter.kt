package com.hsae.d531mc.launcher.ui.view.menuview
interface DragGridBaseAdapter {
    fun onScrool(i: Int)

    fun onStartDrag()

    fun onStopDrag(i: Int, i2: Int, i3: Int, i4: Int)

    fun reorderItems(i: Int, i2: Int)

    fun setHideItem(i: Int)
}
