package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Regressão: a exclusão de conta é chamada da thread principal (viewModelScope) e o Room real,
 * configurado como em produção (sem `allowMainThreadQueries`), recusa trabalho nela.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AuthRepositoryExcluirContaThreadTest {

    @Test
    fun `excluirConta chamada na thread principal apaga o banco`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MeuPontoDatabase::class.java).build()
        val repository = AuthRepositoryImpl(
            mockk(relaxed = true),
            mockk(relaxed = true) { coEvery { excluirUsuarioAtual() } returns Result.success(Unit) },
            db,
            mockk(relaxed = true),
            mockk(relaxed = true),
            MarcadorExclusaoConta(context),
            Dispatchers.IO
        )

        val resultado = runBlocking {
            db.empregoDao().inserir(EmpregoEntity(nome = "E"))
            repository.excluirConta()
        }

        assertThat(resultado.exceptionOrNull()).isNull()
        assertThat(runBlocking { db.empregoDao().buscarAtivos() }).isEmpty()
        db.close()
    }
}
