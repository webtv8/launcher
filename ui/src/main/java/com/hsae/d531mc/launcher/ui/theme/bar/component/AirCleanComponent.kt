package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/** 空气净化（1 格）：净化状态高亮 */
class AirCleanComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, R.drawable.tk_nb_icon_air_clean, state, "air_clean", gap = gap) {
            callbackProvider()?.onAirCleanClick()
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        // 开关类高亮：状态 0=关/2=开（AirCleanStatusManager 口径）；enabled=false 置灰+普通卡片；
        // 打开态绿色卡片（tk_nb_air_clean_green），关闭态普通卡片背景
        BarCells.renderSwitchCard(icon, context, state.airClean != 0, state.enabled, R.color.tk_nb_air_clean_green)
    }
}
