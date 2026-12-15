package com.hsae.d531mc.launcher.ui.theme.utils

import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** 最新 Release 信息：版本、展示文本、下载直链（已镜像化）、说明正文。 */
internal data class ReleaseInfo(
    val version: LauncherVersion,
    val versionText: String,
    val assetUrl: String,
    val notes: String
)

/**
 * 单次更新检查；调用方放到后台线程执行。
 * GitHub API 与下载直链均按顺序切换 gh-proxy 镜像，适配车机 4.4 直连不通的环境。
 */
internal class LauncherUpdateChecker(
    // error 为 null 表示请求开始；主动取消不会触发失败回调。
    private val onRequestLog: (url: String, error: Exception?) -> Unit = { _, _ -> },
    private val connectionFactory: (String) -> HttpURLConnection = ::openReleaseConnection
) {
    private val connectionLock = Any()
    @Volatile private var cancelled = false
    private var activeConnection: HttpURLConnection? = null

    @Throws(IOException::class)
    fun checkLatest(): ReleaseInfo {
        var lastFailure: Exception? = null
        for (url in RELEASE_APIS) {
            checkCancelled()
            onRequestLog(url, null)
            try {
                return fetchRelease(url)
            } catch (e: Exception) {
                checkCancelled()
                onRequestLog(url, e)
                lastFailure = e
            }
        }
        throw IOException("All update sources failed", lastFailure)
    }

    fun cancel() {
        val connection = synchronized(connectionLock) {
            cancelled = true
            activeConnection.also { activeConnection = null }
        }
        connection?.disconnect()
    }

    private fun fetchRelease(url: String): ReleaseInfo {
        val connection = connectionFactory(url)
        try {
            synchronized(connectionLock) {
                checkCancelled()
                activeConnection = connection
            }
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "KT3Launcher-UpdateChecker")
            connection.setRequestProperty("Cache-Control", "no-cache")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Unexpected HTTP status: ${connection.responseCode}")
            }
            checkCancelled()
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val text = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    checkCancelled()
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (text.length + count > MAX_RESPONSE_CHARS) {
                        throw IOException("Release response too large")
                    }
                    text.append(buffer, 0, count)
                }
                text.toString()
            }
            checkCancelled()
            return parseRelease(JSONObject(body))
        } finally {
            synchronized(connectionLock) {
                if (activeConnection === connection) activeConnection = null
            }
            connection.disconnect()
        }
    }

    private fun parseRelease(json: JSONObject): ReleaseInfo {
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
            throw IOException("Not a stable release")
        }
        // CI 生成的 tag 形如 build-3，版本号从 name / tag_name 中提取 vX.Y.Z
        val combined = "${json.optString("name", "")} ${json.optString("tag_name", "")}"
        val match = VERSION_REGEX.find(combined)
            ?: throw IOException("Invalid release version")
        val version = LauncherVersion(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[3].toInt()
        )
        val assets = json.optJSONArray("assets")
        val rawUrl = if (assets != null && assets.length() > 0) {
            assets.getJSONObject(0).optString("browser_download_url", "")
        } else ""
        return ReleaseInfo(
            version = version,
            versionText = version.toString(),
            assetUrl = mirrorDownloadUrl(rawUrl),
            notes = json.optString("body", "")
        )
    }

    private fun checkCancelled() {
        if (cancelled || Thread.currentThread().isInterrupted) {
            throw InterruptedIOException("Update check cancelled")
        }
    }

    companion object {
        private const val TIMEOUT_MS = 8000
        private const val MAX_RESPONSE_CHARS = 262144
        const val API_URL = "https://api.github.com/repos/webtv8/launcher/releases/latest"
        const val REPO_URL = "https://github.com/webtv8/launcher"
        private val RELEASE_APIS = listOf(
            "https://gh-proxy.org/$API_URL",
            "https://ghproxy.net/$API_URL",
            API_URL
        )
        private val VERSION_REGEX = Regex("v?(\\d+)[.](\\d+)[.](\\d+)")

        /** 下载直链镜像化：GitHub 直连不通时走代理。 */
        fun mirrorDownloadUrl(raw: String): String = when {
            raw.isEmpty() -> ""
            raw.startsWith("https://github.com/") -> "https://gh-proxy.org/$raw"
            raw.startsWith("http://github.com/") -> "https://gh-proxy.org/${raw.removePrefix("http://")}"
            else -> raw
        }

        fun openDownloadConnection(url: String): HttpURLConnection = openReleaseConnection(url)
    }
}

/** API 19 支持 TLS 1.2，但默认不启用；仅对该连接启用，保留系统信任链与主机名校验。 */
internal fun openReleaseConnection(url: String): HttpURLConnection =
    (URL(url).openConnection() as HttpsURLConnection).apply {
        val sslContext = SSLContext.getInstance("TLSv1.2")
        sslContext.init(null, null, null)
        sslSocketFactory = Tls12SocketFactory(sslContext.socketFactory)
    }

private class Tls12SocketFactory(private val delegate: SSLSocketFactory) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    override fun createSocket(): Socket = enableTls(delegate.createSocket())
    override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket =
        enableTls(delegate.createSocket(s, host, port, autoClose))
    override fun createSocket(host: String, port: Int): Socket =
        enableTls(delegate.createSocket(host, port))
    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        enableTls(delegate.createSocket(host, port, localHost, localPort))
    override fun createSocket(host: InetAddress, port: Int): Socket =
        enableTls(delegate.createSocket(host, port))
    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        enableTls(delegate.createSocket(address, port, localAddress, localPort))

    private fun enableTls(socket: Socket): Socket {
        if (socket is SSLSocket) socket.enabledProtocols = arrayOf("TLSv1.2")
        return socket
    }
}
