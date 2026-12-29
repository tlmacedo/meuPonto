package br.com.tlmacedo.meuponto.presentation.screen.editponto

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.MarcadorRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Padrão de salvar (C-92) em Editar ponto: contagem, valor anterior, foto adiada, descartar e salvar. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditPontoViewModelSalvarTest {

    private val recursos = recursosDeArquivo()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pontoRepository = mockk<PontoRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val marcadorRepository = mockk<MarcadorRepository>(relaxed = true)
    private val imageStorage = mockk<ComprovanteImageStorage>(relaxed = true)

    private val emprego = Emprego(id = 1L, nome = "Empresa A")
    private val outro = Emprego(id = 2L, nome = "Empresa B")
    private val ponto = Ponto(
        id = 1L, empregoId = 1L, dataHora = LocalDateTime.of(2026, 5, 10, 8, 0, 30),
        horaConsiderada = LocalTime.of(8, 0), fotoComprovantePath = "comprovantes/a.jpg",
    )

    private fun viewModel(): EditPontoViewModel {
        coEvery { pontoRepository.buscarPorId(1L) } returns ponto
        coEvery { empregoRepository.buscarAtivos() } returns listOf(emprego, outro)
        coEvery { marcadorRepository.buscarAtivosPorEmprego(any()) } returns emptyList()
        coEvery { pontoRepository.buscarPorEmpregoEData(any(), any()) } returns emptyList()
        coEvery { pontoRepository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns emptyList()
        val context = mockk<Context>(relaxed = true) { every { resources } returns recursos }
        return EditPontoViewModel(
            SavedStateHandle(mapOf("pontoId" to 1L)),
            pontoRepository, empregoRepository, marcadorRepository, imageStorage,
            mockk<OcrService>(relaxed = true), context, resolvedorDeTeste(context), mockk<ExcluirPontoUseCase>(),
        )
    }

    @Test
    fun `recem carregado tem zero alteracoes mesmo com segundos no ponto`() {
        val s = viewModel().uiState.value

        assertFalse(s.isLoading)
        assertEquals(0, s.totalAlteracoes)
        assertNull(s.valorAnterior(recursos, CampoPonto.HORA))
    }

    @Test
    fun `conta um por campo e mostra o valor anterior`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.AlterarData(LocalDate.of(2026, 5, 11)))
        vm.onAction(EditPontoAction.AlterarHora(LocalTime.of(9, 30)))
        vm.onAction(EditPontoAction.AlterarEmprego(outro))
        vm.onAction(EditPontoAction.AlterarObservacao("nota"))
        vm.onAction(EditPontoAction.AlterarObservacao("  ")) // só espaços: igual a vazio, não conta

        val s = vm.uiState.value
        assertEquals(3, s.totalAlteracoes)
        assertEquals("10/05/2026", s.valorAnterior(recursos, CampoPonto.DATA, java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("08:00", s.valorAnterior(recursos, CampoPonto.HORA, java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("Empresa A", s.valorAnterior(recursos, CampoPonto.EMPREGO))

        vm.onAction(EditPontoAction.AlterarHora(LocalTime.of(8, 0)))
        assertEquals(2, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `remover foto so marca e nao apaga o arquivo ate salvar`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.RemoverFoto)

        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertEquals("com foto", vm.uiState.value.valorAnterior(recursos, CampoPonto.FOTO))
        coVerify(exactly = 0) { imageStorage.delete(any()) }
    }

    @Test
    fun `foto nova tirada e removida em ponto sem foto nao conta como alteracao`() {
        val semFoto = ponto.copy(fotoComprovantePath = null)
        val base = viewModel().uiState.value.copy(ponto = semFoto, fotoRelativePath = null, fotoRemovida = false)

        // Tirou e removeu a foto nova: o estado volta ao gravado (sem foto) e não pode contar alteração fantasma.
        val removida = base.copy(fotoRelativePath = null, fotoRemovida = true)

        assertFalse(removida.alterado(CampoPonto.FOTO))
        assertTrue(base.copy(fotoRelativePath = "comprovantes/b.jpg").alterado(CampoPonto.FOTO))
    }

    @Test
    fun `descartar devolve a foto e zera a contagem`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.AlterarObservacao("nota"))
        vm.onAction(EditPontoAction.Descartar)

        val s = vm.uiState.value
        assertEquals(0, s.totalAlteracoes)
        assertEquals("comprovantes/a.jpg", s.fotoRelativePath)
        assertFalse(s.fotoRemovida)
        assertEquals("", s.observacao)
        coVerify(exactly = 0) { imageStorage.delete(any()) }
    }

    @Test
    fun `salvar grava, apaga a foto removida, fica na tela e rebaseia a contagem`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.Salvar)

        coVerify { pontoRepository.atualizar(match { it.fotoComprovantePath == null }) }
        coVerify { imageStorage.delete("comprovantes/a.jpg") }
        assertFalse(vm.uiState.value.isSalvo)
        assertFalse(vm.uiState.value.isSalvando)
        assertFalse(vm.uiState.value.isLoading)
        assertEquals("Ponto atualizado", vm.uiState.value.mensagem)
    }

    @Test
    fun `salvar e sair so sinaliza a saida se gravou`() {
        val vm = viewModel()

        coEvery { pontoRepository.atualizar(any()) } throws IllegalStateException("falhou")
        vm.onAction(EditPontoAction.AlterarObservacao("nota"))
        vm.onAction(EditPontoAction.SalvarESair)
        assertFalse(vm.uiState.value.isSalvo)
        assertTrue(vm.uiState.value.erro != null)
        assertEquals(1, vm.uiState.value.totalAlteracoes)
        assertFalse(vm.uiState.value.isSalvando)

        coEvery { pontoRepository.atualizar(any()) } returns Unit
        vm.onAction(EditPontoAction.SalvarESair)
        assertTrue(vm.uiState.value.isSalvo)
    }

    @Test
    fun `nao apaga foto nenhuma quando atualizar falha`() {
        val vm = viewModel()
        coEvery { pontoRepository.atualizar(any()) } throws IllegalStateException("falhou")

        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.Salvar)

        coVerify(exactly = 0) { imageStorage.delete(any()) }
        assertFalse(vm.uiState.value.isSalvando)
    }

    @Test
    fun `nao apaga foto nenhuma quando o intervalo minimo bloqueia`() {
        val vm = viewModel()
        val vizinho = ponto.copy(id = 2L, dataHora = LocalDateTime.of(2026, 5, 10, 8, 3), fotoComprovantePath = null)
        coEvery { pontoRepository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns listOf(vizinho)

        vm.onAction(EditPontoAction.AlterarHora(LocalTime.of(8, 1)))
        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.Salvar)

        coVerify(exactly = 0) { pontoRepository.atualizar(any()) }
        coVerify(exactly = 0) { imageStorage.delete(any()) }
        assertTrue(vm.uiState.value.erro != null)
    }

    @Test
    fun `remover e tirar foto nova apaga so a antiga ao salvar`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.AlterarFoto("comprovantes/b.jpg"))
        vm.onAction(EditPontoAction.Salvar)

        coVerify { pontoRepository.atualizar(match { it.fotoComprovantePath == "comprovantes/b.jpg" }) }
        coVerify(exactly = 1) { imageStorage.delete("comprovantes/a.jpg") }
        coVerify(exactly = 0) { imageStorage.delete("comprovantes/b.jpg") }
    }

    @Test
    fun `substituir a foto sem remover tambem apaga a antiga ao salvar`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.AlterarFoto("comprovantes/b.jpg"))
        vm.onAction(EditPontoAction.Salvar)

        coVerify(exactly = 1) { imageStorage.delete("comprovantes/a.jpg") }
        coVerify(exactly = 0) { imageStorage.delete("comprovantes/b.jpg") }
    }

    @Test
    fun `descartar com foto nova apaga a nova e preserva a original`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.AlterarFoto("comprovantes/b.jpg"))
        vm.onAction(EditPontoAction.Descartar)

        coVerify(exactly = 1) { imageStorage.delete("comprovantes/b.jpg") }
        coVerify(exactly = 0) { imageStorage.delete("comprovantes/a.jpg") }
        assertEquals("comprovantes/a.jpg", vm.uiState.value.fotoRelativePath)
        assertEquals(0, vm.uiState.value.totalAlteracoes)
    }

    @Test
    fun `descartar sem foto nova nao apaga nada`() {
        val vm = viewModel()

        vm.onAction(EditPontoAction.RemoverFoto)
        vm.onAction(EditPontoAction.Descartar)

        coVerify(exactly = 0) { imageStorage.delete(any()) }
    }
}
