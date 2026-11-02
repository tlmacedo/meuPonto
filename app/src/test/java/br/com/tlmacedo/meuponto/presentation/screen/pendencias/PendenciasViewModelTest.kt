package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.backup.SincronizarBackupNuvemUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase.ResultadoPendencias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResolverInconsistenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.SugerirJustificativaUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PendenciasViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val data = LocalDate.of(2026, 10, 5)
    private val diaSemPonto = PendenciaDia(
        data = data,
        inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)),
        quantidadePontos = 0
    )

    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val listar = mockk<ListarPendenciasPontoUseCase>()
    private val sugerir = mockk<SugerirJustificativaUseCase>()
    private val resolver = mockk<ResolverInconsistenciaUseCase>()
    private val saude = mockk<CalcularSaudeDoEmpregoUseCase>(relaxed = true)
    private val sincronizar = mockk<SincronizarBackupNuvemUseCase>(relaxed = true)

    private fun criar(): PendenciasViewModel {
        every { obterEmprego.observar() } returns flowOf(Emprego(id = 7, nome = "Teste"))
        coEvery { listar(7, any(), any()) } returns ResultadoPendencias(
            bloqueados = emptyList(),
            pendentes = listOf(diaSemPonto),
            informativos = emptyList(),
            emAndamento = emptyList(),
            normais = emptyList()
        )
        every { sugerir(any()) } returns listOf("Falta")
        coEvery { resolver(any(), any(), any()) } returns ResolverInconsistenciaUseCase.Resultado.Sucesso(0)
        return PendenciasViewModel(obterEmprego, listar, sugerir, resolver, saude, sincronizar)
    }

    @Test
    fun `dia sem ponto pendente aparece na lista de pendentes`() {
        val vm = criar()

        val dia = vm.uiState.value.resultado!!.pendentes.single()
        assertThat(dia.quantidadePontos).isEqualTo(0)
        assertThat(dia.data).isEqualTo(data)
    }

    @Test
    fun `confirmar com texto chama o caso de uso e recarrega`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.ConfirmarJustificativa(data, "Atestado"))

        coVerify { resolver(7, data, "Atestado") }
        coVerify(exactly = 2) { listar(7, any(), any()) }
        assertThat(vm.uiState.value.mensagemSucesso).isEqualTo("Justificativa salva com sucesso")
    }

    @Test
    fun `confirmar com texto em branco remove a justificativa`() {
        val vm = criar()

        vm.onEvent(PendenciasEvent.ConfirmarJustificativa(data, "   "))

        coVerify { resolver(7, data, "   ") }
        coVerify(exactly = 2) { listar(7, any(), any()) }
        assertThat(vm.uiState.value.mensagemSucesso).isEqualTo("Justificativa removida")
    }

    @Test
    fun `rotulo da acao do sheet alterna entre salvar e remover`() {
        assertThat(rotuloAcaoJustificativa(textoAtual = "Atestado", temJustificativa = true)).isEqualTo("Salvar")
        assertThat(rotuloAcaoJustificativa(textoAtual = "  ", temJustificativa = true))
            .isEqualTo("Remover justificativa")
        assertThat(rotuloAcaoJustificativa(textoAtual = "", temJustificativa = false)).isEqualTo("Salvar")
    }

    @Test
    fun `acao do sheet so fica habilitada com texto ou para remover justificativa existente`() {
        assertThat(acaoJustificativaHabilitada(textoAtual = "", temJustificativa = false)).isFalse()
        assertThat(acaoJustificativaHabilitada(textoAtual = "x", temJustificativa = false)).isTrue()
        assertThat(acaoJustificativaHabilitada(textoAtual = " ", temJustificativa = true)).isTrue()
    }

    @Test
    fun `texto do card para dia sem ponto`() {
        assertThat(textoPontosDoDia(0)).isEqualTo("Sem registro neste dia")
        assertThat(textoPontosDoDia(3)).isNull()
    }
}
