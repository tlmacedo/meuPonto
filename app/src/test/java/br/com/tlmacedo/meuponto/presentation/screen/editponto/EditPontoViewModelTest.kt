package br.com.tlmacedo.meuponto.presentation.screen.editponto

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import io.mockk.coVerify
import org.junit.Assert.assertTrue
import android.content.Context
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.MarcadorRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class EditPontoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val marcadorRepository = mockk<MarcadorRepository>(relaxed = true)
    private val imageStorage = mockk<ComprovanteImageStorage>(relaxed = true)
    private val ocrService = mockk<OcrService>(relaxed = true)
    private val context = mockk<Context>(relaxed = true) {
        every { resources } returns recursosDeArquivo()
    }
    private val excluirPontoUseCase = mockk<ExcluirPontoUseCase>()

    private val empregoFake = Emprego(
        id = 1L,
        nome = "Emprego Teste"
    )

    private val pontoFake = Ponto(
        id = 1L,
        empregoId = 1L,
        dataHora = LocalDateTime.of(2026, 5, 10, 8, 0),
        horaConsiderada = LocalTime.of(8, 0)
    )

    private lateinit var viewModel: EditPontoViewModel

    private fun criarViewModel(pontoId: Long = 1L): EditPontoViewModel =
        EditPontoViewModel(
            savedStateHandle = SavedStateHandle(mapOf("pontoId" to pontoId)),
            pontoRepository = pontoRepository,
            empregoRepository = empregoRepository,
            marcadorRepository = marcadorRepository,
            imageStorage = imageStorage,
            ocrService = ocrService,
            context = context,
            textos = resolvedorDeTeste(context),
            excluirPontoUseCase = excluirPontoUseCase
        )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { pontoRepository.buscarPorId(1L) } returns pontoFake
        coEvery { empregoRepository.buscarAtivos() } returns listOf(empregoFake)
        coEvery { marcadorRepository.buscarAtivosPorEmprego(any()) } returns emptyList()
        viewModel = criarViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val outroEmprego = Emprego(id = 2L, nome = "Outro")

    private fun vizinho(empregoId: Long, dataHora: LocalDateTime) {
        coEvery { pontoRepository.buscarPorEmpregoEPeriodo(empregoId, any(), any()) } returns listOf(
            Ponto(id = 9, empregoId = empregoId, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime())
        )
    }

    @Test
    fun `mudar a data para perto de outro ponto nao salva`() = runTest {
        vizinho(1L, LocalDateTime.of(2026, 5, 11, 8, 3))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(EditPontoAction.AlterarData(LocalDate.of(2026, 5, 11)))
        viewModel.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { pontoRepository.atualizar(any()) }
        assertNotNull(viewModel.uiState.value.erro)
        assertFalse(viewModel.uiState.value.isSalvo)
    }

    @Test
    fun `mudar o emprego com conflito no destino nao salva`() = runTest {
        coEvery { empregoRepository.buscarAtivos() } returns listOf(empregoFake, outroEmprego)
        vizinho(2L, LocalDateTime.of(2026, 5, 10, 8, 2))
        val vm = criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(EditPontoAction.AlterarEmprego(outroEmprego))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(outroEmprego, vm.uiState.value.empregoSelecionado)
        vm.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { pontoRepository.atualizar(any()) }
    }

    @Test
    fun `ajustar poucos minutos o proprio ponto salva`() = runTest {
        coEvery { pontoRepository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns listOf(pontoFake)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(EditPontoAction.AlterarHora(LocalTime.of(8, 2)))
        viewModel.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { pontoRepository.atualizar(any()) }
    }

    @Test
    fun `editar so a observacao de um par proximo salva`() = runTest {
        vizinho(1L, LocalDateTime.of(2026, 5, 10, 8, 2))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(EditPontoAction.AlterarObservacao("nota"))
        viewModel.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { pontoRepository.atualizar(any()) }
    }

    @Test
    fun `carregarDados popula ponto e emprego no estado`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(pontoFake, viewModel.uiState.value.ponto)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `carregarDados com ponto null define mensagem de erro`() = runTest {
        coEvery { pontoRepository.buscarPorId(1L) } returns null
        val vm = criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `AlterarData atualiza data e fecha DatePicker`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val novaData = LocalDate.of(2026, 6, 1)
        viewModel.onAction(EditPontoAction.AlterarData(novaData))
        assertEquals(novaData, viewModel.uiState.value.data)
        assertFalse(viewModel.uiState.value.mostrarDatePicker)
    }

    @Test
    fun `AlterarHora atualiza hora e fecha TimePicker`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val novaHora = LocalTime.of(14, 30)
        viewModel.onAction(EditPontoAction.AlterarHora(novaHora))
        assertEquals(novaHora, viewModel.uiState.value.hora)
        assertFalse(viewModel.uiState.value.mostrarTimePicker)
    }

    @Test
    fun `AbrirDatePicker e FecharDatePicker alternam mostrarDatePicker`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(EditPontoAction.AbrirDatePicker)
        assert(viewModel.uiState.value.mostrarDatePicker)
        viewModel.onAction(EditPontoAction.FecharDatePicker)
        assertFalse(viewModel.uiState.value.mostrarDatePicker)
    }

    @Test
    fun `Salvar sem emprego selecionado define erro sem marcar isSalvo`() = runTest {
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
        val vm = criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.uiState.value.erro)
        assertFalse(vm.uiState.value.isSalvo)
    }

    @Test
    fun `LimparErro reseta campo erro`() = runTest {
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
        val vm = criarViewModel()
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onAction(EditPontoAction.Salvar)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.uiState.value.erro)
        vm.onAction(EditPontoAction.LimparErro)
        assertNull(vm.uiState.value.erro)
    }

    @Test
    fun `excluir manda para a lixeira com o motivo informado`() = runTest {
        coEvery { excluirPontoUseCase(any<ExcluirPontoUseCase.Parametros>()) } returns
            ExcluirPontoUseCase.Resultado.Sucesso(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(EditPontoAction.Excluir("engano"))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { excluirPontoUseCase(ExcluirPontoUseCase.Parametros(1, "engano")) }
        coVerify(exactly = 0) { pontoRepository.excluir(any()) }
        assertTrue(viewModel.uiState.value.isSalvo)
    }
}
