package com.hsae.d531mc.launcher.ui.theme.manager

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** 车机管家-应用管理页：列出已安装的第三方应用并通过系统界面卸载。 */
class AppManageView(context: Context) : FrameLayout(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val appList = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private var executor: ExecutorService? = null
    private var refreshGeneration = 0

    init {
        addView(ScrollView(context).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            addView(appList, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        })
        showMessage(R.string.manager_app_loading)
    }

    /** 由宿主在页面恢复前台时调用，确保卸载后重新读取系统应用列表。 */
    fun refreshApps() {
        val generation = ++refreshGeneration
        showMessage(R.string.manager_app_loading)
        val appContext = context.applicationContext
        val worker = executor?.takeUnless { it.isShutdown }
            ?: Executors.newSingleThreadExecutor().also { executor = it }
        worker.execute {
            val apps = queryThirdPartyApps(appContext)
            mainHandler.post {
                if (generation != refreshGeneration) return@post
                if (apps == null) {
                    showMessage(R.string.manager_app_load_failed)
                } else {
                    renderApps(apps)
                }
            }
        }
    }

    /** Activity 销毁时停止后台扫描并忽略未完成的回调。 */
    fun release() {
        refreshGeneration++
        executor?.shutdownNow()
        executor = null
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun queryThirdPartyApps(context: Context): List<InstalledApp>? {
        return try {
            val pm = context.packageManager
            val collator = Collator.getInstance(Locale.CHINA)
            pm.getInstalledApplications(0)
                .asSequence()
                .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                .filter { it.packageName != context.packageName }
                .map { info ->
                    val label = try {
                        info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: info.packageName
                    } catch (e: Exception) {
                        info.packageName
                    }
                    val icon = try {
                        info.loadIcon(pm)
                    } catch (e: Exception) {
                        LogUtils.e(TAG, "load icon failed: " + info.packageName + ", " + e.message)
                        pm.defaultActivityIcon
                    }
                    InstalledApp(info.packageName, label, icon)
                }
                .sortedWith { first, second -> collator.compare(first.label, second.label) }
                .toList()
        } catch (e: Exception) {
            LogUtils.e(TAG, "queryThirdPartyApps failed: " + e.message)
            null
        }
    }

    private fun renderApps(apps: List<InstalledApp>) {
        appList.removeAllViews()
        val card = createAppListCard()
        if (apps.isEmpty()) {
            card.addView(createText(resources.getString(R.string.manager_app_empty), BODY_TEXT_SIZE))
        } else {
            apps.forEachIndexed { index, app ->
                card.addView(createAppRow(app))
                if (index < apps.lastIndex) card.addView(createDivider())
            }
        }
        appList.addView(card)
    }

    private fun showMessage(messageResId: Int) {
        appList.removeAllViews()
        val card = createAppListCard()
        card.addView(createText(resources.getString(messageResId), BODY_TEXT_SIZE))
        appList.addView(card)
    }

    private fun createAppListCard(): CardView = CardView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    private fun createAppRow(app: InstalledApp): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = APP_ROW_MIN_HEIGHT
        setPadding(0, ROW_VERTICAL_PADDING, 0, ROW_VERTICAL_PADDING)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(ImageView(context).apply {
            setImageDrawable(app.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(APP_ICON_SIZE, APP_ICON_SIZE)
        })

        val details = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = DETAILS_MARGIN
                marginEnd = DETAILS_MARGIN
            }
            addView(createText(app.label, APP_NAME_TEXT_SIZE))
            addView(createText(app.packageName, PACKAGE_TEXT_SIZE).apply {
                setTextColor(Color.parseColor(SECONDARY_TEXT_COLOR))
                setPadding(0, PACKAGE_TOP_MARGIN, 0, 0)
            })
        }
        addView(details)

        addView(TextView(context).apply {
            text = resources.getString(R.string.manager_app_uninstall)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, BUTTON_TEXT_SIZE)
            gravity = Gravity.CENTER
            setPadding(BUTTON_HORIZONTAL_PADDING, BUTTON_VERTICAL_PADDING, BUTTON_HORIZONTAL_PADDING, BUTTON_VERTICAL_PADDING)
            background = GradientDrawable().apply {
                cornerRadius = BUTTON_CORNER_RADIUS
                setColor(resources.getColor(R.color.tk_nb_theme_red))
            }
            setOnClickListener { showUninstallConfirmation(app) }
        })
    }

    private fun createDivider(): View = View(context).apply {
        setBackgroundColor(Color.parseColor(DIVIDER_COLOR))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, DIVIDER_HEIGHT
        )
    }

    private fun createText(value: CharSequence, size: Float): TextView = TextView(context).apply {
        text = value
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showUninstallConfirmation(app: InstalledApp) {
        val dialog = Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
        }
        val card = CardView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
            setTitle(resources.getString(R.string.manager_app_uninstall_title))
            addView(createText(
                resources.getString(R.string.manager_app_uninstall_message, app.label),
                BODY_TEXT_SIZE
            ))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = DIALOG_BUTTONS_TOP_MARGIN }

                addView(createDialogButton(R.string.cancel).also { button ->
                    button.setOnClickListener { dialog.dismiss() }
                })
                addView(createDialogButton(R.string.certain, isDestructive = true).also { button ->
                    button.setOnClickListener {
                        dialog.dismiss()
                        openSystemUninstaller(app)
                    }
                }, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = DIALOG_BUTTON_SPACING })
            })
        }
        dialog.setContentView(card)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        dialog.window?.setLayout(
            minOf(resources.displayMetrics.widthPixels - PAGE_PADDING * 2, DIALOG_MAX_WIDTH),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun createDialogButton(textResId: Int, isDestructive: Boolean = false): TextView = TextView(context).apply {
        text = resources.getString(textResId)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, BUTTON_TEXT_SIZE)
        gravity = Gravity.CENTER
        setPadding(BUTTON_HORIZONTAL_PADDING, BUTTON_VERTICAL_PADDING, BUTTON_HORIZONTAL_PADDING, BUTTON_VERTICAL_PADDING)
        background = GradientDrawable().apply {
            cornerRadius = BUTTON_CORNER_RADIUS
            setColor(if (isDestructive) resources.getColor(R.color.tk_nb_theme_red) else Color.parseColor(CANCEL_BUTTON_COLOR))
        }
    }

    private fun openSystemUninstaller(app: InstalledApp) {
        try {
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)))
        } catch (e: ActivityNotFoundException) {
            LogUtils.e(TAG, "uninstaller not found for " + app.packageName + ": " + e.message)
            Toast.makeText(context, R.string.manager_app_uninstall_failed, Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            LogUtils.e(TAG, "cannot open uninstaller for " + app.packageName + ": " + e.message)
            Toast.makeText(context, R.string.manager_app_uninstall_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private data class InstalledApp(val packageName: String, val label: String, val icon: Drawable)

    companion object {
        private const val TAG = "AppManageView"
        private const val PAGE_PADDING = 32
        private const val APP_ROW_MIN_HEIGHT = 112
        private const val APP_ICON_SIZE = 64
        private const val ROW_VERTICAL_PADDING = 16
        private const val DETAILS_MARGIN = 24
        private const val PACKAGE_TOP_MARGIN = 8
        private const val APP_NAME_TEXT_SIZE = 30f
        private const val PACKAGE_TEXT_SIZE = 20f
        private const val BODY_TEXT_SIZE = 26f
        private const val BUTTON_TEXT_SIZE = 26f
        private const val BUTTON_HORIZONTAL_PADDING = 24
        private const val BUTTON_VERTICAL_PADDING = 16
        private const val BUTTON_CORNER_RADIUS = 18f
        private const val DIALOG_BUTTONS_TOP_MARGIN = 24
        private const val DIALOG_BUTTON_SPACING = 16
        private const val DIALOG_MAX_WIDTH = 800
        private const val DIVIDER_HEIGHT = 1
        private const val DIVIDER_COLOR = "#33FFFFFF"
        private const val SECONDARY_TEXT_COLOR = "#B3FFFFFF"
        private const val CANCEL_BUTTON_COLOR = "#4DFFFFFF"
    }
}
