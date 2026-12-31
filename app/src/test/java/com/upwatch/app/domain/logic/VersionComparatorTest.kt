package com.upwatch.app.domain.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
    @Test
    fun `compares semantic versions with optional v prefix`() {
        assertTrue(VersionComparator.isNewer("v1.3.0", "1.2.0"))
        assertTrue(VersionComparator.isNewer("1.2.1", "1.2.0"))
        assertTrue(VersionComparator.isNewer("1.10.0", "1.9.9"))
        assertTrue(VersionComparator.isNewer("2.0", "1.9.9"))
        assertFalse(VersionComparator.isNewer("v1.2.0", "1.2.0"))
        assertFalse(VersionComparator.isNewer("1.1.9", "1.2.0"))
        assertFalse(VersionComparator.isNewer("v1.2.0-beta.1", "1.2.0"))
    }
}
