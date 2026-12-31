package com.upwatch.app.data.repository

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes "Hapus semua riwayat" (FR-12/FR-13): monitor tetap ada, riwayat & insiden hilang, status kembali belum dicek. */
class ClearHistoryTest {

    @Test
    fun `clearAllHistory deletes checks and incidents and resets monitor runtime state`() = runTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(
            dao = dao,
            checker = LambdaChecker { com.upwatch.app.domain.model.CheckResult(timestamp = 1_000L, isSuccess = true) },
        )
        val id = repo.addMonitor(
            Monitor(
                name = "Website",
                type = MonitorType.HTTP,
                target = "https://contoh.id",
                currentStatus = MonitorStatus.DOWN,
                consecutiveFailures = 2,
                lastCheckedAt = 5_000L,
                lastStatusChangeAt = 4_000L,
                lastResponseTimeMs = 321,
                sortOrder = 3,
                createdAt = 100L,
            ),
        )
        val otherId = repo.addMonitor(
            Monitor(
                name = "API",
                type = MonitorType.TCP,
                target = "api.contoh.id:443",
                createdAt = 200L,
            ),
        )
        dao.insert(CheckResultEntity(monitorId = id, timestamp = 1_000L, isSuccess = true, responseTimeMs = 100))
        dao.insert(CheckResultEntity(monitorId = otherId, timestamp = 2_000L, isSuccess = false, errorType = "TIMEOUT"))
        dao.insert(IncidentEntity(monitorId = id, startedAt = 3_000L, endedAt = 4_000L, reason = "TIMEOUT"))
        dao.insert(IncidentEntity(monitorId = id, startedAt = 4_500L, endedAt = null, reason = "TIMEOUT"))

        repo.clearAllHistory()

        assertEquals(2, dao.monitorCount())
        assertEquals(0, dao.checkCount())
        assertTrue(dao.incidentsFor(id).isEmpty())

        val stored = dao.getById(id)!!
        assertEquals("Website", stored.name)
        assertEquals("https://contoh.id", stored.target)
        assertTrue(stored.isActive)
        assertEquals(3, stored.sortOrder)
        assertEquals(100L, stored.createdAt)
        assertEquals("UNKNOWN", stored.currentStatus)
        assertEquals(0, stored.consecutiveFailures)
        assertNull(stored.lastCheckedAt)
        assertNull(stored.lastStatusChangeAt)
        assertNull(stored.lastResponseTimeMs)
        assertFalse(stored.currentStatus == "DOWN")
    }
}
