package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.data.service.LembreteWorkCancellerImpl
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {
    @Binds
    @Singleton
    abstract fun bindLembreteWorkCanceller(impl: LembreteWorkCancellerImpl): LembreteWorkCanceller

    companion object {
        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemDefaultZone()
    }
}
