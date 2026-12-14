package com.hsae.d531mc.launcher.ui.theme.utils

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.utils.SharedHelper

/**
 * 系统导航地图选择：百度 / 高德 / 腾讯三选一，以系统最后一次打开的导航 App 为默认。
 */
object NavAppHelper {
    private const val TAG = "NavAppHelper"
    private const val SP_KEY_LAST_NAV_PACKAGE = "theme_last_nav_package"
    private const val MAX_RECENT_TASKS = 20

    /** 支持的导航地图包名（按默认优先级排列）。 */
    fun supportedPackages(ctx: Context): List<String> = listOf(
        pkgBaidu(ctx), pkgAmap(ctx), pkgTencent(ctx)
    )

    fun pkgBaidu(ctx: Context): String = ctx.getString(R.string.baidumap_package_name)

    fun pkgAmap(ctx: Context): String = ctx.getString(R.string.amap_package_name)

    fun pkgTencent(ctx: Context): String = ctx.getString(R.string.tencentmap_package_name)

    /**
     * 从最近任务包名列表中选择最后使用的导航 App。
     * [recentPackages] 按最近使用顺序排列，仅返回已安装的候选，未匹配返回 null。
     */
    fun pickFromRecent(
        recentPackages: List<String>,
        installedPackages: Set<String>,
        supported: List<String>
    ): String? {
        for (pkg in recentPackages) {
            if (pkg in supported && pkg in installedPackages) return pkg
        }
        return null
    }

    /** 校验持久化包名是否仍受支持且已安装，否则回退默认或任一已安装导航。 */
    fun resolveRemembered(
        remembered: String?,
        installedPackages: Set<String>,
        supported: List<String>,
        defaultPkg: String
    ): String {
        if (!remembered.isNullOrEmpty() && remembered in supported && remembered in installedPackages) {
            return remembered
        }
        if (defaultPkg in installedPackages) return defaultPkg
        return supported.firstOrNull { it in installedPackages } ?: defaultPkg
    }

    /** 读取最近任务栈中的包名，最近在前。 */
    fun recentTaskPackages(ctx: Context): List<String> {
        return try {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return emptyList()
            val tasks = am.getRunningTasks(MAX_RECENT_TASKS) ?: return emptyList()
            tasks.mapNotNull { it.topActivity?.packageName }
        } catch (e: SecurityException) {
            LogUtils.e(TAG, "recentTaskPackages denied: ${e.message}")
            emptyList()
        }
    }

    /** 包名对应的应用是否已安装。 */
    fun isInstalled(ctx: Context, pkg: String): Boolean {
        return try {
            ctx.packageManager.getApplicationInfo(pkg, 0) != null
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /** 解析本次应打开的导航包名，并记录为最后使用。 */
    fun resolveAndRemember(ctx: Context, store: SharedHelper): String {
        val supported = supportedPackages(ctx)
        val installed = supported.filter { isInstalled(ctx, it) }.toSet()
        val recent = recentTaskPackages(ctx)
        val chosen = pickFromRecent(recent, installed, supported)
            ?: resolveRemembered(
                store.getStringSharedPreferences(SP_KEY_LAST_NAV_PACKAGE),
                installed,
                supported,
                pkgBaidu(ctx)
            )
        store.setStringSharedPreferences(SP_KEY_LAST_NAV_PACKAGE, chosen, true)
        LogUtils.i(TAG, "resolveAndRemember -> chosen:$chosen, recent:$recent, installed:$installed")
        return chosen
    }
}
