package br.com.tlmacedo.meuponto.di

import android.os.SystemClock
import br.com.tlmacedo.meuponto.domain.util.RelogioMonotonico
import br.com.tlmacedo.meuponto.presentation.bloqueio.AutenticadorDoAparelho
import br.com.tlmacedo.meuponto.presentation.bloqueio.AutenticadorDoAparelhoImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Escopo que vive com o processo, usado pelo controle de bloqueio; trocável nos testes. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class EscopoBloqueio

/** Peças do bloqueio do app (C-100). */
@Module
@InstallIn(SingletonComponent::class)
abstract class PrivacidadeModule {
    @Binds
    @Singleton
    abstract fun bindAutenticadorDoAparelho(impl: AutenticadorDoAparelhoImpl): AutenticadorDoAparelho

    companion object {
        /** Conta também o tempo com o aparelho dormindo e não muda se mexerem na hora. */
        @Provides
        fun provideRelogioMonotonico(): RelogioMonotonico =
            RelogioMonotonico { SystemClock.elapsedRealtime() }

        /** Na thread principal, a mesma que chama os métodos do controle. */
        @Provides
        @Singleton
        @EscopoBloqueio
        fun provideEscopoBloqueio(): CoroutineScope =
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
