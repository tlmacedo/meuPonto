package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import br.com.tlmacedo.meuponto.presentation.components.CamposDoGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.presentation.components.CicloBancoSlider
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.SliderComLabel
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoDuracao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun EditarVersaoScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHorarios: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarVersaoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EditarVersaoEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is EditarVersaoEvent.SalvoComSucesso -> {
                    onNavigateBack()
                }

                is EditarVersaoEvent.Voltar -> {
                    onNavigateBack()
                }

                is EditarVersaoEvent.NavegarParaHorarios -> {
                    onNavigateToHorarios(evento.versaoId)
                }
            }
        }
    }

    EditarVersaoContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditarVersaoContent(
    uiState: EditarVersaoUiState,
    onAction: (EditarVersaoAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    // As datas (vigência e início do ciclo) usam CampoData (C-87): o calendário abre de dentro do campo e o estado
    // de "aberto" é interno dele; por isso o ViewModel não guarda mais flags nem ações de mostrar seletor de data.

    // Sair com alterações não salvas (padrão de salvar, C-92): o voltar do topo e o do sistema passam pelo mesmo
    // caminho. O aviso só vale na edição; na criação não há o que comparar (contagem 0) e sai direto.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    val tentarSair = { if (totalAlteracoes > 0) pedindoSaida = true else onNavigateBack() }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.podeSalvar,
            onSalvarESair = {
                pedindoSaida = false
                onAction(EditarVersaoAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                onAction(EditarVersaoAction.Descartar)
                onNavigateBack()
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = if (uiState.isNovaVersao) stringResource(R.string.config_nova_versao) else stringResource(R.string.config_editar_versao),
                subtitle = uiState.empregoApelido?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = tentarSair
            )
        },
        bottomBar = {
            if (!uiState.isLoading && uiState.errorMessage == null) {
                if (uiState.isNovaVersao) {
                    BarraCriar(
                        texto = stringResource(R.string.config_criar_versao),
                        habilitado = uiState.podeSalvar,
                        salvando = uiState.isSaving,
                        onClick = { onAction(EditarVersaoAction.Salvar) },
                    )
                } else {
                    BarraSalvar(
                        quantidade = totalAlteracoes,
                        salvando = uiState.isSaving,
                        podeSalvar = uiState.podeSalvar,
                        onDescartar = { onAction(EditarVersaoAction.Descartar) },
                        onSalvar = { onAction(EditarVersaoAction.Salvar) },
                    )
                }
            }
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
                    Text(
                        text = uiState.errorMessage ?: stringResource(R.string.config_erro_desconhecido),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                EditarVersaoForm(
                    uiState = uiState,
                    onAction = onAction,
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditarVersaoForm(
    uiState: EditarVersaoUiState,
    onAction: (EditarVersaoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CartaoDeGrupos {
        // 1. Vigência e Identificação
        GrupoRecolhivel(
            titulo = stringResource(R.string.config_vigencia_e_identificacao),
            icone = IconesApp.Calendario,
            resumo = "${uiState.dataInicioFormatada} ~ ${uiState.dataFimFormatada ?: stringResource(R.string.config_indefinido)}",
            expandido = uiState.secaoExpandida == SecaoVersao.VIGENCIA_IDENTIFICACAO,
            onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.VIGENCIA_IDENTIFICACAO)) },
            alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.VIGENCIA_IDENTIFICACAO)
        ) {
            CamposDoGrupo {
                CampoTexto(
                    valor = uiState.descricao,
                    onValorChange = { onAction(EditarVersaoAction.AlterarDescricao(it)) },
                    rotulo = stringResource(R.string.config_descricao_da_versao),
                    dica = stringResource(R.string.config_ex_jornada_2024), maxLinhas = 2, // descrição longa quebra em vez de cortar
                    valorAnterior = uiState.anterior(CampoVersao.DESCRICAO),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Datas empilhadas: em meia largura (360dp) o valor quebrava em duas linhas.
                CampoData(
                    data = uiState.dataInicio,
                    onDataChange = { onAction(EditarVersaoAction.AlterarDataInicio(it)) },
                    rotulo = stringResource(R.string.config_data_inicio),
                    valorAnterior = uiState.anterior(CampoVersao.DATA_INICIO),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                CampoData(
                    data = uiState.dataFim,
                    onDataChange = { onAction(EditarVersaoAction.AlterarDataFim(it)) },
                    rotulo = stringResource(R.string.config_data_fim),
                    erro = uiState.erroDataFim?.let { stringResource(it) },
                    valorAnterior = uiState.anterior(CampoVersao.DATA_FIM),
                    // Sem data fim a versão é "Indefinida" (vigente): "Limpar" volta a esse estado.
                    minimo = uiState.dataInicio,
                    onLimpar = { onAction(EditarVersaoAction.AlterarDataFim(null)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SecaoJornadaCarga(uiState, onAction)

        SecaoFechamentoSaldo(uiState, onAction)

        SecaoBancoHoras(uiState, onAction)

        // 5. Validação e Inconsistências
        GrupoRecolhivel(
            titulo = stringResource(R.string.config_validacao_e_regras),
            icone = IconesApp.Regras,
            resumo = if (uiState.exigeJustificativaInconsistencia) stringResource(R.string.config_rigorosa) else stringResource(R.string.config_flexivel),
            expandido = uiState.secaoExpandida == SecaoVersao.VALIDACAO,
            onAlternar = { onAction(EditarVersaoAction.ToggleSecao(SecaoVersao.VALIDACAO)) },
            alteracoesPendentes = uiState.alteracoesDaSecao(SecaoVersao.VALIDACAO)
        ) {
            CamposDoGrupo {
                ItemDeChave(
                    titulo = stringResource(R.string.config_exigir_justificativa_em_inconsistencias),
                    icone = IconesApp.Observacao,
                    checked = uiState.exigeJustificativaInconsistencia,
                    valorAnterior = uiState.anterior(CampoVersao.EXIGE_JUSTIFICATIVA),
                    onCheckedChange = {
                        onAction(
                            EditarVersaoAction.AlterarExigeJustificativaInconsistencia(
                                it
                            )
                        )
                    }
                )
            }
        }

        SecaoHorasExtrasNoturno(uiState, onAction)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


//@Preview(showBackground = true)
@Composable
private fun EditarVersaoContentPreview() {
    val uiState = EditarVersaoUiState(
        isLoading = false,
        isNovaVersao = false,
        descricao = "Jornada Padrão 2024",
        empregoId = 1L,
        secaoExpandida = SecaoVersao.JORNADA_CARGA
    )

    MeuPontoTheme {
        Surface {
            EditarVersaoContent(
                uiState = uiState,
                onAction = {},
                onNavigateBack = {}
            )
        }
    }
}

internal fun montarResumoJornadaCargaHoraria(
    resources: Resources,
    cargaHorariaDiariaFormatada: String,
    acrescimoMinutosDiasPontes: Int,
    acrescimoMinutosDiasPontesFormatado: String,
    intervaloAlmocoFormatado: String
): String {
    /*
     * O resumo da seção é visual e deve usar a mesma representação usada
     * nos controles da tela. Os valores persistidos continuam em minutos,
     * mas a UI não deve expor "480 min" para carga diária.
     *
     * A carga diária precisa deixar claro o acréscimo de dias ponte quando
     * existir. Exemplo: "Carga: 08:00 + 12min | Int: 01:00".
     */
    val cargaComAcrescimo = if (acrescimoMinutosDiasPontes > 0) {
        "$cargaHorariaDiariaFormatada + $acrescimoMinutosDiasPontesFormatado"
    } else {
        cargaHorariaDiariaFormatada
    }

    return resources.getString(R.string.config_carga_int, cargaComAcrescimo, intervaloAlmocoFormatado)
}

