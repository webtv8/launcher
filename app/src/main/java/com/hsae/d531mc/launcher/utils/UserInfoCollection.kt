package com.hsae.d531mc.launcher.utils

import android.content.Context
import android.os.ServiceManager
import com.hsae.autosdk.vcrm.IInfoCollect
import com.hsae.autosdk.vcrm.VcrmManager
import com.hsae.autosdk.vehicle.Vehicle
import com.hsae.d531mc.airconditioner.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R

class UserInfoCollection private constructor(private var mContext: Context?) {
    private val TAG: String = javaClass.simpleName
    private val USERINFO_COLLECTION_ENABLE = true

    private var mListAllPageNumCurrent: ArrayList<String>? = null
    private var mListAllPageNumLast: ArrayList<String>? = null
    private var mListHomePageNumCurrent: ArrayList<String>? = null
    private var mListHomePageNumLast: ArrayList<String>? = null
    private var mMapIconNumberAll: MutableMap<String, Int?>? = null
    private var mbEditSend: Boolean = false
    private var miArrayAllIcon: IntArray? = null
    private var miArrayAllWidget: IntArray? = null
    private var mstrArrayAllIconTag: Array<String>? = null
    private var mstrSecondPage: String? = null
    private var mstrSecondPageLast: String? = null
    private var mstrThirdPage: String? = null
    private var mstrThirdPageLast: String? = null

    private val mRunnableGetVcrmManager = object : Runnable {
        override fun run() {
            // ServiceManager 已由 framework-patch.jar 提供编译桩，直接引用
            val binder = ServiceManager.getService("com.hsae.collector.CollectService.IBINDER_VCRM_MANAGER")
            if (IInfoCollect.Stub.asInterface(binder as android.os.IBinder?) != null) {
                LogUtils.i(TAG, "mRunnableGetVcrmManager() -> VcrmManager init finished!")
                return
            }
            if (LauncherApplication.getHandler() != null) {
                LogUtils.d(TAG, "mRunnableGetVcrmManager() -> postDelayed(500)!")
                LauncherApplication.getHandler()!!.postDelayed(this, 500L)
            }
        }
    }

    private val mdAcSetTempArry = doubleArrayOf(-1000.0, -1000.0)
    private val mdAcBackTempArry = doubleArrayOf(-1000.0, -1000.0)
    private val miSetWindSpeedArry = intArrayOf(-100, -100)
    private val miBackWindSpeedArry = intArrayOf(-100, -100)
    private val miSetWindModeArry = intArrayOf(-100, -100)
    private val miBackWindModeArry = intArrayOf(-100, -100)
    private val miBackAcAutoArry = intArrayOf(-100, -100)
    private var miBackAcCycle = -100
    private var miSetAcControl = -100
    private var miBackAcControl = -100
    private var miBackAcClean = -100
    private var miHomePageEdit = -100
    private var miHomePageNum = -100
    private var miFirstWidgetLast = -100
    private var miSecondWidgetLast = -100

    fun init(): Boolean {
        if (mContext == null) {
            return false
        }
        LauncherApplication.getInstance()!!.setUserInfoBroadcastMessageListener(object : LauncherApplication.UserInfoBroadcastMessageListener {
            override fun onUserInfoBroadcastReceiver(iType: Int, i2: Int) {
                when (iType) {
                    1 -> {
                        LogUtils.d(TAG, "onUserInfoBroadcastReceiver() -> IGN_ON_UPDATE_OK!")
                        sendIgnOnCollectionData()
                    }
                    2 -> {
                        LogUtils.d(TAG, "onUserInfoBroadcastReceiver() -> Language changed!")
                        initData()
                    }
                    else -> LogUtils.d(TAG, "onUserInfoBroadcastReceiver() -> default!")
                }
            }
        })
        mRunnableGetVcrmManager.run()
        initData()
        LogUtils.i(TAG, "init() ->Init ok!")
        return true
    }

    fun getResource(context: Context, strName: String): Int {
        return context.resources.getIdentifier(strName, "string", context.packageName)
    }

