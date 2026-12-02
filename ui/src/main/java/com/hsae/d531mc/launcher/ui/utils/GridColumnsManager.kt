package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.ui.slideing.HomeSlidingChoose
import android.content.Context
import com.hsae.d531mc.launcher.ui.R
/**
 * 图标列数配置管理（4/6/8 动态切换）。
 *
 * 行数随列数增加（用户确认）：4列×4行=16/页 → 6列×5行=30/页 → 8列×6行=48/页。
 * 图标+文字整体等比缩放：缩放系数 = min(宽比, 高比) = 4/列数（宽比 4/列数 ≤ 高比 4/行数）。
 * 尺寸基准：4列布局 214×230px（主题1 条目 215×225px），屏宽 960px（全工程 px 硬编码）。
 *
 * 持久化：独立 SharedPreferences 键（无用户后缀，全局生效）；
 * 非法值回落 4；老版本无该键默认 4（存量升级行为与现状一致）。
 */
object GridColumnsManager {
    const val PREF_KEY_COLUMNS = "grid_columns"

    val COLUMN_OPTIONS = intArrayOf(4, 6, 8)

    /** 全工程布局基准屏宽（px 硬编码） */
    const val BASE_SCREEN_WIDTH = 960

    fun isValid(columns: Int): Boolean {
        for (opt in COLUMN_OPTIONS) {
            if (opt == columns) return true
        }
        return false
    }

    /** 读取持久化列数；仅接受 4/6/8，其余（含未设置）回落 4 */
    fun getColumns(context: Context): Int {
        val sp = context.getSharedPreferences(LauncherUtils.SP_NAME, 0)
        val value = sp.getInt(PREF_KEY_COLUMNS, 4)
        return if (isValid(value)) value else 4
    }

    /** 持久化列数，非法值拒绝写入 */
    fun setColumns(context: Context, columns: Int): Boolean {
        if (!isValid(columns)) return false
        context.getSharedPreferences(LauncherUtils.SP_NAME, 0)
            .edit().putInt(PREF_KEY_COLUMNS, columns).apply()
        return true
    }

    /** 行数随列数增加：4列→4行、6列→5行、8列→6行 */
    fun getRows(columns: Int): Int = when (columns) {
        6 -> 5
        8 -> 6
        else -> 4
    }

    /** 每页数量 = 列数 × 行数：16 / 30 / 48 */
    fun getPageSize(columns: Int): Int = columns * getRows(columns)

    /** 图标+文字整体等比缩放系数 = min(宽比, 高比) = 4/列数 */
    fun getScale(columns: Int): Float = 4f / if (columns >= 4) columns else 4

    /** 等比 item 宽：baseWidth × 4/列数（214→142→107） */
    fun propItemWidth(columns: Int, baseWidth: Int): Int = baseWidth * 4 / if (columns >= 4) columns else 4

    /** 等比 item 高：baseHeight × 4/行数（230→184→153） */
    fun itemHeight(columns: Int, baseHeight: Int): Int =
        baseHeight * 4 / getRows(if (columns >= 4) columns else 4)

    /** 水平间距随列数等比压缩（16→10→8） */
    fun hSpacing(columns: Int, baseSpacing: Int): Int =
        Math.max(baseSpacing * 4 / if (columns >= 4) columns else 4, 4)

    /** 垂直间距随行数等比压缩（12→9→8） */
    fun vSpacing(columns: Int, baseSpacing: Int): Int =
        Math.max(baseSpacing * 4 / getRows(if (columns >= 4) columns else 4), 2)

    /** 首页地图基准高度（px），与 home_screen.xml 中 rl_map 初始值一致 */
    const val BASE_MAP_HEIGHT = 540

    /** 地图高度递增单位（px）：不足 5px 的图标缩小量忽略 */
    const val MAP_HEIGHT_STEP = 5

    /** 主题1 图标高度基准（px），用于按 4/列数 计算缩小量 */
    const val BASE_ICON_HEIGHT = 220

    /**
     * 首页地图高度：4 列恢复基准；6/8 列按图标相对 4 列的缩小量以 5px 为单位加高。
     * 4→540、6→610、8→650。
     */
    fun mapHeight(columns: Int): Int {
        val safeColumns = if (columns >= 4) columns else 4
        val scaledIconHeight = BASE_ICON_HEIGHT * 4 / safeColumns
        val shrink = BASE_ICON_HEIGHT - scaledIconHeight
        return BASE_MAP_HEIGHT + shrink / MAP_HEIGHT_STEP * MAP_HEIGHT_STEP
    }

    /** 标题字号等比缩放（32sp 基准） */
    fun textSize(scale: Float): Float = 32f * scale

    /**
     * 主页快捷栏第 5~8 槽（列数 6/8 时新增）的默认包名。
     * 取 initAllMenuData / initData / initMusicView / initBaiduView 交集内
     * 且不与第 2~4 槽任何默认值（secondary_music / secondary_baidu / secondary_mymenu / radio / CarLife）
     * 重复的包名，避免 HomeSlidingChoose 重复图标校验触发整体回退。
     */
    @JvmStatic
    fun defaultExtraSlotPkg(context: Context, extraIndex: Int): String = when (extraIndex) {
        0 -> context.getString(R.string.usb_package_name)
        1 -> context.getString(R.string.bt_package_name)
        2 -> context.getString(R.string.image_package_name)
        else -> context.getString(R.string.baidumap_package_name)
    }
}
