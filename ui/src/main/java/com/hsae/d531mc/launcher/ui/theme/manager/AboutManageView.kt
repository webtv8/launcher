package com.hsae.d531mc.launcher.ui.theme.manager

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
import com.hsae.d531mc.launcher.ui.theme.utils.LauncherUpdateChecker
import com.hsae.d531mc.launcher.ui.theme.utils.LauncherVersion
import com.hsae.d531mc.launcher.ui.theme.view.CardView
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** 车机管家-关于页；手动检测最新正式版本，不下载或安装 APK。 */
class AboutManageView(context: Context) : FrameLayout(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val currentVersion = readInstalledVersion()
    private var executor: ExecutorService? = null
    private var updateTask: Future<*>? = null
    private var activeCheck: LauncherUpdateChecker? = null
    private var requestGeneration = 0
    private val checkButton = Button(context).apply {
        setText(R.string.manager_about_check_updates)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, TITLE_TEXT_SIZE)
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
        setOnClickListener { checkForUpdates() }
    }

    init {
        val card = CardView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
            addView(createText(resources.getString(R.string.manager_about_name), TITLE_TEXT_SIZE).apply {
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(createText(resources.getString(R.string.manager_about_description)).apply {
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
        }
        addView(ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            addView(card)
        })
    }

    private fun createText(value: String, size: Float = BODY_TEXT_SIZE): TextView =
        TextView(context).apply {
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

    private fun checkForUpdates() {
        if (activeCheck != null) return
        val installed = currentVersion
        if (installed == null) {
            showCheckFailure()
            return
        }
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            if (error == null) {
                LogUtils.d(TAG, "检查更新请求：url=$url")
            } else {
                LogUtils.e(TAG, "检查更新请求失败：url=$url，error=${error.stackTraceToString()}")
            }
        })
        activeCheck = checker
        val generation = ++requestGeneration
        checkButton.setText(R.string.manager_about_checking)
        checkButton.isEnabled = false
        checkButton.alpha = 0.55f
        val worker = executor ?: Executors.newSingleThreadExecutor().also { executor = it }
        updateTask = worker.submit {
            val latest = try {
                checker.checkLatest()
            } catch (e: Exception) {
                if (!Thread.currentThread().isInterrupted) {
                    LogUtils.e(TAG, "checkForUpdates failed: ${e.message}")
                }
                null
            }
            mainHandler.post {
                // 页面已销毁或新请求已开始时，忽略旧回调。
                if (generation != requestGeneration || activeCheck !== checker) return@post
                activeCheck = null
                updateTask = null
                checkButton.isEnabled = true
                checkButton.alpha = 1f
                when {
                    latest == null -> {
                        checkButton.setText(R.string.manager_about_check_updates)
                        showCheckFailure()
                    }
                    latest > installed -> checkButton.text = resources.getString(
                        R.string.manager_about_update_available, latest.toString()
                    )
                    else -> checkButton.setText(R.string.manager_about_up_to_date)
                }
            }
        }
    }

    private fun showCheckFailure() {
        Toast.makeText(context, R.string.manager_about_check_failed, Toast.LENGTH_SHORT).show()
    }

    /** 宿主销毁时立即取消；也支持视图移除后重新挂载。 */
    fun release() {
        requestGeneration++
        updateTask?.cancel(true)
        updateTask = null
        activeCheck?.cancel()
        activeCheck = null
        executor?.shutdownNow()
        executor = null
        mainHandler.removeCallbacksAndMessages(null)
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
        private const val ITEM_SPACING = 24
        private const val SECONDARY_TEXT_COLOR = "#B3FFFFFF"
    }
}
