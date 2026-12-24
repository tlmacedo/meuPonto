package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlinx.coroutines.delay

@Composable
fun PrivacidadeScreen(
    onNavigateBack: () -> Unit,
    onContaExcluida: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: PrivacidadeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    val exportarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportarDados(it) } }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Privacidade",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        PrivacidadeCorpo(
            uiState = uiState,
            alvoBusca = initialSearchTarget,
            alvoDestacado = highlightedTarget,
            onBiometria = viewModel::toggleBiometria,
            onBloqueioAutomatico = viewModel::toggleBloqueioAutomatico,
            onOcultarPreview = viewModel::toggleOcultarPreview,
            onExportar = { exportarLauncher.launch("meuponto_dados.json") },
            onExcluir = viewModel::abrirDialogExclusao,
            modifier = Modifier.padding(padding),
        )
    }

    if (uiState.mostrarDialogExclusao) {
        DialogoExclusaoConta(
            uiState = uiState,
            onTextoChange = viewModel::atualizarTextoConfirmacao,
            onConfirmar = { viewModel.excluirConta(onContaExcluida) },
            onFechar = viewModel::fecharDialogExclusao,
        )
    }
}

/**
 * Corpo da tela: um cartão neutro com 3 seções recolhíveis (abertas de início) e a dica abaixo.
 * Busca de configurações: ao receber [alvoBusca], expande a seção correspondente e rola até ela;
 * o destaque ([alvoDestacado]) fica na seção.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PrivacidadeCorpo(
    uiState: PrivacidadeUiState,
    alvoBusca: String?,
    alvoDestacado: String?,
    onBiometria: (Boolean) -> Unit,
    onBloqueioAutomatico: (Boolean) -> Unit,
    onOcultarPreview: (Boolean) -> Unit,
    onExportar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var protecaoAberta by rememberSaveable { mutableStateOf(true) }
    var visibilidadeAberta by rememberSaveable { mutableStateOf(true) }
    var dadosAberta by rememberSaveable { mutableStateOf(true) }
    val rolagemProtecao = remember { BringIntoViewRequester() }
    val rolagemVisibilidade = remember { BringIntoViewRequester() }
    val rolagemDados = remember { BringIntoViewRequester() }

    // Contrato da busca (antes: índices 0/1/2 da lista): abre a seção do alvo e rola até ela.
    LaunchedEffect(alvoBusca) {
        val (abrir, requisitor) = when (alvoBusca) {
            SettingsSearchTargets.PRIVACIDADE_PROTECAO -> ({ protecaoAberta = true }) to rolagemProtecao
            SettingsSearchTargets.PRIVACIDADE_CONTEUDO -> ({ visibilidadeAberta = true }) to rolagemVisibilidade
            SettingsSearchTargets.PRIVACIDADE_DADOS -> ({ dadosAberta = true }) to rolagemDados
            else -> return@LaunchedEffect
        }
        abrir()
        delay(100) // espera a seção expandir antes de rolar
        requisitor.bringIntoView()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        CartaoNeutroPrivacidade {
            Column {
                SecaoRecolhivelPrivacidade(
                    titulo = "Proteção do App",
                    icone = IconesApp.Seguranca,
                    resumo = "Biometria: ${if (uiState.biometriaHabilitada) "ligada" else "desligada"}" +
                        " · Bloqueio automático: ${if (uiState.bloqueioAutomatico) "ligado" else "desligado"}",
                    expandido = protecaoAberta,
                    onAlternar = { protecaoAberta = !protecaoAberta },
                    modifier = Modifier
                        .bringIntoViewRequester(rolagemProtecao)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.PRIVACIDADE_PROTECAO,
                            MaterialTheme.colorScheme.primary,
                        ),
                ) {
                    Column {
                        LinhaSwitch(
                            titulo = "Bloqueio por biometria",
                            subtitulo = "Solicita biometria para abrir o aplicativo",
                            checked = uiState.biometriaHabilitada,
                            onCheckedChange = onBiometria,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        // Sem biometria o bloqueio automático não tem o que bloquear: segue desabilitado.
                        LinhaSwitch(
                            titulo = "Bloqueio automático",
                            subtitulo = "Bloqueia o app quando ele vai para segundo plano",
                            checked = uiState.bloqueioAutomatico,
                            onCheckedChange = onBloqueioAutomatico,
                            enabled = uiState.biometriaHabilitada,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SecaoRecolhivelPrivacidade(
                    titulo = "Visibilidade",
                    icone = IconesApp.VerImagem,
                    resumo = "Ocultar na tela de recentes: ${if (uiState.ocultarPreview) "ligado" else "desligado"}",
                    expandido = visibilidadeAberta,
                    onAlternar = { visibilidadeAberta = !visibilidadeAberta },
                    modifier = Modifier
                        .bringIntoViewRequester(rolagemVisibilidade)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
                            MaterialTheme.colorScheme.primary,
                        ),
                ) {
                    LinhaSwitch(
                        titulo = "Ocultar na tela de recentes",
                        subtitulo = "Oculta o conteúdo do app na tela de aplicativos recentes",
                        checked = uiState.ocultarPreview,
                        onCheckedChange = onOcultarPreview,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SecaoRecolhivelPrivacidade(
                    titulo = "Meus Dados",
                    icone = IconesApp.Pasta,
                    resumo = "Exportar dados e excluir conta",
                    expandido = dadosAberta,
                    onAlternar = { dadosAberta = !dadosAberta },
                    modifier = Modifier
                        .bringIntoViewRequester(rolagemDados)
                        .searchTargetHighlight(
                            alvoDestacado == SettingsSearchTargets.PRIVACIDADE_DADOS,
                            MaterialTheme.colorScheme.primary,
                        ),
                ) {
                    Column {
                        LinhaAcaoPrivacidade(
                            titulo = "Exportar meus dados",
                            descricao = "Baixe seus dados em arquivo JSON (LGPD Art. 18)",
                            icone = IconesApp.ExportarArquivo,
                            ocupado = uiState.isExportando,
                            onClick = onExportar,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LinhaAcaoPrivacidade(
                            titulo = "Excluir minha conta",
                            descricao = "Apaga conta e dados de forma permanente (LGPD Art. 17)",
                            icone = IconesApp.Lixeira,
                            ocupado = uiState.isExcluindo,
                            onClick = onExcluir,
                            destrutiva = true,
                        )
                    }
                }
            }
        }
        DicaSegurancaPrivacidade()
    }
}

/** Diálogo de confirmação de exclusão da conta (digitar EXCLUIR). O botão destrutivo segue em vermelho de erro (exceção aprovada). */
@Composable
internal fun DialogoExclusaoConta(
    uiState: PrivacidadeUiState,
    onTextoChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onFechar: () -> Unit,
) {
    ThemedAlertDialog(
        onDismissRequest = onFechar,
        icon = {
            Icon(
                imageVector = IconesApp.Alerta,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "Excluir conta permanentemente",
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Esta ação é permanente. Todos os dados da conta serão apagados:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Registros de ponto\n• Empregos e configurações\n• Comprovantes e fotos\n• Banco de horas e ausências",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Para confirmar, digite EXCLUIR:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                CampoTexto(
                    valor = uiState.textoConfirmacao,
                    onValorChange = onTextoChange,
                    rotulo = "Digite EXCLUIR",
                    erro = if (uiState.textoConfirmacao.isNotEmpty() && !uiState.confirmacaoValida) "Digite EXCLUIR para confirmar" else null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                )
                uiState.erroExclusao?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                enabled = uiState.confirmacaoValida && !uiState.isExcluindo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                )
            ) {
                if (uiState.isExcluindo) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onError,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Excluir definitivamente")
                }
            }
        },
        dismissButton = {
            BotaoTexto(texto = "Cancelar", onClick = onFechar)
        }
    )
}
