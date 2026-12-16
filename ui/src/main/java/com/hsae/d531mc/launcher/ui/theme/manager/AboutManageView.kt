package com.hsae.d531mc.launcher.ui.theme.manager

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.utils.LauncherVersion
import com.hsae.d531mc.launcher.ui.theme.view.CardView

/**
 * 车机管家-关于页：展示名称、说明、车型专用提示与当前版本。
 * 车机仅支持 Android 4.4（API19），本页不做联网检查更新/下载/外部链接。
 */
class AboutManageView(context: Context) : FrameLayout(context) {
    private val currentVersion = readInstalledVersion()

    init {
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
            addView(createText(resources.getString(
                R.string.manager_about_version,
                currentVersion?.toString() ?: resources.getString(R.string.manager_about_version_unknown)
            )).apply { addTopSpacing() })
        }
        addView(ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            addView(card)
        })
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

    /** 保留接口兼容宿主清理流程；本页无异步任务。 */
    fun release() {}

    companion object {
        private const val TAG = "AboutManageView"
        private const val TITLE_TEXT_SIZE = 32f
        private const val BODY_TEXT_SIZE = 24f
        private const val ITEM_SPACING = 24
        private const val HIGHLIGHT_COLOR = "#FFD54F"
    }
}
