package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/** 后排吹风（1 格）：开关状态高亮 */
class RearBlowerComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, R.drawable.tk_nb_icon_back_wind, state, "rear_blower", gap = gap) {
            callbackProvider()?.onRearBlowerClick()
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        // 开关类高亮：enabled=false 置灰+普通卡片；打开态蓝色卡片背景，关闭态普通卡片背景
        BarCells.renderSwitchCard(icon, context, state.rearBlower, state.enabled)
    }
}
