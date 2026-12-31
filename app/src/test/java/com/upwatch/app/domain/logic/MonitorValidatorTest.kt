package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.MonitorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes validasi form Tambah/Ubah monitor sesuai FR-01 (TDD: ditulis sebelum MonitorValidator ada). */
class MonitorValidatorTest {

    private fun validate(
        name: String = "Website",
        type: MonitorType = MonitorType.HTTP,
        target: String = "https://contoh.id",
        timeout: String = "10000",
        statusMin: String = "200",
        statusMax: String = "399",
        slow: String = "2000",
        existing: List<Pair<MonitorType, String>> = emptyList(),
        isNew: Boolean = true,
        count: Int = 0,
    ): MonitorFormValidation = MonitorValidator.validate(
        name = name,
        type = type,
        target = target,
        timeoutText = timeout,
        statusMinText = statusMin,
        statusMaxText = statusMax,
        slowThresholdText = slow,
        existingTargets = existing,
        isNew = isNew,
        monitorCount = count,
    )

    @Test
    fun `http target without scheme is normalized with https`() {
        val domain = validate(target = "contoh.id")
        assertNull(domain.targetError)
        assertEquals("https://contoh.id", domain.normalizedTarget)

        val withPort = validate(target = "localhost:8080")
        assertNull(withPort.targetError)
        assertEquals("https://localhost:8080", withPort.normalizedTarget)
    }

    @Test
    fun `http target keeps explicit http or https scheme`() {
        assertEquals("http://contoh.id", validate(target = "http://contoh.id").normalizedTarget)
        assertEquals(
            "HTTPS://contoh.id/path?x=1",
            validate(target = "HTTPS://contoh.id/path?x=1").normalizedTarget,
        )
    }

    @Test
    fun `http target rejects unsupported scheme`() {
        assertEquals(
            MonitorFormError.UNSUPPORTED_SCHEME,
            validate(target = "ftp://contoh.id").targetError,
        )
        assertFalse(validate(target = "ftp://contoh.id").isValid)
    }

    @Test
    fun `http target requires a valid host`() {
        assertEquals(MonitorFormError.TARGET_REQUIRED, validate(target = "   ").targetError)
        assertEquals(MonitorFormError.INVALID_HTTP_TARGET, validate(target = "https://").targetError)
        assertEquals(MonitorFormError.INVALID_HTTP_TARGET, validate(target = "https://:8080").targetError)
        assertEquals(MonitorFormError.INVALID_HTTP_TARGET, validate(target = "contoh id").targetError)
    }

    @Test
    fun `http port must stay between 1 and 65535`() {
        assertEquals(MonitorFormError.INVALID_HTTP_TARGET, validate(target = "https://contoh.id:0").targetError)
        assertEquals(MonitorFormError.INVALID_HTTP_TARGET, validate(target = "https://contoh.id:65536").targetError)
        assertNull(validate(target = "https://contoh.id:65535").targetError)
        assertNull(validate(target = "contoh.id:8080").targetError)
    }

    @Test
    fun `http target accepts local ip path and ipv6`() {
        assertNull(validate(target = "http://192.168.1.10:8080/health").targetError)
        assertNull(validate(target = "https://[::1]:8443/api").targetError)
        assertNull(validate(target = "https://status.upwatch.id/x?y=1").targetError)
    }

    @Test
    fun `tcp target needs host and port`() {
        assertEquals(
            MonitorFormError.INVALID_TCP_TARGET,
            validate(type = MonitorType.TCP, target = "db.contoh.id").targetError,
        )
        assertEquals(
            MonitorFormError.INVALID_TCP_TARGET,
            validate(type = MonitorType.TCP, target = ":5432").targetError,
        )
        assertEquals(
            MonitorFormError.INVALID_TCP_TARGET,
            validate(type = MonitorType.TCP, target = "https://db.contoh.id:5432").targetError,
        )
    }

