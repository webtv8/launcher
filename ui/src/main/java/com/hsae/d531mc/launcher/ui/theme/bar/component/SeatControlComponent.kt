package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback
import kotlin.math.roundToInt

/** 座椅控制（2 格）：第一行驾驶位开关，第二行按主驾、副驾、左后、右后排列档位，组距 12dp。 */
class SeatControlComponent(
    private val context: Context,
    private val gap: Int,
    private val gapInner: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var ventIcon: ImageView
    private lateinit var heatIcon: ImageView
    private val driverDots = mutableListOf<View>()
    private val frontPassengerDots = mutableListOf<View>()
    private val rearLeftDots = mutableListOf<View>()
    private val rearRightDots = mutableListOf<View>()
    private val dotVentOn = createDot(context.resources.getColor(R.color.tk_nb_theme_blue))
    private val dotHeatOn = createDot(context.resources.getColor(R.color.tk_nb_theme_red))
    private val dotOff = createDot(Color.parseColor(DOT_OFF_COLOR))

    override fun bind(container: LinearLayout) {
        val group = BarCells.createGroup2(context)
        val controls = BarCells.createRow(context, BarCells.CELL_SIZE).apply {
            ventIcon = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_seat_wind, BarCells.CELL_SIZE,
                startMargin = gap, square = true, card = false, state = state, name = "seat_vent"
            ) {
                if (state.seatVentAvailable) callbackProvider()?.onSeatVentClick()
            }
            ventIcon.setOnLongClickListener {
                LogUtils.i(TAG, "seat_vent long clicked, ignOn=${state.ignOn}, available=${state.seatVentAvailable}")
                if (state.enabled && state.seatVentAvailable) callbackProvider()?.onSeatVentLongClick()
                else LogUtils.w(TAG, "seat_vent long click ignored: ign off or ventilation unavailable")
                true
            }
            addView(ventIcon)
            heatIcon = BarCells.createRowIcon(
                context, R.drawable.tk_nb_icon_seat_heat, BarCells.CELL_SIZE,
                startMargin = gapInner, square = true, card = false, state = state, name = "seat_heat"
            ) {
                if (state.seatHeatAvailable) callbackProvider()?.onSeatHeatClick()
            }
            addView(heatIcon)
        }
        group.addView(controls)
        val seatGroupGap = (SEAT_GROUP_GAP_DP * context.resources.displayMetrics.density).roundToInt()
        group.addView(BarCells.createRow(context).apply {
            addSeatGroup(this, driverDots, 0)
            addSeatGroup(this, frontPassengerDots, seatGroupGap)
            addSeatGroup(this, rearLeftDots, seatGroupGap)
            addSeatGroup(this, rearRightDots, seatGroupGap)
        })
        container.addView(group)
    }

    private fun addSeatGroup(row: LinearLayout, dots: MutableList<View>, gap: Int) {
        row.addView(BarCells.createRow(context).apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = gap
            repeat(DOTS) { i ->
                addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(DOT_WIDTH, DOT_HEIGHT).apply {
                        if (i > 0) marginStart = DOTS_GAP
                    }
                    background = dotOff
                    dots.add(this)
                })
            }
        })
    }

    private fun createDot(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = CORNER_RADIUS
        setColor(color)
    }

    override fun render(state: BarState) {
        val ventEnabled = state.enabled && state.seatVentAvailable
        val heatEnabled = state.enabled && state.seatHeatAvailable
        ventIcon.isEnabled = ventEnabled
        heatIcon.isEnabled = heatEnabled
        BarCells.renderSwitchCard(ventIcon, context, state.seatVentOn, ventEnabled)
        BarCells.renderSwitchCard(
            heatIcon, context, state.seatHeatOn, heatEnabled, R.color.tk_nb_theme_red
        )
        renderSeatDots(
            driverDots,
            state.driverSeatOption,
            state.driverSeatStatus,
            state.enabled && state.seatControlSupported
        )
        renderSeatDots(
            frontPassengerDots,
            state.frontPassengerSeatOption,
            state.frontPassengerSeatStatus,
            state.enabled
        )
        renderSeatDots(rearLeftDots, state.rearLeftSeatOption, state.rearLeftSeatStatus, state.enabled)
        renderSeatDots(rearRightDots, state.rearRightSeatOption, state.rearRightSeatStatus, state.enabled)
    }

    private fun renderSeatDots(dots: List<View>, option: Int, status: Int, enabled: Boolean) {
        val hasVent = option == IAirConditionPresenter.OPTION_ONLY_VENT_2STEP ||
            option == IAirConditionPresenter.OPTION_ONLY_VENT_3STEP ||
            option == IAirConditionPresenter.OPTION_HEAT_VENT_2STEP ||
            option == IAirConditionPresenter.OPTION_HEAT_VENT_3STEP
        val hasHeat = option == IAirConditionPresenter.OPTION_ONLY_HEAT_2STEP ||
            option == IAirConditionPresenter.OPTION_ONLY_HEAT_3STEP ||
            option == IAirConditionPresenter.OPTION_HEAT_VENT_2STEP ||
            option == IAirConditionPresenter.OPTION_HEAT_VENT_3STEP
        val ventOn = enabled && hasVent && status in
            IAirConditionPresenter.STATUS_VENT_LEVEL_1..IAirConditionPresenter.STATUS_VENT_LEVEL_3
        val heatOn = enabled && hasHeat && status in
            IAirConditionPresenter.STATUS_HEAT_LEVEL_1..IAirConditionPresenter.STATUS_HEAT_LEVEL_3
        val lit = when {
            ventOn -> status - IAirConditionPresenter.STATUS_VENT_LEVEL_1 + 1
            heatOn -> status - IAirConditionPresenter.STATUS_HEAT_LEVEL_1 + 1
            else -> 0
        }
        val dotOn = if (heatOn) dotHeatOn else dotVentOn
        dots.forEachIndexed { i, dot -> dot.background = if (i < lit) dotOn else dotOff }
    }

    companion object {
        private const val TAG = "SeatControlComponent"
        private const val DOTS = 3
        private const val DOT_WIDTH = 6
        private const val DOT_HEIGHT = 12
        private const val CORNER_RADIUS = 3f
        private const val DOTS_GAP = 3
        private const val SEAT_GROUP_GAP_DP = 12
        private const val DOT_OFF_COLOR = "#38FFFFFF"
    }
}
