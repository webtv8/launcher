package com.hsae.d531mc.launcher.eventtools

/**
 * 图标列数切换事件（4/6/8）。
 * 由设置入口（MenuDialog）发出，参与切换的页面（AllMenuActivity、MyMenuActivity、
 * SecondaryMenuActivity、HomeScreenView）订阅后按新列数重建网格/快捷栏；
 * HomeSlidingChoose 固定 4列×3行，不订阅本事件。
 */
class GridColumnsChangedEvent(val columns: Int)
