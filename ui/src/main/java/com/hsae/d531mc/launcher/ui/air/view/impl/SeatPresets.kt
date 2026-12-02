package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.air.view.ISeatPresetsControl
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.hsae.d531mc.launcher.ui.R
class SeatPresets : FrameLayout, ISeatPresetsControl {
    private val DRAWABLE_HUMAN_MODEL_ANGLE_100_WALK_IN: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_LEFT: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_RIGHT: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_LEFT: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_RIGHT: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_70_S: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_80_DRIVER: Int
    private val DRAWABLE_HUMAN_MODEL_ANGLE_80_S: Int
    private val INDEX_DRIVER_SEAT: Int
    private val INDEX_FRONT_PASSENGER_SEAT: Int
    private val INDEX_R_L_PASSENGER_SEAT: Int
    private val INDEX_R_R_PASSENGER_SEAT: Int
    private var mArryAngleLast: IntArray? = null
    private val mArryBackrestBg: IntArray
    private val mArryCushion: IntArray
    private val mArryCushionFrontBg: IntArray
    private val mArryCushionRearBg: IntArray
    private var mContext: Context? = null
    private var mivBackrest: ImageView? = null
    private var mivBaffle: ImageView? = null
    private var mivCushion: ImageView? = null
    private var mivHumanModel: ImageView? = null

    constructor(context: Context) : super(context) {
        mArryCushion = intArrayOf(R.drawable.seat_preset_cushion_f_heat_vent_level, R.drawable.seat_preset_cushion_r_heat_vent_level)
        mArryBackrestBg = intArrayOf(R.drawable.seat_preset_backrest_n, R.drawable.seat_preset_backrest_p)
        mArryCushionFrontBg = intArrayOf(R.drawable.seat_preset_cushion_front_n, R.drawable.seat_preset_cushion_front_p)
        mArryCushionRearBg = intArrayOf(R.drawable.seat_preset_cushion_rear_n, R.drawable.seat_preset_cushion_rear_p)
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_LEFT = 0
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_RIGHT = 1
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_LEFT = 2
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_RIGHT = 3
        DRAWABLE_HUMAN_MODEL_ANGLE_70_S = 4
        DRAWABLE_HUMAN_MODEL_ANGLE_80_S = 5
        DRAWABLE_HUMAN_MODEL_ANGLE_80_DRIVER = 6
        DRAWABLE_HUMAN_MODEL_ANGLE_100_WALK_IN = 7
        mArryAngleLast = intArrayOf(-1, -1, -1, -1)
        INDEX_DRIVER_SEAT = 0
        INDEX_FRONT_PASSENGER_SEAT = 1
        INDEX_R_L_PASSENGER_SEAT = 2
        INDEX_R_R_PASSENGER_SEAT = 3
        initView(context, null, -1)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        mArryCushion = intArrayOf(R.drawable.seat_preset_cushion_f_heat_vent_level, R.drawable.seat_preset_cushion_r_heat_vent_level)
        mArryBackrestBg = intArrayOf(R.drawable.seat_preset_backrest_n, R.drawable.seat_preset_backrest_p)
        mArryCushionFrontBg = intArrayOf(R.drawable.seat_preset_cushion_front_n, R.drawable.seat_preset_cushion_front_p)
        mArryCushionRearBg = intArrayOf(R.drawable.seat_preset_cushion_rear_n, R.drawable.seat_preset_cushion_rear_p)
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_LEFT = 0
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_RIGHT = 1
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_LEFT = 2
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_RIGHT = 3
        DRAWABLE_HUMAN_MODEL_ANGLE_70_S = 4
        DRAWABLE_HUMAN_MODEL_ANGLE_80_S = 5
        DRAWABLE_HUMAN_MODEL_ANGLE_80_DRIVER = 6
        DRAWABLE_HUMAN_MODEL_ANGLE_100_WALK_IN = 7
        mArryAngleLast = intArrayOf(-1, -1, -1, -1)
        INDEX_DRIVER_SEAT = 0
        INDEX_FRONT_PASSENGER_SEAT = 1
        INDEX_R_L_PASSENGER_SEAT = 2
        INDEX_R_R_PASSENGER_SEAT = 3
        initView(context, attrs, -1)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle) {
        mArryCushion = intArrayOf(R.drawable.seat_preset_cushion_f_heat_vent_level, R.drawable.seat_preset_cushion_r_heat_vent_level)
        mArryBackrestBg = intArrayOf(R.drawable.seat_preset_backrest_n, R.drawable.seat_preset_backrest_p)
        mArryCushionFrontBg = intArrayOf(R.drawable.seat_preset_cushion_front_n, R.drawable.seat_preset_cushion_front_p)
        mArryCushionRearBg = intArrayOf(R.drawable.seat_preset_cushion_rear_n, R.drawable.seat_preset_cushion_rear_p)
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_LEFT = 0
        DRAWABLE_HUMAN_MODEL_ANGLE_40_SLEEPING_RIGHT = 1
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_LEFT = 2
        DRAWABLE_HUMAN_MODEL_ANGLE_50_LEISURE_RIGHT = 3
        DRAWABLE_HUMAN_MODEL_ANGLE_70_S = 4
        DRAWABLE_HUMAN_MODEL_ANGLE_80_S = 5
        DRAWABLE_HUMAN_MODEL_ANGLE_80_DRIVER = 6
        DRAWABLE_HUMAN_MODEL_ANGLE_100_WALK_IN = 7
        mArryAngleLast = intArrayOf(-1, -1, -1, -1)
        INDEX_DRIVER_SEAT = 0
        INDEX_FRONT_PASSENGER_SEAT = 1
        INDEX_R_L_PASSENGER_SEAT = 2
        INDEX_R_R_PASSENGER_SEAT = 3
        initView(context, attrs, defStyle)
    }

