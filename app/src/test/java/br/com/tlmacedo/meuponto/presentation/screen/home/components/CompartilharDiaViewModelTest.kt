package br.com.tlmacedo.meuponto.presentation.screen.home.components

import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import org.junit.Rule
import org.junit.Test

/** Leitura e gravação das caixas da folha "Compartilhar o dia" sem derrubar o app. */
class CompartilharDiaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `falha ao ler as preferencias cai nas opcoes padrao em vez de derrubar a folha`() {
        val prefs = mockk<PreferenciasRepository>(relaxed = true)
        coEvery { prefs.obterOpcoesCompartilhamentoDia() } throws IOException("datastore corrompido")

        val viewModel = CompartilharDiaViewModel(prefs)

        assertThat(viewModel.opcoes.value).isEqualTo(OpcoesCompartilhamentoDia())
    }

    @Test
    fun `alterar atualiza na hora e grava a escolha`() {
        val prefs = mockk<PreferenciasRepository>(relaxed = true)
        coEvery { prefs.obterOpcoesCompartilhamentoDia() } returns OpcoesCompartilhamentoDia()
        val viewModel = CompartilharDiaViewModel(prefs)
        val nova = OpcoesCompartilhamentoDia(saldoDia = true)

        viewModel.alterar(nova)

        assertThat(viewModel.opcoes.value).isEqualTo(nova)
        coVerify { prefs.definirOpcoesCompartilhamentoDia(nova) }
    }
}
