package com.hsae.d531mc.launcher.ui.theme

import android.content.Context
import com.hsae.d531mc.launcher.ui.theme.view.AppIconSlotView
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper

/**
 * 应用图标数据源（新主题内唯一入口）。
 *
 * 统一持有 [StartActivityHelper] 与其生成的包名索引表，避免每个格子各建一个 helper。
 * 数据由 [StartActivityHelper.initAllMenuData] 按 packageName 写入 map，
 * 供 [AppIconSlotView.setPackageName] 自动匹配图标与标题。
 */
class AppIconSource(context: Context) {
    private val helper = StartActivityHelper(context.applicationContext)
    private val iconMap = LinkedHashMap<String, IconBean>()

    init {
        helper.initAllMenuData(null, iconMap)
    }

    /** 按包名查 IconBean；包名不存在或未匹配到返回 null。 */
    fun find(packageName: String?): IconBean? = packageName?.let { iconMap[it] }

    /** 全部可选应用（内置 + 第三方），保持填充顺序：内置按定义顺序、第三方按拼音排序。 */
    fun getAllIcons(): List<IconBean> = iconMap.values.toList()

    /** 按 IconBean 启动应用；notEnable 语义为 true=可用。 */
    fun start(bean: IconBean): Boolean = if (bean.notEnable) helper.startIconIntent(bean) else false

    /** 重建图标数据（第三方应用扫描完成后由宿主 refreshIcons 调用）。 */
    fun refresh() {
        iconMap.clear()
        helper.initAllMenuData(null, iconMap)
    }

    companion object {
        @Volatile
        private var instance: AppIconSource? = null

        @Synchronized
        fun get(context: Context): AppIconSource =
            instance ?: AppIconSource(context.applicationContext).also { instance = it }
    }
}