    private fun initView(context: Context, attrs: AttributeSet?, defStyle: Int) {
        mContext = context
        val vRoot = View.inflate(context, R.layout.seat_preset_layout, this)
        mivBackrest = vRoot.findViewById(R.id.iv_backprest) as ImageView
        mivCushion = vRoot.findViewById(R.id.iv_cushion) as ImageView
        mivBaffle = vRoot.findViewById(R.id.iv_baffle) as ImageView
        mivHumanModel = vRoot.findViewById(R.id.iv_humam_mode) as ImageView
        mivCushion!!.setImageDrawable(context.resources.getDrawable(mArryCushion[0]))
        AirUtils.setImageViewState(mivHumanModel, 5)
        AirUtils.setImageViewState(mivHumanModel, 15)
    }

    private fun setViewRotation(view: View?, iPivotX: Int, iPivotY: Int, iRotation: Int) {
        if (view!!.rotation != iRotation.toFloat()) {
            view.pivotX = iPivotX.toFloat()
            view.pivotY = iPivotY.toFloat()
            view.rotation = iRotation.toFloat()
            return
        }
        LogUtils.w(TAG, "setViewRotation(...) -> getRotation() == iRotation ：$iRotation")
    }

    private fun setSeatTranslationX(iOffset: Int) {
        if (mivBackrest == null || mivBaffle == null || mivCushion == null || mivHumanModel == null) {
            LogUtils.w(TAG, "setSeatTranslationX(...) -> mivBackrest == null || mivBaffle == null || mivCushion == null || mivHumanModel == null!")
        } else if (mivBackrest!!.translationX != iOffset.toFloat()) {
            LogUtils.w(TAG, "setSeatTranslationX(...) -> iOffset：$iOffset")
            mivBackrest!!.translationX = iOffset.toFloat()
            mivBaffle!!.translationX = iOffset.toFloat()
            mivCushion!!.translationX = iOffset.toFloat()
        }
    }

    override fun setFrontSeatState(bDrvier: Boolean, iBackrestAngle: Int, iLevel: Int, bHighlight: Boolean) {
        if (mivBackrest == null || mivBaffle == null || mivCushion == null || mivHumanModel == null) {
            LogUtils.w(TAG, "setFrontSeatState(...) -> mivBackrest == null || mivBaffle == null || mivCushion == null || mivHumanModel == null!")
            return
        }
        LogUtils.w(TAG, "setFrontSeatState(...) -> setImageDrawable(mArryCushion[0])：" + mArryCushion[0])
        mivCushion!!.setImageDrawable(mContext!!.resources.getDrawable(mArryCushion[0]))
        if (mivBackrest!!.drawable == null) {
            mivBackrest!!.setImageDrawable(resources.getDrawable(R.drawable.seat_preset_backrest_heat_vent_level))
        }
        AirUtils.setImageViewState(mivBaffle, 15)
        if (bDrvier) {
            AirUtils.setImageViewState(mivHumanModel, 6)
            AirUtils.setImageViewState(mivHumanModel, 17)
        } else if (mArryAngleLast!![1] != iBackrestAngle) {
            when (iBackrestAngle) {
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_40_SLEEPING -> mArryAngleLast!![1] = 0
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_50_LEISURE -> mArryAngleLast!![1] = 2
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_80_S -> mArryAngleLast!![1] = 5
                100 -> mArryAngleLast!![1] = 7
            }
            if (mArryAngleLast!![1] != -1 && mArryAngleLast!![1] != 7) {
                AirUtils.setImageViewState(mivHumanModel, mArryAngleLast!![1])
                AirUtils.setImageViewState(mivHumanModel, 17)
            } else {
                AirUtils.setImageViewState(mivHumanModel, 15)
            }
        }
        if (bHighlight) {
            mivBackrest!!.setBackground(resources.getDrawable(mArryBackrestBg[1]))
            mivCushion!!.setBackground(resources.getDrawable(mArryCushionFrontBg[1]))
        } else {
            mivBackrest!!.setBackground(resources.getDrawable(mArryBackrestBg[0]))
            mivCushion!!.setBackground(resources.getDrawable(mArryCushionFrontBg[0]))
        }
        if (iLevel == 0) {
            mivBackrest!!.setImageDrawable(null)
            mivCushion!!.setImageDrawable(null)
        } else if (iLevel != -1) {
            AirUtils.setImageViewState(mivBackrest, iLevel)
            AirUtils.setImageViewState(mivCushion, iLevel)
        } else {
            LogUtils.d(TAG, "setRearSeatState(...) -> iLevel == DRAWABLE_SEAT_INDEX_INVALID!")
        }
        setSeatAngle(false, !bDrvier, iBackrestAngle)
    }

