package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.AppTheme
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun AparenciaScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAssinatura: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: AparenciaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is AparenciaEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                AparenciaEvent.NavParaAssinatura -> onNavigateToAssinatura()
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_aparencia),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        AparenciaConteudo(
            uiState = uiState,
            onAction = viewModel::onAction,
            alvoBusca = initialSearchTarget,
            alvoDestacado = highlightedTarget,
            modifier = Modifier.padding(padding),
        )
    }
}

/** Seções recolhíveis controladas localmente (o tema é controlado pelo ViewModel: `temaExpandido`). */
internal enum class SecaoAparencia { PERSONALIZACAO, SPLASH, TURNOS, MATERIAL_YOU, ACESSIBILIDADE }

/**
 * Corpo da tela, sem Hilt (testável): um cartão neutro com seções recolhíveis e, por cima, a barra de prévia.
 * Busca de configurações: ao receber [alvoBusca], expande a seção do alvo e rola até ela; o destaque
 * ([alvoDestacado]) fica na seção. [secoesIniciais] define quais seções começam abertas.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AparenciaConteudo(
    uiState: AparenciaUiState,
    onAction: (AparenciaAction) -> Unit,
    alvoBusca: String?,
    alvoDestacado: String?,
    modifier: Modifier = Modifier,
    materialYouDisponivel: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    secoesIniciais: Set<SecaoAparencia> = setOf(SecaoAparencia.PERSONALIZACAO, SecaoAparencia.SPLASH),
) {
    var personalizacaoAberta by rememberSaveable { mutableStateOf(SecaoAparencia.PERSONALIZACAO in secoesIniciais) }
    var splashAberta by rememberSaveable { mutableStateOf(SecaoAparencia.SPLASH in secoesIniciais) }
    var turnosAberta by rememberSaveable { mutableStateOf(SecaoAparencia.TURNOS in secoesIniciais) }
    var materialYouAberta by rememberSaveable { mutableStateOf(SecaoAparencia.MATERIAL_YOU in secoesIniciais) }
    var acessibilidadeAberta by rememberSaveable { mutableStateOf(SecaoAparencia.ACESSIBILIDADE in secoesIniciais) }
    val rolagemPersonalizacao = remember { BringIntoViewRequester() }
    val rolagemSplash = remember { BringIntoViewRequester() }
    val rolagemTema = remember { BringIntoViewRequester() }
    val rolagemTurnos = remember { BringIntoViewRequester() }
    val rolagemMaterialYou = remember { BringIntoViewRequester() }
    val rolagemAcessibilidade = remember { BringIntoViewRequester() }

    // Contrato da busca (antes: índices de LazyColumn): abre a seção do alvo e rola até ela.
    LaunchedEffect(alvoBusca) {
        val requisitor = when (alvoBusca) {
            SettingsSearchTargets.APARENCIA_PERSONALIZACAO -> rolagemPersonalizacao.also { personalizacaoAberta = true }
            SettingsSearchTargets.APARENCIA_SPLASH -> rolagemSplash.also { splashAberta = true }
            SettingsSearchTargets.APARENCIA_TEMA -> rolagemTema.also {
                if (!uiState.temaExpandido) onAction(AparenciaAction.ToggleTemaExpandido)
            }
            SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO -> rolagemTurnos.also { turnosAberta = true }
            SettingsSearchTargets.APARENCIA_MATERIAL_YOU ->
                if (materialYouDisponivel) rolagemMaterialYou.also { materialYouAberta = true } else null
            SettingsSearchTargets.APARENCIA_ACESSIBILIDADE -> rolagemAcessibilidade.also { acessibilidadeAberta = true }
            else -> null
        } ?: return@LaunchedEffect
        delay(100) // espera a seção expandir antes de rolar
        requisitor.bringIntoView()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val destaque = MaterialTheme.colorScheme.primary
            CartaoNeutroPrivacidade {
                Column {
                    SecaoRecolhivelPrivacidade(
                        titulo = stringResource(R.string.config_personalizacao),
                        icone = IconesApp.Pessoa,
                        resumo = if (uiState.apelidoUsuarioSalvo.isBlank()) stringResource(R.string.config_sem_apelido) else stringResource(R.string.config_apelido, uiState.apelidoUsuarioSalvo),
                        expandido = personalizacaoAberta,
                        onAlternar = { personalizacaoAberta = !personalizacaoAberta },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemPersonalizacao)
                            .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_PERSONALIZACAO, destaque),
                    ) {
                        SecaoApelido(uiState, onAction)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoRecolhivelPrivacidade(
                        titulo = stringResource(R.string.config_telas_splash),
                        icone = IconesApp.Sugestao,
                        resumo = if (uiState.exibirTelaSplash) stringResource(R.string.config_ligado) else stringResource(R.string.config_desligado),
                        expandido = splashAberta,
                        onAlternar = { splashAberta = !splashAberta },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemSplash)
                            .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_SPLASH, destaque),
                    ) {
                        LinhaSwitch(
                            titulo = stringResource(R.string.config_exibir_telas_splash),
                            subtitulo = stringResource(R.string.config_mostra_a_animacao_de_abertura_do),
                            checked = uiState.exibirTelaSplash,
                            onCheckedChange = { onAction(AparenciaAction.ToggleExibirTelaSplash(it)) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoRecolhivelPrivacidade(
                        titulo = stringResource(R.string.config_tema_do_aplicativo),
                        icone = IconesApp.Aparencia,
                        resumo = stringResource(AppTheme.fromKey(uiState.temaSelecionado).titulo),
                        expandido = uiState.temaExpandido,
                        onAlternar = { onAction(AparenciaAction.ToggleTemaExpandido) },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemTema)
                            .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_TEMA, destaque),
                    ) {
                        SeletorTema(
                            temaSelecionado = uiState.temaSelecionado,
                            isPremiumAtivo = uiState.isPremiumAtivo,
                            onPrevisualizar = { onAction(AparenciaAction.PrevisualiarTema(it)) },
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoRecolhivelPrivacidade(
                        titulo = stringResource(R.string.config_visualizacao_de_turnos),
                        icone = IconesApp.LinhaDoTempo,
                        resumo = stringResource(
                            EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurnoSelecionado).titulo
                        ),
                        expandido = turnosAberta,
                        onAlternar = { turnosAberta = !turnosAberta },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemTurnos)
                            .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO, destaque),
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.config_escolha_como_os_turnos_entrada_saida),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            SelecaoEstiloTurno(
                                estiloSelecionado = uiState.estiloVisualizacaoTurnoSelecionado,
                                onSelecionar = { onAction(AparenciaAction.SelecionarEstiloVisualizacaoTurno(it)) },
                            )
                        }
                    }
                    if (materialYouDisponivel) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SecaoRecolhivelPrivacidade(
                            titulo = stringResource(R.string.config_material_you),
                            icone = IconesApp.Sugestao,
                            resumo = if (uiState.corDinamicaAtiva) stringResource(R.string.config_ligado) else stringResource(R.string.config_desligado),
                            expandido = materialYouAberta,
                            onAlternar = { materialYouAberta = !materialYouAberta },
                            modifier = Modifier
                                .bringIntoViewRequester(rolagemMaterialYou)
                                .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_MATERIAL_YOU, destaque),
                        ) {
                            LinhaSwitch(
                                titulo = stringResource(R.string.config_cores_dinamicas),
                                subtitulo = stringResource(R.string.config_adapta_as_cores_ao_papel_de),
                                checked = uiState.corDinamicaAtiva,
                                onCheckedChange = { onAction(AparenciaAction.ToggleCorDinamica(it)) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecaoRecolhivelPrivacidade(
                        titulo = stringResource(R.string.config_acessibilidade),
                        icone = IconesApp.Contraste,
                        resumo = stringResource(R.string.config_em_breve),
                        expandido = acessibilidadeAberta,
                        onAlternar = { acessibilidadeAberta = !acessibilidadeAberta },
                        modifier = Modifier
                            .bringIntoViewRequester(rolagemAcessibilidade)
                            .searchTargetHighlight(alvoDestacado == SettingsSearchTargets.APARENCIA_ACESSIBILIDADE, destaque),
                    ) {
                        Text(
                            text = stringResource(R.string.config_opcoes_de_alto_contraste_e_ajuste),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(96.dp)) // folga para a barra de prévia não cobrir o fim da lista
        }

        AnimatedVisibility(
            visible = uiState.temaEmPrevia != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            uiState.temaEmPrevia?.let { temaPrevia ->
                // A barra é desenhada no tema em prévia: mostrar o resultado é a função dela.
                MeuPontoTheme(temaForcado = temaPrevia) {
                    TemaPreviewBar(
                        tituloTema = stringResource(AppTheme.fromKey(temaPrevia).titulo),
                        onConfirmar = { onAction(AparenciaAction.ConfirmarPrevia) },
                        onCancelar = { onAction(AparenciaAction.CancelarPrevia) },
                    )
                }
            }
        }
    }
}

/** Apelido: campo da família + botão secundário habilitado só com alteração (mesma regra de antes). */
@Composable
private fun SecaoApelido(uiState: AparenciaUiState, onAction: (AparenciaAction) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        CampoTexto(
            valor = uiState.apelidoUsuario,
            onValorChange = { onAction(AparenciaAction.AtualizarApelidoUsuario(it)) },
            rotulo = stringResource(R.string.config_seu_apelido),
            dica = stringResource(R.string.config_ex_thiago),
            ajuda = stringResource(R.string.config_usado_para_habilitar_recursos_especiais_no),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BotaoSecundario(
                texto = if (uiState.isSavingApelido) stringResource(R.string.config_salvando) else stringResource(R.string.config_salvar_apelido),
                icone = IconesApp.Salvar,
                enabled = !uiState.isSavingApelido &&
                    uiState.apelidoUsuario.trim() != uiState.apelidoUsuarioSalvo,
                onClick = { onAction(AparenciaAction.SalvarApelidoUsuario) },
            )
        }
    }
}
