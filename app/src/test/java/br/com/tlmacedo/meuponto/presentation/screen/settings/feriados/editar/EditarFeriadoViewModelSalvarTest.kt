package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay

/** Padrão de salvar (C-92) em Editar evento do calendário: contagem, valor anterior, descartar e salvar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class EditarFeriadoViewModelSalvarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val empregoAtivo = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)

    private val natal = Feriado(
        id = 4L, nome = "Natal", tipo = TipoFeriado.NACIONAL, recorrencia = RecorrenciaFeriado.ANUAL,
        diaMes = MonthDay.of(Month.DECEMBER, 25), observacao = null,
    )

    private val recursos get() = RuntimeEnvironment.getApplication().resources

    private fun viewModel(id: Long? = 4L): EditarFeriadoViewModel {
        every { empregoRepository.observarAtivos() } returns flowOf(emptyList())
        every { empregoAtivo.observar() } returns flowOf(null)
        coEvery { feriadoRepository.buscarPorId(4L) } returns natal
        val args = buildMap<String, Any> { id?.let { put(MeuPontoDestinations.ARG_FERIADO_ID, it) } }
        return EditarFeriadoViewModel(
            RuntimeEnvironment.getApplication(), resolvedorDeTeste(RuntimeEnvironment.getApplication()), feriadoRepository, empregoRepository, empregoAtivo, SavedStateHandle(args)
        )
    }

    @Test
    fun `recem carregado tem zero alteracoes`() {
        val s = viewModel().uiState.value

        assertFalse(s.isLoading)
        assertEquals(0, s.totalAlteracoes)
        assertNull(s.valorAnterior(recursos, CampoFeriado.NOME))
    }

    @Test
    fun `criacao nao tem o que comparar`() {
        val vm = viewModel(id = null)

        vm.onNomeChange("Aniversário da cidade")

        assertFalse(vm.uiState.value.isEditing)
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `conta um por campo e mostra o valor anterior`() {
        val vm = viewModel()

        vm.onNomeChange("Natal do Senhor")
        vm.onDiaMesChange(MonthDay.of(Month.DECEMBER, 24))
        vm.onAtivoChange(false)
        vm.onObservacaoChange("  ") // só espaços: não conta

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals("Natal", s.valorAnterior(recursos, CampoFeriado.NOME))
        assertEquals("25 de Dezembro", s.valorAnterior(recursos, CampoFeriado.DIA_MES))
        assertEquals("ligado", s.valorAnterior(recursos, CampoFeriado.ATIVO))

        vm.onNomeChange("Natal")
        assertEquals(2, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `campo escondido nao conta`() {
        val vm = viewModel()

        vm.onRecorrenciaChange(RecorrenciaFeriado.UNICO)
        vm.onDataEspecificaChange(LocalDate.of(2026, 12, 24))

        val s = vm.uiState.value
        // Recorrência e data contam; o dia/mês (agora escondido) não.
        assertEquals(2, s.totalAlteracoes)
        assertFalse(s.alterado(CampoFeriado.DIA_MES))
    }

    @Test
    fun `descartar volta ao salvo e zera a contagem`() {
        val vm = viewModel()

        vm.onNomeChange("Outro")
        vm.onAbrangenciaChange(AbrangenciaFeriado.EMPREGO_ESPECIFICO)
        vm.onTipoChange(TipoFeriado.PONTE)
        assertTrue(vm.uiState.value.totalAlteracoes >= 3)

        vm.descartar()

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("Natal", s.nome)
        assertEquals(TipoFeriado.NACIONAL, s.tipo)
        assertEquals(RecorrenciaFeriado.ANUAL, s.recorrencia)
        assertEquals(MonthDay.of(Month.DECEMBER, 25), s.diaMes)
    }

    @Test
    fun `salvar grava, fica na tela e rebaseia a contagem`() {
        val vm = viewModel()

        vm.onNomeChange("Natal do Senhor")
        vm.salvar()

        coVerify { feriadoRepository.atualizar(match { it.id == 4L && it.nome == "Natal do Senhor" }) }
        assertEquals(0, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.shouldNavigateBack)
        assertFalse(vm.uiState.value.isSaving)
        assertEquals("Feriado atualizado", vm.uiState.value.successMessage)
    }

    @Test
    fun `salvar e sair so volta se gravou`() {
        val vm = viewModel()

        coEvery { feriadoRepository.atualizar(any()) } throws IllegalStateException("falhou")
        vm.onNomeChange("Natal do Senhor")
        vm.salvarESair()
        assertFalse(vm.uiState.value.shouldNavigateBack)
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSaving)

        coEvery { feriadoRepository.atualizar(any()) } returns Unit
        vm.salvarESair()
        assertTrue(vm.uiState.value.shouldNavigateBack)
    }

    @Test
    fun `criar sai da tela ao gravar`() {
        val vm = viewModel(id = null)
        coEvery { feriadoRepository.inserir(any()) } returns 9L

        vm.onNomeChange("Aniversário da cidade")
        vm.onDiaMesChange(MonthDay.of(Month.MARCH, 3))
        vm.salvar()

        coVerify { feriadoRepository.inserir(match { it.nome == "Aniversário da cidade" }) }
        assertTrue(vm.uiState.value.shouldNavigateBack)
    }

    @Test
    fun `formulario invalido nao grava`() {
        val vm = viewModel()

        vm.onNomeChange("")
        vm.salvar()

        assertFalse(vm.uiState.value.podeSalvar)
        coVerify(exactly = 0) { feriadoRepository.atualizar(any()) }
    }
}
