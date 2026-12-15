package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 桌面导航/音乐按钮与 CarLife 互联的联动分支测试。
 * 验证：连接时走互联频道（1=导航/4=音乐），未连接时走系统原生应用，
 * CarLife 按钮仅在已连接时拉起互联界面。
 */
class CarLifeChannelPolicyTest {

    /** CarLife 未连接：导航/音乐都返回 null，调用方走系统原生应用。 */
    @Test
    fun disconnectedFallsBackToSystemApps() {
        assertNull(CarLifeChannelPolicy.channelForSlot(CarLifeChannelPolicy.SLOT_NAV, false))
        assertNull(CarLifeChannelPolicy.channelForSlot(CarLifeChannelPolicy.SLOT_MUSIC, false))
    }

    /** CarLife 已连接：导航走频道 1，音乐走频道 4。 */
    @Test
    fun connectedRoutesToCarlifeChannels() {
        assertEquals(1, CarLifeChannelPolicy.channelForSlot(CarLifeChannelPolicy.SLOT_NAV, true))
        assertEquals(4, CarLifeChannelPolicy.channelForSlot(CarLifeChannelPolicy.SLOT_MUSIC, true))
    }

    /** 频道值与 CarLife 端 showWithChanel 一致：1=导航(引擎key11)，4=音乐(引擎key9)。 */
    @Test
    fun channelValuesMatchCarlifeEngine() {
        assertEquals(1, CarLifeChannelPolicy.CHANNEL_NAVIGATION)
        assertEquals(4, CarLifeChannelPolicy.CHANNEL_MUSIC)
    }

    /** 非导航/音乐槽位不产生互联频道。 */
    @Test
    fun otherSlotsHaveNoChannel() {
        assertNull(CarLifeChannelPolicy.channelForSlot(CarLifeChannelPolicy.SLOT_CARLIFE, true))
        assertNull(CarLifeChannelPolicy.channelForSlot(0, true))
        assertNull(CarLifeChannelPolicy.channelForSlot(4, true))
    }

    /** CarLife 按钮仅在已连接时拉起互联界面。 */
    @Test
    fun carlifeSlotOnlyWhenConnected() {
        assertTrue(CarLifeChannelPolicy.shouldShowCarlife(CarLifeChannelPolicy.SLOT_CARLIFE, true))
        assertFalse(CarLifeChannelPolicy.shouldShowCarlife(CarLifeChannelPolicy.SLOT_CARLIFE, false))
        assertFalse(CarLifeChannelPolicy.shouldShowCarlife(CarLifeChannelPolicy.SLOT_NAV, true))
        assertFalse(CarLifeChannelPolicy.shouldShowCarlife(CarLifeChannelPolicy.SLOT_MUSIC, true))
    }
}
