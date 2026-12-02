package com.hsae.d531mc.launcher.core.utils
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.HashMap
import java.util.TimeZone

class CrashHandler private constructor() : Thread.UncaughtExceptionHandler {
    private var mContext: Context? = null

    override fun uncaughtException(thread: Thread, ex: Throwable) {
        savaInfoToSD(mContext!!, ex)
        Process.killProcess(Process.myPid())
        System.exit(1)
    }

    fun setCrashHanler(context: Context) {
        mContext = context
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    private fun obtainSimpleInfo(context: Context): HashMap<String, String> {
        val map = HashMap<String, String>()
        val mPackageManager = context.packageManager
        var mPackageInfo: android.content.pm.PackageInfo? = null
        try {
            mPackageInfo = mPackageManager.getPackageInfo(context.packageName, 1)
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        map["versionName"] = mPackageInfo?.versionName ?: ""
        map["versionCode"] = "" + (mPackageInfo?.versionCode ?: 0)
        map["MODEL"] = "" + Build.MODEL
        map["SDK_INT"] = "" + Build.VERSION.SDK_INT
        map["PRODUCT"] = "" + Build.PRODUCT
        return map
    }

    private fun obtainExceptionInfo(throwable: Throwable): String {
        val mStringWriter = StringWriter()
        val mPrintWriter = PrintWriter(mStringWriter)
        throwable.printStackTrace(mPrintWriter)
        mPrintWriter.close()
        Log.e(TAG, mStringWriter.toString())
        return mStringWriter.toString()
    }

    private fun savaInfoToSD(context: Context?, ex: Throwable): String? {
        var fileName: String? = null
        val sb = StringBuffer()
        for ((key, value) in obtainSimpleInfo(context!!).entries) {
            sb.append(key).append(" = ").append(value).append("\n")
        }
        sb.append(obtainExceptionInfo(ex))
        if (Environment.getExternalStorageState() != "mounted") {
            return null
        }
        return try {
            val dir = File(SDCARD_ROOT + File.separator + APP_NAME)
            Log.i(TAG, dir.toString())
            if (!dir.exists()) {
                dir.mkdir()
            }
            fileName = paserTime(System.currentTimeMillis()) + ".log"
            val fos = FileOutputStream(File(dir, fileName))
            fos.write(sb.toString().toByteArray())
            fos.flush()
            fos.close()
            fileName
        } catch (e: Exception) {
            e.printStackTrace()
            fileName
        }
    }

    private fun paserTime(milliseconds: Long): String {
        System.setProperty("user.timezone", "Asia/Shanghai")
        val tz = TimeZone.getTimeZone("Asia/Shanghai")
        TimeZone.setDefault(tz)
        val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss")
        return format.format(Date(milliseconds))
    }

    companion object {
        private const val APP_NAME = "usbmedia"
        private const val SDCARD_ROOT = "/mnt/sdcard/crash"
        private val TAG = CrashHandler::class.java.simpleName

        private val mInstance = CrashHandler()

        @JvmStatic
        fun getInstance(): CrashHandler = mInstance
    }
}
