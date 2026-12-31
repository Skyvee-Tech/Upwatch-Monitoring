package com.upwatch.app.data.export

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.domain.logic.MiniJson
import com.upwatch.app.domain.logic.asJsonArray
import com.upwatch.app.domain.logic.asJsonObject
import com.upwatch.app.domain.logic.jsonString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes penulis CSV/JSON streaming ekspor data (PRD §14.4 & §16). */
class ExportWriterTest {

    private val timestamp = 1_798_000_000_000L // 2026-12-22T...Z

    @Test
    fun `csv writes exact header and check rows`() {
        val out = StringBuilder()
        ExportCsv.writeHeader(out)
        ExportCsv.writeCheck(
            out,
            monitorName = "api.example.com",
            check = CheckResultEntity(
                monitorId = 3,
                timestamp = timestamp,
                isSuccess = true,
                statusCode = 200,
                responseTimeMs = 142,
                errorType = null,
                attempts = 1,
            ),
        )
        ExportCsv.writeCheck(
            out,
            monitorName = "blog.example.org",
            check = CheckResultEntity(
                monitorId = 1,
                timestamp = timestamp + 60_000,
                isSuccess = false,
                statusCode = null,
                responseTimeMs = null,
                errorType = "TIMEOUT",
                attempts = 3,
            ),
        )
        val lines = out.toString().trimEnd('\n').split('\n')
        assertEquals("monitor,timestamp_iso8601,sukses,status_code,response_ms,error_type", lines[0])
        assertEquals("api.example.com,2026-12-23T04:26:40Z,true,200,142,", lines[1])
        assertEquals("blog.example.org,2026-12-23T04:27:40Z,false,,,TIMEOUT", lines[2])
    }

    @Test
    fun `csv escapes comma quote and newline in monitor names`() {
        assertEquals("biasa", ExportCsv.escape("biasa"))
        assertEquals("\"a,b\"", ExportCsv.escape("a,b"))
        assertEquals("\"kata \"\"kutip\"\"\"", ExportCsv.escape("kata \"kutip\""))
        assertEquals("\"baris1\nbaris2\"", ExportCsv.escape("baris1\nbaris2"))

        val out = StringBuilder()
        ExportCsv.writeCheck(
            out,
            monitorName = "Web, \"Utama\"",
            check = CheckResultEntity(
                monitorId = 1,
                timestamp = timestamp,
                isSuccess = false,
                errorType = "HTTP_STATUS",
            ),
        )
        assertTrue(out.startsWith("\"Web, \"\"Utama\"\"\","))
    }

    @Test
    fun `json stream produces valid json with config checks and incidents`() {
        val options = ExportOptions(
            json = true,
            includeChecks = true,
            includeConfig = true,
            includeIncidents = true,
            fromMillis = timestamp - 1_000,
            toMillis = timestamp + 86_400_000,
        )
        val out = StringBuilder()
        val stream = ExportJsonStream(out)
        stream.begin(exportedAtMillis = timestamp + 5_000, versionName = "1.2.0", options = options)
        stream.writeGroups(listOf(GroupEntity(id = 1, name = "Website", iconKey = "language", sortOrder = 0, isDefault = true)))
        stream.writeMonitors(
            listOf(
                MonitorEntity(
                    id = 1,
                    name = "api.example.com",
                    type = "HTTP",
                    target = "https://api.example.com/health",
                    groupId = 1,
                    currentStatus = "UP",
                    lastCheckedAt = timestamp,
                    lastResponseTimeMs = 142,
                    createdAt = timestamp - 100_000,
                ),
            ),
        )
        stream.beginChecks()
        stream.writeCheck(
            "api.example.com",
            CheckResultEntity(monitorId = 1, timestamp = timestamp, isSuccess = true, statusCode = 200, responseTimeMs = 142),
        )
        stream.writeCheck(
            "api.example.com",
            CheckResultEntity(monitorId = 1, timestamp = timestamp + 1_000, isSuccess = false, errorType = "TIMEOUT", attempts = 3),
        )
        stream.endChecks()
        stream.beginIncidents()
        stream.writeIncident(
            "api.example.com",
            IncidentEntity(monitorId = 1, startedAt = timestamp, endedAt = timestamp + 60_000, reason = "TIMEOUT"),
        )
        stream.endIncidents()
        stream.end()

        val root = MiniJson.parse(out.toString()).asJsonObject()
        assertNotNull(root)
        assertEquals("UpWatch", root!!["app"].asJsonObject()!!.jsonString("name"))
        assertEquals("1.2.0", root["app"].asJsonObject()!!.jsonString("version"))
        assertEquals("Website", root["groups"].asJsonArray()!![0].asJsonObject()!!.jsonString("name"))
        val monitor = root["monitors"].asJsonArray()!![0].asJsonObject()!!
        assertEquals("api.example.com", monitor.jsonString("name"))
        assertEquals("https://api.example.com/health", monitor.jsonString("target"))
        assertEquals(1L, monitor["groupId"])
        val checks = root["checks"].asJsonArray()!!
        assertEquals(2, checks.size)
        assertEquals("TIMEOUT", checks[1].asJsonObject()!!.jsonString("errorType"))
        val incident = root["incidents"].asJsonArray()!![0].asJsonObject()!!
        assertEquals(60_000L, incident["durationMs"])
        // Tidak ada field rahasia yang ikut terekspor.
        val text = out.toString()
        assertFalse(text.contains("token", ignoreCase = true))
        assertFalse(text.contains("webhook", ignoreCase = true))
    }

    @Test
    fun `json stream handles empty lists and missing optional values`() {
        val options = ExportOptions(
            json = true,
            includeChecks = true,
            includeConfig = false,
            includeIncidents = false,
            fromMillis = timestamp,
            toMillis = timestamp + 1,
        )
        val out = StringBuilder()
        val stream = ExportJsonStream(out)
        stream.begin(timestamp, "1.2.0", options)
        stream.beginChecks()
        stream.writeCheck("Tanpa Data", CheckResultEntity(monitorId = 7, timestamp = timestamp, isSuccess = false))
        stream.endChecks()
        stream.end()
        val root = MiniJson.parse(out.toString()).asJsonObject()!!
        assertEquals(1, root["checks"].asJsonArray()!!.size)
        val row = root["checks"].asJsonArray()!![0].asJsonObject()!!
        assertTrue(row.containsKey("statusCode"))
        assertEquals(null, row["statusCode"])
        assertFalse(root.containsKey("monitors"))
        assertFalse(root.containsKey("incidents"))
    }
}
