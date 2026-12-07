package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/**
 * 风向（1 格，开关类）：图标随原始码切换（映射对照旧条 setWindModeNormal），
 * 开态（已知非 OFF 码 36865~36869）蓝色卡片背景，OFF(36864) 恢复普通卡片背景；
 * OFF/未知码保持上次有效图。
 */
class WindModeComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView
    private var currentRes: Int = R.drawable.tk_nb_icon_wind_face

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, currentRes, state, "wind_mode", gap = gap) {
            callbackProvider()?.onWindModeClick()
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        val mapped = WIND_MODE_ICONS[state.windMode]
        if (mapped != null) {
            currentRes = mapped
            icon.setImageResource(BarCells.barIcon(mapped))
        }
        // 开关态背景：OFF/未知码视为关（普通卡片）；已知非 OFF 码视为开（蓝色卡片）；
        // enabled=false 置灰+普通卡片（禁用态统一走 renderSwitchCard）
        val active = mapped != null && state.windMode != WIND_MODE_OFF
        BarCells.renderSwitchCard(icon, context, active, state.enabled)
    }

    companion object {
        /** 风向 OFF 原始码：36864 */
        private const val WIND_MODE_OFF = 36864

        private val WIND_MODE_ICONS = mapOf(
            36865 to R.drawable.tk_nb_icon_wind_face,
            36866 to R.drawable.tk_nb_icon_wind_face_foot,
            36867 to R.drawable.tk_nb_icon_wind_foot,
            36868 to R.drawable.tk_nb_icon_wind_face_window,
            36869 to R.drawable.tk_nb_icon_front_defog
        )
    }
}
