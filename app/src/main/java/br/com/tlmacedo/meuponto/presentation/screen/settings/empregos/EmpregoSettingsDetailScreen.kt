package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.platform.LocalContext
import android.content.res.Resources
import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.ConfigItem
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.ConfigSecao
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.ConfigSecoesCard
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Tela de detalhes e configurações de um emprego específico.
 *
 * Hub das configurações do emprego, no mesmo padrão de Configurações (um cartão com seções recolhíveis):
 * - Empresa: dados da empresa, cargos e salários
 * - Ponto e jornada: versões de jornada, opções de registro
 * - Afastamentos e saldo: ausências, férias, ajustes de saldo
 *
 * O cartão do topo é neutro (sem verde); o emprego em uso leva a etiqueta "Em uso".
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 29.0.0 - Redesenhado como hub completo de configurações do emprego
 * @updated 2026-12-19 - Cartão neutro e seções no padrão de Configurações (Proposta A)
 */
@Composable
fun EmpregoSettingsDetailScreen(
    onNavigateBack: () -> Unit,
    initialSearchTarget: String? = null,
    onNavigateToVersoes: (Long) -> Unit,
    onNavigateToEditarEmprego: ((Long) -> Unit)? = null,
    onNavigateToCargos: ((Long) -> Unit)? = null,
    onNavigateToAusencias: ((Long) -> Unit)? = null,
    onNavigateToFerias: ((Long) -> Unit)? = null,
    onNavigateToAjustesSaldo: ((Long) -> Unit)? = null,
    onNavigateToOpcoesRegistro: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: EmpregoSettingsDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EmpregoSettingsDetailEvent.NavegarParaVersoes -> {
                    onNavigateToVersoes(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaAusencias -> {
                    onNavigateToAusencias?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaFerias -> {
                    onNavigateToFerias?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaAjustesSaldo -> {
                    onNavigateToAjustesSaldo?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaEditar -> {
                    onNavigateToEditarEmprego?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaCargos -> {
                    onNavigateToCargos?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.NavegarParaOpcoesRegistro -> {
                    onNavigateToOpcoesRegistro?.invoke(evento.empregoId)
                }

                is EmpregoSettingsDetailEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_emprego),
                subtitle = (uiState.emprego?.apelido ?: uiState.emprego?.nome)?.uppercase(),
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.errorMessage != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.errorMessage ?: stringResource(R.string.config_erro_desconhecido),
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.onAction(EmpregoSettingsDetailAction.Recarregar) }
                        ) {
                            Text(stringResource(R.string.config_tentar_novamente))
                        }
                    }
                }
            }

            else -> {
                EmpregoSettingsDetailContent(
                    uiState = uiState,
                    initialSearchTarget = initialSearchTarget,
                    onNavigateToEditar = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaEditar)
                    },
                    onNavigateToCargos = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaCargos)
                    },
                    onNavigateToVersoes = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaVersoes)
                    },
                    onNavigateToAusencias = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaAusencias)
                    },
                    onNavigateToFerias = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaFerias)
                    },
                    onNavigateToAjustesSaldo = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaAjustesSaldo)
                    },
                    onNavigateToOpcoesRegistro = {
                        viewModel.onAction(EmpregoSettingsDetailAction.NavegarParaOpcoesRegistro)
                    },
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

private const val SECAO_EMPRESA = "Empresa"
private const val SECAO_PONTO_JORNADA = "PontoJornada"
private const val SECAO_AFASTAMENTOS = "AfastamentosSaldo"

