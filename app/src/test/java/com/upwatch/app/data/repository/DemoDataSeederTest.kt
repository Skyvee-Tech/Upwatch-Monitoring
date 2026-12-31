package com.upwatch.app.data.repository

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.testing.FakeDemoIdStore
import com.upwatch.app.testing.FakeSettingsStore
import com.upwatch.app.testing.FakeUpWatchDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Tes DemoDataSeeder FR-14: isi data demo realistis, tidak menghapus data user, dan hapus data demo. */
class DemoDataSeederTest {

    private val dao = FakeUpWatchDao()
    private val idStore = FakeDemoIdStore()
    private val fixedNow = Instant.parse("2026-12-15T10:00:00Z").toEpochMilli()
    private val dayMs = 24L * 60L * 60L * 1_000L

    private fun seeder() = DemoDataSeeder(
        monitorDao = dao,
        checkResultDao = dao,
        incidentDao = dao,
        demoIdStore = idStore,
    )

    @Test
    fun `seed creates demo monitors with history incidents and required states`() = runTest {
        val ids = seeder().seedDemoData(fixedNow)

        assertEquals(6, ids.size)
        assertEquals(ids.toSet(), idStore.ids)
        val monitors = dao.getAll()
        assertEquals(6, monitors.size)
        assertEquals(ids.toSet(), monitors.map { it.id }.toSet())

        // Wajib ada HTTP & TCP, satu paused, satu DEGRADED, satu DOWN.
        assertTrue(monitors.any { it.type == MonitorType.HTTP.name })
        assertTrue(monitors.any { it.type == MonitorType.TCP.name })
        val paused = monitors.single { !it.isActive }
        val degraded = monitors.single { it.isActive && it.currentStatus == MonitorStatus.DEGRADED.name }
        val down = monitors.single { it.isActive && it.currentStatus == MonitorStatus.DOWN.name }
        assertTrue(monitors.any { it.isActive && it.currentStatus == MonitorStatus.UP.name })
        assertEquals(MonitorStatus.UP.name, paused.currentStatus)

        // Monitor aktif punya riwayat ~7 hari yang berakhir dekat sekarang.
        for (monitor in monitors.filter { it.isActive }) {
            val checks = dao.checksFor(monitor.id)
            assertTrue(checks.isNotEmpty())
            assertTrue("riwayat ${monitor.name} harus ~7 hari", fixedNow - checks.first().timestamp >= 6 * dayMs)
            assertTrue(checks.last().timestamp <= fixedNow)
            assertEquals(checks.last().timestamp, monitor.lastCheckedAt)
            assertTrue(monitor.lastStatusChangeAt != null)
            assertTrue(monitor.createdAt <= checks.first().timestamp)
        }

        // Variasi respons realistis pada monitor UP (bukan nilai konstan).
        val upMonitor = monitors.first {
            it.isActive && it.currentStatus == MonitorStatus.UP.name && it.type == MonitorType.HTTP.name
        }
        val distinctResponses = dao.checksFor(upMonitor.id)
            .filter { it.isSuccess }
            .mapNotNull { it.responseTimeMs }
            .toSet()
        assertTrue(distinctResponses.size > 10)
        assertTrue(distinctResponses.all { it > 0 })
        assertNotNull(upMonitor.lastResponseTimeMs)

        // Monitor DEGRADED: check terakhir sukses tapi lambat di atas slowThresholdMs.
        val degradedChecks = dao.checksFor(degraded.id)
        assertTrue(degradedChecks.last().isSuccess)
        assertNotNull(degraded.lastResponseTimeMs)
        assertTrue(degraded.lastResponseTimeMs!! > degraded.slowThresholdMs)
        assertEquals(0, degraded.consecutiveFailures)

        // Monitor DOWN: check terakhir gagal dan punya insiden terbuka yang nyambung dengan lastStatusChangeAt.
        val downChecks = dao.checksFor(down.id)
        assertFalse(downChecks.last().isSuccess)
        assertTrue(down.consecutiveFailures >= down.failureThreshold)
        val openIncident = dao.incidentsFor(down.id).single { it.endedAt == null }
        assertEquals(down.lastStatusChangeAt, openIncident.startedAt)
        assertTrue(openIncident.reason.isNotBlank())

        // Monitor paused nggak dicek dalam 24 jam terakhir.
        val pausedChecks = dao.checksFor(paused.id)
        assertTrue(pausedChecks.isNotEmpty())
        assertTrue(pausedChecks.last().timestamp < fixedNow - dayMs)

        // Beberapa insiden: ada yang selesai, ada yang masih berlangsung.
        val allIncidents = ids.flatMap { dao.incidentsFor(it) }
        assertTrue("harus ada beberapa insiden, dapat ${allIncidents.size}", allIncidents.size >= 3)
        assertTrue(allIncidents.any { it.endedAt != null })
        assertTrue(allIncidents.any { it.endedAt == null })
        for (incident in allIncidents) {
            if (incident.endedAt != null) {
                assertTrue(incident.endedAt!! > incident.startedAt)
            }
            val hasFailedCheckDuringIncident = dao.checksFor(incident.monitorId).any { check ->
                !check.isSuccess &&
                    check.timestamp >= incident.startedAt &&
                    (incident.endedAt == null || check.timestamp < incident.endedAt)
            }
            assertTrue("insiden ${incident.id} harus punya check gagal", hasFailedCheckDuringIncident)
        }
    }

