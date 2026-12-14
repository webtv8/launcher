package com.hsae.d531mc.launcher.ui.theme.utils

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import com.hsae.d531mc.launcher.core.utils.LogUtils

/**
 * [定制·新主题] 系统导航地图选择：百度 / 高德 / 腾讯 三选一，
 * 以「系统最后一次打开的导航 app」为默认，点击导航按钮即打开对应的地图 app。
 *
 * 选择优先级：
 * 1) 最近任务栈中当前/最近前台的导航 app（说明用户刚用过它）；
 * 2) 持久化的「上次使用的导航包名」（若仍已安装）；
 * 3) 默认百度地图车机版。
 */
object NavAppHelper {
    private const val TAG = "NavAppHelper"
    private const val SP_KEY_LAST_NAV_PACKAGE = "theme_last_nav_package"

    /** 支持的导航地图 app 包名（按默认优先级排列）。 */
    fun supportedPackages(ctx: Context): List<String> = listOf(
        pkgBaidu(ctx), pkgAmap(ctx), pkgTencent(ctx)
    )

    fun pkgBaidu(ctx: Context): String = "com.baidu.mapauto"
    fun pkgAmap(ctx: Context): String = "com.autonavi.amapauto"
    fun pkgTencent(ctx: Context): String = "com.tencent.wecarnavi"

    /**
     * 纯逻辑：从最近任务包名列表中选择最后使用的导航 app。
     * [recentPackages] 按最近使用顺序排列（第一个为当前前台）。
     * 仅返回 [installedPackages] 中已安装的候选；都不匹配返回 null。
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

    /** 纯逻辑：校验持久化的包名是否仍受支持且已安装，否则回退默认。 */
    fun resolveRemembered(
        remembered: String?,
        installedPackages: Set<String>,
        supported: List<String>,
        defaultPkg: String
    ): String {
        if (!remembered.isNullOrEmpty() && remembered in supported && remembered in installedPackages) {
            return remembered
        }
        return if (defaultPkg in installedPackages) defaultPkg else supported.firstOrNull { it in installedPackages } ?: defaultPkg
    }

    /** 读取最近任务栈中的进程包名（顺序：最近在前）。 */
    fun recentTaskPackages(ctx: Context): List<String> {
        return try {
            val am = ctx.getSystemService("activity") as? ActivityManager ?: return emptyList()
            val tasks = am.getRunningTasks(20)
            tasks.mapNotNull { it.topActivity?.packageName }
        } catch (e: Exception) {
            LogUtils.e(TAG, "recentTaskPackages failed: ${e.message}")
            emptyList()
        }
    }

    /** 判断包名是否已安装（用系统 LaunchIntent 或包信息均可）。 */
    fun isInstalled(ctx: Context, pkg: String): Boolean {
        return try {
            ctx.packageManager.getApplicationInfo(pkg, 0) != null
        } catch (e: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    /** 解析本次应打开的导航包名，并记录为「最后使用」。 */
    fun resolveAndRemember(ctx: Context, store: com.hsae.d531mc.launcher.ui.utils.SharedHelper): String {
        val supported = supportedPackages(ctx)
        val installed = supported.filter { isInstalled(ctx, it) }.toSet()
        val recent = recentTaskPackages(ctx)
        val chosen = pickFromRecent(recent, installed, supported)
            ?: resolveRemembered(store.getStringSharedPreferences(SP_KEY_LAST_NAV_PACKAGE), installed, supported, pkgBaidu(ctx))
        store.setStringSharedPreferences(SP_KEY_LAST_NAV_PACKAGE, chosen, true)
        LogUtils.i(TAG, "resolveAndRemember -> chosen:$chosen, recent:$recent, installed:$installed")
        return chosen
    }
}
