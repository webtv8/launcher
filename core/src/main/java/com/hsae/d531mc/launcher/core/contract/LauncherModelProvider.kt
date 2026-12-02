package com.hsae.d531mc.launcher.core.contract

import android.content.Context
import android.os.HandlerThread
import com.hsae.d531mc.launcher.core.model.ILauncherModel

/** LauncherModel 由 service 模块实现，app 启动时注册工厂，ui 只依赖 core 接口。 */
object LauncherModelProvider {
    private var factory: ((LauncherModelListener, HandlerThread, Context) -> ILauncherModel)? = null

    fun register(factory: (LauncherModelListener, HandlerThread, Context) -> ILauncherModel) {
        this.factory = factory
    }

    fun create(listener: LauncherModelListener, thread: HandlerThread, context: Context): ILauncherModel =
        factory?.invoke(listener, thread, context)
            ?: error("LauncherModelProvider is not registered")
}
