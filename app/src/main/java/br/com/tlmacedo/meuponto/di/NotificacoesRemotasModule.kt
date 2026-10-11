// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/NotificacoesRemotasModule.kt
package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensEmbutidoProvider
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NotificacoesRemotasModule {
    @Provides
    @Singleton
    fun provideCatalogoMensagensProvider(): CatalogoMensagensProvider = CatalogoMensagensEmbutidoProvider
}
