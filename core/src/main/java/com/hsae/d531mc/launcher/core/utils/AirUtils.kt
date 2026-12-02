package com.hsae.d531mc.launcher.core.utils
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import com.hsae.d531mc.launcher.core.utils.LogUtils
object AirUtils {
    private val TAG = "AirUtils"
    const val VIEW_GONE = 15
    const val VIEW_INVALID = 100
    const val VIEW_INVISIBLE = 16
    const val VIEW_SHOW_CUSTOM_0 = 18
    const val VIEW_SHOW_CUSTOM_1 = 19
    const val VIEW_SHOW_DISABLED = 10
    const val VIEW_SHOW_LEVEL_0 = 0
    const val VIEW_SHOW_LEVEL_1 = 1
    const val VIEW_SHOW_LEVEL_2 = 2
    const val VIEW_SHOW_LEVEL_3 = 3
    const val VIEW_SHOW_LEVEL_4 = 4
    const val VIEW_SHOW_LEVEL_5 = 5
    const val VIEW_SHOW_LEVEL_6 = 6
    const val VIEW_SHOW_LEVEL_7 = 7
    const val VIEW_SHOW_NOMAL = 11
    const val VIEW_SHOW_OPEN = 12
    const val VIEW_SHOW_PRESS = 14
    const val VIEW_SHOW_RUNNING = 13
    const val VIEW_VISIBLE = 17

    fun getPMText(pmNum: Int): String {
        if (pmNum <= 0) {
            return "--"
        }
        if (pmNum <= 50) {
            return "空气优"
        }
        if (pmNum <= 100) {
            return "空气良好"
        }
        if (pmNum <= 150) {
            return "轻度污染"
        }
        if (pmNum <= 200) {
            return "中度污染"
        }
        if (pmNum <= 300) {
            return "重度污染"
        }
        return "严重污染"
    }

    fun setImageViewState(iView: ImageView?, iState: Int) {
        if (iView == null || iView.drawable == null) {
            LogUtils.e(TAG, "setImageViewState(...) -> iView == null || iView.getDrawable() == null!")
            return
        }
        val drawable: Drawable? = iView.drawable
        var iLastLevel = 100
        if (drawable != null) {
            iLastLevel = drawable.level
            LogUtils.d(TAG, "setImageViewState(...) -> iLastLevel:$iLastLevel")
        } else {
            LogUtils.e(TAG, "setImageViewState(...) -> drawable == null!")
        }
        if (iLastLevel != iState) {
            when (iState) {
                0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 12, VIEW_SHOW_RUNNING, VIEW_SHOW_CUSTOM_0, 19 -> try {
                    iView.setImageLevel(iState)
                    LogUtils.w(TAG, "setImageViewState(...) -> iState:$iState")
                } catch (e: Exception) {
                    LogUtils.w(TAG, "setImageViewState(...) -> iView.setImageLevel(iState) error! iView.getId:" + iView.id)
                    e.printStackTrace()
                    return
                }
                8, 9, VIEW_SHOW_PRESS -> LogUtils.d(TAG, "setImageViewState(...) -> default! iView.getId:" + iView.id)
                VIEW_GONE -> {
                    if (iView.visibility != View.GONE) {
                        iView.visibility = View.GONE
                        LogUtils.d(TAG, "setImageViewState(...) -> View.GONE! iView.getId:" + iView.id)
                    }
                }
                VIEW_INVISIBLE -> {
                    if (iView.visibility != View.INVISIBLE) {
                        iView.visibility = View.INVISIBLE
                        LogUtils.d(TAG, "setImageViewState(...) -> View.INVISIBLE! iView.getId:" + iView.id)
                    }
                }
                VIEW_VISIBLE -> {
                    if (iView.visibility != View.VISIBLE) {
                        iView.visibility = View.VISIBLE
                        LogUtils.d(TAG, "setImageViewState(...) -> View.VISIBLE! iView.getId:" + iView.id)
                    }
                }
                else -> LogUtils.d(TAG, "setImageViewState(...) -> default! iView.getId:" + iView.id)
            }
            return
        }
        LogUtils.d(TAG, "setImageViewState(...) -> iLastLevel == iState : $iState,iView.getId:" + iView.id)
    }

    fun setViewState(iView: View?, iState: Int) {
        if (iView == null) {
            LogUtils.e(TAG, "setViewState(...) -> iView == null!")
            return
        }
        when (iState) {
            VIEW_GONE -> {
                if (iView.visibility != View.GONE) {
                    iView.visibility = View.GONE
                    LogUtils.d(TAG, "setViewState(...) -> View.GONE! iView.getId:" + iView.id)
                }
            }
            VIEW_INVISIBLE -> {
                if (iView.visibility != View.INVISIBLE) {
                    iView.visibility = View.INVISIBLE
                    LogUtils.d(TAG, "setViewState(...) -> View.INVISIBLE! iView.getId:" + iView.id)
                }
            }
            VIEW_VISIBLE -> {
                if (iView.visibility != View.VISIBLE) {
                    iView.visibility = View.VISIBLE
                    LogUtils.d(TAG, "setViewState(...) -> View.VISIBLE! iView.getId:" + iView.id)
                }
            }
            else -> LogUtils.d(TAG, "setViewState(...) -> default!")
        }
    }

    fun getSeatStateFormMessage(iOption: Int, iStatus: Int): Int {
        var bWindLevel = false
        var bHeatLevel = false
        when (iOption) {
            1, 2 -> {
                bWindLevel = false
                bHeatLevel = true
            }
            3, 4 -> {
                bWindLevel = true
                bHeatLevel = false
            }
            5, 6 -> {
                bWindLevel = true
                bHeatLevel = true
            }
        }
        when (iStatus) {
            3 -> {
                if (bWindLevel) {
                    return 1
                }
                return if (!bHeatLevel) {
                    100
                } else {
                    4
                }
            }
            4 -> {
                if (bWindLevel) {
                    return 2
                }
                return if (!bHeatLevel) {
                    100
                } else {
                    4
                }
            }
            5 -> {
                if (bWindLevel) {
                    return 3
                }
                return if (!bHeatLevel) {
                    100
                } else {
                    4
                }
            }
            6 -> {
                if (bHeatLevel) {
                    return 5
                }
                return if (!bWindLevel) {
                    100
                } else {
                    0
                }
            }
            7 -> {
                if (bHeatLevel) {
                    return 6
                }
                return if (!bWindLevel) {
                    100
                } else {
                    0
                }
            }
            8 -> {
                if (bHeatLevel) {
                    return 7
                }
                return if (!bWindLevel) {
                    100
                } else {
                    0
                }
            }
            else -> {
                if (iOption == 1 || iOption == 2) {
                    return 4
                }
                return if (iOption == 3 || iOption == 4) {
                    0
                } else {
                    11
                }
            }
        }
    }

    fun changedImageViewState(iSetStatus: Int, ivView: ImageView?, iArrayLastStatus: IntArray): Int {
        if (iArrayLastStatus[0] != iSetStatus) {
            if (iArrayLastStatus[0] == VIEW_GONE) {
                setImageViewState(ivView, VIEW_VISIBLE)
            }
            setImageViewState(ivView, iSetStatus)
            iArrayLastStatus[0] = iSetStatus
        } else {
            LogUtils.d(TAG, "changedImageViewState(...) -> iLastStatus == iStatus : $iSetStatus")
        }
        return iSetStatus
    }
}
