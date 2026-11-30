package com.hsae.d531mc.airconditioner.constant

object Constant {
    const val ONE_MARK_CLOSE: Byte = 1
    const val ONE_MARK_OPEN: Byte = 1
    const val TP_DRIVER_STATUS = "user.tp.start"
    const val ZERO_MARK_CLOSE: Byte = 0
    const val ZERO_MARK_OPEN: Byte = 0

    object AirClean {
        const val STATUS_DISABLE = -1
        const val STATUS_GRAY = 0
        const val STATUS_GREEN = 2
        const val STATUS_YELLOW = 1
        const val YELLOW_CHANGE_TO_GREEG_DELAY = 180000L
    }

    object AirCondition {
        const val CONTROL_DELAY_TIME = 400L
        const val HIGH_TEMPERATURE_VALUE = 254
        const val LOW_TEMPERATURE_VALUE = 1
        const val MAX_TEMPERATURE_C = 27.0
        const val MAX_TEMPERATURE_PROGRESS_VALUE = 22
        const val MIN_TEMPERATURE_C = 17.0
    }

    object AirRecycle {
        const val MODE_DISABLE = 0
        const val MODE_EXTERNAL = 2
        const val MODE_INTERNAL = 1
    }

    object Blower {
        const val MODE_FACE = 1
        const val MODE_FACE_AND_FOOT = 3
        const val MODE_FOOT = 2
        const val MODE_FOOT_AND_DEFROST = 4
        const val SWITCH_MODE = -1
        const val WIND_SPEED_LEVEL_MAX = 8
    }

    object Car {
        const val IGN_OFF = 1
        const val IGN_ON = 2
    }

    object DebugTest {
        const val AUDIO_AVC_TEST = -1
        const val AUDIO_BLE_TEST = false
        const val AVC_TEST = false
        const val BLOWER_CONFIG_OPTION = "user.seat.heat.option.blower"
        const val BLOWER_MODE_TEST = false
        const val FRONT_PASSENGER_APSU_OPTION = "user.ast.seat.one.mode.status"
        const val HEAT_OPTION_DEFAULT = "0"
        const val HEAT_OPTION_DRIVER = "user.seat.heat.option.drv"
        const val HEAT_OPTION_FRONT_PASSENGER = "user.seat.heat.option.ast"
        const val NU_CAR_TEST = false
        const val READ_PROPERTIES_INVALID = "-2"
        const val REAR_LEFT_PASSENGER_RLPSU_OPTION = "user.left.seat.one.mode.status"
        const val REAR_RIGHT_PASSENGER_RRPSU_OPTION = "user.right.seat.one.mode.status"
        const val ROUND_BUTTON_GONE = true
        const val SEAT_CONTROL_ENABLE_CALLBACK = true
        const val SEAT_CONTROL_PULSE_DELAY_OFF = true
        const val SEAT_CONTROL_SWITCHING_PAGE = true
        const val SEAT_PRESET_OPTION_DEFAULT = "0"
        const val SHOW_AIR_PURIFICATION = false
        const val SHOW_AIR_SEAT_HEAT_AND_VENT = false
        const val SHOW_AIR_SEAT_RESET_KEY = false
        const val SHOW_AIR_VIEW_TEST = false
        const val SHOW_FULL_RELEASE_VIEW = true
    }

    object Diagnosis {
        const val AIR_CONDITION_DIAGNOSIS = 1
        const val SEAT_DIAGNOSIS = 2
    }

    object Intent {
        object Action {
            const val AIR_CONDITION_SERVICE = "com.hsae.auto.AIR_SERVICE"
            const val SVM_STATUS = "com.hsae.auto.showSvm"
            const val TOUCH_PAD_ENABLE = "com.hsae.auto.ACTION_TOUCH_PAD_ENABLE"
            const val VR_DIALOG_STATUS = "hsae.intent.action.VR_DIALOG_STATUS"
            const val WEATHER_BROADCAST = "com.hkmc.intent.action.weather_update"
        }

        object Key {
            const val BOOLEAN_SHOW_SVM = "showSvm"
            const val BOOLEAN_VR_DIALOG_SHOWING = "vr_dialog_status"
            const val WEATHER_OF_CITY = "com.hkmc.extras.weather.city_name"
            const val WEATHER_OF_PM_NUM = "com.hkmc.extras.weather.air_quality"
        }
    }

    object SP {
        const val NAME = "air_condition"
        const val NAME_OPTION = "air_condition_option"

        object Key {
            const val BOOLEAN_AIR_CLEAN_SYSTEM_OPEN = "boolean_air_clean_system_open"
            const val BOOLEAN_AIR_CONDITION_OPEN = "boolean_air_condition_open"
            const val BOOLEAN_AIR_INTERNAL_RECYCLE_OPEN = "boolean_air_internal_recycle_open"
            const val BOOLEAN_SHOW_AIR_QUALITY_WARNING = "boolean_prohibit_air_quality_warning"
            const val FLOAT_AIR_CONDITION_TEMPERATURE_C = "float_air_condition_temperature_c"
            const val INT_DRIVER_SEAT_HEAT_LEVEL = "int_driver_seat_heat_level"
            const val INT_FRONT_PASSENGER_SEAT_HEAT_LEVEL = "int_front_passenger_seat_heat_level"
            const val INT_PM_VALUE_OF_CITY = "int_pm_value_of_city"
            const val INT_WIND_MODE = "int_wind_mode"
            const val INT_WIND_SPEED_LEVEL = "int_wind_speed_level"
            const val KEY_AIR_DRIVER_SEAT_OPTION = "driver_seat"
            const val KEY_AIR_FRONT_PASSENGER_PRESET_OPTION = "f_passenger_preset"
            const val KEY_AIR_FRONT_PASSENGER_SEAT_OPTION = "f_passenger_seat"
            const val KEY_AIR_LEVEL = "air_level"
            const val KEY_AIR_MULTIVENT_TYPE = "air_multivent_type"
            const val KEY_AIR_REAR_BLOWER_OPTION = "rear_blower"
            const val KEY_AIR_RLEFT_PASSENGER_PRESET_OPTION = "rl_passenger_preset"
            const val KEY_AIR_RLEFT_PASSENGER_SEAT_OPTION = "rl_passenger_seat"
            const val KEY_AIR_RRIGHT_PASSENGER_PRESET_OPTION = "rr_passenger_preset"
            const val KEY_AIR_RRIGHT_PASSENGER_SEAT_OPTION = "rr_passenger_seat"
            const val KEY_AIR_TEMPERATURE = "air_temperature"
            const val KEY_AIR_WIND_MODE = "air_wind_mode"
            const val STRING_CITY = "string_city"
        }
    }

    object SeatHeat {
        const val NOT_SUPPORT_SEAT_HEAT = 0
        const val PROPERTY_KEY_DRIVER_SEAT = "user.seat.heat.option.drv"
        const val PROPERTY_KEY_FRONT_PASSENGER_SEAT = "user.seat.heat.option.ast"
        const val SUPPORT_SEAT_HEAT = 2
    }
}
