package com.upwatch.app.data.repository

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.WeekdayHourFailures
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/** Tes MonitorRepository: CRUD, alur check + insiden + Mutex, dan semua query agregasi §6. */
class MonitorRepositoryTest {

    private val dao = FakeUpWatchDao()

    private fun monitor(
        name: String = "Website",
        type: MonitorType = MonitorType.HTTP,
        target: String = "https://example.com",
        isActive: Boolean = true,
        currentStatus: MonitorStatus = MonitorStatus.UNKNOWN,
        failureThreshold: Int = 1,
        slowThresholdMs: Int = 2_000,
        consecutiveFailures: Int = 0,
        lastCheckedAt: Long? = null,
        lastStatusChangeAt: Long? = null,
    ) = Monitor(
        name = name,
        type = type,
        target = target,
        httpMethod = HttpMethod.GET,
        isActive = isActive,
        currentStatus = currentStatus,
        failureThreshold = failureThreshold,
        slowThresholdMs = slowThresholdMs,
        consecutiveFailures = consecutiveFailures,
        lastCheckedAt = lastCheckedAt,
        lastStatusChangeAt = lastStatusChangeAt,
        createdAt = 100L,
    )

    private fun success(timestamp: Long, responseTimeMs: Int = 120) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = responseTimeMs,
    )

    private fun failure(timestamp: Long, errorType: CheckErrorType = CheckErrorType.TIMEOUT) = CheckResult(
        timestamp = timestamp,
        isSuccess = false,
        errorType = errorType,
        errorMessage = "Gagal",
    )

    private suspend fun insertRawCheck(
        monitorId: Long,
        timestamp: Long,
        isSuccess: Boolean,
        responseTimeMs: Int? = null,
        errorType: CheckErrorType? = null,
    ) {
        dao.insert(
            CheckResultEntity(
                monitorId = monitorId,
                timestamp = timestamp,
                isSuccess = isSuccess,
                responseTimeMs = responseTimeMs,
                errorType = errorType?.name,
                attempts = 1,
            ),
        )
    }

    // --- CRUD ---

    @Test
    fun `crud adds updates lists activates and deletes monitor`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })

        val id = repo.addMonitor(monitor())
        assertEquals(1L, id)
        assertEquals("Website", repo.getMonitor(id)!!.name)
        assertEquals(1, repo.observeMonitors().first().size)
        assertEquals("Website", repo.observeMonitor(id).first()!!.name)

        val updated = repo.getMonitor(id)!!.copy(name = "Website Baru", keyword = "ok")
        repo.updateMonitor(updated)
        assertEquals("Website Baru", repo.getMonitor(id)!!.name)
        assertEquals("ok", repo.getMonitor(id)!!.keyword)

        repo.setMonitorActive(id, false)
        assertFalse(repo.getMonitor(id)!!.isActive)
        repo.setMonitorActive(id, true)
        assertTrue(repo.getMonitor(id)!!.isActive)

        repo.deleteMonitor(id)
        assertNull(repo.getMonitor(id))
        assertTrue(repo.observeMonitors().first().isEmpty())
    }

    // --- Alur check + evaluasi + insiden ---

    @Test
    fun `successful check saves result updates monitor and emits none`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(timestamp = 5_000L, responseTimeMs = 120) })
        val id = repo.addMonitor(monitor())

        val outcome = repo.checkMonitor(id)

        assertTrue(outcome is CheckRunResult.Completed)
        outcome as CheckRunResult.Completed
        assertTrue(outcome.result.isSuccess)
        assertEquals(1, outcome.result.attempts)
        assertEquals(MonitorEvent.None, outcome.event)
        assertEquals(MonitorStatus.UP, outcome.monitor.currentStatus)
        assertEquals(5_000L, outcome.monitor.lastCheckedAt)
        assertEquals(5_000L, outcome.monitor.lastStatusChangeAt)
        assertEquals(120, outcome.monitor.lastResponseTimeMs)
        assertEquals(0, outcome.monitor.consecutiveFailures)

        val saved = repo.getMonitor(id)!!
        assertEquals(MonitorStatus.UP, saved.currentStatus)
        val check = dao.checksFor(id).single()
        assertEquals(5_000L, check.timestamp)
        assertTrue(check.isSuccess)
        assertEquals(200, check.statusCode)
        assertEquals(120, check.responseTimeMs)
        assertEquals(1, check.attempts)
        assertTrue(dao.incidentsFor(id).isEmpty())
    }

    @Test
    fun `failure reaching threshold opens incident with error type reason`() = runTest {
        val repo = createRepository(dao, LambdaChecker { failure(timestamp = 5_000L) })
        val id = repo.addMonitor(monitor(currentStatus = MonitorStatus.UP, lastStatusChangeAt = 1_000L))

        val outcome = repo.checkMonitor(id) as CheckRunResult.Completed

        assertEquals(MonitorEvent.WentDown, outcome.event)
        assertEquals(3, outcome.result.attempts)
        assertEquals(MonitorStatus.DOWN, outcome.monitor.currentStatus)
        assertEquals(1, outcome.monitor.consecutiveFailures)
        assertNull(outcome.monitor.lastResponseTimeMs)
        assertEquals(5_000L, outcome.monitor.lastStatusChangeAt)

        val check = dao.checksFor(id).single()
        assertEquals(3, check.attempts)
        assertEquals("TIMEOUT", check.errorType)
        assertEquals(MonitorStatus.DOWN, repo.getMonitor(id)!!.currentStatus)

        val incident = dao.incidentsFor(id).single()
        assertEquals(5_000L, incident.startedAt)
        assertNull(incident.endedAt)
        assertEquals("TIMEOUT", incident.reason)
    }

    @Test
    fun `failure below threshold records check without opening incident`() = runTest {
        val repo = createRepository(dao, LambdaChecker { failure(timestamp = 5_000L) })
        val id = repo.addMonitor(
            monitor(
                currentStatus = MonitorStatus.UP,
                failureThreshold = 2,
                lastStatusChangeAt = 1_000L,
            ),
        )

        val outcome = repo.checkMonitor(id) as CheckRunResult.Completed

        assertEquals(MonitorEvent.None, outcome.event)
        assertEquals(MonitorStatus.UP, outcome.monitor.currentStatus)
        assertEquals(1, outcome.monitor.consecutiveFailures)
        assertEquals(1_000L, outcome.monitor.lastStatusChangeAt)
        assertEquals(1, dao.checkCount(id))
        assertTrue(dao.incidentsFor(id).isEmpty())
    }

    @Test
    fun `down monitor stays down without creating another incident`() = runTest {
        val repo = createRepository(dao, LambdaChecker { failure(timestamp = 5_000L) })
        val id = repo.addMonitor(monitor(currentStatus = MonitorStatus.UP, lastStatusChangeAt = 1_000L))

        val first = repo.checkMonitor(id) as CheckRunResult.Completed
        assertEquals(MonitorEvent.WentDown, first.event)

        val second = repo.checkMonitor(id) as CheckRunResult.Completed
        assertEquals(MonitorEvent.None, second.event)
        assertEquals(MonitorStatus.DOWN, second.monitor.currentStatus)
        assertEquals(2, second.monitor.consecutiveFailures)
        assertEquals(2, dao.checkCount(id))
        assertEquals(1, dao.incidentsFor(id).size)
    }

    @Test
    fun `recovery closes open incident and returns recovered duration`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(timestamp = 70_000L, responseTimeMs = 150) })
        val id = repo.addMonitor(
            monitor(
                currentStatus = MonitorStatus.DOWN,
                consecutiveFailures = 2,
                lastStatusChangeAt = 10_000L,
            ),
        )
        dao.insert(
            IncidentEntity(
                monitorId = id,
                startedAt = 10_000L,
                endedAt = null,
                reason = "TIMEOUT",
            ),
        )

        val outcome = repo.checkMonitor(id) as CheckRunResult.Completed

        assertEquals(MonitorEvent.Recovered(downDurationMs = 60_000L), outcome.event)
        assertEquals(MonitorStatus.UP, outcome.monitor.currentStatus)
        assertEquals(0, outcome.monitor.consecutiveFailures)
        assertEquals(70_000L, outcome.monitor.lastStatusChangeAt)
        assertEquals(70_000L, dao.incidentsFor(id).single().endedAt)
    }

    @Test
    fun `offline check returns skipped offline without saving anything`() = runTest {
        val checker = LambdaChecker { error("checker tidak boleh dipanggil saat offline") }
        val repo = createRepository(dao, checker, online = false)
        val id = repo.addMonitor(monitor(currentStatus = MonitorStatus.UP, lastCheckedAt = 500L))

        val outcome = repo.checkMonitor(id)

        assertEquals(CheckRunResult.SkippedOffline, outcome)
        assertEquals(0, checker.calls)
        assertEquals(0, dao.checkCount(id))
        assertEquals(500L, repo.getMonitor(id)!!.lastCheckedAt)
        assertTrue(dao.incidentsFor(id).isEmpty())
    }

    @Test
    fun `paused monitor is skipped without calling checker`() = runTest {
        val checker = LambdaChecker { error("checker tidak boleh dipanggil untuk monitor paused") }
        val repo = createRepository(dao, checker)
        val id = repo.addMonitor(monitor(isActive = false))

        val outcome = repo.checkMonitor(id)

        assertEquals(CheckRunResult.SkippedPaused, outcome)
        assertEquals(0, checker.calls)
        assertEquals(0, dao.checkCount(id))
    }

    @Test
    fun `monitor deleted during check is not saved and does not crash`() = runTest {
        val checker = LambdaChecker { m ->
            dao.deleteById(m.id)
            success(timestamp = 5_000L)
        }
        val repo = createRepository(dao, checker)
        val id = repo.addMonitor(monitor())

        val outcome = repo.checkMonitor(id)

        assertEquals(CheckRunResult.MonitorDeleted, outcome)
        assertEquals(0, dao.checkCount())
        assertNull(repo.getMonitor(id))
        assertTrue(dao.incidentsFor(id).isEmpty())
    }

    @Test
    fun `missing monitor returns monitor deleted without calling checker`() = runTest {
        val checker = LambdaChecker { error("tidak boleh dipanggil") }
        val repo = createRepository(dao, checker)

        val outcome = repo.checkMonitor(999L)

        assertEquals(CheckRunResult.MonitorDeleted, outcome)
        assertEquals(0, checker.calls)
    }

    @Test
    fun `concurrent checks on same monitor are serialized by per-monitor mutex`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0
        var started = 0
        val checker = LambdaChecker {
            started++
            active++
            maxActive = maxOf(maxActive, active)
            gate.await()
            active--
            success(timestamp = 1_000L + started, responseTimeMs = 50)
        }
        val repo = createRepository(dao, checker)
        val id = repo.addMonitor(monitor())

        val first = async { repo.checkMonitor(id) }
        runCurrent()
        assertEquals(1, started)

        val second = async { repo.checkMonitor(id) }
        runCurrent()
        // Panggilan kedua masih nunggu Mutex monitor yang sama.
        assertEquals(1, started)

        gate.complete(Unit)
        val firstOutcome = first.await()
        val secondOutcome = second.await()

        assertTrue(firstOutcome is CheckRunResult.Completed)
        assertTrue(secondOutcome is CheckRunResult.Completed)
        assertEquals(2, started)
        assertEquals(1, maxActive)
        assertEquals(2, dao.checkCount(id))
    }

    @Test
    fun `different monitors can be checked in parallel`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0
        var started = 0
        val checker = LambdaChecker {
            started++
            active++
            maxActive = maxOf(maxActive, active)
            gate.await()
            active--
            success(timestamp = 1_000L + started, responseTimeMs = 50)
        }
        val repo = createRepository(dao, checker)
        val firstId = repo.addMonitor(monitor(name = "A"))
        val secondId = repo.addMonitor(monitor(name = "B"))

        val first = async { repo.checkMonitor(firstId) }
        val second = async { repo.checkMonitor(secondId) }
        runCurrent()

        assertEquals(2, started)
        assertEquals(2, maxActive)

        gate.complete(Unit)
        first.await()
        second.await()
        assertEquals(2, dao.checkCount())
    }

    // --- Query agregasi §6 ---

    @Test
    fun `uptimePercent handles no data all success mixture and since cutoff`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor())
        val noDataId = repo.addMonitor(monitor(name = "Kosong"))
        val allOkId = repo.addMonitor(monitor(name = "Semua OK"))

        insertRawCheck(id, timestamp = 500L, isSuccess = false)
        insertRawCheck(id, timestamp = 1_000L, isSuccess = true)
        insertRawCheck(id, timestamp = 2_000L, isSuccess = false)
        insertRawCheck(id, timestamp = 3_000L, isSuccess = true)
        insertRawCheck(id, timestamp = 4_000L, isSuccess = true)
        insertRawCheck(allOkId, timestamp = 1_500L, isSuccess = true)
        insertRawCheck(allOkId, timestamp = 2_500L, isSuccess = true)

        assertNull(repo.uptimePercent(noDataId, 0L))
        assertEquals(100.0, repo.uptimePercent(allOkId, 0L)!!, 0.0001)
        assertEquals(75.0, repo.uptimePercent(id, 1_000L)!!, 0.0001)
    }

    @Test
    fun `responseStats computes avg min max p95 from successful responses`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor())
        val noDataId = repo.addMonitor(monitor(name = "Kosong"))

        for (value in 1..20) {
            insertRawCheck(id, timestamp = value.toLong(), isSuccess = true, responseTimeMs = value)
        }
        // Gagal yang punya responseTimeMs dan sukses tanpa responseTimeMs harus diabaikan.
        insertRawCheck(id, timestamp = 21L, isSuccess = false, responseTimeMs = 999)
        insertRawCheck(id, timestamp = 22L, isSuccess = true, responseTimeMs = null)

        val stats = repo.responseStats(id, 1L)!!
        assertEquals(10.5, stats.averageMs, 0.0001)
        assertEquals(1, stats.minMs)
        assertEquals(20, stats.maxMs)
        assertEquals(19, stats.p95Ms)

        val sinceEleven = repo.responseStats(id, 11L)!!
        assertEquals(15.5, sinceEleven.averageMs, 0.0001)
        assertEquals(11, sinceEleven.minMs)
        assertEquals(20, sinceEleven.maxMs)
        assertEquals(20, sinceEleven.p95Ms)

        assertNull(repo.responseStats(noDataId, 0L))
    }

    @Test
    fun `recentChecks returns newest first and respects limit`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor())
        insertRawCheck(id, timestamp = 100L, isSuccess = true, responseTimeMs = 10)
        insertRawCheck(id, timestamp = 300L, isSuccess = true, responseTimeMs = 30)
        insertRawCheck(id, timestamp = 200L, isSuccess = true, responseTimeMs = 20)
        insertRawCheck(id, timestamp = 400L, isSuccess = true, responseTimeMs = 40)

        assertEquals(listOf(400L, 300L), repo.recentChecks(id, limit = 2).map { it.timestamp })
        assertEquals(listOf(400L, 300L, 200L, 100L), repo.recentChecks(id).map { it.timestamp })
    }

    @Test
    fun `series downsamples checks using monitor slow threshold`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor(slowThresholdMs = 1_000))
        insertRawCheck(id, timestamp = 100L, isSuccess = true, responseTimeMs = 100)
        insertRawCheck(id, timestamp = 200L, isSuccess = false)
        insertRawCheck(id, timestamp = 1_200L, isSuccess = true, responseTimeMs = 1_500)
        insertRawCheck(id, timestamp = 2_200L, isSuccess = true, responseTimeMs = 300)

        val buckets = repo.series(id, sinceMillis = 0L, bucketCount = 4, untilMillis = 4_000L)

        assertEquals(4, buckets.size)
        assertEquals(
            listOf(BucketStatus.DOWN, BucketStatus.DEGRADED, BucketStatus.UP, BucketStatus.NODATA),
            buckets.map { it.status },
        )
        assertEquals(2, buckets[0].checkCount)
        assertEquals(100.0, buckets[0].averageResponseMs!!, 0.0001)
        assertEquals(1, buckets[1].checkCount)
        assertEquals(1_500.0, buckets[1].averageResponseMs!!, 0.0001)
        assertEquals(1, buckets[2].checkCount)
        assertEquals(300.0, buckets[2].averageResponseMs!!, 0.0001)
        assertNull(buckets[3].averageResponseMs)
    }

    @Test
    fun `incidents and allIncidents return mapped sorted lists`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val firstId = repo.addMonitor(monitor(name = "A"))
        val secondId = repo.addMonitor(monitor(name = "B"))
        dao.insert(IncidentEntity(monitorId = firstId, startedAt = 100L, endedAt = 200L, reason = "TIMEOUT"))
        dao.insert(IncidentEntity(monitorId = firstId, startedAt = 300L, endedAt = null, reason = "DNS"))
        dao.insert(IncidentEntity(monitorId = secondId, startedAt = 250L, endedAt = 260L, reason = "CONNECTION"))

        val firstIncidents = repo.incidents(firstId)
        assertEquals(listOf(300L, 100L), firstIncidents.map { it.startedAt })
        assertNull(firstIncidents.first().endedAt)
        assertEquals("DNS", firstIncidents.first().reason)
        assertEquals(200L, firstIncidents.last().endedAt)

        val since = repo.allIncidents(150L)
        assertEquals(listOf(300L, 250L), since.map { it.startedAt })
        assertEquals(3, repo.allIncidents(0L).size)
    }

    @Test
    fun `failuresByWeekdayHour groups failed checks in requested timezone`() = runTest {
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor())
        val zone = ZoneId.of("Asia/Jakarta")
        fun ts(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
            ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

        // 5 Jan 2026 = Senin, 11 Jan 2026 = Minggu.
        insertRawCheck(id, ts(2026, 1, 5, 10, 30), isSuccess = false, errorType = CheckErrorType.TIMEOUT)
        insertRawCheck(id, ts(2026, 1, 5, 10, 45), isSuccess = false, errorType = CheckErrorType.DNS)
        insertRawCheck(id, ts(2026, 1, 11, 23, 10), isSuccess = false, errorType = CheckErrorType.CONNECTION)
        insertRawCheck(id, ts(2026, 1, 5, 10, 0), isSuccess = true, responseTimeMs = 100)
        insertRawCheck(id, ts(2026, 1, 1, 10, 0), isSuccess = false, errorType = CheckErrorType.TIMEOUT)

        val cells = repo.failuresByWeekdayHour(ts(2026, 1, 4, 0, 0), zone)

        assertEquals(168, cells.size)
        assertEquals(3, cells.sumOf { it.failureCount })
        assertEquals(2, cells.single { it.dayOfWeek == 1 && it.hour == 10 }.failureCount)
        assertEquals(1, cells.single { it.dayOfWeek == 7 && it.hour == 23 }.failureCount)
        assertEquals(0, cells.single { it.dayOfWeek == 1 && it.hour == 9 }.failureCount)
        assertTrue(cells.all { it.dayOfWeek in 1..7 && it.hour in 0..23 })
        assertEquals(WeekdayHourFailures(1, 10, 2), cells.single { it.dayOfWeek == 1 && it.hour == 10 })
    }
}
