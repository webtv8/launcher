package com.hsae.d531mc.launcher.core.contract

import android.content.BroadcastReceiver
/** 从 LauncherApplication 下移到 core 的监听器契约。 */
interface AirBarStatusListener { fun onAirBarStatusListener(z: Boolean) }
interface AllMenuIconsChangedListener { fun onAllMenuIconsChanged(str: String, z: Boolean) }
interface AutoCoreStartListener { fun onAutoCoreStartListener(z: Boolean) }
interface AutoTestBroadcastMessageListener { fun onAutoTestBroadcastReceiver(i: Int, i2: Int) }
interface AutoTestStatusListener { fun onAutoTestStart(z: Boolean) }
interface BtPhoneCallListener { fun onBtPhoneCallListener(i: Int) }
interface BtPhoneStateListener { fun onBtPhoneStateChanged(z: Boolean) }
interface CameraViewListener { fun onCameraViewChanged(z: Boolean) }
interface CurrentProcessListener { fun onCurrentProcessChanged(i: Int) }
interface GearStatusListener { fun onGearStatusChanged(i: Int) }
interface HomeViewChangedListener {
    fun onHomeViewChanged(z: Boolean)
    fun onHomeViewFocusChanged(z: Boolean)
    fun onHomeViewPaused()
}
interface MapAutoStateListener { fun onMapAutoStateChanged(z: Boolean) }
interface PowerOffStateListener { fun onPowerOffStateChanged(z: Boolean) }
interface SeatControlOptionListener { fun onSeatControlOptionChanged(i: Int) }
interface VRShowListener { fun onVRShow(z: Boolean) }
interface VehicleProxyStatusListener { fun onVehicleProxyStatus(z: Boolean) }
