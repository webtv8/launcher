package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.ui.AllMenuActivity
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.adapter.MyGridViewAdapter
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.hsae.d531mc.launcher.ui.R
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 第三方应用扫描器：扫描 MAIN+LAUNCHER 入口应用，黑名单过滤，按显示名拼音序排序。
 * 扫描在单线程后台执行，结果缓存；第三方应用不受低配车 optional 限制，notEnable 恒可用。
 */
object ThirdPartyAppManager {
    private const val TAG = "ThirdPartyAppManager"

    /** 扫描出的第三方应用条目（与主题无关的基础信息） */
    class AppEntry(val packageName: String, val className: String?, val label: String)

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var entries: List<AppEntry>? = null

    @Volatile
    private var scanning = false

    @Volatile
    private var blacklist: Set<String>? = null

    /** 空结果重试：系统启动早期 PM 未就绪（queryIntentActivities 返回空列表）时延迟重扫 */
    private const val RETRY_DELAY_MS = 3000L
    private const val RETRY_MAX = 5

    @Volatile
    private var retryCount = 0

    @Volatile
    private var retryPending = false

    /** 子线程扫描，完成后主线程回调携带按当前主题合成好图标的第三方 IconBean 列表 */
    @JvmStatic
    fun scanAsync(context: Context, onDone: (List<IconBean>) -> Unit) {
        if (scanning || retryPending) {
            // 已有扫描或重试链在途：完成后其回调会发事件，无需重复调度
            return
        }
        val appContext = context.applicationContext
        executor.execute {
            val result = scan(appContext)
            if (result.isEmpty() && entries == null && retryCount < RETRY_MAX) {
                // 首次扫描为空且从未成功过（PM 未就绪）：不落缓存，延迟重试
                retryPending = true
                retryCount++
                LogUtils.w(TAG, "scanAsync() -> empty result, PM not ready? retry $retryCount/$RETRY_MAX in ${RETRY_DELAY_MS}ms")
                mainHandler.postDelayed({
                    retryPending = false
                    scanAsync(appContext, onDone)
                }, RETRY_DELAY_MS)
                return@execute
            }
            if (result.isNotEmpty()) {
                retryCount = 0
            }
            mainHandler.post { onDone(result) }
        }
    }

    /** 同步扫描；已有缓存且不强制刷新时直接基于缓存重建 IconBean */
    @JvmStatic
    fun scan(context: Context, forceRefresh: Boolean = false): List<IconBean> {
        val cached = entries
        if (cached != null && !forceRefresh) {
            return buildIconBeans(context, cached)
        }
        if (scanning) {
            return emptyList()
        }
        scanning = true
        try {
            val list = scanInternal(context)
            if (list.isEmpty() && entries == null) {
                // 首次扫描为空：不落缓存（视为 PM 未就绪），保留 entries == null 以便重试
                LogUtils.w(TAG, "scan() -> empty result on first scan, not caching")
                return emptyList()
            }
            entries = list
            LogUtils.i(TAG, "scan() -> ${list.size} third-party apps")
            return buildIconBeans(context, list)
        } finally {
            scanning = false
        }
    }

    /** 已扫描的条目缓存（null 表示尚未扫描过） */
    @JvmStatic
    fun getEntries(): List<AppEntry>? = entries

    /** 基于条目缓存重建第三方 IconBean（不触发 PackageManager 扫描） */
    @JvmStatic
    fun buildIconBeans(context: Context): List<IconBean> {
        val cached = entries ?: return emptyList()
        return buildIconBeans(context, cached)
    }

    /** 安装/卸载/替换后使缓存失效，下次 scan 重新枚举；重试计数一并重置 */
    @JvmStatic
    fun invalidate() {
        entries = null
        retryCount = 0
        ThirdPartyIconFactory.clearCache()
    }

    /** 包名对应的第三方应用是否可用；优先查缓存，未就绪时兜底走 PackageManager */
    @JvmStatic
    fun isInstalled(context: Context, pkg: String?): Boolean {
        if (pkg.isNullOrEmpty()) {
            return false
        }
        entries?.let { list ->
            return list.any { it.packageName == pkg }
        }
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun scanInternal(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            LogUtils.e(TAG, "queryIntentActivities failed: ${e.message}")
            emptyList()
        }
        val black = getBlacklist(context)
        val result = ArrayList<AppEntry>()
        val seen = HashSet<String>()
        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg in black || !seen.add(pkg)) {
                continue
            }
            // 同包多入口只保留第一个入口，避免 map key 冲突
            result.add(AppEntry(pkg, activityInfo.name, info.loadLabel(pm)?.toString() ?: pkg))
        }
        // 按显示名拼音序排序
        val collator = Collator.getInstance(Locale.CHINA)
        result.sortWith { a, b -> collator.compare(a.label, b.label) }
        return result
    }

    private fun getBlacklist(context: Context): Set<String> {
        blacklist?.let { return it }
        val array = try {
            context.resources.getStringArray(R.array.third_party_app_blacklist)
        } catch (e: Exception) {
            LogUtils.e(TAG, "load blacklist failed: ${e.message}")
            emptyArray()
        }
        val set = HashSet<String>(array.asList())
        blacklist = set
        return set
    }

    private fun buildIconBeans(context: Context, list: List<AppEntry>): List<IconBean> {
        val themeTag = LauncherUtils.getThemeTag(context)
        val result = ArrayList<IconBean>(list.size)
        for (entry in list) {
            val bean = IconBean()
            bean.name = entry.label
            bean.packageName = entry.packageName
            bean.className = entry.className
            // 本项目 notEnable 语义反转：true=可用/可点击，false=禁用（各消费端以
            // notEnable==true 为可点条件，见 AllMenuActivity/MyGridViewAdapter/MyMenuActivity）
            bean.notEnable = true
            bean.iconType = IconBean.ICON_TYPE_THIRD_PARTY
            bean.iconDrawable = ThirdPartyIconFactory.getIcon(context, entry.packageName, themeTag)
            result.add(bean)
        }
        return result
    }
}
