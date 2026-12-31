package com.upwatch.app.data.repository

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tes cleanup retensi FR-13 lewat repository: hapus check lama & insiden selesai lama, sisakan yang berjalan/batas. */
class RetentionCleanupTest {

    private val dao = FakeUpWatchDao()
    private val now = 1_800_000_000_000L
    private val dayMs = 86_400_000L
    private val cutoff = now - 30 * dayMs

    private suspend fun addMonitor(repo: MonitorRepository, name: String): Long = repo.addMonitor(
        Monitor(
            name = name,
            type = MonitorType.HTTP,
            target = "https://$name.id",
            createdAt = 1L,
        ),
    )

    @Test
    fun `cleanup removes old checks and completed incidents but keeps boundary and open incidents`() = runTest {
        val repo = createRepository(
            dao = dao,
            checker = LambdaChecker { CheckResult(timestamp = now, isSuccess = true, statusCode = 200) },
        )
        val firstId = addMonitor(repo, "pertama")
        val secondId = addMonitor(repo, "kedua")

        dao.insert(CheckResultEntity(monitorId = firstId, timestamp = cutoff - 1L, isSuccess = true))
        dao.insert(CheckResultEntity(monitorId = firstId, timestamp = cutoff, isSuccess = true))
        dao.insert(CheckResultEntity(monitorId = secondId, timestamp = now, isSuccess = false, errorType = "TIMEOUT"))

        dao.insert(
            IncidentEntity(
                monitorId = firstId,
                startedAt = cutoff - 2 * dayMs,
                endedAt = cutoff - 1L,
                reason = "TIMEOUT",
            ),
        )
        dao.insert(
            IncidentEntity(
                monitorId = firstId,
                startedAt = cutoff - dayMs,
                endedAt = cutoff,
                reason = "DNS",
            ),
        )
        dao.insert(
            IncidentEntity(
                monitorId = secondId,
                startedAt = cutoff - 5 * dayMs,
                endedAt = null,
                reason = "CONNECTION",
            ),
        )

        val deleted = repo.cleanupOldData(cutoff)

        assertEquals(2, deleted)
        assertEquals(1, dao.checkCount(firstId))
        assertEquals(1, dao.checkCount(secondId))
        assertEquals(listOf(cutoff), dao.checksFor(firstId).map { it.timestamp })

        val firstIncidents = dao.incidentsFor(firstId)
        assertEquals(1, firstIncidents.size)
        assertEquals(cutoff, firstIncidents.single().endedAt)
        val secondIncidents = dao.incidentsFor(secondId)
        assertEquals(1, secondIncidents.size)
        assertNull(secondIncidents.single().endedAt)
    }
}
