package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLProtocolException

class LauncherUpdateCheckerTest {
    @Test fun firstMirrorSuccessStopsFallbackAndClosesConnection() {
        val visited = mutableListOf<String>()
        val connection = FakeConnection(RELEASE_JSON)
        val latest = LauncherUpdateChecker { url -> visited.add(url); connection }.checkLatest()
        assertEquals(LauncherVersion(1, 10, 0), latest)
        assertEquals(URLS.take(1), visited)
        assertTrue(connection.disconnected)
        assertEquals(8000, connection.connectTimeout)
        assertEquals(8000, connection.readTimeout)
        assertFalse(connection.useCaches)
        assertEquals("application/vnd.github+json", connection.getRequestProperty("Accept"))
        assertTrue(connection.getRequestProperty("User-Agent").isNotEmpty())
    }

    @Test fun connectionFailureFallsBackToSecondMirror() {
        val visited = mutableListOf<String>()
        val requestLogs = mutableListOf<Pair<String, Exception?>>()
        val handshakeFailure = SSLProtocolException("SSL handshake aborted")
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            requestLogs.add(url to error)
        }) { url ->
            visited.add(url)
            if (visited.size == 1) throw handshakeFailure
            FakeConnection(RELEASE_JSON)
        }
        assertEquals(LauncherVersion(1, 10, 0), checker.checkLatest())
        assertEquals(URLS.take(2), visited)
        assertEquals(listOf(URLS[0] to null, URLS[0] to handshakeFailure, URLS[1] to null), requestLogs)
    }

    @Test fun htmlAndHttpErrorFallBackToOriginalApiInOrder() {
        val visited = mutableListOf<String>()
        val connections = listOf(
            FakeConnection("<html>Proxy error</html>"),
            FakeConnection("Rate limited", 429),
            FakeConnection(RELEASE_JSON)
        )
        val checker = LauncherUpdateChecker { url ->
            visited.add(url)
            connections[visited.size - 1]
        }
        assertEquals(LauncherVersion(1, 10, 0), checker.checkLatest())
        assertEquals(URLS, visited)
        assertTrue(connections.all { it.disconnected })
    }

    @Test fun missingInvalidAndUnstableReleaseVersionsTriggerFallback() {
        for (body in listOf("{}", """{"tag_name":"latest"}""",
            """{"tag_name":"v1.10.0","draft":true}""",
            """{"tag_name":"v1.10.0","prerelease":true}""")) {
            var attempts = 0
            val checker = LauncherUpdateChecker {
                attempts++
                FakeConnection(if (attempts == 1) body else RELEASE_JSON)
            }
            assertEquals(LauncherVersion(1, 10, 0), checker.checkLatest())
            assertEquals(body, 2, attempts)
        }
    }

    @Test fun oversizedResponseTriggersFallback() {
        var attempts = 0
        val checker = LauncherUpdateChecker {
            attempts++
            FakeConnection(if (attempts == 1) "x".repeat(256 * 1024 + 1) else RELEASE_JSON)
        }
        assertEquals(LauncherVersion(1, 10, 0), checker.checkLatest())
        assertEquals(2, attempts)
    }

    @Test fun allSourcesFailWithErrorInsteadOfReportingUpToDate() {
        val visited = mutableListOf<String>()
        val connections = mutableListOf<FakeConnection>()
        val checker = LauncherUpdateChecker { url ->
            visited.add(url)
            FakeConnection("Not found", 404).also { connections.add(it) }
        }
        assertThrows(IOException::class.java) { checker.checkLatest() }
        assertEquals(URLS, visited)
        assertTrue(connections.all { it.disconnected })
    }

    @Test fun failuresLogEachSourceWithItsOriginalExceptionBeforeFallback() {
        val visited = mutableListOf<String>()
        val requestLogs = mutableListOf<Pair<String, Exception?>>()
        val handshakeFailure = SSLProtocolException("SSL handshake aborted").apply {
            initCause(IOException("sslv3 alert handshake failure"))
        }
        val dnsFailure = UnknownHostException("Unable to resolve host api.github.com")
        val httpFailure = FakeConnection("Unsupported API", 403)
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            requestLogs.add(url to error)
        }) { url ->
            visited.add(url)
            when (visited.size) {
                1 -> throw handshakeFailure
                2 -> httpFailure
                else -> throw dnsFailure
            }
        }
        assertThrows(IOException::class.java) { checker.checkLatest() }
        assertEquals(URLS, visited)
        assertEquals(URLS.flatMap { listOf(it, it) }, requestLogs.map { it.first })
        assertEquals(URLS, requestLogs.filter { it.second == null }.map { it.first })
        val failures = requestLogs.mapNotNull { it.second }
        assertEquals(3, failures.size)
        assertEquals(handshakeFailure, failures[0])
        assertEquals("Unexpected HTTP status: 403", failures[1].message)
        assertEquals(dnsFailure, failures[2])
        assertTrue(httpFailure.disconnected)
    }

    @Test fun cancellingBeforeStartMakesNoRequests() {
        var attempts = 0
        val requestLogs = mutableListOf<Pair<String, Exception?>>()
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            requestLogs.add(url to error)
        }) { attempts++; FakeConnection(RELEASE_JSON) }
        checker.cancel()
        assertThrows(InterruptedIOException::class.java) { checker.checkLatest() }
        assertEquals(0, attempts)
        assertTrue(requestLogs.isEmpty())
    }

    @Test fun cancellingActiveRequestDisconnectsAndStopsFallback() {
        val enteredRead = CountDownLatch(1)
        val disconnected = CountDownLatch(1)
        val connection = object : FakeConnection(RELEASE_JSON) {
            override fun getInputStream(): InputStream {
                enteredRead.countDown()
                if (!disconnected.await(3, TimeUnit.SECONDS)) throw IOException("Test timed out")
                return super.getInputStream()
            }
            override fun disconnect() {
                super.disconnect()
                disconnected.countDown()
            }
        }
        var attempts = 0
        val requestLogs = mutableListOf<Pair<String, Exception?>>()
        val checker = LauncherUpdateChecker(onRequestLog = { url, error ->
            requestLogs.add(url to error)
        }) { attempts++; connection }
        val worker = Executors.newSingleThreadExecutor()
        val result = worker.submit<LauncherVersion> { checker.checkLatest() }
        try {
            assertTrue(enteredRead.await(3, TimeUnit.SECONDS))
            checker.cancel()
            val failure = assertThrows(ExecutionException::class.java) { result.get(3, TimeUnit.SECONDS) }
            assertTrue(failure.cause is InterruptedIOException)
            assertTrue(connection.disconnected)
            assertEquals(1, attempts)
            assertEquals(listOf(URLS[0] to null), requestLogs)
        } finally {
            checker.cancel()
            result.cancel(true)
            worker.shutdownNow()
        }
    }

    private open class FakeConnection(
        private val body: String,
        private val status: Int = HTTP_OK
    ) : HttpURLConnection(URL("https://example.invalid/")) {
        @Volatile var disconnected = false
        override fun connect() {}
        override fun disconnect() { disconnected = true }
        override fun usingProxy(): Boolean = false
        override fun getResponseCode(): Int = status
        override fun getInputStream(): InputStream = ByteArrayInputStream(body.toByteArray(Charsets.UTF_8))
    }

    companion object {
        private const val API_URL = "https://api.github.com/repos/webtv8/launcher/releases/latest"
        private val URLS = listOf("https://gh-proxy.org/$API_URL", "https://v4.gh-proxy.org/$API_URL", API_URL)
        private const val RELEASE_JSON = """{"tag_name":"v1.10.0","draft":false,"prerelease":false}"""
    }
}
