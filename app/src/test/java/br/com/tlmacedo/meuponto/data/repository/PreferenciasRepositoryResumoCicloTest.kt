package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Preferência lembrada do resumo do Histórico por ciclo do banco (padrão: mês de RH). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreferenciasRepositoryResumoCicloTest {

    private fun repo(): PreferenciasRepositoryImpl {
        val context: Context = ApplicationProvider.getApplicationContext()
        return PreferenciasRepositoryImpl(context, mockk<ConfiguracaoNotificacaoEmpregoRepository>())
    }

    @Test
    fun `padrao e false`() = runTest {
        val repo = repo()
        assertThat(repo.isHistoricoResumoCiclo()).isFalse()
        assertThat(repo.observarHistoricoResumoCiclo().first()).isFalse()
    }

    @Test
    fun `definir faz round-trip em is e observar`() = runTest {
        val repo = repo()
        repo.definirHistoricoResumoCiclo(true)
        assertThat(repo.isHistoricoResumoCiclo()).isTrue()
        assertThat(repo.observarHistoricoResumoCiclo().first()).isTrue()
        repo.definirHistoricoResumoCiclo(false)
        assertThat(repo.isHistoricoResumoCiclo()).isFalse()
        assertThat(repo.observarHistoricoResumoCiclo().first()).isFalse()
    }
}
