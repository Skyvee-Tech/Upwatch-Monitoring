package com.upwatch.app.core.di

import android.content.Context
import com.upwatch.app.core.network.AndroidConnectivityObserver
import com.upwatch.app.core.network.ConnectivityObserver
import com.upwatch.app.data.remote.CheckHostProbeProvider
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.data.remote.GlobalProbeProvider
import com.upwatch.app.data.remote.HttpChecker
import com.upwatch.app.data.remote.TcpChecker
import com.upwatch.app.domain.logic.CheckRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient

/** Wiring Hilt untuk check engine: satu OkHttpClient bersama + checker + CheckRunner. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideConnectivityObserver(@ApplicationContext context: Context): ConnectivityObserver =
        AndroidConnectivityObserver(context)

    @Provides
    @Singleton
    fun provideHttpChecker(client: OkHttpClient): HttpChecker = HttpChecker(client)

    @Provides
    @Singleton
    fun provideTcpChecker(): TcpChecker = TcpChecker()

    @Provides
    @Singleton
    fun provideGlobalProbeProvider(provider: CheckHostProbeProvider): GlobalProbeProvider = provider

    @Provides
    @Singleton
    fun provideCheckerFactory(httpChecker: HttpChecker, tcpChecker: TcpChecker): CheckerFactory =
        CheckerFactory(httpChecker = httpChecker, tcpChecker = tcpChecker)

    @Provides
    @Singleton
    fun provideCheckRunner(
        connectivityObserver: ConnectivityObserver,
        checkerFactory: CheckerFactory,
    ): CheckRunner = CheckRunner(
        connectivityObserver = connectivityObserver,
        checkerFactory = checkerFactory,
    )
}