    private fun initData(): Boolean {
        if (mMapIconNumberAll == null) {
            mMapIconNumberAll = HashMap()
        } else {
            mMapIconNumberAll!!.clear()
        }
        mstrArrayAllIconTag = mContext!!.resources.getStringArray(R.array.menu_icon_tag_array)
        if (miArrayAllIcon == null) {
            miArrayAllIcon = mContext!!.resources.getIntArray(R.array.menu_icon_number)
        }
        if (miArrayAllWidget == null) {
            miArrayAllWidget = mContext!!.resources.getIntArray(R.array.home_widget_number)
        }
        if (mstrArrayAllIconTag == null || miArrayAllIcon == null) {
            return false
        }
        for (i in mstrArrayAllIconTag!!.indices) {
            val iId = getResource(mContext!!, mstrArrayAllIconTag!![i])
            if (iId != 0) {
                mMapIconNumberAll!![mContext!!.resources.getString(iId)] = miArrayAllIcon!![i]
                LogUtils.d(TAG, "initData() -> index:$i:[" + miArrayAllIcon!![i] + "]")
            } else {
                mMapIconNumberAll!![mContext!!.resources.getString(iId)] = null
            }
        }
        return true
    }

    private fun convertToStringPage(mListIconBean: List<IconBean>?, iPageSize: Int): ArrayList<String> {
        LogUtils.d(TAG, "convertToStringPage() -> size()：" + mListIconBean!!.size)
        val strArray = ArrayList<String>()
        if (mListIconBean != null && mMapIconNumberAll != null && iPageSize >= 1) {
            if (mListIconBean.size > mMapIconNumberAll!!.size) {
                LogUtils.w(
                    TAG,
                    "convertToStringPage() -> mListIconBean.size():" + mListIconBean.size +
                        " > mMapIconNumberAll.size():" + mMapIconNumberAll!!.size
                )
            } else {
                val strBuilder = StringBuilder()
                for (i in mListIconBean.indices) {
                    val bean = mListIconBean[i]
                    if (bean != null && bean.name != null) {
                        val iNumber = mMapIconNumberAll!![bean.name]!!.toInt()
                        strBuilder.append(iNumber)
                        if (i > 0 && i % (iPageSize - 1) == 0) {
                            strArray.add(strBuilder.toString())
                            LogUtils.d(TAG, "convertToStringPage() -> This is the ${strArray.size} page:$strBuilder")
                            strBuilder.setLength(0)
                        } else if (i != mListIconBean.size - 1) {
                            strBuilder.append(",")
                        }
                    } else if (bean != null) {
                        LogUtils.d(TAG, "convertToStringPage() -> mListIconBean.get(i).name == null!")
                    } else {
                        LogUtils.d(TAG, "convertToStringPage() -> mListIconBean.get(i) == null!")
                    }
                }
                if (strBuilder.length > 0) {
                    strArray.add(strBuilder.toString())
                    LogUtils.d(TAG, "convertToStringPage() -> This is the ${strArray.size} page:$strBuilder")
                }
            }
        } else if (mListIconBean != null) {
            LogUtils.w(TAG, "convertToStringPage() ->mMapIconNumberAll == null!")
        } else {
            LogUtils.w(TAG, "convertToStringPage() -> iPageSize < 1!")
        }
        return strArray
    }

    private fun sendIgnOnCollectionData() {
        val str1TempSpec = 1.toString()
        val str2DriverOption = AirConditionPresenterImpl.getInstance()!!.getDrivierSeatOptionValue().toString()
        val str3FrontRightOption = AirConditionPresenterImpl.getInstance()!!.getFrontPassengerSeatOptionValue().toString()
        val str4RearLeftOption = AirConditionPresenterImpl.getInstance()!!.getRearLeftSeatOptionValue().toString()
        val str5RearRightOption = AirConditionPresenterImpl.getInstance()!!.getRearRightSeatOptionValue().toString()
        val str6IgnOn = 168.toString()
        val str7Safety = Vehicle.getInstance().getSafetyWindowConfig().toString()
        val str8IMS = Vehicle.getInstance().getImsConfig().toString()
        LogUtils.d(TAG, "sendIgnOnCollectionData() -> str1TempSpec:$str1TempSpec,str2DriverOption:$str2DriverOption,str3FrontRightOption:$str3FrontRightOption")
        LogUtils.d(TAG, "sendIgnOnCollectionData() -> str4RearLeftOption:$str4RearLeftOption,str5RearRightOption:$str5RearRightOption,str6IgnOn:$str6IgnOn")
        LogUtils.d(TAG, "sendIgnOnCollectionData() -> str7Safety:$str7Safety,str8IMS:$str8IMS,str9DVRS:FFFF,str10SOC:FFFF")
        VcrmManager.getVcrmManager()!!
            .setMultipleStandInfo("CCS-12", str1TempSpec, str2DriverOption, str3FrontRightOption, str4RearLeftOption, str5RearRightOption, str6IgnOn, str7Safety, str8IMS, "FFFF", "FFFF")
    }

