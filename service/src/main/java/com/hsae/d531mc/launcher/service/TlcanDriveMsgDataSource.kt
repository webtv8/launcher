package com.hsae.d531mc.launcher.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.RemoteException
import com.hsae.d531mc.launcher.core.contract.DriveMsgDataSource
import com.hsae.d531mc.launcher.core.contract.DriveMsgSnapshot
import com.hsae.d531mc.launcher.core.utils.LogUtils
import infobank.com.hsae2info.aidl.ITlcan2HSAEService

/**
 * 行驶信息 AIDL 数据源。原 DriveMsgWidgetView 中的绑定、轮询、取数与兜底逻辑全部迁入此处；
 * View 只接收 DriveMsgSnapshot 做渲染。
 */
class TlcanDriveMsgDataSource(private val context: Context) : DriveMsgDataSource {

    private var connection: ServiceConnection? = null
    private var service: ITlcan2HSAEService? = null
    private var handler: Handler? = null
    private var listener: DriveMsgDataSource.Listener? = null
    private var polling = false
    private var deathRecipient: IBinder.DeathRecipient? = null
    private var firstDelay = true

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!polling) return
            val snapshot = readSnapshot()
            listener?.onData(snapshot)
            if (!snapshot.engineOn) {
                listener?.onEngineOff()
            } else if (snapshot.speedInvalid) {
                listener?.onInvalidSpeed()
            }
            handler?.removeCallbacks(this)
            handler?.postDelayed(this, DELAY_MILLIS)
        }
    }

    init {
        handler = Handler()
        connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = ITlcan2HSAEService.Stub.asInterface(binder)
                val recipient = IBinder.DeathRecipient {
                    service = null
                    bind(context)
                }
                deathRecipient = recipient
                try {
                    service?.asBinder()?.linkToDeath(recipient, 0)
                } catch (e: RemoteException) {
                    LogUtils.e(TAG, "linkToDeath failed: ${e.message}")
                }
                firstDelay = true
                scheduleFirst()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
    }

    override fun bind(context: Context) {
        val intent = Intent(ITlcan2HSAEService::class.java.name)
        val result = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        LogUtils.i(TAG, "bindService result: $result")
    }

    override fun startPolling(listener: DriveMsgDataSource.Listener) {
        this.listener = listener
        polling = true
        scheduleFirst()
    }

    private fun scheduleFirst() {
        if (!polling || service == null) return
        handler?.removeCallbacks(pollRunnable)
        handler?.postDelayed(pollRunnable, if (firstDelay) FIRST_DELAY_MILLIS else 0L)
        firstDelay = false
    }

    override fun stopPolling() {
        polling = false
        handler?.removeCallbacks(pollRunnable)
    }

    override fun refresh() {
        if (!polling) return
        handler?.removeCallbacks(pollRunnable)
        handler?.post(pollRunnable)
    }

    private fun readSnapshot(): DriveMsgSnapshot {
        return try {
            val s = service
            if (s == null) {
                DriveMsgSnapshot(false, 0.0, false, LongArray(3), IntArray(9), IntArray(5))
            } else {
                val engineOn = s.getEngineStatus() == 1
                val odometer = s.getOdometerDuringRunningTime()
                DriveMsgSnapshot(
                    engineOn = engineOn,
                    odometer = odometer,
                    speedInvalid = engineOn && odometer <= -1000.0,
                    runningTime = s.getRunningTimeDuringEngineOn(),
                    speedAccelDecel = s.getSpeedAccelDecelList(),
                    speedDistribution = s.getSpeedDistribution()
                )
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "readSnapshot failed: ${e.message}")
            DriveMsgSnapshot(false, 0.0, false, LongArray(3), IntArray(9), IntArray(5))
        }
    }

    override fun unbind() {
        stopPolling()
        listener = null
        try {
            deathRecipient?.let { recipient -> service?.asBinder()?.unlinkToDeath(recipient, 0) }
        } catch (e: Exception) {
            LogUtils.e(TAG, "unlinkToDeath failed: ${e.message}")
        }
        try {
            context.unbindService(connection)
        } catch (e: Exception) {
            LogUtils.e(TAG, "unbindService failed: ${e.message}")
        }
        service = null
    }

    private companion object {
        const val TAG = "TlcanDriveMsgDataSource"
        const val DELAY_MILLIS = 10_000L
        const val FIRST_DELAY_MILLIS = 20_000L
    }
}
