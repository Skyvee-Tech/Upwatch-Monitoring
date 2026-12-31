package com.upwatch.app.domain.logic

import com.upwatch.app.core.LauncherIconLogic
import com.upwatch.app.domain.model.AppBackgroundOption
import com.upwatch.app.domain.model.LauncherIconOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes pemetaan pilihan latar belakang & ikon launcher bawaan. */
class AppearanceOptionsTest {

    @Test
    fun `background option falls back to plain and has unique ids`() {
        assertEquals(AppBackgroundOption.PLAIN, AppBackgroundOption.fromId(null))
        assertEquals(AppBackgroundOption.PLAIN, AppBackgroundOption.fromId("tidak-ada"))
        AppBackgroundOption.entries.forEach { option ->
            assertEquals(option, AppBackgroundOption.fromId(option.id))
        }
        assertEquals(
            AppBackgroundOption.entries.size,
            AppBackgroundOption.entries.map { it.id }.toSet().size,
        )
    }

    @Test
    fun `launcher icon option falls back to default and maps to activity alias`() {
        assertEquals(LauncherIconOption.DEFAULT, LauncherIconOption.fromId(null))
        assertEquals(LauncherIconOption.DEFAULT, LauncherIconOption.fromId("xyz"))
        assertEquals(LauncherIconLogic.MAIN_ACTIVITY_CLASS, LauncherIconLogic.enabledTarget("default"))
        assertEquals(
            "com.upwatch.app.MainActivityMerah",
            LauncherIconLogic.enabledTarget(LauncherIconOption.MERAH.id),
        )
        LauncherIconOption.entries.forEach { option ->
            assertEquals(option, LauncherIconOption.fromId(option.id))
        }
        assertEquals(
            LauncherIconOption.entries.size,
            LauncherIconOption.entries.map { it.id }.toSet().size,
        )
    }

    @Test
    fun `managed components include main activity and every alias once`() {
        val managed = LauncherIconLogic.managedComponents()
        assertEquals(1 + LauncherIconOption.entries.count { it.aliasSuffix != null }, managed.size)
        assertTrue(LauncherIconLogic.MAIN_ACTIVITY_CLASS in managed)
        LauncherIconOption.entries.filter { it.aliasSuffix != null }.forEach { option ->
            assertTrue(LauncherIconLogic.componentClass(option) in managed)
        }
    }
}
