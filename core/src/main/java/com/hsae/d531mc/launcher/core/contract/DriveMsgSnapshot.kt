package com.hsae.d531mc.launcher.core.contract

/** 行驶信息数据源输出的纯数据快照，不暴露 AIDL 类型。 */
data class DriveMsgSnapshot(
    val engineOn: Boolean,
    val odometer: Double,
    val speedInvalid: Boolean,
    val runningTime: LongArray,
    val speedAccelDecel: IntArray,
    val speedDistribution: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as DriveMsgSnapshot
        return engineOn == other.engineOn &&
            odometer == other.odometer &&
            speedInvalid == other.speedInvalid &&
            runningTime.contentEquals(other.runningTime) &&
            speedAccelDecel.contentEquals(other.speedAccelDecel) &&
            speedDistribution.contentEquals(other.speedDistribution)
    }

    override fun hashCode(): Int {
        var result = engineOn.hashCode()
        result = 31 * result + odometer.hashCode()
        result = 31 * result + speedInvalid.hashCode()
        result = 31 * result + runningTime.contentHashCode()
        result = 31 * result + speedAccelDecel.contentHashCode()
        result = 31 * result + speedDistribution.contentHashCode()
        return result
    }
}

interface DriveMsgDataSource {
    fun bind(context: android.content.Context)
    fun startPolling(listener: Listener)
    fun stopPolling()
    fun refresh()
    fun unbind()

    interface Listener {
        fun onData(snapshot: DriveMsgSnapshot)
        fun onEngineOff()
        fun onInvalidSpeed()
    }
}
