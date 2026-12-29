package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ExportarPacoteChamadoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ExportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.chamado.ImportarRespostaChamadoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ChamadoDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val chamadoRepository = mockk<ChamadoRepository>(relaxed = true)
    private val importarRespostaChamadoUseCase = mockk<ImportarRespostaChamadoUseCase>()
    private val exportarRespostaChamadoUseCase = mockk<ExportarRespostaChamadoUseCase>()
    private val exportarPacoteChamadoUseCase = mockk<ExportarPacoteChamadoUseCase>()
    private val chamadoSyncRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository>(relaxed = true)
    private val chamadoSyncScheduler =
        mockk<br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler>(relaxed = true)

    private val chamado = Chamado(
        id = 21L,
        identificador = "CHM-20260604-DETAIL01",
        titulo = "Erro na importação",
        descricao = "Descrição do chamado",
        categoria = CategoriaChamado.BUG,
        prioridade = PrioridadeChamado.ALTA,
        status = StatusChamado.PACOTE_EXPORTADO,
        empregoId = null,
        usuarioEmail = "usuario@teste.com",
        usuarioNome = "Usuário Teste",
        resposta = null,
        criadoEm = LocalDateTime.of(2026, 6, 4, 8, 0),
        atualizadoEm = LocalDateTime.of(2026, 6, 4, 8, 5),
        tokenSync = "TOKEN_SYNC_TESTE",
        sequenciaSync = 2
    )

    @Before
    fun setup() {
        every { chamadoRepository.observarPorId(any()) } returns flowOf(chamado)
        every { chamadoRepository.observarHistorico(any()) } returns flowOf(emptyList())
        coEvery { chamadoRepository.buscarPorId(any()) } returns chamado
    }

    @Test
    fun `marcar enviado deve atualizar status e expor mensagem de sucesso`() = runTest {
        val viewModel = createViewModel()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = StatusChamado.ENVIADO_PARA_EQUIPE,
                mensagem = any()
            )
        } returns Result.success(chamado.copy(status = StatusChamado.ENVIADO_PARA_EQUIPE))

        viewModel.onMarcarComoEnviadoParaEquipe()
        awaitUntil { viewModel.exportState.value.mensagem != null }

        assertThat(viewModel.exportState.value.mensagem).contains("marcado como enviado")
        coVerify {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = StatusChamado.ENVIADO_PARA_EQUIPE,
                mensagem = match { it.contains("PACOTE_ENVIADO_PARA_EQUIPE") }
            )
        }
    }

    @Test
    fun `arquivo de resposta selecionado deve preencher preview rico`() = runTest {
        val viewModel = createViewModel()
        val resposta = RespostaChamado(
            identificador = chamado.identificador,
            sequencia = 4,
            supportRevision = 2,
            tokenSync = chamado.tokenSync,
            novoStatus = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            supportStatus = "RESOLVIDO",
            mensagem = "A correção foi liberada.",
            tituloMensagemUsuario = "Chamado resolvido pela equipe",
            proximaAcao = "Atualize o app e teste novamente.",
            resumoAnalise = "Falha reproduzida e corrigida.",
            causaRaiz = "Rotina de atualização não disparava.",
            comentarios = listOf("Correção publicada."),
            solicitacoes = emptyList(),
            respondidoPor = "Equipe MeuPonto",
            processadoEm = LocalDateTime.of(2026, 6, 4, 9, 0),
            solucaoDisponivelVersionName = "1.2.17",
            solucaoDisponivelVersionCode = 17,
            documentoHumano = "## Atendimento\n\nDetalhes técnicos."
        )
        coEvery { importarRespostaChamadoUseCase.parsear(any()) } returns Result.success(resposta)

        viewModel.onArquivoRespostaSelecionado(mockk<Uri>(relaxed = true))
        awaitUntil { viewModel.importState.value.previa != null }

        val previa = viewModel.importState.value.previa
        assertThat(previa?.supportRevision).isEqualTo(2)
        assertThat(previa?.tituloMensagemUsuario).isEqualTo("Chamado resolvido pela equipe")
        assertThat(previa?.documentoHumano).contains("Detalhes técnicos")
    }

    @Test
    fun `onExportacaoMensagemLida deve limpar mensagem transient`() = runTest {
        val viewModel = createViewModel()
        coEvery {
            chamadoRepository.atualizarStatus(
                chamadoId = any(),
                novoStatus = StatusChamado.ENVIADO_PARA_EQUIPE,
                mensagem = any()
            )
        } returns Result.success(chamado.copy(status = StatusChamado.ENVIADO_PARA_EQUIPE))

        viewModel.onMarcarComoEnviadoParaEquipe()
        awaitUntil { viewModel.exportState.value.mensagem != null }
        assertThat(viewModel.exportState.value.mensagem).isNotNull()

        viewModel.onExportacaoMensagemLida()

        assertThat(viewModel.exportState.value.mensagem).isNull()
        assertThat(viewModel.exportState.value.pendingSharePackage).isNull()
    }

    @Test
    fun `compartilhar pacote atual deve reutilizar ultimo pacote sem regerar`() = runTest {
        val viewModel = createViewModel()
        val pacote = ChamadoPackageResult(
            fileName = "pacote_atual.zip",
            uri = mockk(relaxed = true)
        )
        coEvery { exportarPacoteChamadoUseCase.executar(any()) } returns Result.success(pacote)

        viewModel.onGerarPacoteAtual()
        awaitUntil { viewModel.exportState.value.ultimoPacoteChamado != null }
        viewModel.onExportacaoMensagemLida()

        viewModel.onCompartilharPacoteAtual()

        assertThat(viewModel.exportState.value.pendingSharePackage).isEqualTo(pacote)
        coVerify(exactly = 1) { exportarPacoteChamadoUseCase.executar(any()) }
    }

    @Test
    fun `onExportacaoMensagemLida deve preservar pacote reutilizavel`() = runTest {
        val viewModel = createViewModel()
        val pacote = ChamadoPackageResult(
            fileName = "resposta_usuario.zip",
            uri = mockk(relaxed = true)
        )
        coEvery {
            exportarRespostaChamadoUseCase.executar(
                any(),
                any(),
                any()
            )
        } returns Result.success(pacote)

        viewModel.onExportarResposta("Seguem novos logs.", emptyList())
        awaitUntil { viewModel.exportState.value.ultimaRespostaUsuario != null }

        viewModel.onExportacaoMensagemLida()

        assertThat(viewModel.exportState.value.pendingSharePackage).isNull()
        assertThat(viewModel.exportState.value.ultimaRespostaUsuario).isEqualTo(pacote)
    }

    private suspend fun awaitUntil(predicate: () -> Boolean) {
        withTimeout(5_000) {
            while (!predicate()) {
                delay(10)
            }
        }
    }

    private fun createViewModel() = ChamadoDetailViewModel(
        chamadoRepository = chamadoRepository,
        importarRespostaChamadoUseCase = importarRespostaChamadoUseCase,
        exportarRespostaChamadoUseCase = exportarRespostaChamadoUseCase,
        exportarPacoteChamadoUseCase = exportarPacoteChamadoUseCase,
        chamadoSyncRepository = chamadoSyncRepository,
        chamadoSyncScheduler = chamadoSyncScheduler,
        savedStateHandle = SavedStateHandle(
            mapOf(MeuPontoDestinations.ARG_CHAMADO_ID to chamado.id)
        ),
        context = context,
        textos = resolvedorDeTeste(context),
    )

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }
}