    @Test
    fun `seeding again replaces only previous demo data`() = runTest {
        val seeder = seeder()
        val firstIds = seeder.seedDemoData(fixedNow)
        val firstCheckCount = dao.checkCount()
        val userId = dao.insert(
            MonitorEntity(
                name = "Monitor Saya",
                type = MonitorType.HTTP.name,
                target = "https://contoh.id",
                createdAt = 1L,
            ),
        )
        dao.insert(
            CheckResultEntity(
                monitorId = userId,
                timestamp = 1L,
                isSuccess = true,
                responseTimeMs = 80,
                attempts = 1,
            ),
        )
        val userCheckCount = dao.checkCount(userId)

        val secondIds = seeder.seedDemoData(fixedNow)

        assertTrue(firstIds.intersect(secondIds.toSet()).isEmpty())
        firstIds.forEach { assertNull(dao.getById(it)) }
        assertEquals(secondIds.toSet(), idStore.ids)
        assertEquals(secondIds.size, 6)
        // 6 demo + 1 monitor user; jumlah check demo tidak dobel.
        assertEquals(7, dao.monitorCount())
        assertEquals(firstCheckCount, secondIds.sumOf { dao.checkCount(it) })
        assertNotNull(dao.getById(userId))
        assertEquals(userCheckCount, dao.checkCount(userId))
    }

    @Test
    fun `deleteDemoData removes only demo monitors and their history`() = runTest {
        val seeder = seeder()
        val demoIds = seeder.seedDemoData(fixedNow)
        val userId = dao.insert(
            MonitorEntity(
                name = "Monitor Saya",
                type = MonitorType.TCP.name,
                target = "127.0.0.1:8080",
                createdAt = 1L,
            ),
        )
        dao.insert(
            CheckResultEntity(
                monitorId = userId,
                timestamp = 2L,
                isSuccess = true,
                responseTimeMs = 20,
                attempts = 1,
            ),
        )

        val deleted = seeder.deleteDemoData()

        assertEquals(6, deleted)
        assertTrue(idStore.ids.isEmpty())
        demoIds.forEach { id ->
            assertNull(dao.getById(id))
            assertEquals(0, dao.checkCount(id))
            assertTrue(dao.incidentsFor(id).isEmpty())
        }
        assertNotNull(dao.getById(userId))
        assertEquals(1, dao.monitorCount())
        assertEquals(1, dao.checkCount(userId))
        assertEquals(0, seeder.deleteDemoData())
    }

    @Test
    fun `seed and delete toggle security demo and reset config plus secrets`() = runTest {
        val settings = FakeSettingsStore()
        val secrets = object : SecretStore {
            val map = mutableMapOf<String, String>()
            override fun get(key: String): String? = map[key]
            override fun put(key: String, value: String?) {
                if (value.isNullOrEmpty()) map.remove(key) else map[key] = value
            }
        }
        val seeder = DemoDataSeeder(
            monitorDao = dao,
            checkResultDao = dao,
            incidentDao = dao,
            demoIdStore = idStore,
            settingsStore = settings,
            secretStore = secrets,
        )
        settings.setSecurityConfig(SecurityConfig(blockAiScrapers = true, underAttackMode = true))
        SecurityProvider.entries.forEach { secrets.put(it.secretKey, "token-${it.name}") }

        seeder.seedDemoData(fixedNow)

        assertTrue(seeder.securityDemoActive.first())
        assertEquals(SecurityConfig(), settings.current.securityConfig)
        // Seed hanya mereset konfigurasi; token penyedia dibiarkan sampai user menghapus data demo.
        assertTrue(SecurityProvider.entries.all { secrets.get(it.secretKey) == "token-${it.name}" })

        settings.setSecurityConfig(SecurityConfig(blockAiScrapers = true))

        val deleted = seeder.deleteDemoData()

        assertEquals(6, deleted)
        assertFalse(seeder.securityDemoActive.first())
        assertEquals(SecurityConfig(), settings.current.securityConfig)
        assertTrue(SecurityProvider.entries.all { secrets.get(it.secretKey) == null })
    }
}