    fun setTempCollection(dSetTemp1: Double, dSetTemp2: Double): Boolean {
        return try {
            if (mdAcSetTempArry[0] == dSetTemp1 && mdAcSetTempArry[1] == dSetTemp2) {
                return true
            }
            val str1Temp = dSetTemp1.toString() + '℃'
            val str2Temp = dSetTemp2.toString() + '℃'
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-109", str1Temp, str2Temp, "FFFF")
            mdAcSetTempArry[0] = dSetTemp1
            mdAcSetTempArry[1] = dSetTemp2
            LogUtils.d(TAG, "setTempCollection(...) -> dSetTemp1:$str1Temp,dSetTemp2:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun tempFeedbackCollection(dBackTemp1: Double, dBackTemp2: Double): Boolean {
        return try {
            if (mdAcBackTempArry[0] == dBackTemp1 && mdAcBackTempArry[1] == dBackTemp2) {
                return true
            }
            val str1Temp = dBackTemp1.toString() + '℃'
            val str2Temp = dBackTemp2.toString() + '℃'
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-110", str1Temp, str2Temp, "FFFF")
            mdAcBackTempArry[0] = dBackTemp1
            mdAcBackTempArry[1] = dBackTemp2
            LogUtils.d(TAG, "tempFeedbackCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setWindSpeedCollection(dSet1In: Int, dSet2In: Int): Boolean {
        var dSet1 = dSet1In
        var dSet2 = dSet2In
        if (dSet1 == -1) {
            try {
                LogUtils.d(TAG, "setWindSpeedCollection(...) -> dSet1 == -1!")
                dSet1 = 0
            } catch (e: Exception) {
                e.printStackTrace()
                return false
            }
        }
        if (dSet2 == -1) {
            LogUtils.d(TAG, "setWindSpeedCollection(...) -> dSet2 == -1!")
            dSet2 = 0
        }
        if (miSetWindSpeedArry[0] != dSet1 || miSetWindSpeedArry[1] != dSet2) {
            val str1Temp = (dSet1 + 1).toString()
            val str2Temp = (dSet2 + 1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-111", str1Temp, str2Temp, str1Temp)
            miSetWindSpeedArry[0] = dSet1
            miSetWindSpeedArry[1] = dSet2
            LogUtils.d(TAG, "setWindSpeedCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
        }
        return true
    }

    fun windSpeedFeedbackCollection(dBack1In: Int, dBack2In: Int): Boolean {
        var dBack1 = dBack1In
        var dBack2 = dBack2In
        if (dBack1 == -1) {
            try {
                LogUtils.d(TAG, "windSpeedFeedbackCollection(...) -> dBack1 == -1!")
                dBack1 = 0
            } catch (e: Exception) {
                e.printStackTrace()
                return false
            }
        }
        if (dBack2 == -1) {
            LogUtils.d(TAG, "windSpeedFeedbackCollection(...) -> dBack1 == -1!")
            dBack2 = 0
        }
        if (miBackWindSpeedArry[0] != dBack1 || miBackWindSpeedArry[1] != dBack2) {
            val str1Temp = (dBack1 + 1).toString()
            val str2Temp = (dBack2 + 1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-112", str1Temp, str2Temp, str1Temp)
            miBackWindSpeedArry[0] = dBack1
            miBackWindSpeedArry[1] = dBack2
            LogUtils.d(TAG, "windSpeedFeedbackCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
        }
        return true
    }

    fun setWindModeCollection(dSet1: Int, dSet2: Int): Boolean {
        return try {
            if (miSetWindModeArry[0] == dSet1 && miSetWindModeArry[1] == dSet2) {
                return true
            }
            val str1Temp = dSet1.toString()
            val str2Temp = dSet2.toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-113", str1Temp, str2Temp, "FFFF")
            miSetWindModeArry[0] = dSet1
            miSetWindModeArry[1] = dSet2
            LogUtils.d(TAG, "setWindModeCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun windModeFeedbackCollection(dBack1: Int, dBack2: Int): Boolean {
        return try {
            if (miBackWindModeArry[0] == dBack1 && miBackWindModeArry[1] == dBack2) {
                return true
            }
            val str1Temp = windModeConvert(dBack1).toString()
            val str2Temp = windModeConvert(dBack2).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-114", str1Temp, str2Temp, "FFFF")
            miBackWindModeArry[0] = dBack1
            miBackWindModeArry[1] = dBack2
            LogUtils.d(TAG, "windModeFeedbackCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setACAutoCollection(bSet1: Boolean, bSet2: Boolean): Boolean {
        return try {
            val str1Temp = booleanConvertInt(bSet1).toString()
            val str2Temp = booleanConvertInt(bSet2).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-115", str1Temp, str2Temp)
            LogUtils.d(TAG, "setACAutoCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun airCAutoFeedbackCollection(bBack1: Boolean, bBack2: Boolean): Boolean {
        return try {
            if (!((miBackAcAutoArry[0] == 1) xor bBack1) && !((miBackAcAutoArry[1] == 1) xor bBack2)) {
                return true
            }
            val str1Temp = booleanConvertInt(bBack1).toString()
            val str2Temp = booleanConvertInt(bBack2).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-116", str1Temp, str2Temp, str1Temp)
            miBackAcAutoArry[0] = if (bBack1) 1 else 2
            miBackAcAutoArry[1] = if (bBack2) 1 else 2
            LogUtils.d(TAG, "airCAutoFeedbackCollection(...) -> str1Temp:$str1Temp,str2Temp:$str2Temp")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun airCycleFeedbackCollection(bBack1: Boolean): Boolean {
        return try {
            if (!((miBackAcCycle == 1) xor bBack1)) {
                return true
            }
            val str1Temp = booleanConvertInt(bBack1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-117", str1Temp, "FFFF", "FFFF", "FFFF")
            miBackAcCycle = if (bBack1) 1 else 2
            LogUtils.d(TAG, "airCycleFeedbackCollection(...) -> dBack1:$bBack1")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setACCollection(bSet1: Boolean): Boolean {
        return try {
            if (!((miSetAcControl == 1) xor bSet1)) {
                return true
            }
            val str1Temp = booleanConvertInt(bSet1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-118", str1Temp)
            miSetAcControl = if (bSet1) 1 else 2
            LogUtils.d(TAG, "setACCollection(...) -> dSet1:$bSet1")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun airCFeedbackCollection(bBack1: Boolean): Boolean {
        return try {
            if (!((miBackAcControl == 1) xor bBack1)) {
                return true
            }
            val str1Temp = booleanConvertInt(bBack1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-119", str1Temp)
            miBackAcControl = if (bBack1) 1 else 2
            LogUtils.d(TAG, "airCFeedbackCollection(...) -> dBack1:$bBack1")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun airCleanFeedbackCollection(bBack1: Boolean): Boolean {
        return try {
            if (!((miBackAcClean == 1) xor bBack1)) {
                return true
            }
            val str1Temp = booleanConvertInt(bBack1).toString()
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("VI-122", str1Temp, "FFFF", "FFFF", "FFFF")
            miBackAcClean = if (bBack1) 1 else 2
            LogUtils.d(TAG, "airCleanFeedbackCollection(...) -> dBack1:$bBack1")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun homePageActionCollection(list: List<IconBean>?, bDataChanged: Boolean, bFirst: Boolean): Boolean {
        LogUtils.d(TAG, "homePageActionCollection(...) -> bDataChanged:$bDataChanged,bForce:$bFirst")
        var bChanged = false
        return try {
            if (bFirst || bDataChanged) {
                if (list != null) {
                    mListHomePageNumCurrent = convertToStringPage(list, 3)
                    if (mListHomePageNumLast == null) {
                        mListHomePageNumLast = mListHomePageNumCurrent
                        LogUtils.d(TAG, "homePageActionCollection(...) -> It's first start!")
                    } else if (mListHomePageNumLast != mListHomePageNumCurrent) {
                        mListHomePageNumLast = mListHomePageNumCurrent
                        bChanged = true
                    } else {
                        LogUtils.d(TAG, "homePageActionCollection(...) -> The data didn't change!")
                    }
                } else {
                    LogUtils.d(TAG, "homePageActionCollection(...) -> list == null!")
                }
            }
            LogUtils.d(TAG, "homePageActionCollection(...) -> bChanged :$bChanged,Page size():${mListHomePageNumLast?.size ?: "null!"}")
            if (bChanged) {
                LogUtils.d(TAG, "homePageActionCollection(...) -> setMultipleStandInfo(...)!")
                val str1Temp = booleanConvertInt(bChanged).toString()
                val strArr = arrayOfNulls<String>(5)
                strArr[0] = str1Temp
                strArr[1] = "3"
                strArr[2] = if (mListHomePageNumLast == null || mListHomePageNumLast!!.size <= 0) "FFFF" else mListHomePageNumLast!![0]
                strArr[3] = if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 0) "FFFF" else mListAllPageNumLast!![0]
                strArr[4] = if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 1) "FFFF" else mListAllPageNumLast!![1]
                VcrmManager.getVcrmManager()!!.setMultipleStandInfo("UX-2", *strArr)
                mbEditSend = true
                LogUtils.d(TAG, "homePageActionCollection(...) -> setMultipleStandInfo(...) -> bEditAction:$str1Temp")
                LogUtils.d(TAG, "homePageActionCollection(...) -> setMultipleStandInfo(...) -> Page one:${if (mListHomePageNumLast == null || mListHomePageNumLast!!.size <= 0) "FFFF" else mListHomePageNumLast!![0]}")
            } else {
                LogUtils.w(TAG, "homePageActionCollection(...) -> bEditAction:false ,Page one:${if (mListHomePageNumLast == null || mListHomePageNumLast!!.size <= 0) "FFFF" else mListHomePageNumLast!![0]}")
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun allMenuActionCollection(list: List<IconBean>?, bDataChanged: Boolean, bFirst: Boolean): Boolean {
        LogUtils.d(TAG, "allMenuActionCollection(...) -> bDataChanged:$bDataChanged,bForce:$bFirst")
        var bChanged = false
        return try {
            if (bFirst || bDataChanged) {
                if (list != null) {
                    mListAllPageNumCurrent = convertToStringPage(list, 16)
                    if (mListAllPageNumLast == null) {
                        mListAllPageNumLast = mListAllPageNumCurrent
                        LogUtils.d(TAG, "allMenuActionCollection(...) -> It's first start!")
                    } else if (mListAllPageNumLast != mListAllPageNumCurrent) {
                        mListAllPageNumLast = mListAllPageNumCurrent
                        bChanged = true
                    } else {
                        LogUtils.d(TAG, "allMenuActionCollection(...) -> The data didn't change!")
                    }
                } else {
                    LogUtils.d(TAG, "allMenuActionCollection(...) -> list == null!")
                }
            }
            LogUtils.d(TAG, "allMenuActionCollection(...) -> bChanged :$bChanged,Page size():${mListAllPageNumLast?.size ?: "null!"}")
            if (bChanged) {
                val str1Temp = booleanConvertInt(bChanged).toString()
                val strArr = arrayOfNulls<String>(5)
                strArr[0] = str1Temp
                strArr[1] = "3"
                strArr[2] = if (mListHomePageNumLast == null || mListHomePageNumLast!!.size <= 0) "FFFF" else mListHomePageNumLast!![0]
                strArr[3] = if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 0) "FFFF" else mListAllPageNumLast!![0]
                strArr[4] = if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 1) "FFFF" else mListAllPageNumLast!![1]
                VcrmManager.getVcrmManager()!!.setMultipleStandInfo("UX-2", *strArr)
                LogUtils.d(TAG, "allMenuActionCollection(...) -> setMultipleStandInfo(...) -> bEditAction:$str1Temp,Page one:${if (mListAllPageNumCurrent == null || mListAllPageNumCurrent!!.size <= 0) "FFFF" else mListAllPageNumCurrent!![0]}")
                LogUtils.d(TAG, "allMenuActionCollection(...) -> setMultipleStandInfo(...) -> Page two:${if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 1) "FFFF" else mListAllPageNumLast!![1]}")
            } else {
                LogUtils.w(TAG, "allMenuActionCollection(...) -> bEditAction:false ,Page one:${if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 0) "FFFF" else mListAllPageNumLast!![0]}")
                LogUtils.w(TAG, "allMenuActionCollection(...) -> Page two:${if (mListAllPageNumLast == null || mListAllPageNumLast!!.size <= 1) "FFFF" else mListAllPageNumLast!![1]}")
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun homeWidgetActionCollection(bDataChanged: Boolean, bForce: Boolean, iFirst: Int, iSecond: Int): Boolean {
        LogUtils.d(TAG, "homeWidgetActionCollection(...) -> bDataChanged：$bDataChanged,bForce：$bForce,iFirst：$iFirst,iSecond：$iSecond")
        var bChanged = false
        if (bForce || bDataChanged) {
            try {
                if (miFirstWidgetLast != iFirst) {
                    LogUtils.d(TAG, "homeWidgetActionCollection(...) -> miFirstWidgetLast：$miFirstWidgetLast")
                    if (miFirstWidgetLast != -100) {
                        bChanged = true
                    }
                    miFirstWidgetLast = iFirst
                }
                if (miSecondWidgetLast != iSecond) {
                    LogUtils.d(TAG, "homeWidgetActionCollection(...) -> miSecondWidgetLast：$miSecondWidgetLast")
                    if (miSecondWidgetLast != -100) {
                        bChanged = true
                    }
                    miSecondWidgetLast = iSecond
                }
            } catch (e: Exception) {
                e.printStackTrace()
                return false
            }
        }
        if (bChanged || bDataChanged) {
            val str1Temp = booleanConvertInt(bChanged).toString()
            val str2Temp = "1," + miArrayAllWidget!![miFirstWidgetLast] + "," + miArrayAllWidget!![miSecondWidgetLast]
            VcrmManager.getVcrmManager()!!.setMultipleStandInfo("UX-3", "1", str1Temp, "3", str2Temp)
            LogUtils.d(TAG, "homeWidgetActionCollection(...) -> setMultipleStandInfo(...) -> bChanged:$str1Temp,Widget array:$str2Temp")
        } else {
            LogUtils.d(TAG, "homeWidgetActionCollection(...) -> -> bChanged:fasle,Widget array:" + miArrayAllWidget!![miFirstWidgetLast] + "," + miArrayAllWidget!![miSecondWidgetLast])
        }
        return true
    }

    fun splitScreenTypeActionCollection(): Boolean {
        LogUtils.d(TAG, "splitScreenTypeActionCollection()")
        VcrmManager.getVcrmManager()!!.setMultipleStandInfo("UX-4", "2")
        return false
    }

    fun splitScreenWidgetActionCollection(): Boolean {
        LogUtils.d(TAG, "splitScreenWidgetActionCollection()")
        VcrmManager.getVcrmManager()!!.setMultipleStandInfo("UX-5", "FFFF")
        return false
    }

    fun startQQMusicCollection(bFormMenu: Boolean): Boolean {
        if (!bFormMenu) {
            return false
        }
        LogUtils.d(TAG, "startQQMusicCollection(...) -> From menu!")
        VcrmManager.getVcrmManager()!!.setMultipleStandInfo("AV-22", "1")
        return true
    }

    fun startKaoLaFMCollection(bFormMenu: Boolean): Boolean {
        if (!bFormMenu) {
            return false
        }
        LogUtils.d(TAG, "startKaoLaFMCollection(...) -> From menu!")
        VcrmManager.getVcrmManager()!!.setMultipleStandInfo("AV-26", "1")
        return true
    }

    fun startGasAppCollection(bFormMenu: Boolean): Boolean {
        if (!bFormMenu) {
            return false
        }
        LogUtils.d(TAG, "startGasAppCollection(...) -> From menu!")
        VcrmManager.getVcrmManager()!!.triggerUtilizationCount("SYS-32")
        return true
    }

    fun startWeatherPageCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("CCS-11")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun startAirPannelCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("VI-7")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun startFrontSeatHeatVentCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("VI-32")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun startAstSeatPresetCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("VI-33")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun startRearSeatPresetCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("VI-34")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun startAirPanneInfoPageCollection(): Boolean {
        return try {
            VcrmManager.getVcrmManager()!!.triggerUtilizationCount("VI-44")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun booleanConvertInt(bValue: Boolean): Int = if (bValue) 1 else 2

    private fun windModeConvert(iMode: Int): Int = when (iMode) {
        36864 -> 0
        36865 -> 1
        36866 -> 2
        36867 -> 3
        36868 -> 4
        36869 -> 5
        else -> -1
    }

    fun destory(): Boolean {
        if (mContext != null) {
            mContext = null
        }
        LauncherApplication.getInstance()!!.setUserInfoBroadcastMessageListener(null)
        return false
    }

    companion object {
        private const val KEY_ALL_MENU_EDIT = "all_menu_edit"
        private const val KEY_HOME_PAGE_EDIT = "home_page_edit"
        private const val KEY_HOME_WIDGET_EDIT = "home_widget_edit"

        private var mInstance: UserInfoCollection? = null

        @JvmStatic
        fun getInstance(context: Context?): UserInfoCollection {
            if (context != null && mInstance == null) {
                mInstance = UserInfoCollection(context)
            }
            return mInstance!!
        }
    }
}
