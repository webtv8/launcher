package com.hsae.d531mc.launcher.ui.theme.manager

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.utils.ApkInstaller
import com.hsae.d531mc.launcher.ui.theme.utils.LauncherUpdateChecker
import com.hsae.d531mc.launcher.ui.theme.utils.LauncherVersion
import com.hsae.d531mc.launcher.ui.theme.utils.ReleaseInfo
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** 车机管家-关于页：手动检查最新版本并通过应用内下载安装；展示仓库地址与车型专用说明。 */
class AboutManageView(context: Context) : FrameLayout(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val currentVersion = readInstalledVersion()
    private var executor: ExecutorService? = null
    private var updateTask: Future<*>? = null
    private var installTask: Future<*>? = null
    private var activeCheck: LauncherUpdateChecker? = null
    private var activeInstall: ApkInstaller? = null
    private var requestGeneration = 0
    private var latestRelease: ReleaseInfo? = null

    private val checkButton = createButton(R.string.manager_about_check_updates) { checkForUpdates() }
    private val downloadButton = createButton(R.string.manager_about_download_install) {
        latestRelease?.let { showDownloadConfirm(it) }
            ?: Toast.makeText(context, R.string.manager_about_check_first, Toast.LENGTH_SHORT).show()
    }

    init {
        downloadButton.isEnabled = false
        downloadButton.alpha = 0.55f
        val card = CardView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
            addView(createText(resources.getString(R.string.manager_about_name), TITLE_TEXT_SIZE).apply {
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(createText(resources.getString(R.string.manager_about_description)).apply { addTopSpacing() })
            addView(createText(resources.getString(R.string.manager_about_vehicle_note)).apply {
                setTextColor(Color.parseColor(HIGHLIGHT_COLOR))
                setTypeface(typeface, Typeface.BOLD)
                addTopSpacing()
            })
            addView(createText(resources.getString(R.string.manager_about_repository)).apply {
                setTextColor(Color.parseColor(SECONDARY_TEXT_COLOR))
                addTopSpacing()
            })
            addView(createText(resources.getString(R.string.manager_about_repository_url)).apply {
                setTextColor(resources.getColor(R.color.tk_nb_theme_blue))
                setTextIsSelectable(true)
            })
            addView(createText(resources.getString(
                R.string.manager_about_version,
                currentVersion?.toString() ?: resources.getString(R.string.manager_about_version_unknown)
            )).apply { addTopSpacing() })
            addView(checkButton)
            addView(downloadButton)
        }
        addView(ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            addView(card)
        })
    }

    private fun createButton(labelRes: Int, onClick: () -> Unit): Button = Button(context).apply {
        setText(labelRes)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, BUTTON_TEXT_SIZE)
        isAllCaps = false
        gravity = Gravity.CENTER
        setPadding(24, 16, 24, 16)
        background = GradientDrawable().apply {
            cornerRadius = 18f
            setColor(resources.getColor(R.color.tk_nb_theme_blue))
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = ITEM_SPACING }
        setOnClickListener { onClick() }
    }

    private fun createText(value: String, size: Float = BODY_TEXT_SIZE): TextView = TextView(context).apply {
        text = value
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun View.addTopSpacing() {
        (layoutParams as LinearLayout.LayoutParams).topMargin = ITEM_SPACING
    }

    private fun readInstalledVersion(): LauncherVersion? = try {
        LauncherVersion.parse(context.packageManager.getPackageInfo(context.packageName, 0).versionName)
    } catch (e: Exception) {
        LogUtils.e(TAG, "readInstalledVersion failed: ${e.message}")
        null
    }

    private fun worker(): ExecutorService =
        executor ?: Executors.newSingleThreadExecutor().also { executor = it }

    private fun checkForUpdates() {
        if (activeCheck != null) return
        val installed = currentVersion
        if (installed == null) {
            showCheckFailure()
            return
        }
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            if (error == null) LogUtils.d(TAG, "检查更新请求：url=$url")
            else LogUtils.e(TAG, "检查更新请求失败：url=$url，error=${error.message}")
        })
        activeCheck = checker
        val generation = ++requestGeneration
        checkButton.setText(R.string.manager_about_checking)
        checkButton.isEnabled = false
        checkButton.alpha = 0.55f
        updateTask = worker().submit {
            val result = try {
                checker.checkLatest()
            } catch (e: Exception) {
                if (!Thread.currentThread().isInterrupted) LogUtils.e(TAG, "checkForUpdates failed: ${e.message}")
                null
            }
            mainHandler.post {
                if (generation != requestGeneration || activeCheck !== checker) return@post
                activeCheck = null
                updateTask = null
                checkButton.isEnabled = true
                checkButton.alpha = 1f
                checkButton.setText(R.string.manager_about_check_updates)
                if (result == null) {
                    showCheckFailure()
                    return@post
                }
                latestRelease = result
                downloadButton.isEnabled = true
                downloadButton.alpha = 1f
                val message = if (result.version > installed) {
                    resources.getString(R.string.manager_about_update_available, result.versionText)
                } else {
                    resources.getString(R.string.manager_about_up_to_date_detail, result.versionText)
                }
                AlertDialog.Builder(context)
                    .setTitle(R.string.manager_about_check_result_title)
                    .setMessage(message)
                    .setPositiveButton(R.string.manager_about_download_install, { _, _ -> showDownloadConfirm(result) })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun showDownloadConfirm(release: ReleaseInfo) {
        if (activeInstall != null) {
            Toast.makeText(context, R.string.manager_about_installing, Toast.LENGTH_SHORT).show()
            return
        }
        val vehicleNote = resources.getString(R.string.manager_about_vehicle_note)
        AlertDialog.Builder(context)
            .setTitle(R.string.manager_about_download_title)
            .setMessage(resources.getString(R.string.manager_about_download_message, release.versionText, vehicleNote))
            .setPositiveButton(R.string.manager_about_download_install, { _, _ -> startDownload(release) })
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    @Volatile private var progressDialog: AlertDialog? = null

    private fun startDownload(release: ReleaseInfo) {
        val installer = ApkInstaller(context)
        activeInstall = installer
        val fileName = "kt3-launcher-${release.versionText}.apk"
        mainHandler.post {
            progressDialog = AlertDialog.Builder(context)
                .setTitle(R.string.manager_about_downloading)
                .setMessage(R.string.manager_about_download_hint)
                .setCancelable(false)
                .show()
        }
        installTask = worker().submit {
            installer.downloadAndInstall(
                url = release.assetUrl,
                fileName = fileName,
                onProgress = { percent ->
                    mainHandler.post {
                        progressDialog?.setMessage(
                            resources.getString(R.string.manager_about_download_progress, percent)
                        )
                    }
                },
                onDone = { result ->
                    mainHandler.post {
                        progressDialog?.dismiss()
                        progressDialog = null
                        activeInstall = null
                        installTask = null
                        when (result) {
                            is ApkInstaller.Result.Success ->
                                Toast.makeText(context, R.string.manager_about_install_done, Toast.LENGTH_LONG).show()
                            is ApkInstaller.Result.Failed ->
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.manager_about_download_failed, result.message),
                                    Toast.LENGTH_LONG
                                ).show()
                        }
                    }
                }
            )
        }
    }

    private fun showCheckFailure() {
        Toast.makeText(context, R.string.manager_about_check_failed, Toast.LENGTH_SHORT).show()
    }

    /** 宿主销毁时立即取消所有任务。 */
    fun release() {
        requestGeneration++
        updateTask?.cancel(true)
        installTask?.cancel(true)
        updateTask = null
        installTask = null
        activeCheck?.cancel()
        activeInstall?.cancel()
        activeCheck = null
        activeInstall = null
        executor?.shutdownNow()
        executor = null
        mainHandler.removeCallbacksAndMessages(null)
        progressDialog?.dismiss()
        progressDialog = null
        if (!checkButton.isEnabled) {
            checkButton.setText(R.string.manager_about_check_updates)
            checkButton.isEnabled = true
            checkButton.alpha = 1f
        }
    }

    override fun onDetachedFromWindow() {
        release()
        super.onDetachedFromWindow()
    }

    companion object {
        private const val TAG = "AboutManageView"
        private const val TITLE_TEXT_SIZE = 32f
        private const val BODY_TEXT_SIZE = 24f
        private const val BUTTON_TEXT_SIZE = 26f
        private const val ITEM_SPACING = 24
        private const val SECONDARY_TEXT_COLOR = "#B3FFFFFF"
        private const val HIGHLIGHT_COLOR = "#FFD54F"
    }
}
