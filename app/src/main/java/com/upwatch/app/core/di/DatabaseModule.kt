package com.upwatch.app.core.di

import android.content.Context
import androidx.room.Room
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
import com.upwatch.app.data.prefs.createDemoIdStore
import com.upwatch.app.data.prefs.createSecretStore
import com.upwatch.app.data.prefs.createSettingsStore
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.core.live.LiveModeController
import com.upwatch.app.core.live.MonitorForegroundTicker
import com.upwatch.app.core.live.checkActiveMonitors
import com.upwatch.app.domain.logic.foregroundDueMonitors
import kotlinx.coroutines.flow.first
import com.upwatch.app.data.repository.AlertDispatcher
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.CheckRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Wiring Hilt untuk Room, repository, dan penyimpanan ID demo. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "upwatch.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun provideMonitorDao(database: AppDatabase): MonitorDao = database.monitorDao()

    @Provides
    fun provideCheckResultDao(database: AppDatabase): CheckResultDao = database.checkResultDao()

    @Provides
    fun provideIncidentDao(database: AppDatabase): IncidentDao = database.incidentDao()

    @Provides
    fun provideGroupDao(database: AppDatabase): GroupDao = database.groupDao()

    @Provides
    fun provideAlertEventDao(database: AppDatabase): AlertEventDao = database.alertEventDao()

    @Provides
    @Singleton
    fun provideMonitorRepository(
        database: AppDatabase,
        monitorDao: MonitorDao,
        checkResultDao: CheckResultDao,
        incidentDao: IncidentDao,
        checkRunner: CheckRunner,
        groupDao: GroupDao,
        alertEventDao: AlertEventDao,
        alertDispatcher: AlertDispatcher,
    ): MonitorRepository = MonitorRepository(
        monitorDao = monitorDao,
        checkResultDao = checkResultDao,
        incidentDao = incidentDao,
        checkRunner = checkRunner,
        // Satu transaksi Room untuk simpan CheckResult + update monitor + buka/tutup insiden.
        runInTransaction = { block -> database.withTransaction { block() } },
        groupDao = groupDao,
        alertEventDao = alertEventDao,
        alertDispatcher = alertDispatcher,
    )

    @Provides
    @Singleton
    fun provideDemoIdStore(@ApplicationContext context: Context): DemoIdStore =
        createDemoIdStore(context)

    @Provides
    @Singleton
    fun provideSettingsStore(@ApplicationContext context: Context): SettingsStore =
        createSettingsStore(context)

    @Provides
    @Singleton
    fun provideSecretStore(@ApplicationContext context: Context): SecretStore =
        createSecretStore(context)

    @Provides
    @Singleton
    fun provideLiveModeController(
        settingsStore: SettingsStore,
        repository: MonitorRepository,
    ): LiveModeController = LiveModeController(
        settings = settingsStore.settings,
        checkActiveMonitors = { checkActiveMonitors(repository) },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    @Provides
    @Singleton
    fun provideMonitorForegroundTicker(repository: MonitorRepository): MonitorForegroundTicker =
        MonitorForegroundTicker(
            dueMonitorIds = { now ->
                foregroundDueMonitors(repository.observeMonitors().first(), now).map { it.id }
            },
            checkMonitor = { id -> repository.checkMonitor(id) },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
}
