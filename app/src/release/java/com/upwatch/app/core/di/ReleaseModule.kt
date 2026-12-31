package com.upwatch.app.core.di

import com.upwatch.app.data.repository.DemoDataController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.flow.flowOf

/** Build release nggak punya data demo (FR-14 debug-only); no-op biar graph Hilt tetap lengkap. */
@Module
@InstallIn(SingletonComponent::class)
object ReleaseModule {

    @Provides
    @Singleton
    fun provideDemoDataController(): DemoDataController = object : DemoDataController {
        override val securityDemoActive = flowOf(false)

        override suspend fun seedDemoData(nowMillis: Long): List<Long> = emptyList()

        override suspend fun deleteDemoData(): Int = 0
    }
}
