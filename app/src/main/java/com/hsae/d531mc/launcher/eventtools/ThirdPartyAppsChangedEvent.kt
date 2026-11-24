package com.hsae.d531mc.launcher.eventtools

/**
 * 第三方应用列表变化事件。
 * 由 LauncherActivity 的包安装/卸载/替换广播接收器发出（子线程扫描完成后），
 * 各页面（AllMenuActivity、MyMenuActivity、SecondaryMenuActivity、HomeScreenView、
 * HomeSlidingChoose、MyMenuSlidingChoose）订阅后按"清空 map → 重新 initXxxData → 刷新 UI"
 * 的既有模式重建数据。
 */
class ThirdPartyAppsChangedEvent
