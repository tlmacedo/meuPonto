package br.com.tlmacedo.meuponto.presentation.screen.home.captura

import br.com.tlmacedo.meuponto.presentation.screen.home.barraDeAcoesFixa
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeBotoesFlutuantes
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeBarraAcoes
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import androidx.compose.material3.FabPosition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeContent
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeFixtures.comResumo
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeFixtures.emBlocos
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeDaySearchContent
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeUiState
import br.com.tlmacedo.meuponto.presentation.screen.home.search.DiaSearchCategory
import br.com.tlmacedo.meuponto.presentation.screen.home.search.DiaSearchResult
import br.com.tlmacedo.meuponto.presentation.screen.home.search.HomeDaySearchContentState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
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
 * Baseline da Home: 8 cenários x 4 configurações, mais tema escuro, estilo Painel de Embarque e busca do dia.
 * Rede de segurança da refatoração: qualquer mudança visual não intencional quebra o verify.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeCapturaTest {
    private val relogio = RelogioCongeladoRule()
    private val composeRule = createComposeRule()

    // O relógio precisa estar congelado antes de a composição começar.
    @get:Rule
    val regras: RuleChain = RuleChain.outerRule(relogio).around(composeRule)

    private fun configurar(config: HomeConfig) {
        RuntimeEnvironment.setQualifiers(config.qualifiers)
        RuntimeEnvironment.setFontScale(config.fonte)
    }

    /** Único ponto que conhece o prefixo do diretório de baselines. */
    private fun gravar(nome: String) {
        composeRule.onRoot().captureRoboImage("$DIRETORIO/$nome.png")
    }

    private fun capturar(
        nome: String,
        estado: HomeUiState,
        config: HomeConfig,
        tema: String = "light",
        menuAberto: Boolean = false,
    ) {
        configurar(config)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                // Surface com o fundo do tema: sem ele a janela do Robolectric aparece clara no tema escuro.
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CascaDoAparelho(estado, menuAberto) {
                        HomeContent(
                            uiState = estado,
                            onAction = {},
                            onNavigateToFotoVisualizacao = {},
                            verificarDiaEspecialUseCase = null,
                            ausenciaRepository = null,
                            onNavigateToPendencias = {},
                        )
                    }
                }
            }
        }
        gravar(nome)
    }

    /**
     * Mesma casca do aparelho: MainActivity centraliza o app com teto de 840dp e a HomeScreen usa
     * TelaAdaptativa(Painel) → ThemedScaffold, com o padding do AdaptiveInfo, a barra de ações no pé e o
     * menu do "+" acima dela. Sem a barra superior nem as abas (sem Hilt).
     * Ex.: tablet 1280dp → conteúdo de 840 − 2×32 = 776dp, não 1280dp.
     */
    @Composable
    private fun CascaDoAparelho(estado: HomeUiState, menuAberto: Boolean, conteudo: @Composable () -> Unit) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.widthIn(max = LARGURA_MAXIMA_APP).fillMaxSize()) {
                val barraFixa = barraDeAcoesFixa(LocalAdaptiveInfo.current)
                TelaAdaptativa(
                    tipo = TipoConteudo.Painel,
                    floatingActionButtonPosition = if (barraFixa) FabPosition.Start else FabPosition.End,
                    floatingActionButton = {
                        HomeBotoesFlutuantes(estado, barraFixa, menuAberto, {}, false, {})
                    },
                    bottomBar = { if (barraFixa) HomeBarraAcoes(estado, {}, menuAberto, {}) },
                ) { conteudo() }
            }
        }
    }

    private fun todas(cenario: String, estado: HomeUiState, config: HomeConfig) =
        capturar("${cenario}_${config.rotulo}", estado, config)

    // --- 8 cenários x 4 configurações ---
    @Test fun diaNormal_telefone() = todas("dia_normal", HomeFixtures.diaNormal(), HomeConfig.TELEFONE)
    @Test fun diaNormal_fonte2x() = todas("dia_normal", HomeFixtures.diaNormal(), HomeConfig.FONTE_GRANDE)
    @Test fun diaNormal_tabletRetrato() = todas("dia_normal", HomeFixtures.diaNormal(), HomeConfig.TABLET_RETRATO)
    @Test fun diaNormal_tabletPaisagem() = todas("dia_normal", HomeFixtures.diaNormal(), HomeConfig.TABLET_PAISAGEM)

    @Test fun diaNormal_tabletPaisagemFonte2x() = todas("dia_normal", HomeFixtures.diaNormal(), HomeConfig.TABLET_PAISAGEM_FONTE_GRANDE)

    @Test fun diaVazio_telefone() = todas("dia_vazio", HomeFixtures.diaVazio(), HomeConfig.TELEFONE)
    @Test fun diaVazio_fonte2x() = todas("dia_vazio", HomeFixtures.diaVazio(), HomeConfig.FONTE_GRANDE)
    @Test fun diaVazio_tabletRetrato() = todas("dia_vazio", HomeFixtures.diaVazio(), HomeConfig.TABLET_RETRATO)
    @Test fun diaVazio_tabletPaisagem() = todas("dia_vazio", HomeFixtures.diaVazio(), HomeConfig.TABLET_PAISAGEM)

    @Test fun ferias_telefone() = todas("ferias", HomeFixtures.ferias(), HomeConfig.TELEFONE)
    @Test fun ferias_fonte2x() = todas("ferias", HomeFixtures.ferias(), HomeConfig.FONTE_GRANDE)
    @Test fun ferias_tabletRetrato() = todas("ferias", HomeFixtures.ferias(), HomeConfig.TABLET_RETRATO)
    @Test fun ferias_tabletPaisagem() = todas("ferias", HomeFixtures.ferias(), HomeConfig.TABLET_PAISAGEM)

    @Test fun feriado_telefone() = todas("feriado", HomeFixtures.feriado(), HomeConfig.TELEFONE)
    @Test fun feriado_fonte2x() = todas("feriado", HomeFixtures.feriado(), HomeConfig.FONTE_GRANDE)
    @Test fun feriado_tabletRetrato() = todas("feriado", HomeFixtures.feriado(), HomeConfig.TABLET_RETRATO)
    @Test fun feriado_tabletPaisagem() = todas("feriado", HomeFixtures.feriado(), HomeConfig.TABLET_PAISAGEM)

    @Test fun inconsistencia_telefone() = todas("inconsistencia", HomeFixtures.inconsistencia(), HomeConfig.TELEFONE)
    @Test fun inconsistencia_fonte2x() = todas("inconsistencia", HomeFixtures.inconsistencia(), HomeConfig.FONTE_GRANDE)
    @Test fun inconsistencia_tabletRetrato() = todas("inconsistencia", HomeFixtures.inconsistencia(), HomeConfig.TABLET_RETRATO)
    @Test fun inconsistencia_tabletPaisagem() = todas("inconsistencia", HomeFixtures.inconsistencia(), HomeConfig.TABLET_PAISAGEM)

    @Test fun ausencia_telefone() = todas("ausencia", HomeFixtures.ausencia(), HomeConfig.TELEFONE)
    @Test fun ausencia_fonte2x() = todas("ausencia", HomeFixtures.ausencia(), HomeConfig.FONTE_GRANDE)
    @Test fun ausencia_tabletRetrato() = todas("ausencia", HomeFixtures.ausencia(), HomeConfig.TABLET_RETRATO)
    @Test fun ausencia_tabletPaisagem() = todas("ausencia", HomeFixtures.ausencia(), HomeConfig.TABLET_PAISAGEM)

    @Test fun diaFuturo_telefone() = todas("dia_futuro", HomeFixtures.diaFuturo(), HomeConfig.TELEFONE)
    @Test fun diaFuturo_fonte2x() = todas("dia_futuro", HomeFixtures.diaFuturo(), HomeConfig.FONTE_GRANDE)
    @Test fun diaFuturo_tabletRetrato() = todas("dia_futuro", HomeFixtures.diaFuturo(), HomeConfig.TABLET_RETRATO)
    @Test fun diaFuturo_tabletPaisagem() = todas("dia_futuro", HomeFixtures.diaFuturo(), HomeConfig.TABLET_PAISAGEM)

    @Test fun semPoderRegistrar_telefone() = todas("sem_registrar", HomeFixtures.semPoderRegistrar(), HomeConfig.TELEFONE)
    @Test fun semPoderRegistrar_fonte2x() = todas("sem_registrar", HomeFixtures.semPoderRegistrar(), HomeConfig.FONTE_GRANDE)
    @Test fun semPoderRegistrar_tabletRetrato() = todas("sem_registrar", HomeFixtures.semPoderRegistrar(), HomeConfig.TABLET_RETRATO)
    @Test fun semPoderRegistrar_tabletPaisagem() = todas("sem_registrar", HomeFixtures.semPoderRegistrar(), HomeConfig.TABLET_PAISAGEM)

    // --- Estilo Blocos e intervalo aberto/aguardando saída, nos dois estilos (rede de segurança do IntervaloCard) ---
    @Test fun diaNormalBlocos_telefone() = todas("dia_normal_blocos", HomeFixtures.diaNormal().emBlocos(), HomeConfig.TELEFONE)
    @Test fun diaNormalBlocos_tabletPaisagem() = todas("dia_normal_blocos", HomeFixtures.diaNormal().emBlocos(), HomeConfig.TABLET_PAISAGEM)
    @Test fun entradaAbertaTimeline_telefone() = todas("entrada_aberta_timeline", HomeFixtures.entradaAberta(), HomeConfig.TELEFONE)
    @Test fun entradaAbertaBlocos_telefone() = todas("entrada_aberta_blocos", HomeFixtures.entradaAberta().emBlocos(), HomeConfig.TELEFONE)
    @Test fun diaCompletoTimeline_telefone() = todas("dia_completo_timeline", HomeFixtures.diaCompleto(), HomeConfig.TELEFONE)
    @Test fun diaCompletoBlocos_telefone() = todas("dia_completo_blocos", HomeFixtures.diaCompleto().emBlocos(), HomeConfig.TELEFONE)

    // --- Variações de tema e estilo visual (telefone) ---
    @Test fun diaNormal_escuro_telefone() =
        capturar("dia_normal_escuro_telefone", HomeFixtures.diaNormal(), HomeConfig.TELEFONE, tema = "dark")

    // Paleta "Escuro 1": as duas visualizações da Home (linha do tempo e blocos de turno) no tema escuro.
    @Test fun diaCompletoTimeline_escuro_telefone() =
        capturar("dia_completo_timeline_escuro_telefone", HomeFixtures.diaCompleto(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun diaCompletoBlocos_escuro_telefone() =
        capturar("dia_completo_blocos_escuro_telefone", HomeFixtures.diaCompleto().emBlocos(), HomeConfig.TELEFONE, tema = "dark")
    @Test fun entradaAbertaBlocos_escuro_telefone() =
        capturar("entrada_aberta_blocos_escuro_telefone", HomeFixtures.entradaAberta().emBlocos(), HomeConfig.TELEFONE, tema = "dark")
    // Botão de registro nos estados sem fundo Lanterna: o texto precisa continuar legível no escuro.
    @Test fun registrarSaida_escuro_telefone() = capturar(
        "registrar_saida_escuro_telefone",
        HomeFixtures.entradaAberta().copy(proximoTipo = ProximoPonto(isEntrada = false, descricao = "Saída", indice = 1)),
        HomeConfig.TELEFONE,
        tema = "dark",
    )
    @Test fun semPoderRegistrar_escuro_telefone() =
        capturar("sem_registrar_escuro_telefone", HomeFixtures.semPoderRegistrar(), HomeConfig.TELEFONE, tema = "dark")
    // Escuro Premium é o padrão do onboarding no modo escuro: precisa sair com a mesma paleta.
    @Test fun diaCompletoTimeline_escuroPremium_telefone() =
        capturar("dia_completo_timeline_escuro_premium_telefone", HomeFixtures.diaCompleto(), HomeConfig.TELEFONE, tema = "dark_premium")
    @Test fun diaCompletoBlocos_escuro_fonte2x() =
        capturar("dia_completo_blocos_escuro_fonte2x", HomeFixtures.diaCompleto().emBlocos(), HomeConfig.FONTE_GRANDE, tema = "dark")

    // --- Modos do ResumoCard (EstiloResumoDia) telefone (rede de segurança do ResumoCard) ---
    // Modo: EXPANDIDO (MetricMiniCard*), COMPACTO = "resumido" (CompactMetricLine*), MINIMIZADO (só cabeçalho + barra).
    private fun resumo(nome: String, modo: EstiloResumoDia) =
        capturar(nome, HomeFixtures.diaNormal().comResumo(modo), HomeConfig.TELEFONE)

    // Resumo novo na paleta Escuro 1: contador nos três tamanhos e com fonte 2x (spec do redesenho, PR 3).
    private fun resumoEscuro(nome: String, modo: EstiloResumoDia, config: HomeConfig = HomeConfig.TELEFONE) =
        capturar(
            nome,
            // Dia útil de 8h: o caso comum, com barra e "Trabalhado de\u00A008h".
            HomeFixtures.entradaAberta().let {
                it.copy(resumoDia = ResumoDia(data = HomeFixtures.DATA, jornadaPrevistaMinutos = 480))
            }.comResumo(modo),
            config,
            tema = "dark",
        )

    @Test fun resumoExpandido_escuro() = resumoEscuro("resumo_expandido_escuro_telefone", EstiloResumoDia.EXPANDIDO)
    @Test fun resumoResumido_escuro() = resumoEscuro("resumo_resumido_escuro_telefone", EstiloResumoDia.COMPACTO)
    @Test fun resumoMinimizado_escuro() = resumoEscuro("resumo_minimizado_escuro_telefone", EstiloResumoDia.MINIMIZADO)
    @Test fun resumoExpandido_escuro_fonte2x() =
        resumoEscuro("resumo_expandido_escuro_fonte2x", EstiloResumoDia.EXPANDIDO, HomeConfig.FONTE_GRANDE)

    // Data mais longa com fonte 2x: outro ano, para provar que nada é cortado (C-57).
    @Test fun dataOutroAno_escuro_fonte2x() = capturar(
        "data_outro_ano_escuro_fonte2x",
        HomeFixtures.diaVazio().copy(dataSelecionada = HomeFixtures.DATA.minusYears(1)),
        HomeConfig.FONTE_GRANDE,
        tema = "dark",
    )

    // Barra fixa (PR 4): dia passado, também de outro ano com fonte 2x, e o menu do "+".
    private val passado = HomeFixtures.diaCompleto().copy(dataSelecionada = HomeFixtures.DATA.minusDays(3))

    @Test fun barraDiaPassado_escuro() =
        capturar("barra_dia_passado_escuro_telefone", passado, HomeConfig.TELEFONE, tema = "dark")
    @Test fun barraOutroAno_escuro_fonte2x() = capturar(
        "barra_dia_passado_outro_ano_escuro_fonte2x",
        HomeFixtures.diaCompleto().copy(dataSelecionada = HomeFixtures.DATA.minusYears(1)),
        HomeConfig.FONTE_GRANDE,
        tema = "dark",
    )
    @Test fun barraMenu_escuro() = capturar(
        "barra_menu_escuro_telefone",
        HomeFixtures.entradaAberta(),
        HomeConfig.TELEFONE,
        tema = "dark",
        menuAberto = true,
    )

    @Test fun resumoExpandido_material3() = resumo("resumo_expandido_material3_telefone", EstiloResumoDia.EXPANDIDO)
    @Test fun resumoResumido_material3() = resumo("resumo_resumido_material3_telefone", EstiloResumoDia.COMPACTO)
    @Test fun resumoMinimizado_material3() = resumo("resumo_minimizado_material3_telefone", EstiloResumoDia.MINIMIZADO)

    // --- Busca do dia ---
    private fun capturarBusca(nome: String, query: String, estado: HomeDaySearchContentState) {
        configurar(HomeConfig.TELEFONE)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = "light") {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeDaySearchContent(
                        query = query,
                        state = estado,
                        onRetry = {},
                        onResultClick = {},
                    )
                }
            }
        }
        gravar(nome)
    }

    @Test fun busca_resultados() = capturarBusca(
        "busca_resultados_telefone",
        "almoço",
        HomeDaySearchContentState(
            results = listOf(
                DiaSearchResult("1", HomeFixtures.DATA, DiaSearchCategory.PONTO, "12:05", pontoId = 2L),
                DiaSearchResult("2", HomeFixtures.DATA.minusDays(1), DiaSearchCategory.COMENTARIO, "Almoço com a equipe", origem = "Ponto"),
                DiaSearchResult("3", HomeFixtures.DATA.minusDays(7), DiaSearchCategory.FERIADO, "Feriado de almoço"),
            ),
        ),
    )

    @Test fun busca_vazia() = capturarBusca("busca_vazia_telefone", "xyz", HomeDaySearchContentState())

    private companion object {
        // O outputDir do plugin não altera o caminho passado ao captureRoboImage.
        const val DIRETORIO = "src/test/snapshots/home"

        // Teto de largura do app em MainActivity (Box widthIn(max = 840.dp)).
        val LARGURA_MAXIMA_APP = 840.dp
    }
}
