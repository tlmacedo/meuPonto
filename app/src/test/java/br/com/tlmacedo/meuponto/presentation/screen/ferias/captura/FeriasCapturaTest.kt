package br.com.tlmacedo.meuponto.presentation.screen.ferias.captura

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes.AjustesFeriasContent
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes.AjustesFeriasUiState
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo.CicloFeriasContent
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo.CicloFeriasUiState
import br.com.tlmacedo.meuponto.presentation.screen.ferias.hub.FeriasHubContent
import br.com.tlmacedo.meuponto.presentation.screen.ferias.hub.FeriasHubUiState
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeConfig
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Baseline das telas de férias (hub, detalhe do ciclo e ajustes) nas configurações do harness da Home:
 * telefone, fonte 2.0x, tablet retrato e tablet paisagem. Os `*Content` são puros (sem Hilt).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class FeriasCapturaTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capturar(
        nome: String,
        config: HomeConfig,
        tema: String = "light",
        alturaDp: Int? = null,
        conteudo: @Composable () -> Unit,
    ) {
        // Altura maior só nos cenários cujo conteúdo principal ficaria abaixo da dobra.
        val qualifiers = alturaDp?.let { config.qualifiers.replace(Regex("h\\d+dp"), "h${it}dp") } ?: config.qualifiers
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(config.fonte)
        composeRule.setContent {
            MeuPontoTheme(temaForcado = tema) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (config.comCascaDoAparelho) {
                        // Mesmo teto de 840dp da MainActivity; a TelaAdaptativa já está dentro dos *Content.
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) { conteudo() }
                        }
                    } else {
                        conteudo()
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("$DIRETORIO/${nome}_${config.rotulo}${when (tema) { "light" -> ""; "dark" -> "_escuro"; else -> "_$tema" }}.png")
    }

    private fun hub(nome: String, estado: FeriasHubUiState, config: HomeConfig, tema: String = "light", alturaDp: Int? = null) =
        capturar("hub_$nome", config, tema, alturaDp) {
            FeriasHubContent(
                uiState = estado, onNavigateBack = {}, onAbrirCiclo = { _, _ -> }, onAbrirAjustes = {},
                onAbrirAusencia = {}, onEditarEmprego = {}, onAlternarIgnorados = {}, onTentarNovamente = {},
            )
        }

    private fun ciclo(nome: String, estado: CicloFeriasUiState, config: HomeConfig, tema: String = "light", alturaDp: Int? = null) =
        capturar("ciclo_$nome", config, tema, alturaDp) {
            CicloFeriasContent(
                uiState = estado, snackbarHostState = SnackbarHostState(), onNavigateBack = {},
                onAbrirAusencia = {}, onSalvarPeriodo = { _, _ -> }, onAtualizarVenda = { _, _ -> },
                onAjustarFaltas = {}, onTentarNovamente = {},
            )
        }

    private fun ajustes(nome: String, estado: AjustesFeriasUiState, config: HomeConfig, tema: String = "light") =
        capturar("ajustes_$nome", config, tema) {
            AjustesFeriasContent(
                uiState = estado, snackbarHostState = SnackbarHostState(), onNavigateBack = {},
                onDefinirCorte = {}, onIgnorar = { _, _ -> }, onReativar = {}, onTentarNovamente = {},
            )
        }

    // --- Hub ---
    @Test fun hubSemAdmissao_telefone() = hub("sem_admissao", FeriasFixtures.hubSemAdmissao(), HomeConfig.TELEFONE)
    @Test fun hubSemAdmissao_fonte2x() = hub("sem_admissao", FeriasFixtures.hubSemAdmissao(), HomeConfig.FONTE_GRANDE)
    @Test fun hubSemAdmissao_tabletRetrato() = hub("sem_admissao", FeriasFixtures.hubSemAdmissao(), HomeConfig.TABLET_RETRATO)
    @Test fun hubSemAdmissao_tabletPaisagem() = hub("sem_admissao", FeriasFixtures.hubSemAdmissao(), HomeConfig.TABLET_PAISAGEM)

    // Mais alta: os selos de aviso (Sem direito e Vencido) ficam nos ciclos mais antigos, no fim da lista.
    @Test fun hubCiclosVariados_telefone() = hub("ciclos_variados", FeriasFixtures.hubCiclosVariados(), HomeConfig.TELEFONE, alturaDp = 1600)
    @Test fun hubCiclosVariados_telefoneEscuro() = hub("ciclos_variados", FeriasFixtures.hubCiclosVariados(), HomeConfig.TELEFONE, "dark", alturaDp = 1600)
    @Test fun hubCiclosVariados_fonte2x() = hub("ciclos_variados", FeriasFixtures.hubCiclosVariados(), HomeConfig.FONTE_GRANDE)
    @Test fun hubCiclosVariados_tabletRetrato() = hub("ciclos_variados", FeriasFixtures.hubCiclosVariados(), HomeConfig.TABLET_RETRATO)
    @Test fun hubCiclosVariados_tabletPaisagem() = hub("ciclos_variados", FeriasFixtures.hubCiclosVariados(), HomeConfig.TABLET_PAISAGEM)

    // Mais alta: os 5 ciclos e a dica do ponto de corte cabem na captura.
    @Test fun hubDadosReais_telefone() = hub("dados_reais", FeriasFixtures.hubDadosReais(), HomeConfig.TELEFONE, alturaDp = 1400)
    @Test fun hubDadosReais_fonte2x() = hub("dados_reais", FeriasFixtures.hubDadosReais(), HomeConfig.FONTE_GRANDE, alturaDp = 3000)
    @Test fun hubDadosReais_tabletRetrato() = hub("dados_reais", FeriasFixtures.hubDadosReais(), HomeConfig.TABLET_RETRATO)
    @Test fun hubDadosReais_tabletPaisagem() = hub("dados_reais", FeriasFixtures.hubDadosReais(), HomeConfig.TABLET_PAISAGEM)

    @Test fun hubAdmissaoFutura_telefone() = hub("admissao_futura", FeriasFixtures.hubAdmissaoFutura(), HomeConfig.TELEFONE)

    @Test fun hubIgnoradosRecolhido_telefone() = hub("com_ignorados_recolhido", FeriasFixtures.hubIgnoradosRecolhido(), HomeConfig.TELEFONE)
    @Test fun hubIgnoradosRecolhido_fonte2x() = hub("com_ignorados_recolhido", FeriasFixtures.hubIgnoradosRecolhido(), HomeConfig.FONTE_GRANDE)
    @Test fun hubIgnoradosRecolhido_tabletRetrato() = hub("com_ignorados_recolhido", FeriasFixtures.hubIgnoradosRecolhido(), HomeConfig.TABLET_RETRATO)
    @Test fun hubIgnoradosRecolhido_tabletPaisagem() = hub("com_ignorados_recolhido", FeriasFixtures.hubIgnoradosRecolhido(), HomeConfig.TABLET_PAISAGEM)
    @Test fun hubIgnoradosExpandido_telefone() = hub("com_ignorados_expandido", FeriasFixtures.hubIgnoradosExpandido(), HomeConfig.TELEFONE)
    // Mais alta: com fonte 2.0x o grupo aberto fica abaixo da dobra.
    @Test fun hubIgnoradosExpandido_fonte2x() = hub("com_ignorados_expandido", FeriasFixtures.hubIgnoradosExpandido(), HomeConfig.FONTE_GRANDE, alturaDp = 2600)

    @Test fun hubFeriasSemCiclo_telefone() = hub("com_ferias_sem_ciclo", FeriasFixtures.hubFeriasSemCiclo(), HomeConfig.TELEFONE)
    @Test fun hubFeriasSemCiclo_fonte2x() = hub("com_ferias_sem_ciclo", FeriasFixtures.hubFeriasSemCiclo(), HomeConfig.FONTE_GRANDE)
    @Test fun hubFeriasSemCiclo_tabletRetrato() = hub("com_ferias_sem_ciclo", FeriasFixtures.hubFeriasSemCiclo(), HomeConfig.TABLET_RETRATO)
    @Test fun hubFeriasSemCiclo_tabletPaisagem() = hub("com_ferias_sem_ciclo", FeriasFixtures.hubFeriasSemCiclo(), HomeConfig.TABLET_PAISAGEM)

    // --- Detalhe do ciclo ---
    @Test fun cicloVenda10Gozo20_telefone() = ciclo("venda_10_de_30_gozo_20_quitado", FeriasFixtures.detalheVenda10Gozo20Quitado(), HomeConfig.TELEFONE)
    @Test fun cicloVenda10Gozo20_telefoneEscuro() = ciclo("venda_10_de_30_gozo_20_quitado", FeriasFixtures.detalheVenda10Gozo20Quitado(), HomeConfig.TELEFONE, "dark")
    @Test fun cicloVenda10Gozo20_fonte2x() = ciclo("venda_10_de_30_gozo_20_quitado", FeriasFixtures.detalheVenda10Gozo20Quitado(), HomeConfig.FONTE_GRANDE)
    @Test fun cicloVenda10Gozo20_tabletRetrato() = ciclo("venda_10_de_30_gozo_20_quitado", FeriasFixtures.detalheVenda10Gozo20Quitado(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloVenda10Gozo20_tabletPaisagem() = ciclo("venda_10_de_30_gozo_20_quitado", FeriasFixtures.detalheVenda10Gozo20Quitado(), HomeConfig.TABLET_PAISAGEM)

    @Test fun cicloFracionado_telefone() = ciclo("fracionado_14_5_restam_6", FeriasFixtures.detalheFracionado14_5Restam6(), HomeConfig.TELEFONE)
    @Test fun cicloFracionado_fonte2x() = ciclo("fracionado_14_5_restam_6", FeriasFixtures.detalheFracionado14_5Restam6(), HomeConfig.FONTE_GRANDE)
    @Test fun cicloFracionado_tabletRetrato() = ciclo("fracionado_14_5_restam_6", FeriasFixtures.detalheFracionado14_5Restam6(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloFracionado_tabletPaisagem() = ciclo("fracionado_14_5_restam_6", FeriasFixtures.detalheFracionado14_5Restam6(), HomeConfig.TABLET_PAISAGEM)

    @Test fun cicloVencido_telefone() = ciclo("vencido", FeriasFixtures.detalheVencido(), HomeConfig.TELEFONE)
    @Test fun cicloVencido_fonte2x() = ciclo("vencido", FeriasFixtures.detalheVencido(), HomeConfig.FONTE_GRANDE)
    @Test fun cicloVencido_tabletRetrato() = ciclo("vencido", FeriasFixtures.detalheVencido(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloVencido_tabletPaisagem() = ciclo("vencido", FeriasFixtures.detalheVencido(), HomeConfig.TABLET_PAISAGEM)

    // Resumo com a linha "ver quais ›" (folha fechada) e a folha das faltas aberta.
    @Test fun cicloFaltasLink_telefone() = ciclo("faltas_link", FeriasFixtures.detalheFaltasUmDia(), HomeConfig.TELEFONE)
    @Test fun cicloFaltasLink_fonte2x() = ciclo("faltas_link", FeriasFixtures.detalheFaltasUmDia(), HomeConfig.FONTE_GRANDE)
    @Test fun cicloFaltasLink_tabletRetrato() = ciclo("faltas_link", FeriasFixtures.detalheFaltasUmDia(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloFaltasLink_tabletPaisagem() = ciclo("faltas_link", FeriasFixtures.detalheFaltasUmDia(), HomeConfig.TABLET_PAISAGEM)

    @Test fun cicloFaltasFolhaUmDia_telefone() = ciclo("faltas_folha_um_dia", FeriasFixtures.detalheFaltasUmDia(true), HomeConfig.TELEFONE)
    @Test fun cicloFaltasFolhaUmDia_fonte2x() = ciclo("faltas_folha_um_dia", FeriasFixtures.detalheFaltasUmDia(true), HomeConfig.FONTE_GRANDE)
    @Test fun cicloFaltasFolhaUmDia_tabletRetrato() = ciclo("faltas_folha_um_dia", FeriasFixtures.detalheFaltasUmDia(true), HomeConfig.TABLET_RETRATO)
    @Test fun cicloFaltasFolhaUmDia_tabletPaisagem() = ciclo("faltas_folha_um_dia", FeriasFixtures.detalheFaltasUmDia(true), HomeConfig.TABLET_PAISAGEM)

    @Test fun cicloFaltasFolhaMultiDia_telefone() = ciclo("faltas_folha_multi_dia_ajuste", FeriasFixtures.detalheFaltasMultiDiaComAjuste(), HomeConfig.TELEFONE)
    @Test fun cicloFaltasFolhaMultiDia_fonte2x() = ciclo("faltas_folha_multi_dia_ajuste", FeriasFixtures.detalheFaltasMultiDiaComAjuste(), HomeConfig.FONTE_GRANDE)
    @Test fun cicloFaltasFolhaMultiDia_tabletRetrato() = ciclo("faltas_folha_multi_dia_ajuste", FeriasFixtures.detalheFaltasMultiDiaComAjuste(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloFaltasFolhaMultiDia_tabletPaisagem() = ciclo("faltas_folha_multi_dia_ajuste", FeriasFixtures.detalheFaltasMultiDiaComAjuste(), HomeConfig.TABLET_PAISAGEM)

    // Mais alta: o cartão de venda inconsistente e o stepper ficam abaixo do resumo e dos períodos.
    @Test fun cicloVendaInconsistente_telefone() = ciclo("venda_inconsistente", FeriasFixtures.detalheVendaInconsistente(), HomeConfig.TELEFONE, alturaDp = 1500)
    @Test fun cicloVendaInconsistente_fonte2x() = ciclo("venda_inconsistente", FeriasFixtures.detalheVendaInconsistente(), HomeConfig.FONTE_GRANDE, alturaDp = 3200)
    @Test fun cicloVendaInconsistente_tabletRetrato() = ciclo("venda_inconsistente", FeriasFixtures.detalheVendaInconsistente(), HomeConfig.TABLET_RETRATO)
    @Test fun cicloVendaInconsistente_tabletPaisagem() = ciclo("venda_inconsistente", FeriasFixtures.detalheVendaInconsistente(), HomeConfig.TABLET_PAISAGEM)

    // Descanso das férias: ciclo 4 real (3 períodos), com um período previsto e com o cálculo indisponível.
    // Alturas maiores: a faixa de dias cresce o conteúdo (principalmente com fonte 2.0x).
    @Test fun cicloDescansoReal_telefone() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, alturaDp = 1900)
    @Test fun cicloDescansoReal_fonte2x() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.FONTE_GRANDE, alturaDp = 3700)
    @Test fun cicloDescansoReal_tabletRetrato() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TABLET_RETRATO, alturaDp = 1900)
    @Test fun cicloDescansoReal_tabletPaisagem() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TABLET_PAISAGEM, alturaDp = 1900)

    // Temas: o tipo do dia não pode depender da cor (em vários temas as cores vizinhas quase se igualam).
    @Test fun cicloDescansoReal_telefoneEscuro() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, "dark", alturaDp = 1900)
    @Test fun cicloDescansoReal_telefonePremiumClaro() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, "light_premium", alturaDp = 1900)
    @Test fun cicloDescansoReal_telefonePremiumEscuro() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, "dark_premium", alturaDp = 1900)
    @Test fun cicloDescansoReal_telefoneDarkula() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, "darkula", alturaDp = 1900)
    @Test fun cicloDescansoReal_telefoneAmoled() = ciclo("descanso_real", FeriasFixtures.detalheDescansoCiclo4Real(), HomeConfig.TELEFONE, "amoled_dark", alturaDp = 1900)

    @Test fun cicloDescansoPrevisto_telefone() = ciclo("descanso_previsto", FeriasFixtures.detalheDescansoComPrevisto(), HomeConfig.TELEFONE, alturaDp = 1900)
    @Test fun cicloDescansoPrevisto_fonte2x() = ciclo("descanso_previsto", FeriasFixtures.detalheDescansoComPrevisto(), HomeConfig.FONTE_GRANDE, alturaDp = 3700)
    @Test fun cicloDescansoPrevisto_tabletRetrato() = ciclo("descanso_previsto", FeriasFixtures.detalheDescansoComPrevisto(), HomeConfig.TABLET_RETRATO, alturaDp = 1900)
    @Test fun cicloDescansoPrevisto_tabletPaisagem() = ciclo("descanso_previsto", FeriasFixtures.detalheDescansoComPrevisto(), HomeConfig.TABLET_PAISAGEM, alturaDp = 1900)

    @Test fun cicloDescansoIndisponivel_telefone() = ciclo("descanso_indisponivel", FeriasFixtures.detalheDescansoIndisponivel(), HomeConfig.TELEFONE)

    // --- Ajustes ---
    @Test fun ajustesCorteCiclo3_telefone() = ajustes("corte_ciclo_3", FeriasFixtures.ajustesCorteCiclo3(), HomeConfig.TELEFONE)
    @Test fun ajustesCorteCiclo3_fonte2x() = ajustes("corte_ciclo_3", FeriasFixtures.ajustesCorteCiclo3(), HomeConfig.FONTE_GRANDE)
    @Test fun ajustesCorteCiclo3_tabletRetrato() = ajustes("corte_ciclo_3", FeriasFixtures.ajustesCorteCiclo3(), HomeConfig.TABLET_RETRATO)
    @Test fun ajustesCorteCiclo3_tabletPaisagem() = ajustes("corte_ciclo_3", FeriasFixtures.ajustesCorteCiclo3(), HomeConfig.TABLET_PAISAGEM)

    private companion object {
        const val DIRETORIO = "src/test/snapshots/ferias"
    }
}
