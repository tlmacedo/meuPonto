// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/NetworkModule.kt
package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.remote.api.BrasilApiService
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoAuthInterceptor
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoBaseUrlInterceptor
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoBaseUrlResolver
import br.com.tlmacedo.meuponto.data.remote.api.ChamadoTokenAuthenticator
import com.google.firebase.auth.FirebaseAuth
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
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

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
        baseUrlInterceptor: ChamadoBaseUrlInterceptor,
        authInterceptor: ChamadoAuthInterceptor,
        tokenAuthenticator: ChamadoTokenAuthenticator,
    ): OkHttpClient {
        // Client dedicado: base URL resolvida em runtime (debug pode ter vários
        // candidatos na rede local) + JWT do device em toda chamada + refresh em 401.
        return okHttpClient.newBuilder()
            .addInterceptor(baseUrlInterceptor)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .build()
    }

    @Provides
    @Singleton
    @Named("chamado")
    fun provideChamadoRetrofit(
        @Named("chamado") okHttpClient: OkHttpClient,
        baseUrlResolver: ChamadoBaseUrlResolver,
        gson: Gson,
    ): Retrofit {
        // A base aqui é só um placeholder de construção: o ChamadoBaseUrlInterceptor
        // reescreve host/porta de cada requisição para a base resolvida em runtime.
        // Se a config estiver vazia (build sem backend), as chamadas falharão
        // graciosamente — o ChamadoRepositoryImpl persiste tudo localmente antes.
        val baseUrl = baseUrlResolver.baseUrlInicial?.toString()
            ?: BrasilApiService.BASE_URL   // fallback não-nulo para satisfazer o Retrofit

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
}