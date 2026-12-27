package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import br.com.tlmacedo.meuponto.presentation.components.ESPERA_DA_EXPANSAO_MS
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import android.os.Build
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.RegraDeVisibilidade
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.findActivity
import kotlinx.coroutines.delay
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun PrivacidadeScreen(
    onNavigateBack: () -> Unit,
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: PrivacidadeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    val exportarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportarDados(it) } }

    // C-100: ligar e desligar o bloqueio passam pela janela do Android.
    val activity = LocalContext.current.findActivity() as? FragmentActivity
    // Refeito a cada Activity: é o que leva o resultado à tela atual depois de girar o aparelho.
    val pedido = remember(activity) { activity?.let(viewModel::registrarConfirmacao) }
    val tituloDaJanela = stringResource(R.string.config_bloqueio_por_biometria)
    val subtituloDaJanela = stringResource(R.string.privacidade_janela_subtitulo)
    LaunchedEffect(pedido) {
        viewModel.pedirConfirmacao.collect { pedido?.pedir(tituloDaJanela, subtituloDaJanela) }
    }
    LifecycleResumeEffect(Unit) {
        viewModel.reavaliarBloqueioDeTela()
        onPauseOrDispose { }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_privacidade),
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
            onBiometria = viewModel::pedirAlternarBiometria,
            // Desabilitada até o bloqueio automático passar a valer (C-100, tarefa 9).
            onBloqueioAutomatico = {},
            onOcultarRecentes = viewModel::toggleOcultarRecentes,
            onBloquearCaptura = viewModel::toggleBloquearCaptura,
            onExportar = { exportarLauncher.launch("meuponto_dados.json") },
            onExcluir = viewModel::abrirDialogExclusao,
            modifier = Modifier.padding(padding),
        )
    }

    if (uiState.mostrarDialogExclusao) {
        DialogoExclusaoConta(
            uiState = uiState,
            onTextoChange = viewModel::atualizarTextoConfirmacao,
            onConfirmar = viewModel::excluirConta,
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
    onOcultarRecentes: (Boolean) -> Unit,
    onBloquearCaptura: (Boolean) -> Unit,
    onExportar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier,
    sdk: Int = Build.VERSION.SDK_INT,
) {
    // Onde o Android não separa as duas coisas, a descrição avisa que o print também é bloqueado.
    val ocultarTambemBloqueiaCaptura = RegraDeVisibilidade
        .calcular(sdk, ConfiguracaoVisibilidade(ocultarRecentes = true), biometriaLigada = false)
        .flagSecure
    // Onde o Android separa as duas coisas, a biometria esconde a miniatura sozinha: a chave fica travada
    // ligada, sem gravar nada na preferência da pessoa.
    val recentesTravada = uiState.biometriaHabilitada &&
        !RegraDeVisibilidade.calcular(sdk, ConfiguracaoVisibilidade(), biometriaLigada = true).miniaturaNosRecentes
    val ocultandoRecentes = uiState.ocultarRecentes || recentesTravada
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
        delay(ESPERA_DA_EXPANSAO_MS) // espera a seção expandir antes de rolar
        requisitor.bringIntoView()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        CartaoDeGrupos {
            GrupoRecolhivel(
                titulo = stringResource(R.string.config_protecao_do_app),
                icone = IconesApp.Seguranca,
                resumo = stringResource(
                    R.string.config_biometria_bloqueio_automatico,
                    stringResource(if (uiState.biometriaHabilitada) R.string.config_estado_ligada else R.string.config_estado_desligada),
                    stringResource(if (uiState.bloqueioAutomatico) R.string.config_estado_ligado else R.string.config_estado_desligado),
                ),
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
                    ItemDeChave(
                        titulo = stringResource(R.string.config_bloqueio_por_biometria),
                        icone = IconesApp.Biometria,
                        descricao = stringResource(
                            when {
                                uiState.semBloqueioDeTela -> R.string.privacidade_sem_bloqueio_de_tela
                                // Sem o Android 13, só a chave de recentes esconde a miniatura.
                                sdk < Build.VERSION_CODES.TIRAMISU -> R.string.privacidade_biometria_e_recentes
                                else -> R.string.config_solicita_biometria_para_abrir_o_aplicativo
                            },
                        ),
                        checked = uiState.biometriaHabilitada,
                        onCheckedChange = onBiometria,
                        enabled = !uiState.semBloqueioDeTela,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    // Só passa a valer com o tempo fora do app (C-100, tarefa 9): até lá, desabilitado.
                    ItemDeChave(
                        titulo = stringResource(R.string.config_bloqueio_automatico),
                        icone = IconesApp.Privacidade,
                        descricao = stringResource(R.string.config_bloqueia_o_app_quando_ele_vai),
                        checked = uiState.bloqueioAutomatico,
                        onCheckedChange = onBloqueioAutomatico,
                        enabled = false,
                    )
                }
            }
            GrupoRecolhivel(
                titulo = stringResource(R.string.config_visibilidade),
                icone = IconesApp.VerImagem,
                resumo = stringResource(
                    R.string.config_resumo_visibilidade,
                    stringResource(if (ocultandoRecentes) R.string.config_estado_ligado else R.string.config_estado_desligado),
                    stringResource(if (uiState.bloquearCaptura) R.string.config_estado_ligado else R.string.config_estado_desligado),
                ),
                expandido = visibilidadeAberta,
                onAlternar = { visibilidadeAberta = !visibilidadeAberta },
                modifier = Modifier
                    .bringIntoViewRequester(rolagemVisibilidade)
                    .searchTargetHighlight(
                        alvoDestacado == SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
                        MaterialTheme.colorScheme.primary,
                    ),
            ) {
                Column {
                    ItemDeChave(
                        titulo = stringResource(R.string.config_ocultar_na_tela_de_recentes_2),
                        icone = IconesApp.Ocultar,
                        descricao = stringResource(
                            if (ocultarTambemBloqueiaCaptura) {
                                R.string.config_oculta_o_conteudo_e_bloqueia_capturas
                            } else {
                                R.string.config_oculta_o_conteudo_do_app_na
                            },
                        ),
                        checked = ocultandoRecentes,
                        onCheckedChange = onOcultarRecentes,
                        enabled = !recentesTravada,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ItemDeChave(
                        titulo = stringResource(R.string.config_bloquear_captura_de_tela),
                        icone = IconesApp.CapturaBloqueada,
                        descricao = stringResource(R.string.config_impede_prints_e_gravacao),
                        checked = uiState.bloquearCaptura,
                        onCheckedChange = onBloquearCaptura,
                    )
                }
            }
            GrupoRecolhivel(
                titulo = stringResource(R.string.config_meus_dados),
                icone = IconesApp.Pasta,
                resumo = stringResource(R.string.config_exportar_dados_e_excluir_conta),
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
                        titulo = stringResource(R.string.config_exportar_meus_dados),
                        descricao = stringResource(R.string.config_baixe_seus_dados_em_arquivo_json),
                        icone = IconesApp.ExportarArquivo,
                        ocupado = uiState.isExportando,
                        onClick = onExportar,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LinhaAcaoPrivacidade(
                        titulo = stringResource(R.string.config_excluir_minha_conta),
                        descricao = stringResource(R.string.config_apaga_conta_e_dados_de_forma),
                        icone = IconesApp.Lixeira,
                        ocupado = uiState.isExcluindo,
                        onClick = onExcluir,
                        destrutiva = true,
                    )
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
                text = stringResource(R.string.config_excluir_conta_permanentemente),
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            // Rolagem: com fonte grande o conteúdo não cabe no diálogo.
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.config_esta_acao_e_permanente_todos_os),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(R.string.config_registros_de_ponto_empregos_e_configuracoes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.config_backups_nao_sao_apagados),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.config_para_confirmar_digite, stringResource(R.string.config_palavra_excluir)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                CampoTexto(
                    valor = uiState.textoConfirmacao,
                    onValorChange = onTextoChange,
                    rotulo = stringResource(R.string.config_digite, stringResource(R.string.config_palavra_excluir)),
                    erro = if (uiState.textoConfirmacao.isNotEmpty() && !uiState.confirmacaoValida) stringResource(R.string.config_digite_para_confirmar, stringResource(R.string.config_palavra_excluir)) else null,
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
                    Text(stringResource(R.string.config_excluir_definitivamente))
                }
            }
        },
        dismissButton = {
            BotaoTexto(texto = stringResource(R.string.config_cancelar), onClick = onFechar)
        }
    )
}

/**
 * Exclusão concluída com pendências, exibido pela raiz da navegação. Só o botão fecha: depois dele
 * o app vai ao início.
 */
@Composable
internal fun DialogoAvisoExclusao(aviso: ResultadoExclusaoConta, onEntendi: () -> Unit) {
    ThemedAlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.config_dados_apagados_deste_aparelho)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                if (aviso.contaOnlinePendente) {
                    Text(stringResource(R.string.config_aviso_conta_online_pendente))
                }
                if (aviso.limpezaIncompleta) {
                    Text(stringResource(R.string.config_aviso_limpeza_incompleta))
                }
            }
        },
        confirmButton = {
            BotaoTexto(texto = stringResource(R.string.config_entendi), onClick = onEntendi)
        },
    )
}
