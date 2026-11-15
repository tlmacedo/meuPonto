package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Caixas de "Compartilhar o dia" lembradas entre envios (CHM-20261110-DED31C20).
 *
 * Ordem fixa por nome: o DataStore fica em cache no sandbox do Robolectric (a extensão `dataStore`
 * é privada e não dá para limpar), então o teste de "nunca gravado" precisa rodar antes dos que gravam.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreferenciasRepositoryCompartilharDiaTest {

    private fun repo(): PreferenciasRepositoryImpl {
        val context: Context = ApplicationProvider.getApplicationContext()
        return PreferenciasRepositoryImpl(context, mockk<ConfiguracaoNotificacaoEmpregoRepository>())
    }

    @Test
    fun `a1 padrao quando nunca gravado marca so horarios e trabalhado`() = runTest {
        assertThat(repo().obterOpcoesCompartilhamentoDia()).isEqualTo(
            OpcoesCompartilhamentoDia(
                horarios = true, trabalhado = true, saldoDia = false, bancoHoras = false, comprovantes = false
            )
        )
    }

    @Test
    fun `a2 grava e le de volta cada combinacao`() = runTest {
        val repo = repo()
        val combinacoes = listOf(
            OpcoesCompartilhamentoDia(horarios = false, trabalhado = false, saldoDia = true, bancoHoras = true, comprovantes = true),
            OpcoesCompartilhamentoDia(horarios = true, trabalhado = false, saldoDia = false, bancoHoras = true, comprovantes = false),
            OpcoesCompartilhamentoDia(horarios = false, trabalhado = true, saldoDia = true, bancoHoras = false, comprovantes = true)
        )
        combinacoes.forEach { opcoes ->
            repo.definirOpcoesCompartilhamentoDia(opcoes)
            assertThat(repo.obterOpcoesCompartilhamentoDia()).isEqualTo(opcoes)
        }
    }

    @Test
    fun `a3 gravar nao altera o estilo do resumo`() = runTest {
        val repo = repo()
        val estiloAntes = repo.obterEstiloResumoDia()
        repo.definirOpcoesCompartilhamentoDia(OpcoesCompartilhamentoDia(saldoDia = true))
        assertThat(repo.obterEstiloResumoDia()).isEqualTo(estiloAntes)
    }
}
