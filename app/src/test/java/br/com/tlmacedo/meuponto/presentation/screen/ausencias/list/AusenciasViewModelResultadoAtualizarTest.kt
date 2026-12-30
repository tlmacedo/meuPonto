package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.ListarAusenciasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** A lista de ausências respeita o resultado do AtualizarAusenciaUseCase (ativar/foto). */
@OptIn(ExperimentalCoroutinesApi::class)
class AusenciasViewModelResultadoAtualizarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val atualizar = mockk<AtualizarAusenciaUseCase>()
    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase> { every { observar() } returns flowOf(null) }

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }

    private fun criar() = AusenciasViewModel(
        context = context,
        textos = resolvedorDeTeste(),
        listarAusenciasUseCase = mockk<ListarAusenciasUseCase>(relaxed = true),
        excluirAusenciaUseCase = mockk<ExcluirAusenciaUseCase>(relaxed = true),
        atualizarAusenciaUseCase = atualizar,
        obterEmpregoAtivoUseCase = obterEmprego,
        agendarLembretesUseCase = mockk<AgendarLembretesUseCase>(relaxed = true)
    )

    private val feriasInativa = Ausencia(
        id = 10, empregoId = 1, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2026, 1, 5), dataFim = LocalDate.of(2026, 1, 24), ativo = false
    )

    @Test
    fun `reativar recusado mostra o erro e nao a mensagem de sucesso`() = runTest {
        coEvery { atualizar(any()) } returns ResultadoAtualizarAusencia.Erro(TextoAusencia.PERIODO_FERIAS_INVALIDO.texto())
        val vm = criar()
        vm.uiEvent.test {
            vm.onAction(AusenciasAction.ToggleAtivo(feriasInativa))
            assertEquals(AusenciasUiEvent.MostrarErro("Período de férias inválido"), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `reativar com sucesso mantem a mensagem de ativada`() = runTest {
        coEvery { atualizar(any()) } answers { ResultadoAtualizarAusencia.Sucesso(firstArg()) }
        val vm = criar()
        vm.uiEvent.test {
            vm.onAction(AusenciasAction.ToggleAtivo(feriasInativa))
            assertEquals(AusenciasUiEvent.MostrarMensagem("Ausência ativada"), awaitItem())
        }
    }

    @Test
    fun `foto editada recusada mostra o erro`() = runTest {
        coEvery { atualizar(any()) } returns ResultadoAtualizarAusencia.Erro(TextoAusencia.NAO_ENCONTRADA.texto())
        val vm = criar()
        vm.uiEvent.test {
            vm.onAction(AusenciasAction.SalvarFotoEditada(feriasInativa.copy(ativo = true), "comprovantes/x.jpg"))
            assertEquals(AusenciasUiEvent.MostrarErro("Ausência não encontrada"), awaitItem())
        }
        assertNull(vm.uiState.value.ausenciaParaVerFoto)
    }
}
