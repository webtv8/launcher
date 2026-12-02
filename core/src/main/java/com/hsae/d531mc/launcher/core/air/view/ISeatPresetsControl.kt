package com.hsae.d531mc.launcher.core.air.view
interface ISeatPresetsControl {
    fun setFrontSeatState(z: Boolean, i: Int, i2: Int, z2: Boolean)

    fun setRearSeatState(z: Boolean, i: Int, i2: Int, i3: Int, z2: Boolean)

    companion object {
        const val DRAWABLE_SEAT_INDEX_HEAT_LEVEL_1 = 5
        const val DRAWABLE_SEAT_INDEX_HEAT_LEVEL_2 = 6
        const val DRAWABLE_SEAT_INDEX_HEAT_LEVEL_3 = 7
        const val DRAWABLE_SEAT_INDEX_INVALID = -1
        const val DRAWABLE_SEAT_INDEX_OFF_0 = 0
        const val DRAWABLE_SEAT_INDEX_VENT_LEVEL_1 = 1
        const val DRAWABLE_SEAT_INDEX_VENT_LEVEL_2 = 2
        const val DRAWABLE_SEAT_INDEX_VENT_LEVEL_3 = 3
        const val POSITION_100_ANGLE_WALK_IN = 4
        const val POSITION_40_ANGLE_SLEEPING = 0
        const val POSITION_50_ANGLE_LEISURE = 1
        const val POSITION_70_ANGLE_S = 2
        const val POSITION_80_ANGLE_S = 3
        const val SEAT_BACKREST_ANGLE_100_WALK_IN = 100
        const val SEAT_BACKREST_ANGLE_40_SLEEPING = 40
        const val SEAT_BACKREST_ANGLE_50_LEISURE = 50
        const val SEAT_BACKREST_ANGLE_60_LEISURE = 60
        const val SEAT_BACKREST_ANGLE_70_S = 70
        const val SEAT_BACKREST_ANGLE_80_S = 80
    }
}
