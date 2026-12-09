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

/** 单次更新检查；调用方放到后台线程执行，失败时按顺序切换镜像。 */
internal class LauncherUpdateChecker(
    // error 为 null 表示请求开始；主动取消不会触发失败回调。
    private val onRequestLog: (url: String, error: Exception?) -> Unit = { _, _ -> },
    private val connectionFactory: (String) -> HttpURLConnection = ::openReleaseConnection
) {
    private val connectionLock = Any()
    @Volatile private var cancelled = false
    private var activeConnection: HttpURLConnection? = null

    @Throws(IOException::class)
    fun checkLatest(): LauncherVersion {
        var lastFailure: Exception? = null
        for (url in RELEASE_URLS) {
            checkCancelled()
            onRequestLog(url, null)
            try {
                return fetchLatest(url)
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

    private fun fetchLatest(url: String): LauncherVersion {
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
            val release = JSONObject(body)
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) {
                throw IOException("Not a stable release")
            }
            return LauncherVersion.parse(release.optString("tag_name"))
                ?: throw IOException("Invalid release version")
        } finally {
            synchronized(connectionLock) {
                if (activeConnection === connection) activeConnection = null
            }
            connection.disconnect()
        }
    }

    private fun checkCancelled() {
        if (cancelled || Thread.currentThread().isInterrupted) {
            throw InterruptedIOException("Update check cancelled")
        }
    }

    companion object {
        private const val TIMEOUT_MS = 8000
        private const val MAX_RESPONSE_CHARS = 256 * 1024
        private const val API_URL = "https://api.github.com/repos/swearl/launcher/releases/latest"
        private val RELEASE_URLS = listOf(
            "https://gh-proxy.org/$API_URL",
            "https://v4.gh-proxy.org/$API_URL",
            API_URL
        )
    }
}

private fun openReleaseConnection(url: String): HttpURLConnection =
    (URL(url).openConnection() as HttpsURLConnection).apply {
        // API 19 支持 TLS 1.2，但默认不启用；仅调整本次连接，保留系统信任链与主机名校验。
        val sslContext = SSLContext.getInstance("TLSv1.2").apply { init(null, null, null) }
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
