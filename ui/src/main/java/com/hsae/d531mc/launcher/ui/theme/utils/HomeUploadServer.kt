package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import com.hsae.d531mc.launcher.core.event.HomeBackgroundChangedEvent
import com.hsae.d531mc.launcher.core.utils.LogUtils
import de.greenrobot.event.EventBus
import fi.iki.elonen.NanoHTTPD
import java.io.File

/**
 * 自定义背景的局域网上传服务：
 * GET / 返回上传表单，POST /upload 接收 multipart 图片并存为首页背景。
 * 仅在「自定义背景」开关开启期间运行（幂等启动/停止）。
 */
class HomeUploadServer(private val context: Context) : NanoHTTPD(PORT) {
    private var running = false

    /** 上传成功回调（NanoHTTPD 线程触发，宿主自行切主线程）。 */
    var onUploadSuccess: (() -> Unit)? = null

    /** 幂等启动。 */
    fun startIfNotRunning() {
        if (running) return
        start(SOCKET_READ_TIMEOUT, false)
        running = true
        LogUtils.i(TAG, "upload server started on port $PORT")
    }

    /** 幂等停止。 */
    fun stopIfRunning() {
        if (!running) return
        stop()
        running = false
        LogUtils.i(TAG, "upload server stopped")
    }

    override fun serve(session: IHTTPSession): Response {
        LogUtils.d(TAG, "serve: ${session.method} ${session.uri}")
        return when (session.method) {
            Method.GET -> if (session.uri == "/") {
                newFixedLengthResponse(Response.Status.OK, MIME_HTML, UPLOAD_FORM_HTML)
            } else {
                notFound()
            }
            Method.POST -> handleUpload(session)
            else -> notFound()
        }
    }

    private fun handleUpload(session: IHTTPSession): Response {
        return try {
            val files = HashMap<String, String>()
            session.parseBody(files)
            val tmpPath = files["file"]
            if (tmpPath == null) {
                LogUtils.e(TAG, "upload missing file field")
                return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_HTML, FAIL_HTML)
            }
            val saved = HomeBackgroundStore.saveFromFile(context, File(tmpPath))
            if (saved == null) {
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_HTML, FAIL_HTML)
            }
            HomeBackgroundStore.setStoredPath(context, saved)
            EventBus.getDefault().post(HomeBackgroundChangedEvent())
            onUploadSuccess?.invoke()
            LogUtils.i(TAG, "upload success: $saved")
            newFixedLengthResponse(Response.Status.OK, MIME_HTML, SUCCESS_HTML)
        } catch (e: Exception) {
            LogUtils.e(TAG, "upload failed: ${e.message}")
            newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_HTML, FAIL_HTML)
        }
    }

    private fun notFound(): Response =
        newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_HTML, "<html><body>404</body></html>")

    companion object {
        private const val TAG = "HomeUploadServer"
        const val PORT = 18080
        private const val MIME_HTML = "text/html; charset=utf-8"

        private val UPLOAD_FORM_HTML = """<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>上传背景图片</title></head>
<body style="font-family:sans-serif;background:#111;color:#fff;text-align:center;padding-top:48px;">
<h2>上传首页背景图片</h2>
<form method="POST" action="/upload" enctype="multipart/form-data">
<p><input type="file" name="file" accept="image/*"></p>
<p><button type="submit" style="font-size:18px;padding:8px 32px;">上传</button></p>
</form></body></html>""".trimIndent()

        private val SUCCESS_HTML = """<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>上传成功</title></head>
<body style="font-family:sans-serif;background:#111;color:#fff;text-align:center;padding-top:48px;">
<h2>上传成功</h2><p>背景图片已生效</p></body></html>""".trimIndent()

        private val FAIL_HTML = """<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>上传失败</title></head>
<body style="font-family:sans-serif;background:#111;color:#fff;text-align:center;padding-top:48px;">
<h2>上传失败</h2><p>请重试</p></body></html>""".trimIndent()
    }
}
