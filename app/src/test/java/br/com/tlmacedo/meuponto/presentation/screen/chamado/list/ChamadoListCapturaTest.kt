package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoMetricas
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da lista de Chamados redesenhada (cartões neutros, status por ícone, FAB estendido, folha de filtros):
 * lista com vários status, sincronização com pendência, vazio, erro, sem resultado, busca e conteúdo da folha de
 * filtros (sem o ModalBottomSheet), em Escuro 1 e Claro, 360dp, fonte 1.0× e 2.0×. Gravar com
 * `-Proborazzi.test.record=true`; saída em `src/test/snapshots/chamado_lista/`. Sem Hilt e sem diálogos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h800dp-xxhdpi")
class ChamadoListCapturaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val base = LocalDateTime.of(2026, 12, 20, 10, 21, 7)

    private fun chamado(
        id: Long, titulo: String, codigo: String, status: StatusChamado, prioridade: PrioridadeChamado,
        categoria: CategoriaChamado, sync: String, anexos: Int = 0, metricas: ChamadoMetricas? = null,
    ) = Chamado(
        id = id, identificador = codigo, titulo = titulo, descricao = "Descrição de exemplo.",
        categoria = categoria, prioridade = prioridade, status = status, empregoId = null,
        usuarioEmail = "usuario@exemplo.com", usuarioNome = "Usuário", resposta = null,
        anexos = if (anexos > 0) ArrayList((1..anexos).map { "/inexistente/anexo$it.png" }) else null,
        criadoEm = base.minusDays(id), atualizadoEm = base.minusHours(id * 5), syncStatus = sync,
        metricas = metricas,
    )

    private val chamados = listOf(
        chamado(1, "Intervalo não aparece no espelho", "CHM-9A41C0E2", StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
            PrioridadeChamado.ALTA, CategoriaChamado.BUG, "SYNCED", anexos = 2,
            metricas = ChamadoMetricas(tempoAbertoSegundos = 5 * 3600, tempoParaVersaoSegundos = 3 * 86400)),
        chamado(2, "Compartilhar o dia no WhatsApp", "CHM-DED31C20", StatusChamado.EM_ANALISE,
            PrioridadeChamado.MEDIA, CategoriaChamado.SUGESTAO, "SYNCED",
            metricas = ChamadoMetricas(tempoAbertoSegundos = 3 * 86400, tempoResolucaoSegundos = null)),
        chamado(3, "Não consigo editar um ponto antigo", "CHM-41305769", StatusChamado.ABERTO,
            PrioridadeChamado.CRITICA, CategoriaChamado.SUPORTE_TECNICO, "PENDING"),
        chamado(4, "Erro ao exportar relatório", "CHM-0C77A1B3", StatusChamado.RESOLVIDO,
            PrioridadeChamado.BAIXA, CategoriaChamado.BUG, "ERROR"),
    )

    private val diagOnline = ChamadoSyncDiagnostico("https://suporte.exemplo", "ONLINE", null, null)
    private val diagOffline = ChamadoSyncDiagnostico(
        "https://suporte.exemplo", "OFFLINE", "2026-12-21T09:14:00Z", "falha de conexão com o servidor (timeout)",
    )

    private fun gravar(nome: String, fonte: Float, tema: String, conteudo: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { conteudo() }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/chamado_lista/$nome.png")
    }

    @Composable
    private fun Lista(diag: ChamadoSyncDiagnostico, pendentes: Int, filtros: ChamadoListFiltros, itens: List<Chamado>) {
        Column {
            SyncDiagnosticsPanel(diagnostics = diag, pending = pendentes, endpoint = "suporte.exemplo")
            SupportSearchAndFilterHeader(filtros = filtros, total = chamados.size, totalFiltrado = itens.size, onOpenFilters = {})
            itens.forEach { ChamadoListItem(chamado = it, onItemClick = {}) }
        }
    }

    @Composable
    private fun Sucesso() = Lista(diagOnline, 0, ChamadoListFiltros(), chamados)

    @Composable
    private fun ComPendencia() = Lista(
        diagOffline, 2,
        ChamadoListFiltros(status = setOf(ChamadoStatusFiltro.AGUARDANDO_USUARIO), periodo = ChamadoPeriodoFiltro.ULTIMOS_7_DIAS),
        chamados.take(1),
    )

    @Composable
    private fun Busca() = Column(modifier = Modifier.padding(16.dp)) {
        ChamadoSearchResultCard(
            ChamadoSearchResult(chamados[0], score = 10, camposEncontrados = listOf(R.string.chamado_busca_campo_titulo, R.string.chamado_busca_campo_descricao)),
            onItemClick = {},
        )
    }

    @Composable
    private fun Folha() = ChamadoFiltroConteudo(
        draft = ChamadoListFiltros(
            status = setOf(ChamadoStatusFiltro.AGUARDANDO_USUARIO, ChamadoStatusFiltro.AGUARDANDO_TESTE),
            periodo = ChamadoPeriodoFiltro.PERSONALIZADO,
            dataInicial = LocalDate.of(2026, 12, 1), dataFinal = LocalDate.of(2026, 12, 21),
            categorias = setOf(CategoriaChamado.BUG),
            prioridades = setOf(PrioridadeChamado.ALTA, PrioridadeChamado.CRITICA),
        ),
        onDraftChange = {}, onClose = {}, onClear = {}, onApply = {},
    )

    @Test fun lista_escuro() = gravar("lista_escuro", 1f, "dark") { Sucesso() }
    @Test fun lista_claro() = gravar("lista_claro", 1f, "light") { Sucesso() }
    @Test fun pendencia_escuro() = gravar("pendencia_escuro", 1f, "dark") { ComPendencia() }
    @Test fun pendencia_claro() = gravar("pendencia_claro", 1f, "light") { ComPendencia() }
    @Test fun vazio_escuro() = gravar("vazio_escuro", 1f, "dark") { Box(Modifier.fillMaxSize()) { EmptySupportState(Modifier.fillMaxSize(), {}) } }
    @Test fun vazio_claro() = gravar("vazio_claro", 1f, "light") { Box(Modifier.fillMaxSize()) { EmptySupportState(Modifier.fillMaxSize(), {}) } }
    @Test fun erro_escuro() = gravar("erro_escuro", 1f, "dark") { SupportErrorState("Não foi possível carregar os chamados.", Modifier.fillMaxSize()) }
    @Test fun erro_claro() = gravar("erro_claro", 1f, "light") { SupportErrorState("Não foi possível carregar os chamados.", Modifier.fillMaxSize()) }
    @Test fun sem_resultado_escuro() = gravar("sem_resultado_escuro", 1f, "dark") { NoFilteredSupportState(onLimparFiltros = {}) }
    @Test fun busca_escuro() = gravar("busca_escuro", 1f, "dark") { Busca() }
    @Test fun busca_claro() = gravar("busca_claro", 1f, "light") { Busca() }
    @Test fun filtro_escuro() = gravar("filtro_escuro", 1f, "dark") { Folha() }
    @Test fun filtro_claro() = gravar("filtro_claro", 1f, "light") { Folha() }

    @Test fun lista_escuro_fonte2x() = gravar("lista_escuro_fonte2x", 2f, "dark") { Sucesso() }
    @Test fun lista_claro_fonte2x() = gravar("lista_claro_fonte2x", 2f, "light") { Sucesso() }
    @Test fun pendencia_escuro_fonte2x() = gravar("pendencia_escuro_fonte2x", 2f, "dark") { ComPendencia() }
    @Test fun vazio_claro_fonte2x() = gravar("vazio_claro_fonte2x", 2f, "light") { Box(Modifier.fillMaxSize()) { EmptySupportState(Modifier.fillMaxSize(), {}) } }
    @Test fun filtro_escuro_fonte2x() = gravar("filtro_escuro_fonte2x", 2f, "dark") { Folha() }
    @Test fun filtro_claro_fonte2x() = gravar("filtro_claro_fonte2x", 2f, "light") { Folha() }
    @Test fun busca_escuro_fonte2x() = gravar("busca_escuro_fonte2x", 2f, "dark") { Busca() }
}
