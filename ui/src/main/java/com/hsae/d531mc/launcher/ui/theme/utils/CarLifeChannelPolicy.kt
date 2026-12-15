package com.hsae.d531mc.launcher.ui.theme.utils

/**
 * 桌面导航/音乐按钮在 CarLife 互联场景下的分支决策（纯逻辑，便于 JVM 单元测试）。
 *
 * 联动规则：
 * - CarLife 已连接：导航/音乐按钮走手车互联频道（1=导航，4=音乐）；
 * - CarLife 未连接：打开系统原生导航/音乐应用；
 * - CarLife 按钮：仅在已连接时拉起互联界面。
 */
object CarLifeChannelPolicy {
    const val CHANNEL_NAVIGATION = 1
    const val CHANNEL_MUSIC = 4

    /** 按钮互联频道；未连接返回 null（表示应走系统原生应用）。 */
    fun channelForSlot(slot: Int, carlifeConnected: Boolean): Int? {
        if (!carlifeConnected) return null
        return when (slot) {
            SLOT_NAV -> CHANNEL_NAVIGATION
            SLOT_MUSIC -> CHANNEL_MUSIC
            else -> null
        }
    }

    /** CarLife 按钮是否应拉起互联界面。 */
    fun shouldShowCarlife(slot: Int, carlifeConnected: Boolean): Boolean =
        slot == SLOT_CARLIFE && carlifeConnected

    const val SLOT_NAV = 1
    const val SLOT_MUSIC = 2
    const val SLOT_CARLIFE = 3
}
