// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/NetworkModule.kt
package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.remote.api.BrasilApiService
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoAuthInterceptor
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoTokenAuthenticator
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    @Suppress("DEPRECATION")
    fun provideGson(): Gson {
        return GsonBuilder().setLenient().create()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            // ✅ Correção aplicada: Logs de rede apenas em DEBUG
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BrasilApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideBrasilApiService(retrofit: Retrofit): BrasilApiService {
        return retrofit.create(BrasilApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("chamado")
    fun provideChamadoOkHttpClient(
        okHttpClient: OkHttpClient,
        authInterceptor: ChamadoAuthInterceptor,
        tokenAuthenticator: ChamadoTokenAuthenticator,
    ): OkHttpClient {
        // Client dedicado: JWT do device em toda chamada + refresh automático em 401.
        return okHttpClient.newBuilder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .build()
    }

    @Provides
    @Singleton
    @Named("chamado")
    fun provideChamadoRetrofit(
        @Named("chamado") okHttpClient: OkHttpClient,
        gson: Gson,
    ): Retrofit {
        // URL configurada via BuildConfig (secrets.properties: CHAMADO_API_BASE_URL).
        // Se vazia (build sem backend), as chamadas falharão graciosamente — o
        // ChamadoRepositoryImpl já persiste tudo localmente antes de tentar a API.
        val baseUrl = BuildConfig.CHAMADO_API_BASE_URL.takeIf { it.isNotBlank() }
            ?.let { if (it.endsWith("/")) it else "$it/" }
            ?: BrasilApiService.BASE_URL   // fallback não-nulo para satisfazer o Retrofit

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
}