package com.upwatch.app.data.remote

import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket

/** Tes TcpChecker pakai ServerSocket lokal: port terbuka, port tertutup, target ngawur. */
class TcpCheckerTest {

    private fun monitor(target: String) = Monitor(
        id = 1L,
        name = "Router kantor",
        type = MonitorType.TCP,
        target = target,
        createdAt = 1L,
    )

    @Test
    fun `open port returns success`() = runBlocking {
        val server = ServerSocket(0)
        try {
            val result = TcpChecker().check(monitor("127.0.0.1:${server.localPort}"))

            assertTrue(result.isSuccess)
            assertNull(result.statusCode)
            assertNull(result.errorType)
            assertNotNull(result.responseTimeMs)
            assertTrue(result.responseTimeMs!! >= 0)
            assertEquals(1, result.attempts)
        } finally {
            server.close()
        }
    }

    @Test
    fun `closed port returns connection error`() = runBlocking {
        val closedPort = ServerSocket(0).use { it.localPort }

        val result = TcpChecker().check(monitor("127.0.0.1:$closedPort"))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.CONNECTION, result.errorType)
        assertNull(result.responseTimeMs)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `invalid target returns unknown error`() = runBlocking {
        val result = TcpChecker().check(monitor("tanpa-port"))

        assertFalse(result.isSuccess)
        assertEquals(CheckErrorType.UNKNOWN, result.errorType)
        assertNull(result.responseTimeMs)
    }
}
