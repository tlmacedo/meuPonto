// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/AssinaturaModule.kt
package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.data.repository.AssinaturaRepositoryImpl
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Bind da feature de assinatura.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AssinaturaModule {

    @Binds
    @Singleton
    abstract fun bindAssinaturaRepository(
        impl: AssinaturaRepositoryImpl
    ): AssinaturaRepository
}

