package com.hsae.d531mc.launcher.core.contract

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.graphics.drawable.Drawable
import android.os.Handler
import android.view.MotionEvent

/** LauncherApplication 对外的稳定契约；实现留在 app 模块，ui/service 只依赖本接口。 */
interface AppApi {
    fun getHandler(): Handler?
    fun getChildHandler(): Handler?
    val appContext: Context

    fun registerReceiver(receiver: BroadcastReceiver, filter: IntentFilter)
    fun unregisterReceiver(receiver: BroadcastReceiver)

    fun getAirSeatState(): Int
    fun setAirSeatState(state: Int)
    fun isAvcDevice(): Boolean
    fun isCameraViewShowing(): Boolean
    fun setCameraViewShowing(showing: Boolean)
    fun getIgnStatus(): Boolean
    fun setIgnStatus(on: Boolean)
    fun isHomeShowing(): Boolean
    fun setHomeShowing(showing: Boolean)
    fun getLauncherAtFrontState(): Boolean
    fun isHomeFocus(): Boolean
    fun setHomeFocus(focus: Boolean)
    fun setHomePause()
    fun setAirBarShowing(showing: Boolean)
    fun getAirBarShowingStatus(): Boolean
    fun getSecondMenuReturnFlag(): Int
    fun setSecondMenuReturnFlag(flag: Int)
    fun getMyMenuReturnHomeFlag(): Boolean
    fun setMyMenuReturnHomeFlag(flag: Boolean)
    fun getAirPanelViewStatus(): Boolean
    fun setAirPanelViewShowing(showing: Boolean)
    fun getLauncherService(): LauncherServiceBridge?
    fun setLauncherService(service: LauncherServiceBridge?)
    fun setAirConditionerService(service: AirConditionerServiceBridge?)
    fun setAllMenuCurrentPage(page: Int)
    fun getAllMenuCurrentPage(): Int
    fun setAppEnableAirBar(enable: Boolean)
    fun getEnableAirBar(): Boolean
    fun setDiagnoseHideAirBar(diagnose: Boolean)
    fun getDiagnoseHideAirBar(): Boolean
    fun getEnableAirBarShow(): Boolean
    fun mapControl(show: Boolean, immediately: Boolean): Boolean
    fun setMapWindowTouchable(enable: Boolean)
    fun setRenderingViewChangedListener(listener: RenderingViewChangedListener?): Boolean
    fun getVRShowingStatus(): Boolean
    fun getPowerOffState(): Int
    fun getEnterMapEnable(): Boolean
    fun runInChildThread(runnable: Runnable): Boolean
    fun removeChildThreadRunnable(runnable: Runnable): Boolean
    fun setSecondMenuCurrentPage(page: Int)
    fun getSecondMenuCurrentPage(): Int
    fun saveHomePageLocation(key: String, value: Int)
    fun saveMusicWidgetFront(key: String, value: Int)
    fun saveDriverTalkWidgetFront(key: String, value: Int)
    fun saveHomeViewEditStatus(key: String, value: Int)
    fun setSettingsSystemValue(key: String, value: Int)
    fun getSatellitesCountInChild(): Int
    fun sendOpenGpsRespond(open: Boolean): Boolean
    fun isOnForground(context: Context, packageName: String): Boolean

    fun setSeatControlListener(listener: SeatControlOptionListener?)
    fun removeSeatControlListener(listener: SeatControlOptionListener?)
    fun registerAllMenuIconsChangedListener(listener: AllMenuIconsChangedListener?)
    fun unregisterAllMenuIconsChangedListener(listener: AllMenuIconsChangedListener?)
    fun getMapAutoStarted(): Boolean
    fun setMapAutoStarted(start: Boolean)
    fun isHightConfgCar(): Boolean
    fun setHightConfgCar(high: Boolean)
    fun setMapAutoStateListener(listener: MapAutoStateListener?)
    fun getAutoCoreStarted(): Boolean
    fun setAutoCoreStarted(start: Boolean)
    fun setAutoCoreStartListener(listener: AutoCoreStartListener?)
    fun registerAutoCoreStartListener(listener: AutoCoreStartListener?)
    fun unregisterAutoCoreStartListener(listener: AutoCoreStartListener?)
    fun registerHomeViewChangedListener(listener: HomeViewChangedListener?)
    fun unregisterHomeViewChangedListener(listener: HomeViewChangedListener?)
    fun setHomeViewChangedListener(listener: HomeViewChangedListener?)
    fun getBtPhoneCallStatus(): Int
    fun setBtPhoneCallStatus(status: Int)
    fun setBtPhoneCallListener(listener: BtPhoneCallListener?)
    fun registerBtPhoneCallListener(listener: BtPhoneCallListener?)
    fun unregisterBtPhoneCallListener(listener: BtPhoneCallListener?)
    fun registerPowerOffStateListener(listener: PowerOffStateListener?)
    fun unregisterPowerOffStateListener(listener: PowerOffStateListener?)
    fun registerBtPhoneStateListener(listener: BtPhoneStateListener?)
    fun unregisterBtPhoneStateListener(listener: BtPhoneStateListener?)
    fun setGearStatusListener(listener: GearStatusListener?)
    fun setmCameraViewListener(listener: CameraViewListener?)
    fun removeCameraViewListener(listener: CameraViewListener?)
    fun setVehicleProxyStatusListener(listener: VehicleProxyStatusListener?)
    fun setAutoTestBroadcastMessageListener(listener: AutoTestBroadcastMessageListener?)
    fun setAirBarStatusListener(listener: AirBarStatusListener?)
    fun registerAirBarStatusListener(listener: AirBarStatusListener?)
    fun unregisterAirBarStatusListener(listener: AirBarStatusListener?)
    fun setCurrentProcessListener(listener: CurrentProcessListener?)
    fun setVRShowListener(listener: VRShowListener?)
    fun registerVRShowListener(listener: VRShowListener?)
    fun unregisterVRShowListener(listener: VRShowListener?)
    fun setOnAutoTestStatusListener(listener: AutoTestStatusListener?)
    fun setAutoTestStart(start: Boolean)
    fun quitSvmEvent()
    fun pressMapWidget(event: MotionEvent)
    fun setRenderingStatus(start: Boolean)
    fun setMapFirstFrame()
    fun homePageDestory()
    fun killApplication(pid: Int)
    fun getVersionName(): String









}
