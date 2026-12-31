package com.upwatch.app.data.remote

import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

/** Tes HttpChecker pakai MockWebServer: status, timeout, keyword, redirect, dan pembatalan. */
class HttpCheckerTest {

    private lateinit var server: MockWebServer
    private lateinit var baseClient: OkHttpClient
    private lateinit var checker: HttpChecker

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        baseClient = OkHttpClient.Builder().build()
        checker = HttpChecker(baseClient)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun monitor(
        target: String = server.url("/").toString(),
        httpMethod: HttpMethod = HttpMethod.GET,
        timeoutMs: Int = 5_000,
        expectedStatusMin: Int = 200,
        expectedStatusMax: Int = 399,
        keyword: String? = null,
        ignoreSslErrors: Boolean = false,
    ) = Monitor(
        id = 1L,
        name = "Website klien",
        type = MonitorType.HTTP,
        target = target,
        httpMethod = httpMethod,
        timeoutMs = timeoutMs,
        expectedStatusMin = expectedStatusMin,
        expectedStatusMax = expectedStatusMax,
        keyword = keyword,
        ignoreSslErrors = ignoreSslErrors,
        createdAt = 1L,
    )

    @Test
    fun `200 returns success and sends get with upwatch user agent`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())

        val result = checker.check(monitor())

        assertTrue(result.isSuccess)
        assertEquals(200, result.statusCode)
        assertNull(result.errorType)
        assertNull(result.errorMessage)
        assertEquals(1, result.attempts)
        assertNotNull(result.responseTimeMs)
        assertTrue(result.responseTimeMs!! >= 0)

        val request = server.takeRequest(1, TimeUnit.SECONDS)
        assertNotNull(request)
        assertEquals("GET", request!!.method)
        assertEquals("UpWatch/1.0", request.headers["User-Agent"])
    }

    @Test
    fun `head method sends head request and succeeds`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(204).build())

        val result = checker.check(monitor(httpMethod = HttpMethod.HEAD))

        assertTrue(result.isSuccess)
        assertEquals(204, result.statusCode)
        val request = server.takeRequest(1, TimeUnit.SECONDS)
        assertEquals("HEAD", request!!.method)
    }

    @Test
    fun `500 returns http status failure`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(500).body("rusak").build())

        val result = checker.check(monitor())

        assertFalse(result.isSuccess)
        assertEquals(500, result.statusCode)
        assertEquals(CheckErrorType.HTTP_STATUS, result.errorType)
        assertNotNull(result.errorMessage)
        assertNotNull(result.responseTimeMs)
    }

    @Test
    fun `status outside custom range returns http status failure`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).build())

        val result = checker.check(monitor(expectedStatusMin = 201, expectedStatusMax = 299))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.HTTP_STATUS, result.errorType)
    }

    @Test
    fun `delayed response returns timeout`() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .headersDelay(1, TimeUnit.SECONDS)
                .build(),
        )

        val result = checker.check(monitor(timeoutMs = 200))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.TIMEOUT, result.errorType)
        assertNull(result.statusCode)
        assertNull(result.responseTimeMs)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `keyword present case insensitive returns success`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("Selamat datang di UpWatch Cloud").build())

        val result = checker.check(monitor(keyword = "upwatch"))

        assertTrue(result.isSuccess)
        assertEquals(200, result.statusCode)
        assertNotNull(result.responseTimeMs)
    }

    @Test
    fun `keyword missing returns keyword failure`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("halaman lain").build())

        val result = checker.check(monitor(keyword = "upwatch"))

        assertFalse(result.isSuccess)
        assertEquals(200, result.statusCode)
        assertEquals(CheckErrorType.KEYWORD, result.errorType)
        assertNotNull(result.errorMessage)
        assertNotNull(result.responseTimeMs)
    }

    @Test
    fun `keyword beyond first megabyte is not found`() = runBlocking {
        val bigBody = "a".repeat(1_048_576) + "needle"
        server.enqueue(MockResponse.Builder().code(200).body(bigBody).build())

        val result = checker.check(monitor(keyword = "needle"))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.KEYWORD, result.errorType)
    }

    @Test
    fun `redirect is followed to final response`() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(302)
                .addHeader("Location", server.url("/tujuan").toString())
                .build(),
        )
        server.enqueue(MockResponse.Builder().code(200).body("sampai").build())

        val result = checker.check(monitor(target = server.url("/awal").toString()))

        assertTrue(result.isSuccess)
        assertEquals(200, result.statusCode)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `too many redirects returns connection error`() = runBlocking {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder()
                    .code(302)
                    .addHeader("Location", "/loop")
                    .build()
        }

        val result = checker.check(monitor(target = server.url("/loop").toString()))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.CONNECTION, result.errorType)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `connection refused returns connection error`() = runBlocking {
        val closedPort = ServerSocket(0).use { it.localPort }

        val result = checker.check(monitor(target = "http://127.0.0.1:$closedPort/", timeoutMs = 1_000))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.CONNECTION, result.errorType)
        assertNull(result.statusCode)
        assertNull(result.responseTimeMs)
    }

    @Test
    fun `invalid url returns unknown error`() = runBlocking {
        val result = checker.check(monitor(target = "bukan-url"))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.UNKNOWN, result.errorType)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `ignore ssl errors does not loosen the global client`() = runBlocking {
        val originalSslSocketFactory = baseClient.sslSocketFactory
        val originalHostnameVerifier = baseClient.hostnameVerifier
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())

        val result = checker.check(monitor(ignoreSslErrors = true))

        assertTrue(result.isSuccess)
        assertSame(originalSslSocketFactory, baseClient.sslSocketFactory)
        assertSame(originalHostnameVerifier, baseClient.hostnameVerifier)
    }

    @Test
    fun `check is cancellable while waiting for response`() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .headersDelay(2, TimeUnit.SECONDS)
                .build(),
        )

        val job = launch(Dispatchers.Default) {
            checker.check(monitor(timeoutMs = 5_000))
        }
        delay(150)
        val startedAt = System.nanoTime()
        job.cancelAndJoin()
        val cancelMs = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue("pembatalan harus cepat, ternyata $cancelMs ms", cancelMs < 1_000)
    }
}
