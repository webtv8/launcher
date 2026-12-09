package com.hsae.d531mc.launcher.ui.theme

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.manager.AboutManageView
import com.hsae.d531mc.launcher.ui.theme.manager.AppManageView
import com.hsae.d531mc.launcher.ui.theme.manager.DesktopManageView
import com.hsae.d531mc.launcher.ui.theme.manager.FileManageView
import com.hsae.d531mc.launcher.ui.theme.manager.NavBarManageView
import com.hsae.d531mc.launcher.ui.theme.utils.HomeBackgroundStore
import com.hsae.d531mc.launcher.ui.theme.utils.HomeUploadServer
import com.hsae.d531mc.launcher.ui.theme.utils.QrCodeUtils
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

/**
 * 车机管家：左侧菜单栏 + 右侧内容区。
 *
 * 界面全部由代码生成，尺寸沿用 px 值；由新首页长按「全部菜单」入口打开。
 * 菜单项：桌面管理 / 导航栏管理 / 应用管理 / 文件管理 / 关于。
 * 桌面管理见 [manager.DesktopManageView]，导航栏管理见 [manager.NavBarManageView]。
 */
class ManagerActivity : Activity() {
    private val menuItems = mutableListOf<TextView>()
    private val pageViews = mutableListOf<FrameLayout>()
    private var desktopManageView: DesktopManageView? = null
    private var appManageView: AppManageView? = null
    private var fileManageView: FileManageView? = null
    private var aboutManageView: AboutManageView? = null
    private var selectedPage = 0
    private var uploadServer: HomeUploadServer? = null
    private var uploadDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        LogUtils.d(TAG, "onCreate")
        super.onCreate(savedInstanceState)
        setContentView(createContentView())
        selectItem(0)
    }

    override fun onResume() {
        super.onResume()
        appManageView?.refreshApps()
        if (selectedPage == FILE_PAGE_INDEX) fileManageView?.refreshFiles()
    }

    private fun createContentView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.BLACK)
            // 避开状态栏(70)与导航栏(130)，与 NewHomeScreenView 同口径
            setPadding(0, STATUS_BAR_OFFSET, 0, NAV_BAR_OFFSET)
        }

        val menuTitles = intArrayOf(
            R.string.manager_menu_desktop, R.string.manager_menu_nav_bar,
            R.string.manager_menu_apps, R.string.manager_menu_files, R.string.manager_menu_about
        )
        val menuBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(MENU_BG_COLOR))
            setPadding(MENU_PADDING, MENU_PADDING, MENU_PADDING, MENU_PADDING)
            layoutParams = LinearLayout.LayoutParams(MENU_WIDTH, LinearLayout.LayoutParams.MATCH_PARENT)
        }
        for (i in menuTitles.indices) {
            val item = TextView(this).apply {
                text = resources.getString(menuTitles[i])
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, MENU_TEXT_SIZE)
                setPadding(MENU_PADDING, MENU_PADDING, MENU_PADDING, MENU_PADDING)
                setOnClickListener { selectItem(i) }
            }
            menuItems.add(item)
            menuBar.addView(item)
        }
        root.addView(menuBar)

        // 菜单栏右侧 1px 20% 白分隔线
        root.addView(View(this).apply {
            setBackgroundColor(Color.parseColor(DIVIDER_COLOR))
            layoutParams = LinearLayout.LayoutParams(DIVIDER_WIDTH, LinearLayout.LayoutParams.MATCH_PARENT)
        })

        val content = FrameLayout(this).apply {
            setPadding(PAGE_PADDING, PAGE_PADDING, PAGE_PADDING, PAGE_PADDING)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT
            ).apply { weight = 1f }
        }
        // 独立内容页，按选中索引切换可见性
        if (desktopManageView == null) {
            desktopManageView = DesktopManageView(this) { startUploadFlow() }
        }
        val appPage = AppManageView(this).also { appManageView = it }
        val filePage = FileManageView(this).also { fileManageView = it }
        val aboutPage = AboutManageView(this).also { aboutManageView = it }
        val pages = listOf<FrameLayout>(
            desktopManageView!!, NavBarManageView(this), appPage, filePage, aboutPage
        )
        for (page in pages) {
            page.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
            )
            pageViews.add(page)
            content.addView(page)
        }
        root.addView(content)
        return root
    }

    /** 切换菜单选中态与右侧内容页。 */
    private fun selectItem(index: Int) {
        LogUtils.d(TAG, "selectItem: $index")
        selectedPage = index
        for (i in menuItems.indices) {
            menuItems[i].background = if (i == index) createSelectedBackground() else null
        }
        for (i in pageViews.indices) {
            pageViews[i].visibility = if (i == index) View.VISIBLE else View.GONE
        }
        if (index == FILE_PAGE_INDEX) fileManageView?.refreshFiles()
    }

    private fun createSelectedBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(resources.getColor(R.color.tk_nb_theme_blue))
        cornerRadius = MENU_SELECTED_RADIUS
    }

    override fun onDestroy() {
        LogUtils.d(TAG, "onDestroy")
        uploadServer?.stopIfRunning()
        uploadServer = null
        uploadDialog?.dismiss()
        uploadDialog = null
        desktopManageView = null
        appManageView?.release()
        appManageView = null
        fileManageView?.release()
        fileManageView = null
        aboutManageView?.release()
        aboutManageView = null
        super.onDestroy()
        menuItems.clear()
        pageViews.clear()
    }

    /** 自定义背景上传流程：取本机 IP → 启动 HTTP 服务 → 弹二维码。失败时回拨开关。 */
    private fun startUploadFlow() {
        val ip = findLanIp()
        if (ip == null) {
            LogUtils.e(TAG, "startUploadFlow: no lan ip")
            desktopManageView?.rollbackCustomBg()
            return
        }
        try {
            if (uploadServer == null) {
                uploadServer = HomeUploadServer(this)
            }
            uploadServer?.onUploadSuccess = {
                runOnUiThread {
                    uploadDialog?.dismiss()
                    uploadDialog = null
                    desktopManageView?.showPreview(HomeBackgroundStore.getStoredPath(this))
                }
            }
            uploadServer?.startIfNotRunning()
        } catch (e: Exception) {
            LogUtils.e(TAG, "startUploadFlow: server start failed: ${e.message}")
            desktopManageView?.rollbackCustomBg()
            return
        }
        showUploadDialog("http://$ip:${HomeUploadServer.PORT}/")
    }

    /** 遍历网卡取第一个 site-local IPv4 地址。 */
    private fun findLanIp(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (nif in Collections.list(interfaces)) {
                for (addr in Collections.list(nif.inetAddresses)) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        } catch (e: Exception) {
            LogUtils.e(TAG, "findLanIp failed: ${e.message}")
            null
        }
    }

    /** 扫码上传弹窗：标题 + 二维码 + 地址与提示。 */
    private fun showUploadDialog(url: String) {
        uploadDialog?.dismiss()
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.BLACK)
        }
        layout.addView(TextView(this).apply {
            text = resources.getString(R.string.manager_upload_title)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, UPLOAD_TITLE_SIZE)
        })
        val qr = QrCodeUtils.generate(url, QR_SIZE)
        if (qr != null) {
            layout.addView(ImageView(this).apply {
                setImageBitmap(qr)
                layoutParams = LinearLayout.LayoutParams(QR_SIZE, QR_SIZE).apply {
                    setMargins(0, 24, 0, 24)
                }
            })
        }
        layout.addView(TextView(this).apply {
            text = url
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, UPLOAD_HINT_SIZE)
        })
        layout.addView(TextView(this).apply {
            text = resources.getString(R.string.manager_upload_hint)
            setTextColor(Color.parseColor("#E6FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, UPLOAD_HINT_SIZE)
        })
        dialog.setContentView(layout)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        uploadDialog = dialog
    }

    companion object {
        private const val TAG = "ManagerActivityLog"
        // 菜单栏：320px 宽、10% 白底、padding 32
        private const val MENU_WIDTH = 320
        private const val MENU_BG_COLOR = "#1AFFFFFF"
        private const val MENU_PADDING = 32
        // 菜单项：32px 白字；选中为蓝色背景 + 18px 圆角
        private const val MENU_TEXT_SIZE = 32f
        private const val MENU_SELECTED_RADIUS = 18f
        // 分隔线：1px、20% 白；内容区 padding 32
        private const val DIVIDER_WIDTH = 1
        private const val DIVIDER_COLOR = "#33FFFFFF"
        private const val PAGE_PADDING = 32
        private const val FILE_PAGE_INDEX = 3
        // 状态栏/导航栏偏移（与 NewHomeScreenView 同口径）
        private const val STATUS_BAR_OFFSET = 70
        private const val NAV_BAR_OFFSET = 130
        // 上传弹窗
        private const val UPLOAD_TITLE_SIZE = 32f
        private const val UPLOAD_HINT_SIZE = 24f
        private const val QR_SIZE = 400
    }
}
