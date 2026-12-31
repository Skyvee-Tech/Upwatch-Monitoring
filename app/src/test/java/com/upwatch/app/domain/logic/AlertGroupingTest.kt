package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes pengelompokan "Hari ini / Sebelumnya" dengan batas tengah malam zona perangkat (PRD §9.4 & §16). */
class AlertGroupingTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val now = ZonedDateTime.of(2026, 12, 29, 16, 0, 0, 0, jakarta).toInstant().toEpochMilli()

    private fun alert(id: Long, type: AlertType, time: ZonedDateTime) = AlertEvent(
        id = id,
        monitorName = "monitor-$id",
        type = type,
        title = "Judul $id",
        message = "Pesan $id",
        timestamp = time.toInstant().toEpochMilli(),
        isRead = false,
    )

    @Test
    fun `groups today and earlier preserving order`() {
        val alerts = listOf(
            alert(1, AlertType.DOWN, ZonedDateTime.of(2026, 12, 29, 9, 41, 0, 0, jakarta)),
            alert(2, AlertType.SLOW, ZonedDateTime.of(2026, 12, 29, 0, 5, 0, 0, jakarta)),
            alert(3, AlertType.RECOVERED, ZonedDateTime.of(2026, 12, 28, 21, 40, 0, 0, jakarta)),
            alert(4, AlertType.RECOVERED, ZonedDateTime.of(2026, 12, 26, 16, 20, 0, 0, jakarta)),
        )
        val groups = AlertGrouping.group(alerts, now, jakarta)
        assertEquals(listOf("Hari ini", "Sebelumnya"), groups.map { it.title })
        assertEquals(listOf(1L, 2L), groups[0].alerts.map { it.id })
        assertEquals(listOf(3L, 4L), groups[1].alerts.map { it.id })
    }

    @Test
    fun `uses device timezone for midnight boundary`() {
        // 28 Des 17:30 UTC = 29 Des 00:30 WIB -> masih "Hari ini" di zona perangkat.
        val instant = java.time.Instant.parse("2026-12-28T17:30:00Z")
        val event = AlertEvent(
            id = 9,
            monitorName = "api.example.com",
            type = AlertType.SSL_EXPIRING,
            title = "SSL",
            message = "Sisa 6 hari",
            timestamp = instant.toEpochMilli(),
        )
        val groups = AlertGrouping.group(listOf(event), now, jakarta)
        assertEquals(1, groups.size)
        assertEquals("Hari ini", groups[0].title)

        val utcGroups = AlertGrouping.group(listOf(event), now, ZoneId.of("UTC"))
        assertEquals("Sebelumnya", utcGroups.single().title)
    }

    @Test
    fun `omits empty groups`() {
        val onlyEarlier = listOf(alert(1, AlertType.RECOVERED, ZonedDateTime.of(2026, 12, 20, 10, 0, 0, 0, jakarta)))
        val groups = AlertGrouping.group(onlyEarlier, now, jakarta)
        assertEquals(listOf("Sebelumnya"), groups.map { it.title })
        assertEquals(emptyList<AlertGroup>(), AlertGrouping.group(emptyList(), now, jakarta))
    }

    @Test
    fun `section summary says pemulihan only when all recovered`() {
        val down = alert(1, AlertType.DOWN, ZonedDateTime.of(2026, 12, 29, 9, 0, 0, 0, jakarta))
        val recovered = alert(2, AlertType.RECOVERED, ZonedDateTime.of(2026, 12, 28, 9, 0, 0, 0, jakarta))
        assertEquals("1 peringatan", AlertGrouping.sectionSummary(listOf(down)))
        assertEquals("1 pemulihan", AlertGrouping.sectionSummary(listOf(recovered)))
        assertEquals("3 peringatan", AlertGrouping.sectionSummary(listOf(down, recovered, down)))
    }

    @Test
    fun `date label shows Kemarin or short Indonesian date`() {
        val yesterday = ZonedDateTime.of(2026, 12, 28, 21, 40, 0, 0, jakarta).toInstant().toEpochMilli()
        val older = ZonedDateTime.of(2026, 12, 26, 16, 20, 0, 0, jakarta).toInstant().toEpochMilli()
        assertEquals("Kemarin", AlertGrouping.dateLabel(yesterday, now, jakarta))
        assertEquals("26 Des", AlertGrouping.dateLabel(older, now, jakarta))
    }
}
