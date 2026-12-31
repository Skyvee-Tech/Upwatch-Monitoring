package com.upwatch.app.core.di

import androidx.room.withTransaction
import com.upwatch.app.data.local.AppDatabase
import com.upwatch.app.data.local.dao.AlertEventDao
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.GroupDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.prefs.DemoIdStore
import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.DemoDataController
import com.upwatch.app.data.repository.DemoDataSeeder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Wiring Hilt khusus debug buat DemoDataSeeder (FR-14); nggak ikut ke build release. */
@Module
@InstallIn(SingletonComponent::class)
object DebugModule {

    @Provides
    @Singleton
    fun provideDemoDataController(
        database: AppDatabase,
        monitorDao: MonitorDao,
        checkResultDao: CheckResultDao,
        incidentDao: IncidentDao,
        demoIdStore: DemoIdStore,
        groupDao: GroupDao,
        alertEventDao: AlertEventDao,
        settingsStore: SettingsStore,
        secretStore: SecretStore,
    ): DemoDataController = DemoDataSeeder(
        monitorDao = monitorDao,
        checkResultDao = checkResultDao,
        incidentDao = incidentDao,
        demoIdStore = demoIdStore,
        runInTransaction = { block -> database.withTransaction { block() } },
        groupDao = groupDao,
        alertEventDao = alertEventDao,
        settingsStore = settingsStore,
        secretStore = secretStore,
    )
}