    override fun setRearSeatState(bRight: Boolean, iBackrestAngle: Int, iBaffleAngle: Int, iLevel: Int, bHighlight: Boolean) {
        if (mivBackrest == null || mivBaffle == null || mivCushion == null) {
            LogUtils.w(TAG, "setRearSeatState(...) -> mivBackrest == null || mivBaffle == null || mivCushion == null!")
            return
        }
        LogUtils.w(TAG, "setRearSeatState(...) -> setImageDrawable(mArryCushion[1])：" + mArryCushion[1])
        mivCushion!!.setImageDrawable(mContext!!.resources.getDrawable(mArryCushion[1]))
        if (mivBackrest!!.drawable == null) {
            mivBackrest!!.setImageDrawable(resources.getDrawable(R.drawable.seat_preset_backrest_heat_vent_level))
        }
        AirUtils.setImageViewState(mivBaffle, 17)
        val iViewIndex = if (bRight) 3 else 2
        if (mArryAngleLast!![iViewIndex] != iBackrestAngle) {
            when (iBackrestAngle) {
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_40_SLEEPING -> {
                    if (bRight) {
                        mArryAngleLast!![iViewIndex] = 1
                    } else {
                        mArryAngleLast!![iViewIndex] = 0
                    }
                }
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_50_LEISURE -> {
                    if (bRight) {
                        mArryAngleLast!![iViewIndex] = 3
                    } else {
                        mArryAngleLast!![iViewIndex] = 2
                    }
                }
                ISeatPresetsControl.SEAT_BACKREST_ANGLE_70_S -> mArryAngleLast!![iViewIndex] = 4
                100 -> mArryAngleLast!![iViewIndex] = 7
            }
            if (mArryAngleLast!![iViewIndex] != -1) {
                AirUtils.setImageViewState(mivHumanModel, mArryAngleLast!![iViewIndex])
                AirUtils.setImageViewState(mivHumanModel, 17)
            } else {
                AirUtils.setImageViewState(mivHumanModel, 15)
            }
        }
        if (bHighlight) {
            mivBackrest!!.setBackground(resources.getDrawable(mArryBackrestBg[1]))
            mivCushion!!.setBackground(resources.getDrawable(mArryCushionRearBg[1]))
            AirUtils.setImageViewState(mivBaffle, 11)
        } else {
            mivBackrest!!.setBackground(resources.getDrawable(mArryBackrestBg[0]))
            mivCushion!!.setBackground(resources.getDrawable(mArryCushionRearBg[0]))
            AirUtils.setImageViewState(mivBaffle, 10)
        }
        if (iLevel == 0) {
            mivBackrest!!.setImageDrawable(null)
            mivCushion!!.setImageDrawable(null)
        } else if (iLevel != -1) {
            AirUtils.setImageViewState(mivBackrest, iLevel)
            AirUtils.setImageViewState(mivCushion, iLevel)
        } else {
            LogUtils.d(TAG, "setRearSeatState(...) -> iLevel == DRAWABLE_SEAT_INDEX_INVALID!")
        }
        setSeatAngle(true, bRight, iBackrestAngle)
    }

    private fun setSeatAngle(bRear: Boolean, bRight: Boolean, iAngle: Int) {
        LogUtils.d(TAG, "setSeatAngle() -> bRight:$bRight,iAngle:$iAngle")
        when (iAngle) {
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_40_SLEEPING -> {
                setViewRotation(mivBackrest, 98, 187, 19)
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 50)
                }
            }
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_50_LEISURE -> {
                setViewRotation(mivBackrest, 98, 187, 10)
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 45)
                }
            }
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_60_LEISURE -> {
                setViewRotation(mivBackrest, 98, 187, 10)
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 45)
                }
            }
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_70_S -> {
                setViewRotation(mivBackrest, 98, 187, -6)
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 0)
                }
            }
            ISeatPresetsControl.SEAT_BACKREST_ANGLE_80_S -> {
                if (bRight) {
                    setViewRotation(mivBackrest, 98, 187, -12)
                } else {
                    setViewRotation(mivBackrest, 98, 187, 0)
                }
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 0)
                }
            }
            100 -> {
                setViewRotation(mivBackrest, 98, 187, -35)
                if (bRight) {
                    setViewRotation(mivBaffle, 10, 42, 0)
                }
            }
        }
        if (!bRight) {
            LogUtils.d(TAG, "setSeatAngle(...) -> bRight == false! setViewRotation(0)!")
            setViewRotation(mivBaffle, 10, 42, 0)
        }
        if (iAngle == 100) {
            setSeatTranslationX(-22)
        } else {
            setSeatTranslationX(0)
        }
    }

    companion object {
        var TAG = "SeatPresets"
    }
}
