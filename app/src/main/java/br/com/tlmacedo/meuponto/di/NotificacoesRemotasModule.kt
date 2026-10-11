// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/NotificacoesRemotasModule.kt
package br.com.tlmacedo.meuponto.di

import android.content.Context
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensRemoto
import br.com.tlmacedo.meuponto.data.notificacao.OkHttpCatalogoFetcher
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import br.com.tlmacedo.meuponto.domain.repository.SincronizadorCatalogoMensagens
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NotificacoesRemotasModule {

    @Provides
    @Singleton
    fun provideCatalogoMensagensRemoto(
        @ApplicationContext context: Context,
        okHttpClient: OkHttpClient
    ): CatalogoMensagensRemoto = CatalogoMensagensRemoto(
        diretorio = File(context.filesDir, "notificacoes"),
        fetcher = OkHttpCatalogoFetcher(okHttpClient),
        manifestUrl = BuildConfig.NOTIFICACOES_MANIFEST_URL,
        versionCode = BuildConfig.VERSION_CODE
    )

    @Provides
    @Singleton
    fun provideCatalogoMensagensProvider(catalogo: CatalogoMensagensRemoto): CatalogoMensagensProvider = catalogo

    @Provides
    @Singleton
    fun provideSincronizadorCatalogoMensagens(
        catalogo: CatalogoMensagensRemoto
    ): SincronizadorCatalogoMensagens = catalogo
}
