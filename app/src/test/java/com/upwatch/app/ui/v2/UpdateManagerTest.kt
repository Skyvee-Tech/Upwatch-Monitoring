package com.upwatch.app.ui.v2

import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UpdateManagerTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private lateinit var dir: File

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient()
        dir = File(System.getProperty("java.io.tmpdir"), "upwatch-download-test-${System.nanoTime()}")
            .apply { mkdirs() }
    }

    @After
    fun tearDown() {
        server.close()
        dir.deleteRecursively()
    }

    @Test
    fun `downloads apk to target and reports progress`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("apk-content-123").build())
        val target = File(dir, "update.apk")
        val progress = mutableListOf<Pair<Long, Long?>>()

        downloadApkFile(client, server.url("/app.apk").toString(), target, "UpWatch/test") { downloaded, total ->
            progress += downloaded to total
        }

        assertEquals("apk-content-123", target.readText())
        assertFalse(File(dir, "update.apk.part").exists())
        assertEquals(target.length(), progress.last().first)
        assertEquals(target.length(), progress.last().second)
    }

    @Test
    fun `http error leaves no apk or part file`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(404).body("not found").build())
        val target = File(dir, "update.apk")

        val failed = runCatching {
            downloadApkFile(client, server.url("/app.apk").toString(), target, "UpWatch/test") { _, _ -> }
        }.exceptionOrNull()

        assertTrue(failed is IOException)
        assertFalse(target.exists())
        assertFalse(File(dir, "update.apk.part").exists())
    }

    @Test
    fun `download fraction clamps and handles unknown total`() {
        val half = UpdateDownloadState.Downloading(50, 100).fraction!!
        assertEquals(0.5f, half, 0.0001f)
        val full = UpdateDownloadState.Downloading(200, 100).fraction!!
        assertEquals(1f, full, 0.0001f)
        assertNull(UpdateDownloadState.Downloading(50, null).fraction)
        assertNull(UpdateDownloadState.Downloading(50, 0).fraction)
    }
}
