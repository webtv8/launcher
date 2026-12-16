package com.hsae.d531mc.launcher.ui.theme.utils

/** 应用列表过滤规则（纯逻辑，便于 JVM 单元测试）。
 *
 * 应用列表只显示：第三方安装应用 + CarLife + 导航类应用；
 * 系统其他内置图标（收音机/电话/设置/USB 音乐等）一律隐藏。
 */
object AppListFilter {
    /** 虚拟「应用列表」入口包名：不指向真实应用，点击时打开过滤版全部菜单。 */
    const val APP_LIST_PACKAGE = "com.hsae.launcher.applist"

    private const val CARLIFE_PACKAGE = "com.hsae.d531mc.carlife"

    private val NAV_PACKAGES = setOf(
        "com.baidu.mapauto",
        "com.baidu.mapauto.menu",
        "com.autonavi.amapauto",
        "com.tencent.wecarnavi"
    )

    /** 是否应在「应用列表」中显示。
     * @param thirdParty 是否为第三方安装应用（IconBean.ICON_TYPE_THIRD_PARTY）
     */
    fun shouldShow(packageName: String?, thirdParty: Boolean): Boolean {
        if (thirdParty) return true
        if (packageName == CARLIFE_PACKAGE) return true
        return packageName in NAV_PACKAGES
    }
}