    @Test
    fun `tcp port must be numeric and within range`() {
        listOf("db:0", "db:65536", "db:abc", "db:+80", "db:-1", "db:").forEach { target ->
            assertEquals(
                target,
                MonitorFormError.INVALID_TCP_PORT,
                validate(type = MonitorType.TCP, target = target).targetError,
            )
        }
        assertNull(validate(type = MonitorType.TCP, target = "db:65535").targetError)
        assertNull(validate(type = MonitorType.TCP, target = "192.168.1.1:22").targetError)
    }

    @Test
    fun `tcp target accepts bracketed ipv6`() {
        val ipv6 = validate(type = MonitorType.TCP, target = "[::1]:5432")
        assertNull(ipv6.targetError)
        assertEquals("[::1]:5432", ipv6.normalizedTarget)

        assertEquals(
            MonitorFormError.INVALID_TCP_TARGET,
            validate(type = MonitorType.TCP, target = "[::1]").targetError,
        )
    }

    @Test
    fun `name is required and trimmed`() {
        assertEquals(MonitorFormError.NAME_REQUIRED, validate(name = "   ").nameError)
        val named = validate(name = "  Website  ")
        assertNull(named.nameError)
        assertEquals("Website", named.normalizedName)
    }

    @Test
    fun `advanced numeric fields are validated`() {
        assertEquals(MonitorFormError.INVALID_TIMEOUT, validate(timeout = "999").timeoutError)
        assertNull(validate(timeout = "1000").timeoutError)
        assertEquals(MonitorFormError.INVALID_TIMEOUT, validate(timeout = "60001").timeoutError)
        assertEquals(MonitorFormError.INVALID_TIMEOUT, validate(timeout = "").timeoutError)

        assertEquals(MonitorFormError.INVALID_STATUS_RANGE, validate(statusMin = "99").statusError)
        assertEquals(MonitorFormError.INVALID_STATUS_RANGE, validate(statusMax = "600").statusError)
        assertEquals(MonitorFormError.INVALID_STATUS_RANGE, validate(statusMin = "400", statusMax = "399").statusError)
        assertNull(validate(statusMin = "200", statusMax = "399").statusError)

        assertEquals(MonitorFormError.INVALID_SLOW_THRESHOLD, validate(slow = "99").slowThresholdError)
        assertNull(validate(slow = "100").slowThresholdError)
        assertEquals(MonitorFormError.INVALID_SLOW_THRESHOLD, validate(slow = "60001").slowThresholdError)
    }

    @Test
    fun `tcp ignores http-only status range validation`() {
        val tcp = validate(
            type = MonitorType.TCP,
            target = "db:5432",
            statusMin = "0",
            statusMax = "0",
        )
        assertNull(tcp.statusError)
        assertTrue(tcp.isValid)
    }

    @Test
    fun `duplicate target warns but keeps form valid`() {
        val duplicate = validate(
            target = "contoh.id",
            existing = listOf(MonitorType.HTTP to "https://contoh.id/"),
        )
        assertTrue(duplicate.duplicateWarning)
        assertTrue(duplicate.isValid)

        val duplicateTcp = validate(
            type = MonitorType.TCP,
            target = "DB.contoh.id:5432",
            existing = listOf(MonitorType.TCP to "db.contoh.id:5432"),
        )
        assertTrue(duplicateTcp.duplicateWarning)

        val different = validate(
            target = "contoh.id",
            existing = listOf(MonitorType.HTTP to "https://lain.id"),
        )
        assertFalse(different.duplicateWarning)
    }

    @Test
    fun `monitor limit applies only when adding`() {
        val adding = validate(count = MonitorValidator.MAX_MONITORS)
        assertTrue(adding.limitReached)
        assertFalse(adding.isValid)

        val editing = validate(count = MonitorValidator.MAX_MONITORS, isNew = false)
        assertFalse(editing.limitReached)
        assertTrue(editing.isValid)
    }

    @Test
    fun `test can run with blank name when target is valid`() {
        val blankName = validate(name = "", target = "contoh.id")
        assertFalse(blankName.isValid)
        assertTrue(blankName.canTest)
    }
}