@Composable
internal fun EmpregoSettingsDetailContent(
    uiState: EmpregoSettingsDetailUiState,
    initialSearchTarget: String?,
    onNavigateToEditar: () -> Unit,
    onNavigateToCargos: () -> Unit,
    onNavigateToVersoes: () -> Unit,
    onNavigateToAusencias: () -> Unit,
    onNavigateToFerias: () -> Unit,
    onNavigateToAjustesSaldo: () -> Unit,
    onNavigateToOpcoesRegistro: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Empresa e Ponto e jornada abertas; Afastamentos e saldo fechada (mostra o resumo dos itens).
    var expandidas by remember { mutableStateOf(setOf(SECAO_EMPRESA, SECAO_PONTO_JORNADA)) }
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)
    val alvoDaBusca = initialSearchTarget in setOf(
        SettingsSearchTargets.EMPREGO_EMPRESA,
        SettingsSearchTargets.EMPREGO_GERAL,
        SettingsSearchTargets.EMPREGO_JORNADAS
    )

    LaunchedEffect(initialSearchTarget) {
        // "Geral" (opções de registro) e "Jornadas" agora moram juntas em "Ponto e jornada".
        when (initialSearchTarget) {
            SettingsSearchTargets.EMPREGO_EMPRESA -> expandidas = expandidas + SECAO_EMPRESA
            SettingsSearchTargets.EMPREGO_GERAL,
            SettingsSearchTargets.EMPREGO_JORNADAS -> expandidas = expandidas + SECAO_PONTO_JORNADA
        }
        if (alvoDaBusca) listState.animateScrollToItem(1)
    }

    val secoes = secoesDoEmprego(
        resources = LocalContext.current.resources,
        uiState = uiState,
        onEditar = onNavigateToEditar,
        onCargos = onNavigateToCargos,
        onVersoes = onNavigateToVersoes,
        onOpcoesRegistro = onNavigateToOpcoesRegistro,
        onAusencias = onNavigateToAusencias,
        onFerias = onNavigateToFerias,
        onAjustesSaldo = onNavigateToAjustesSaldo
    )

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item { EmpregoCabecalhoCartao(uiState = uiState, modifier = Modifier.fillMaxWidth()) }

        item {
            ConfigSecoesCard(
                secoes = secoes,
                expandidas = expandidas,
                onAlternar = { chave ->
                    expandidas = if (chave in expandidas) expandidas - chave else expandidas + chave
                },
                modifier = Modifier.searchTargetHighlight(
                    alvoDaBusca && highlightedTarget == initialSearchTarget,
                    MaterialTheme.colorScheme.primary,
                )
            )
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

/** Monta as três seções do hub; cada item navega para o mesmo destino de antes. */
private fun secoesDoEmprego(
    resources: Resources,
    uiState: EmpregoSettingsDetailUiState,
    onEditar: () -> Unit,
    onCargos: () -> Unit,
    onVersoes: () -> Unit,
    onOpcoesRegistro: () -> Unit,
    onAusencias: () -> Unit,
    onFerias: () -> Unit,
    onAjustesSaldo: () -> Unit
): List<ConfigSecao> {
    val resumoCargos = when {
        uiState.totalCargos == 0 -> resources.getString(R.string.config_historico_de_funcoes_salarios_e_dissidios)
        uiState.cargoAtual != null -> resources.getString(R.string.config_atual, uiState.cargoAtual)
        else -> resources.getQuantityString(
            R.plurals.config_cargos_registrados, formaPlural(uiState.totalCargos), uiState.totalCargos,
        )
    }
    val resumoVersoes = uiState.versaoVigenteDescricao?.let { resources.getString(R.string.config_vigente, it) }
        ?: resources.getQuantityString(R.plurals.config_versoes, formaPlural(uiState.totalVersoes), uiState.totalVersoes)
    val resumoOpcoes = uiState.configuracao?.let { cfg ->
        listOfNotNull(
            "NSR".takeIf { cfg.habilitarNsr },
            resources.getString(R.string.config_localizacao).takeIf { cfg.habilitarLocalizacao },
            resources.getString(R.string.config_foto).takeIf { cfg.fotoHabilitada }
        ).joinToString(" · ").ifEmpty { null }
    } ?: resources.getString(R.string.config_nsr_localizacao_e_foto)

    return listOf(
        ConfigSecao(
            chave = SECAO_EMPRESA,
            titulo = resources.getString(R.string.config_empresa),
            icone = IconesApp.Empresa,
            itens = listOf(
                ConfigItem(resources.getString(R.string.config_dados_da_empresa), resources.getString(R.string.config_nome_apelido_logo_endereco), IconesApp.Editar, onEditar),
                ConfigItem(
                    resources.getString(R.string.config_cargos_e_salarios), resumoCargos, IconesApp.Cargo, onCargos,
                    contador = uiState.totalCargos.takeIf { it > 0 }?.toString()
                )
            )
        ),
        ConfigSecao(
            chave = SECAO_PONTO_JORNADA,
            titulo = resources.getString(R.string.config_ponto_e_jornada),
            icone = IconesApp.Ponto,
            itens = listOf(
                ConfigItem(
                    resources.getString(R.string.config_versoes_de_jornada), resumoVersoes, IconesApp.Jornada, onVersoes,
                    contador = uiState.totalVersoes.takeIf { it > 0 }?.toString()
                ),
                ConfigItem(resources.getString(R.string.config_opcoes_de_registro), resumoOpcoes, IconesApp.Ajustes, onOpcoesRegistro)
            )
        ),
        ConfigSecao(
            chave = SECAO_AFASTAMENTOS,
            titulo = resources.getString(R.string.config_afastamentos_e_saldo),
            icone = IconesApp.BancoHoras,
            itens = listOf(
                ConfigItem(resources.getString(R.string.config_ausencias), resources.getString(R.string.config_ferias_e_licencas), IconesApp.Ausencia, onAusencias),
                ConfigItem(resources.getString(R.string.config_ferias), resources.getString(R.string.config_ciclos_saldo_e_venda_de_dias), IconesApp.Ferias, onFerias),
                ConfigItem(resources.getString(R.string.config_ajustes_de_saldo), resources.getString(R.string.config_manual_no_banco), IconesApp.EventosSaldo, onAjustesSaldo)
            )
        )
    )
}

/**
 * Cartão do topo, neutro: logo, nome (até 2 linhas), etiqueta "Em uso" (só no emprego em uso) e, abaixo de um
 * divisor, o cargo atual e a jornada vigente. Com fonte muito grande as duas informações empilham.
 */
@Composable
private fun EmpregoCabecalhoCartao(
    uiState: EmpregoSettingsDetailUiState,
    modifier: Modifier = Modifier
) {
    val empilhar = LocalAdaptiveInfo.current.isVeryLargeFont
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                uiState.emprego?.let {
                    LogoEmprego(it, atenuado = false)
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.nomeEmprego ?: stringResource(R.string.config_emprego),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        // Fonte muito grande: o nome quebra em mais linhas em vez de cortar no meio.
                        maxLines = if (empilhar) 5 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.emUso) {
                        Spacer(modifier = Modifier.height(6.dp))
                        EtiquetaEmUso()
                    }
                }
            }

            if (uiState.cargoAtual != null || uiState.versaoVigenteDescricao != null) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))
                if (empilhar) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        uiState.cargoAtual?.let { InfoDoCabecalho(stringResource(R.string.config_cargo_atual), it, TextAlign.Start) }
                        uiState.versaoVigenteDescricao?.let { InfoDoCabecalho(stringResource(R.string.config_jornada_vigente), it, TextAlign.Start) }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        uiState.cargoAtual?.let {
                            InfoDoCabecalho(stringResource(R.string.config_cargo_atual), it, TextAlign.Start, Modifier.weight(1f))
                        }
                        uiState.versaoVigenteDescricao?.let {
                            InfoDoCabecalho(stringResource(R.string.config_jornada_vigente), it, TextAlign.End, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoDoCabecalho(rotulo: String, valor: String, alinhamento: TextAlign, modifier: Modifier = Modifier) {
    val lado = if (alinhamento == TextAlign.End) Alignment.End else Alignment.Start
    Column(horizontalAlignment = lado, modifier = modifier.fillMaxWidth()) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = alinhamento
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = alinhamento,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
