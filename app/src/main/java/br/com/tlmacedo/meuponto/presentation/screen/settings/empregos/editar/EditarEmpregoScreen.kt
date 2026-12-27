// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/editar/EditarEmpregoScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.RECUO_OPCAO_DEPENDENTE
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.SliderComLabel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import kotlin.math.roundToLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.model.Localizacao
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.LocationPickerDialog
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.UnitStepperSlider
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Tela "Dados da empresa" (edição) e "Novo emprego" (criação).
 *
 * Só traz os dados da empresa (logo, nome, apelido, datas e endereço). Opções de registro, versões de jornada e
 * cargos têm tela própria, acessadas pelo hub de detalhes do emprego (decisão do dono, 2026-12-19). Na criação,
 * o cargo inicial continua aqui porque o cadastro o exige.
 */
@Composable
fun EditarEmpregoScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarEmpregoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EditarEmpregoEvent.SalvoComSucesso -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                    onNavigateBack()
                }

                is EditarEmpregoEvent.MostrarErro -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is EditarEmpregoEvent.Voltar -> {
                    onNavigateBack()
                }
            }
        }
    }

    // Sair com alterações não salvas (padrão de salvar, C-92): o voltar do topo e o do sistema passam pelo mesmo
    // aviso. Só vale na edição; na criação a contagem é 0 e sai direto.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.podeSalvar,
            onSalvarESair = {
                pedindoSaida = false
                viewModel.onAction(EditarEmpregoAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                viewModel.onAction(EditarEmpregoAction.Descartar)
                viewModel.onAction(EditarEmpregoAction.Cancelar)
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(uiState.tituloTela),
                subtitle = uiState.apelido.ifBlank { uiState.nome }.uppercase(),
                logo = uiState.logo,
                showBackButton = true,
                onBackClick = {
                    if (totalAlteracoes > 0) pedindoSaida = true else viewModel.onAction(EditarEmpregoAction.Cancelar)
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) BarraDoEmprego(uiState = uiState, onAction = viewModel::onAction)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                CircularProgressIndicator()
            }
        } else {
            EditarEmpregoContent(
                uiState = uiState,
                onAction = viewModel::onAction,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditarEmpregoContent(
    uiState: EditarEmpregoUiState,
    onAction: (EditarEmpregoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    // As datas de início e término usam CampoData (C-87): o calendário padrão abre de dentro do campo e o estado
    // de "aberto" é interno dele, por isso o ViewModel não guarda mais flags de seletor de data.

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            onAction(EditarEmpregoAction.AlterarLogo(uri?.toString()))
        }
    )

    LazyColumn(
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            CartaoDeGrupos {
                // 📋 INFORMAÇÕES BÁSICAS
                GrupoRecolhivel(
                    titulo = stringResource(R.string.config_informacoes_basicas),
                    icone = IconesApp.Empresa,
                    expandido = uiState.secaoExpandida == SecaoFormulario.DADOS_BASICOS,
                    onAlternar = { onAction(EditarEmpregoAction.ToggleSecao(SecaoFormulario.DADOS_BASICOS)) },
                    alteracoesPendentes = uiState.totalAlteracoes
                ) {
                    CamposDoGrupo {
                        // Logo Picker
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(role = Role.Button) {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.logo != null) {
                                    LocalImage(
                                        imagePath = uiState.logo,
                                        contentDescription = stringResource(R.string.config_logo_da_empresa),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = IconesApp.Empresa,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Botão de editar sobreposto
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    Icon(
                                        imageVector = IconesApp.Adicionar,
                                        contentDescription = stringResource(R.string.config_trocar_logo),
                                        tint = Color.White,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column {
                                Text(
                                    text = stringResource(R.string.config_logotipo_da_empresa),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.config_toque_para_selecionar_uma_imagem_da_galeria),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // Padrão de salvar (C-92): o logotipo alterado ganha a mesma marca dos campos.
                                uiState.anterior(CampoEmprego.LOGO)?.let { anterior ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        PontoDeNaoSalvo()
                                        Text(
                                            text = stringResource(R.string.config_antes, anterior),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (uiState.logo != null) {
                                    TextButton(
                                        onClick = { onAction(EditarEmpregoAction.AlterarLogo(null)) },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(stringResource(R.string.config_remover_logo), color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            CampoTexto(
                                valor = uiState.nome,
                                onValorChange = { onAction(EditarEmpregoAction.AlterarNome(it)) },
                                rotulo = stringResource(R.string.config_nome_da_empresa),
                                maxLinhas = 3, // razão social longa: quebra em vez de cortar com fonte grande
                                dica = stringResource(R.string.config_ex_empresa_abc),
                                valorAnterior = uiState.anterior(CampoEmprego.NOME),
                                erro = uiState.nomeErro,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            CampoTexto(
                                valor = uiState.apelido,
                                onValorChange = { onAction(EditarEmpregoAction.AlterarApelido(it)) },
                                rotulo = stringResource(R.string.config_apelido_2),
                                dica = stringResource(R.string.config_ex_meu_trabalho_principal),
                                valorAnterior = uiState.anterior(CampoEmprego.APELIDO),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Datas empilhadas: em meia largura (360dp) "09/01/2023" quebrava em duas linhas.
                            CampoData(
                                data = uiState.dataInicioTrabalho,
                                onDataChange = { onAction(EditarEmpregoAction.AlterarDataInicioTrabalho(it)) },
                                rotulo = stringResource(R.string.config_data_de_inicio),
                                valorAnterior = uiState.anterior(CampoEmprego.DATA_INICIO),
                                modifier = Modifier.fillMaxWidth()
                            )

                            CampoData(
                                data = uiState.dataTerminoTrabalho,
                                onDataChange = { onAction(EditarEmpregoAction.AlterarDataTerminoTrabalho(it)) },
                                rotulo = stringResource(R.string.config_data_de_termino),
                                valorAnterior = uiState.anterior(CampoEmprego.DATA_TERMINO),
                                // Opcional (emprego em andamento): "Limpar" volta a vazio; nunca antes do início.
                                minimo = uiState.dataInicioTrabalho,
                                onLimpar = { onAction(EditarEmpregoAction.AlterarDataTerminoTrabalho(null)) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            CampoTexto(
                                valor = uiState.endereco,
                                onValorChange = { onAction(EditarEmpregoAction.AlterarEndereco(it)) },
                                rotulo = stringResource(R.string.config_endereco),
                                dica = stringResource(R.string.config_ex_av_paulista_1000_sao_paulo_sp),
                                valorAnterior = uiState.anterior(CampoEmprego.ENDERECO),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 💼 CARGO INICIAL (só na criação: o cadastro exige função e salário; depois, o histórico fica em
                // "Cargos e salários" no hub do emprego)
                if (uiState.isNovoEmprego) {
                    GrupoRecolhivel(
                        titulo = stringResource(R.string.config_cargo_inicial),
                        icone = IconesApp.Cargo,
                        expandido = uiState.secaoExpandida == SecaoFormulario.CARGO_INICIAL,
                        onAlternar = { onAction(EditarEmpregoAction.ToggleSecao(SecaoFormulario.CARGO_INICIAL)) }
                    ) {
                        CamposDoGrupo {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                CampoTexto(
                                    valor = uiState.funcaoInicial,
                                    onValorChange = { onAction(EditarEmpregoAction.AlterarFuncaoInicial(it)) },
                                    rotulo = stringResource(R.string.config_funcao_cargo_2),
                                    dica = stringResource(R.string.config_ex_desenvolvedor_android),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // O estado da tela guarda o salário em reais (Double?); o campo trabalha em centavos
                                // (Long?). A conversão fica aqui, na borda, e não muda o domínio nem o banco.
                                CampoMoeda(
                                    centavos = uiState.salarioInicial?.let { (it * 100).roundToLong() },
                                    onCentavosChange = { onAction(EditarEmpregoAction.AlterarSalarioInicial(it?.let { c -> c / 100.0 })) },
                                    rotulo = stringResource(R.string.config_salario_inicial_2),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    stringResource(R.string.config_o_historico_completo_de_cargos_e_ajustes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


//@Preview(showBackground = true)
@Composable
private fun EditarEmpregoContentPreview() {
    MeuPontoTheme {
        EditarEmpregoContent(
            uiState = EditarEmpregoUiState(
                isNovoEmprego = true,
                isLoading = false
            ),
            onAction = {}
        )
    }
}

//@Preview(showBackground = true)
@Composable
private fun EditarEmpregoContentEditingPreview() {
    MeuPontoTheme {
        EditarEmpregoContent(
            uiState = EditarEmpregoUiState(
                isNovoEmprego = false,
                nome = "Empresa de Teste",
                isLoading = false
            ),
            onAction = {}
        )
    }
}
