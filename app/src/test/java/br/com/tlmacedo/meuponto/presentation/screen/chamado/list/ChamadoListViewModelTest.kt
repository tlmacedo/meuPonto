package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ChamadoListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val chamadoRepository = mockk<ChamadoRepository>(relaxed = true)
    private val chamadoSyncRepository = mockk<ChamadoSyncRepository>(relaxed = true)
    private val chamadoSyncScheduler =
        mockk<br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler>(relaxed = true)
    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }
    private val agora = LocalDateTime.of(2026, 5, 23, 12, 0)
    private lateinit var chamados: List<Chamado>

    @Before
    fun setUp() {
        chamados = listOf(
            chamado(
                id = 1,
                identificador = "CHM-001",
                titulo = "Erro no backup",
                descricao = "Falha ao anexar zip",
                status = StatusChamado.ABERTO,
                categoria = CategoriaChamado.BUG,
                prioridade = PrioridadeChamado.ALTA,
                criadoEm = agora.minusDays(2)
            ),
            chamado(
                id = 2,
                identificador = "CHM-002",
                titulo = "Enviar evidência",
                descricao = "Equipe pediu logs",
                status = StatusChamado.AGUARDANDO_USUARIO,
                categoria = CategoriaChamado.SUPORTE_TECNICO,
                prioridade = PrioridadeChamado.MEDIA,
                criadoEm = agora.minusDays(10)
            ),
            chamado(
                id = 3,
                identificador = "CHM-003",
                titulo = "Dúvida concluída",
                descricao = "Chamado fechado",
                status = StatusChamado.RESOLVIDO,
                categoria = CategoriaChamado.DUVIDA,
                prioridade = PrioridadeChamado.BAIXA,
                criadoEm = agora.minusDays(40)
            )
        )
    }

    @Test
    fun `filtrarChamados filtra por status aguardando usuario`() {
        val resultado = filtrarChamados(
            chamados,
            ChamadoListFiltros(status = setOf(ChamadoStatusFiltro.AGUARDANDO_USUARIO)),
            agora
        )

        assertThat(resultado.map { it.id }).containsExactly(2L)
    }

    @Test
    fun `filtrarChamados filtra por periodo categoria e prioridade`() {
        val resultado = filtrarChamados(
            chamados,
            ChamadoListFiltros(
                periodo = ChamadoPeriodoFiltro.ULTIMOS_7_DIAS,
                categorias = setOf(CategoriaChamado.BUG),
                prioridades = setOf(PrioridadeChamado.ALTA)
            ),
            agora
        )

        assertThat(resultado.map { it.id }).containsExactly(1L)
    }

    @Test
    fun `filtrarChamados respeita periodo personalizado`() {
        val resultado = filtrarChamados(
            chamados,
            ChamadoListFiltros(
                periodo = ChamadoPeriodoFiltro.PERSONALIZADO,
                dataInicial = LocalDate.of(2026, 5, 1),
                dataFinal = LocalDate.of(2026, 5, 20)
            ),
            agora
        )

        assertThat(resultado.map { it.id }).containsExactly(2L)
    }

    @Test
    fun `viewModel aplica e limpa filtros`() = runTest {
        every { chamadoRepository.observarTodos() } returns flowOf(chamados)
        every { chamadoRepository.observarTodoHistorico() } returns flowOf(emptyList())

        every { chamadoSyncRepository.observarPendentes() } returns flowOf(0)
        every { chamadoSyncRepository.observarDiagnostico() } returns MutableStateFlow(
            ChamadoSyncDiagnostico(null, "NUNCA", null, null)
        )
        val viewModel =
            ChamadoListViewModel(
                SavedStateHandle(),
                chamadoRepository,
                chamadoSyncRepository,
                chamadoSyncScheduler,
                context,
                resolvedorDeTeste(context),
            )

        viewModel.alterarStatusFiltro(setOf(ChamadoStatusFiltro.FECHADOS))
        val filtrado = viewModel.uiState.value as ChamadoListUiState.Success
        assertThat(filtrado.chamados.map { it.id }).containsExactly(3L)
        assertThat(filtrado.filtros.possuiFiltrosAtivos).isTrue()

        viewModel.limparFiltros()
        val limpo = viewModel.uiState.value as ChamadoListUiState.Success
        assertThat(limpo.chamados).hasSize(3)
        assertThat(limpo.filtros.possuiFiltrosAtivos).isFalse()
    }

    @Test
    fun `viewModel preserva modo consulta e posicao no SavedStateHandle`() = runTest {
        every { chamadoRepository.observarTodos() } returns flowOf(chamados)
        every { chamadoRepository.observarTodoHistorico() } returns flowOf(emptyList())
        every { chamadoSyncRepository.observarPendentes() } returns flowOf(0)
        every { chamadoSyncRepository.observarDiagnostico() } returns MutableStateFlow(
            ChamadoSyncDiagnostico(null, "NUNCA", null, null)
        )
        val state = SavedStateHandle()
        val viewModel = ChamadoListViewModel(
            state,
            chamadoRepository,
            chamadoSyncRepository,
            chamadoSyncScheduler,
            context,
            resolvedorDeTeste(context),
        )

        viewModel.abrirBusca()
        viewModel.alterarBusca("backup zip")
        viewModel.salvarPosicaoBusca(4, 72)
        advanceUntilIdle()

        assertThat(viewModel.searchActive.value).isTrue()
        assertThat(viewModel.searchQuery.value).isEqualTo("backup zip")
        assertThat(viewModel.posicaoInicialBusca()).isEqualTo(4 to 72)
        val resultado = viewModel.uiState.value as ChamadoListUiState.Success
        assertThat(resultado.resultadosBusca.map { it.chamado.id }).containsExactly(1L)

        viewModel.fecharBusca()
        assertThat(viewModel.searchActive.value).isFalse()
        assertThat(viewModel.searchQuery.value).isEmpty()
        assertThat(viewModel.posicaoInicialBusca()).isEqualTo(0 to 0)
    }

    @Test
    fun `mostrar aguardando validacao fecha busca e aplica somente aguardando teste`() = runTest {
        val aguardando = chamado(
            id = 4,
            identificador = "CHM-004",
            titulo = "Validar correção",
            descricao = "Solução disponível para teste",
            status = StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            categoria = CategoriaChamado.SUPORTE_TECNICO,
            prioridade = PrioridadeChamado.MEDIA,
            criadoEm = agora.minusHours(1),
        )
        every { chamadoRepository.observarTodos() } returns flowOf(chamados + aguardando)
        every { chamadoRepository.observarTodoHistorico() } returns flowOf(emptyList())
        every { chamadoSyncRepository.observarPendentes() } returns flowOf(0)
        every { chamadoSyncRepository.observarDiagnostico() } returns MutableStateFlow(
            ChamadoSyncDiagnostico(null, "NUNCA", null, null)
        )
        val viewModel = ChamadoListViewModel(
            SavedStateHandle(),
            chamadoRepository,
            chamadoSyncRepository,
            chamadoSyncScheduler,
            context,
            resolvedorDeTeste(context),
        )

        viewModel.abrirBusca()
        viewModel.alterarBusca("correção")
        viewModel.alterarCategoriaFiltro(setOf(CategoriaChamado.BUG))
        viewModel.mostrarAguardandoValidacao()
        advanceUntilIdle()

        val resultado = viewModel.uiState.value as ChamadoListUiState.Success
        assertThat(viewModel.searchActive.value).isFalse()
        assertThat(viewModel.searchQuery.value).isEmpty()
        assertThat(resultado.filtros.status)
            .containsExactly(ChamadoStatusFiltro.AGUARDANDO_TESTE)
        assertThat(resultado.filtros.categorias).isEmpty()
        assertThat(resultado.chamados.map { it.id }).containsExactly(4L)
        assertThat(resultado.aguardandoValidacao).isEqualTo(1)
    }

    @Test
    fun `argumento de navegacao abre lista filtrada em aguardando teste`() = runTest {
        val aguardando = chamado(
            id = 4,
            identificador = "CHM-004",
            titulo = "Validar correção",
            descricao = "Solução disponível para teste",
            status = StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            categoria = CategoriaChamado.SUPORTE_TECNICO,
            prioridade = PrioridadeChamado.MEDIA,
            criadoEm = agora.minusHours(1),
        )
        every { chamadoRepository.observarTodos() } returns flowOf(chamados + aguardando)
        every { chamadoRepository.observarTodoHistorico() } returns flowOf(emptyList())
        every { chamadoSyncRepository.observarPendentes() } returns flowOf(0)
        every { chamadoSyncRepository.observarDiagnostico() } returns MutableStateFlow(
            ChamadoSyncDiagnostico(null, "NUNCA", null, null)
        )

        val viewModel = ChamadoListViewModel(
            SavedStateHandle(mapOf("aguardandoValidacao" to true)),
            chamadoRepository,
            chamadoSyncRepository,
            chamadoSyncScheduler,
            context,
            resolvedorDeTeste(context),
        )
        advanceUntilIdle()

        val resultado = viewModel.uiState.value as ChamadoListUiState.Success
        assertThat(resultado.filtros.status)
            .containsExactly(ChamadoStatusFiltro.AGUARDANDO_TESTE)
        assertThat(resultado.chamados.map { it.id }).containsExactly(4L)
    }

    private fun chamado(
        id: Long,
        identificador: String,
        titulo: String,
        descricao: String,
        status: StatusChamado,
        categoria: CategoriaChamado,
        prioridade: PrioridadeChamado,
        criadoEm: LocalDateTime
    ) = Chamado(
        id = id,
        identificador = identificador,
        titulo = titulo,
        descricao = descricao,
        categoria = categoria,
        prioridade = prioridade,
        status = status,
        empregoId = null,
        usuarioEmail = "usuario@test.com",
        usuarioNome = "Usuário",
        resposta = null,
        criadoEm = criadoEm,
        atualizadoEm = criadoEm
    )
}
