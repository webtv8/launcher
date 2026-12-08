package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarComponentType
import com.hsae.d531mc.launcher.ui.theme.bar.component.BarLayoutConfig
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils

/**
 * 空调悬浮条组件排序/显隐的持久化。
 *
 * 顺序与各显隐开关独立存为字符串（"1" 显示 / "0" 隐藏），
 * 避开 SharedHelper.getBoolean 默认 true 的语义陷阱；与 GridColumnsManager 一样全局生效。
 * 非 ku 车强制隐藏后排风扇，即使存在旧配置也不会显示。
 * Multi Vent 仅在 isMultiVentCar 车型上显示。
 */
object BarLayoutStore {
    private const val KEY_ORDER = "new_bar_component_order"
    private const val KEY_SHOW_RECYCLE = "new_bar_show_recycle"
    private const val KEY_SHOW_CLEAN = "new_bar_show_clean"
    private const val KEY_SHOW_WIND_MODE = "new_bar_show_wind_mode"
    private const val KEY_SHOW_REAR_BLOWER = "new_bar_show_rear_blower"
    private const val KEY_SHOW_MULTI_VENT = "new_bar_show_multi_vent"
    private const val KEY_SHOW_SEAT_CONTROL = "new_bar_show_seat_control"

    private val DEFAULT_ORDER = BarComponentType.entries.toList()

    /** 读取持久化配置；解析失败/缺项时按默认顺序与全显示补齐。 */
    fun load(context: Context): BarLayoutConfig {
        val sp = context.getSharedPreferences(LauncherUtils.SP_NAME, Context.MODE_PRIVATE)
        val stored = sp.getString(KEY_ORDER, null)
        val parsed = if (stored.isNullOrBlank()) {
            emptyList()
        } else {
            stored.split(',').mapNotNull { name ->
                runCatching { BarComponentType.valueOf(name.trim()) }.getOrNull()
            }
        }
        // 补齐缺失项，避免新增组件时被 BarLayoutConfig.normalized() 悄悄丢弃
        val order = (parsed + DEFAULT_ORDER).distinct()
        return BarLayoutConfig(
            order = order,
            showAirRecycle = visible(sp.getString(KEY_SHOW_RECYCLE, null), default = true),
            showAirClean = visible(sp.getString(KEY_SHOW_CLEAN, null), default = true),
            showWindMode = visible(sp.getString(KEY_SHOW_WIND_MODE, null), default = true),
            showRearBlower = isKuCar() && visible(sp.getString(KEY_SHOW_REAR_BLOWER, null), default = true),
            showMultiVent = isMultiVentCar() && visible(sp.getString(KEY_SHOW_MULTI_VENT, null), default = true),
            showSeatControl = visible(sp.getString(KEY_SHOW_SEAT_CONTROL, null), default = true)
        )
    }

    /** 写入顺序与显隐；车型不支持的后排风扇与 Multi Vent 始终写隐藏。 */
    fun save(context: Context, config: BarLayoutConfig) {
        val rearBlowerVisible = config.showRearBlower && isKuCar()
        val multiVentVisible = config.showMultiVent && isMultiVentCar()
        context.getSharedPreferences(LauncherUtils.SP_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ORDER, config.order.joinToString(",") { it.name })
            .putString(KEY_SHOW_RECYCLE, flag(config.showAirRecycle))
            .putString(KEY_SHOW_CLEAN, flag(config.showAirClean))
            .putString(KEY_SHOW_WIND_MODE, flag(config.showWindMode))
            .putString(KEY_SHOW_REAR_BLOWER, flag(rearBlowerVisible))
            .putString(KEY_SHOW_MULTI_VENT, flag(multiVentVisible))
            // 座椅能力由实时 option 决定，不覆盖用户显隐偏好。
            .putString(KEY_SHOW_SEAT_CONTROL, flag(config.showSeatControl))
            .apply()
        LogUtils.i(TAG, "save: order=${config.order}, rearBlower=$rearBlowerVisible, multiVent=$multiVentVisible")
    }

    /** 车型判断兜底：非车机环境（Soc 不可用）时按非 ku 处理。 */
    fun isKuCar(): Boolean = try {
        LauncherUtils.isKuCar()
    } catch (e: Exception) {
        LogUtils.e(TAG, "isKuCar failed: ${e.message}")
        false
    }

    /** 车型判断兜底：Soc 不可用时不显示 Multi Vent。 */
    fun isMultiVentCar(): Boolean = try {
        LauncherUtils.isMultiVentCar()
    } catch (e: Exception) {
        LogUtils.e(TAG, "isMultiVentCar failed: ${e.message}")
        false
    }

    private fun flag(visible: Boolean): String = if (visible) "1" else "0"

    private fun visible(stored: String?, default: Boolean): Boolean =
        when (stored) {
            null -> default
            else -> stored != "0"
        }

    private const val TAG = "BarLayoutStore"
}
