package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.lang.reflect.Method

/**
 * 应用内下载 APK 并安装。
 * 车机为系统签名（android.uid.system），优先反射 PackageManager 静默安装；
 * 失败时降级到系统安装界面（需允许未知来源）。
 */
internal class ApkInstaller(private val context: Context) {
    @Volatile private var cancelled = false

    sealed class Result {
        object Success : Result()
        data class Failed(val message: String) : Result()
    }

    fun cancel() { cancelled = true }

    /** 后台线程调用；onProgress 为 0..100，onDone 在后台线程回调。 */
    fun downloadAndInstall(
        url: String,
        fileName: String,
        onProgress: (Int) -> Unit,
        onDone: (Result) -> Unit
    ) {
        try {
            if (url.isEmpty()) {
                onDone(Result.Failed("Release 中无可用 APK 附件"))
                return
            }
            val apk = download(url, fileName, onProgress)
            if (cancelled) {
                onDone(Result.Failed("已取消"))
                return
            }
            onDone(install(apk))
        } catch (e: Exception) {
            onDone(Result.Failed(e.message ?: "更新失败"))
        }
    }

    private fun download(url: String, fileName: String, onProgress: (Int) -> Unit): File {
        val safeName = fileName.ifBlank { "update.apk" }.let {
            if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk"
        }
        val target = File(context.getExternalFilesDir(null), safeName)
        val tmp = File(target.absolutePath + ".tmp")
        if (tmp.exists()) tmp.delete()

        var connection: HttpURLConnection? = null
        try {
            var current = LauncherUpdateChecker.openDownloadConnection(url)
            connection = current
            current.connectTimeout = CONNECT_TIMEOUT_MS
            current.readTimeout = READ_TIMEOUT_MS
            current.setRequestProperty("User-Agent", "KT3Launcher-Updater")
            current.instanceFollowRedirects = false

            var redirects = 0
            while (redirects < MAX_REDIRECTS) {
                when (current.responseCode) {
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    307, 308 -> {
                        val location = current.getHeaderField("Location") ?: break
                        current.disconnect()
                        current = LauncherUpdateChecker.openDownloadConnection(location)
                        connection = current
                        current.connectTimeout = CONNECT_TIMEOUT_MS
                        current.readTimeout = READ_TIMEOUT_MS
                        redirects++
                    }
                    HttpURLConnection.HTTP_OK -> break
                    else -> throw IOException("HTTP ${current.responseCode}")
                }
            }

            val length = current.contentLength
            val buffer = ByteArray(BUFFER_SIZE)
            var total = 0L
            var lastPercent = -1
            FileOutputStream(tmp).use { out ->
                current.inputStream.use { input ->
                    while (true) {
                        if (cancelled) throw IOException("已取消")
                        val count = input.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                        total += count
                        if (length > 0) {
                            val percent = (total * 100 / length).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
            if (tmp.length() < MIN_APK_BYTES) throw IOException("APK 文件不完整")
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) throw IOException("APK 落盘失败")
            onProgress(100)
            return target
        } finally {
            connection?.disconnect()
            if (tmp.exists()) tmp.delete()
        }
    }

    private fun install(apk: File): Result {
        // 优先：系统签名静默安装（反射 PackageManager.installPackage）
        try {
            val pm = context.packageManager
            val installMethod = pm.javaClass.methods.firstOrNull {
                it.name == "installPackage" && it.parameterTypes.size == 4
            }
            if (installMethod != null) {
                installMethod.isAccessible = true
                installMethod.invoke(pm, Uri.fromFile(apk), null, INSTALL_FLAGS, context.packageName)
                return Result.Success
            }
        } catch (e: Exception) {
            // 反射失败降级到系统安装界面
        }
        return try {
            ensureUnknownSourcesAllowed()
            // 车机为 API19，Uri.fromFile 可直接被系统安装器读取
            val intent = Intent(Intent.ACTION_VIEW).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                setDataAndType(Uri.fromFile(apk), "application/vnd.android.package-archive")
            }
            context.startActivity(intent)
            Result.Success
        } catch (e: Exception) {
            Result.Failed("拉起安装失败：${e.message}")
        }
    }

    private fun ensureUnknownSourcesAllowed() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            try {
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.INSTALL_NON_MARKET_APPS,
                    1
                )
            } catch (_: Exception) {
                // 系统签名 app 通常可写；写入失败则依赖系统安装界面提示用户
            }
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 12000
        private const val READ_TIMEOUT_MS = 20000
        private const val BUFFER_SIZE = 16 * 1024
        private const val MAX_REDIRECTS = 5
        private const val MIN_APK_BYTES = 512 * 1024
        private const val INSTALL_FLAGS = 0x02 // INSTALL_REPLACE_EXISTING
    }
}
