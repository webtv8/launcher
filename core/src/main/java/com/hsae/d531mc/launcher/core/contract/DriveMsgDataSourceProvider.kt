package com.hsae.d531mc.launcher.core.contract

import android.content.Context

/** service 实现由 app 注入，ui 侧只依赖 core 契约。 */
object DriveMsgDataSourceProvider {
    @Volatile
    private var factory: ((Context) -> DriveMsgDataSource)? = null

    fun register(factory: (Context) -> DriveMsgDataSource) {
        this.factory = factory
    }

    fun create(context: Context): DriveMsgDataSource =
        factory?.invoke(context.applicationContext)
            ?: NoopDriveMsgDataSource
}

private object NoopDriveMsgDataSource : DriveMsgDataSource {
    override fun bind(context: Context) = Unit
    override fun startPolling(listener: DriveMsgDataSource.Listener) = Unit
    override fun stopPolling() = Unit
    override fun refresh() = Unit
    override fun unbind() = Unit
}
