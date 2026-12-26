package br.com.tlmacedo.meuponto.presentation.screen.history.captura

import br.com.tlmacedo.meuponto.presentation.screen.history.recursosHistorico
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryContent
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryUiState
import br.com.tlmacedo.meuponto.presentation.screen.history.RolagemSolicitada
import br.com.tlmacedo.meuponto.presentation.screen.history.buildHistoryFilterOptions
import br.com.tlmacedo.meuponto.presentation.screen.history.rotuloIntervalo
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeConfig
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.RelogioCongeladoRule
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Baseline do Histórico: 4 cenários (calendário, lista, vazio, carregando) em claro, escuro,
 * fonte 2x a 360dp e tablet paisagem. Rede de segurança da refatoração da Onda 1B.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HistoricoCapturaTest {
    private val relogio = RelogioCongeladoRule()
    private val composeRule = createComposeRule()

    // O relógio precisa estar congelado antes de a composição começar.
    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(relogio).around(composeRule)

    /**
     * O ThemedScaffold do Histórico chama hiltViewModel() (AdBannerHost), que exige uma Activity Hilt.
     * Este dono já traz um AdsViewModel falso no store; sem HasDefaultViewModelProviderFactory o
     * hiltViewModel() cai no store e devolve o falso. Anúncios ficam desligados em debug.
     */
    private val donoSemHilt: ViewModelStoreOwner = donoDeViewModelsSemHilt()

    /**
     * Nome do arquivo: `<cenario>_<variação>`, onde a variação é o rótulo da configuração
     * (telefone, fonte2x, tablet_paisagem) ou "escuro" quando o tema é escuro.
     */
    private fun capturar(
        cenario: String,
        estado: HistoryUiState,
        config: HomeConfig,
        tema: String = "light",
        folhaFiltros: Boolean = false,
        detalhesResumo: Boolean = false,
        rolarAte: java.time.LocalDate? = null,
        filtroEsgotado: Boolean = false,
        // Falso nos testes que só inspecionam a árvore semântica (sem imagem de referência).
        gravarImagem: Boolean = true
    ) {
        RuntimeEnvironment.setQualifiers(config.qualifiers)
        RuntimeEnvironment.setFontScale(config.fonte)
        val variacao = if (tema == "dark") "escuro" else config.rotulo
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides donoSemHilt) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        val conteudo: @Composable () -> Unit = {
                            if (folhaFiltros) FolhaDeFiltros(estado) else Historico(estado, detalhesResumo, rolarAte, filtroEsgotado)
                        }
                        if (config.comCascaDoAparelho) CascaDoAparelho(conteudo) else conteudo()
                    }
                }
            }
        }
        // As folhas (filtros, detalhes do resumo) são janelas de diálogo: a captura é da janela delas.
        if (!gravarImagem) return
        val alvo = if (folhaFiltros || detalhesResumo) composeRule.onNode(isDialog()) else composeRule.onRoot()
        alvo.captureRoboImage("$DIRETORIO/${cenario}_$variacao.png")
    }

    @Composable
    private fun Historico(
        estado: HistoryUiState,
        detalhesResumo: Boolean = false,
        rolarAte: java.time.LocalDate? = null,
        filtroEsgotado: Boolean = false
    ) {
        HistoryContent(
            uiState = estado,
            onNavigateToHistoricoCiclos = {},
            onNavigateToDay = {},
            onEditarFeriado = {},
            onEditarAusencia = {},
            onNovaAusencia = {},
            onNovoFeriado = {},
            onNavigateToGraficos = {},
            onIrParaHoje = {},
            onDefinirDiaVisivel = {},
            onCarregarMesAnterior = {},
            onCarregarProximoMes = {},
            onFiltroSelecionado = {},
            onAbrirDia = {},
            onFecharDia = {},
            onSaveResumoPeriodoItems = { _, _ -> },
            onToggleVisualizacao = {},
            onLimparFiltros = {},
            onExportar = {},
            onDismissDragTip = {},
            rolagemSolicitada = rolarAte?.let { RolagemSolicitada(it, 1L) },
            detalhesResumoIniciais = detalhesResumo,
            filtroEsgotadoInicial = filtroEsgotado,
        )
    }

    /** Folha de filtros aberta, com um filtro marcado para mostrar chips selecionados e o contador. */
    @Composable
    private fun FolhaDeFiltros(estado: HistoryUiState) {
        val ativos = setOf(FiltroHistorico.INCOMPLETOS)
        HistoryFilterBottomSheet(
            filtrosAtivos = ativos,
            options = buildHistoryFilterOptions(estado.resumoPeriodo, ativos),
            onDismiss = {},
            onApply = {},
            onClear = {},
            intervaloMesRh = estado.mesRhVisivel.rotuloIntervalo(recursosHistorico)
        )
    }

    /** Mesma casca do aparelho da Home: teto de 840dp e padding lateral do TelaAdaptativa. */
    @Composable
    private fun CascaDoAparelho(conteudo: @Composable () -> Unit) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.widthIn(max = LARGURA_MAXIMA_APP).fillMaxSize()) {
                TelaAdaptativa(tipo = TipoConteudo.Painel) { conteudo() }
            }
        }
    }

    // Calendário e lista com o resumo recolhido: mostram o calendário/DiaCards (claro, escuro, tablet).
    @Test fun calendario_telefone() = capturar("calendario", HistoricoFixtures.calendario(), HomeConfig.TELEFONE)
    @Test fun calendario_fonte1_3() = capturar("calendario", HistoricoFixtures.calendario(), HomeConfig.FONTE_1_3)
    @Test fun calendario_escuro() = capturar("calendario", HistoricoFixtures.calendario(), HomeConfig.TELEFONE, "dark")
    @Test fun calendario_rh11_telefone() = capturar("calendario_rh11", HistoricoFixtures.calendarioRh11(), HomeConfig.TELEFONE)
    @Test fun calendario_rh11_escuro() = capturar("calendario_rh11", HistoricoFixtures.calendarioRh11(), HomeConfig.TELEFONE, "dark")
    @Test fun calendario_ciclo_telefone() = capturar("calendario_ciclo", HistoricoFixtures.calendarioCiclo(), HomeConfig.TELEFONE)
    @Test fun calendario_ciclo_escuro() = capturar("calendario_ciclo", HistoricoFixtures.calendarioCiclo(), HomeConfig.TELEFONE, "dark")
    @Test fun calendario_tabletPaisagem() = capturar("calendario", HistoricoFixtures.calendario(), HomeConfig.TABLET_PAISAGEM)
    @Test fun lista_telefone() = capturar("lista", HistoricoFixtures.lista(), HomeConfig.TELEFONE)
    @Test fun lista_categorias_telefone() = capturar("lista_categorias", HistoricoFixtures.listaComCategorias(), HomeConfig.TELEFONE)
    @Test fun lista_categorias_escuro() = capturar("lista_categorias", HistoricoFixtures.listaComCategorias(), HomeConfig.TELEFONE, "dark")
    @Test fun lista_categorias_fonte2x() = capturar("lista_categorias", HistoricoFixtures.listaComCategorias(), HomeConfig.FONTE_GRANDE)
    @Test fun lista_escuro() = capturar("lista", HistoricoFixtures.lista(), HomeConfig.TELEFONE, "dark")
    @Test fun listaFeriados_telefone() = capturar("lista_feriados", HistoricoFixtures.listaComFeriados(), HomeConfig.TELEFONE)
    @Test fun listaFeriados_escuro() = capturar("lista_feriados", HistoricoFixtures.listaComFeriados(), HomeConfig.TELEFONE, "dark")
    @Test fun lista_tabletPaisagem() = capturar("lista", HistoricoFixtures.lista(), HomeConfig.TABLET_PAISAGEM)

    // Fonte 2x a 360dp: resumo expandido, como o app abre por padrão.
    @Test fun calendario_fonte2x() =
        capturar("calendario", HistoricoFixtures.calendario(), HomeConfig.FONTE_GRANDE)
    @Test fun lista_fonte2x() =
        capturar("lista", HistoricoFixtures.lista(), HomeConfig.FONTE_GRANDE)

    // Resumo expandido (claro e escuro): desde a Task 11b ele vive na folha de detalhes aberta pelo
    // toque no cabeçalho fixo; a captura é da folha.
    @Test fun calendarioResumoExpandido_telefone() =
        capturar("calendario_resumo_expandido", HistoricoFixtures.calendario(), HomeConfig.TELEFONE, detalhesResumo = true)
    @Test fun listaResumoExpandido_escuro() =
        capturar("lista_resumo_expandido", HistoricoFixtures.lista(), HomeConfig.TELEFONE, "dark", detalhesResumo = true)

    // Cabeçalho fixo com rolagem (Task 11b): janela set-nov com mês de RH a partir do dia 11; o dia à
    // vista é 15/11, então o cabeçalho mostra "Novembro de 2026 · 11/11 a 10/12", não o mês mais antigo.
    @Test fun cabecalhoRolagem_telefone() =
        capturar("cabecalho_rolagem", HistoricoFixtures.janelaRolada(), HomeConfig.TELEFONE, rolarAte = java.time.LocalDate.of(2026, 11, 15))

    // --- vazio e carregando (o resumo recolhido deixa o estado vazio/carregando visível) ---
    @Test fun vazio_telefone() = capturar("vazio", HistoricoFixtures.vazio(), HomeConfig.TELEFONE)
    @Test fun vazio_escuro() = capturar("vazio", HistoricoFixtures.vazio(), HomeConfig.TELEFONE, "dark")
    @Test fun vazio_fonte2x() = capturar("vazio", HistoricoFixtures.vazio(), HomeConfig.FONTE_GRANDE)
    @Test fun vazio_tabletPaisagem() = capturar("vazio", HistoricoFixtures.vazio(), HomeConfig.TABLET_PAISAGEM)
    @Test fun carregando_telefone() = capturar("carregando", HistoricoFixtures.carregando(), HomeConfig.TELEFONE)
    @Test fun carregando_escuro() = capturar("carregando", HistoricoFixtures.carregando(), HomeConfig.TELEFONE, "dark")
    @Test fun carregando_fonte2x() = capturar("carregando", HistoricoFixtures.carregando(), HomeConfig.FONTE_GRANDE)
    @Test fun carregando_tabletPaisagem() = capturar("carregando", HistoricoFixtures.carregando(), HomeConfig.TABLET_PAISAGEM)

    // Painel inferior do dia (dia incompleto, com pendência) aberto sobre o calendário/lista.
    private fun comPainel(estado: HistoryUiState) =
        estado.copy(diaAberto = java.time.LocalDate.of(2026, 10, 5))

    @Test fun painelDia_telefone() = capturar("painel_dia", comPainel(HistoricoFixtures.calendario()), HomeConfig.TELEFONE)
    @Test fun painelDia_escuro() = capturar("painel_dia", comPainel(HistoricoFixtures.calendario()), HomeConfig.TELEFONE, "dark")
    @Test fun painelDia_fonte2x() = capturar("painel_dia", comPainel(HistoricoFixtures.lista()), HomeConfig.FONTE_GRANDE)
    @Test fun painelDia_tabletPaisagem() = capturar("painel_dia", comPainel(HistoricoFixtures.calendario()), HomeConfig.TABLET_PAISAGEM)

    // Fix round 3: dia útil completo (subtítulo "Jornada completa") e dia futuro (só "Previsto").
    @Test fun painelDiaCompleto_telefone() =
        capturar("painel_dia_completo", HistoricoFixtures.calendario().copy(diaAberto = java.time.LocalDate.of(2026, 10, 7)), HomeConfig.TELEFONE)
    @Test fun painelDiaFuturo_telefone() =
        capturar("painel_dia_futuro", HistoricoFixtures.calendario().copy(diaAberto = java.time.LocalDate.of(2026, 10, 14)), HomeConfig.TELEFONE)

    @Test fun painelDiaAcoes_telefone() = capturar("painel_dia_acoes", HistoricoFixtures.painelComVariasAcoes(), HomeConfig.TELEFONE)

    @Test fun painelDiaSemPontosEspecial_telefone() =
        capturar("painel_dia_sem_pontos_especial", HistoricoFixtures.painelSemPontosComFeriadoEAusencia(), HomeConfig.TELEFONE)

    // Folha de filtros aberta (Onda 1B, Task 11a): capturas novas, sem alterar as existentes.
    @Test fun filtrosFolha_telefone() =
        capturar("filtros_folha", HistoricoFixtures.lista(), HomeConfig.TELEFONE, folhaFiltros = true)
    @Test fun filtrosFolha_escuro() =
        capturar("filtros_folha", HistoricoFixtures.lista(), HomeConfig.TELEFONE, "dark", folhaFiltros = true)
    @Test fun filtrosFolha_fonte2x() =
        capturar("filtros_folha", HistoricoFixtures.lista(), HomeConfig.FONTE_GRANDE, folhaFiltros = true)

    // Estados explícitos (Task 11b): sem emprego, erro de carga e rodapé da lista filtrada.
    @Test fun semEmprego_telefone() = capturar("sem_emprego", HistoricoFixtures.semEmprego(), HomeConfig.TELEFONE)
    @Test fun semEmprego_fonte2x() = capturar("sem_emprego", HistoricoFixtures.semEmprego(), HomeConfig.FONTE_GRANDE)
    @Test fun erro_telefone() = capturar("erro", HistoricoFixtures.erro(), HomeConfig.TELEFONE)
    @Test fun erro_escuro() = capturar("erro", HistoricoFixtures.erro(), HomeConfig.TELEFONE, "dark")
    // Falha de carga com dias na tela (review do PR #100, item A): faixa de erro com "Tentar de novo".
    @Test fun erroComRegistros_telefone() = capturar("erro_com_registros", HistoricoFixtures.erroComRegistros(), HomeConfig.TELEFONE)
    @Test fun erroComRegistros_escuro() =
        capturar("erro_com_registros", HistoricoFixtures.erroComRegistros(), HomeConfig.TELEFONE, "dark")
    @Test fun erroComRegistros_fonte2x() =
        capturar("erro_com_registros", HistoricoFixtures.erroComRegistros(), HomeConfig.FONTE_GRANDE)

    @Test fun erroComRegistros_ofereceTentarDeNovoENaoAvisaMesSemPontos() {
        val semPontos = HistoricoFixtures.erroComRegistros().let { it.copy(diasHistorico = it.diasHistorico.filter { d -> d.pontos.isEmpty() }) }
        capturar("", semPontos, HomeConfig.TELEFONE, gravarImagem = false)
        composeRule.onNodeWithText("Tentar de novo").assertExists()
        composeRule.onNodeWithText("Toque num dia para registrar o ponto.").assertDoesNotExist()
    }

    // Falha no resumo do mês de RH (review do PR #100, item B): cabeçalho com erro e "Tentar de novo".
    @Test fun erroResumo_telefone() = capturar("erro_resumo", HistoricoFixtures.erroNoResumo(), HomeConfig.TELEFONE)
    @Test fun erroResumo_escuro() = capturar("erro_resumo", HistoricoFixtures.erroNoResumo(), HomeConfig.TELEFONE, "dark")
    @Test fun erroResumo_fonte2x() = capturar("erro_resumo", HistoricoFixtures.erroNoResumo(), HomeConfig.FONTE_GRANDE)

    @Test fun erroResumo_cabecalhoEFolhaOferecemTentarDeNovoEnaoDizemAtualizando() {
        capturar("", HistoricoFixtures.erroNoResumo(), HomeConfig.TELEFONE, gravarImagem = false)
        composeRule.onNodeWithText("Não foi possível carregar o resumo deste mês.").assertExists()
        composeRule.onNodeWithText("Tentar de novo").assertExists()
        composeRule.onNodeWithText("Atualizando o resumo deste mês…").assertDoesNotExist()
    }

    @Test fun rodapeFiltro_telefone() =
        capturar("rodape_filtro", HistoricoFixtures.listaFiltroEsgotado(), HomeConfig.TELEFONE, filtroEsgotado = true)
    @Test fun rodapeFiltro_fonte2x() =
        capturar("rodape_filtro", HistoricoFixtures.listaFiltroEsgotado(), HomeConfig.FONTE_GRANDE, filtroEsgotado = true)

    // Filtro sem nenhum dia na janela carregada (correção do code-review): rodapé "Carregar mais" e "Limpar filtros".
    @Test fun filtroSemResultado_telefone() =
        capturar("filtro_sem_resultado", HistoricoFixtures.listaFiltroSemResultado(), HomeConfig.TELEFONE)
    @Test fun filtroSemResultado_escuro() =
        capturar("filtro_sem_resultado", HistoricoFixtures.listaFiltroSemResultado(), HomeConfig.TELEFONE, "dark")
    @Test fun filtroSemResultado_fonte2x() =
        capturar("filtro_sem_resultado", HistoricoFixtures.listaFiltroSemResultado(), HomeConfig.FONTE_GRANDE)

    @Test fun filtroSemResultado_ofereceCarregarMaisELimparFiltros() {
        capturar("", HistoricoFixtures.listaFiltroSemResultado(), HomeConfig.TELEFONE, gravarImagem = false)
        composeRule.onNodeWithText("Nenhum dia neste filtro nos meses carregados").assertExists()
        composeRule.onNodeWithText("Carregar mais").assertExists()
        composeRule.onNodeWithText("Limpar filtros").assertExists()
    }

    @Test fun filtroSemResultado_noLimiteDaAdmissaoNaoOfereceCarregarMais() {
        val noLimite = HistoricoFixtures.listaFiltroSemResultado().let { it.copy(mesMaisAntigoPermitido = it.janelaPedida.maisAntigo) }
        capturar("", noLimite, HomeConfig.TELEFONE, gravarImagem = false)
        composeRule.onNodeWithText("Carregar mais").assertDoesNotExist()
        composeRule.onNodeWithText("Limpar filtros").assertExists()
    }

    // Com falha de carga, o filtro sem dia não pode afirmar "Nenhum resultado": só o banner com retry.
    @Test fun filtroSemResultadoComErro_telefone() =
        capturar("filtro_sem_resultado_erro", HistoricoFixtures.listaFiltroSemResultadoComErro(), HomeConfig.TELEFONE)

    @Test fun filtroSemResultadoComErro_mostraSoOBannerDeErro() {
        capturar("", HistoricoFixtures.listaFiltroSemResultadoComErro(), HomeConfig.TELEFONE, gravarImagem = false)
        composeRule.onNodeWithText("Tentar de novo").assertExists()
        composeRule.onNodeWithText("Nenhum resultado").assertDoesNotExist()
        composeRule.onNodeWithText("Limpar filtros").assertDoesNotExist()
        composeRule.onNodeWithText("Nenhum dia neste filtro nos meses carregados").assertDoesNotExist()
    }

    companion object {
        const val DIRETORIO = "src/test/snapshots/historico"
        val LARGURA_MAXIMA_APP = 840.dp
    }

    // Limite da admissão: aviso "Início do seu histórico" no topo do calendário e no fim da lista.
    @Test fun inicioHistoricoCalendario_telefone() =
        capturar("inicio_historico_calendario", HistoricoFixtures.calendarioInicioHistorico(), HomeConfig.TELEFONE)
    @Test fun inicioHistoricoCalendario_escuro() =
        capturar("inicio_historico_calendario", HistoricoFixtures.calendarioInicioHistorico(), HomeConfig.TELEFONE, "dark")
    @Test fun inicioHistoricoCalendario_fonte2x() =
        capturar("inicio_historico_calendario", HistoricoFixtures.calendarioInicioHistoricoFonteGrande(), HomeConfig.FONTE_GRANDE)
    @Test fun inicioHistoricoLista_telefone() =
        capturar("inicio_historico_lista", HistoricoFixtures.listaInicioHistorico(), HomeConfig.TELEFONE)
    @Test fun inicioHistoricoLista_escuro() =
        capturar("inicio_historico_lista", HistoricoFixtures.listaInicioHistorico(), HomeConfig.TELEFONE, "dark")
    @Test fun inicioHistoricoLista_fonte2x() =
        capturar("inicio_historico_lista", HistoricoFixtures.listaInicioHistorico(), HomeConfig.FONTE_GRANDE)
}
