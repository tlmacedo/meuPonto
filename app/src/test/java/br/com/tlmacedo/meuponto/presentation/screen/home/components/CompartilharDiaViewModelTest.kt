package br.com.tlmacedo.meuponto.presentation.screen.home.components

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.DadosCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

/** Leitura e gravação das caixas da folha "Compartilhar o dia" sem derrubar o app. */
class CompartilharDiaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    // Resolvedor real sobre os textos pt-BR do app (C-88).
    private val gerarTexto = GerarTextoCompartilhamentoDiaUseCase(resolvedorDeTeste())

    @Test
    fun `falha ao ler as preferencias cai nas opcoes padrao em vez de derrubar a folha`() {
        val prefs = mockk<PreferenciasRepository>(relaxed = true)
        coEvery { prefs.obterOpcoesCompartilhamentoDia() } throws IOException("datastore corrompido")

        val viewModel = CompartilharDiaViewModel(prefs, gerarTexto)

        assertThat(viewModel.opcoes.value).isEqualTo(OpcoesCompartilhamentoDia())
    }

    @Test
    fun `alterar atualiza na hora e grava a escolha`() {
        val prefs = mockk<PreferenciasRepository>(relaxed = true)
        coEvery { prefs.obterOpcoesCompartilhamentoDia() } returns OpcoesCompartilhamentoDia()
        val viewModel = CompartilharDiaViewModel(prefs, gerarTexto)
        val nova = OpcoesCompartilhamentoDia(saldoDia = true)

        viewModel.alterar(nova)

        assertThat(viewModel.opcoes.value).isEqualTo(nova)
        coVerify { prefs.definirOpcoesCompartilhamentoDia(nova) }
    }

    @Test
    fun `previa da folha e o mesmo texto do caso de uso`() {
        val viewModel = CompartilharDiaViewModel(mockk(relaxed = true), gerarTexto)
        val dados = DadosCompartilhamentoDia(
            nomeUsuario = null,
            nomeEmpresa = null,
            data = LocalDate.of(2026, 11, 10),
            turnos = emptyList(),
            descricaoAusencia = null,
            trabalhadoMinutos = 0,
            saldoDiaMinutos = 0,
            bancoHorasMinutos = 0
        )

        val previa = viewModel.previa(dados, OpcoesCompartilhamentoDia())

        assertThat(previa).isEqualTo("Ponto de 10/11/2026 (terça)\nSem registros")
        assertThat(previa).isEqualTo(gerarTexto(dados, OpcoesCompartilhamentoDia()))
    }
}
