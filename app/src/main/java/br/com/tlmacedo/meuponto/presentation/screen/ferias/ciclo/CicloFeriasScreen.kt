package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.ferias.MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO
import br.com.tlmacedo.meuponto.presentation.components.MensagemCentralComAcao
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import java.time.LocalDate

/** Tela de detalhe do ciclo: carrega o estado via ViewModel e delega a [CicloFeriasContent]. */
@Composable
fun CicloFeriasScreen(
    onNavigateBack: () -> Unit,
    onAbrirAusencia: (Long) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CicloFeriasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Recarrega ao voltar do formulário de ausência (edição/exclusão de um período).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.recarregar() }

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is CicloFeriasEvento.Mensagem -> snackbarHostState.showSnackbar(evento.texto)
            }
        }
    }

    CicloFeriasContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAbrirAusencia = onAbrirAusencia,
        onSalvarPeriodo = viewModel::salvarPeriodo,
        onConfirmarPeriodo = viewModel::confirmarPeriodo,
        onCancelarConfirmacaoPeriodo = viewModel::cancelarConfirmacaoPeriodo,
        onAtualizarVenda = viewModel::atualizarVenda,
        onAjustarFaltas = viewModel::ajustarFaltas,
        onTentarNovamente = viewModel::recarregar,
        onAbrirFaltas = viewModel::abrirFaltas,
        onFecharFaltas = viewModel::fecharFaltas,
        // Fecha a folha antes de navegar: ao voltar da Home ela não reaparece aberta.
        onAbrirDia = { data ->
            viewModel.fecharFaltas()
            onAbrirDia(data)
        },
        modifier = modifier
    )
}

/** Conteúdo puro do detalhe do ciclo (sem Hilt), usado pela tela e por capturas de tela. */
@Composable
fun CicloFeriasContent(
    uiState: CicloFeriasUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAbrirAusencia: (Long) -> Unit,
    onSalvarPeriodo: (LocalDate, LocalDate) -> Unit,
    onAtualizarVenda: (Int, LocalDate?) -> Unit,
    onAjustarFaltas: (Int?) -> Unit,
    onTentarNovamente: () -> Unit,
    modifier: Modifier = Modifier,
    onConfirmarPeriodo: () -> Unit = {},
    onCancelarConfirmacaoPeriodo: () -> Unit = {},
    onAbrirFaltas: () -> Unit = {},
    onFecharFaltas: () -> Unit = {},
    onAbrirDia: (LocalDate) -> Unit = {}
) {
    val adaptive = LocalAdaptiveInfo.current
    val ciclo = uiState.ciclo

    // Aviso do art. 134 §3º: o período só é gravado se o usuário confirmar.
    if (uiState.confirmacaoPeriodo != null) {
        DialogoConfirmarInicio(
            mensagem = MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO,
            onConfirmar = onConfirmarPeriodo,
            onCancelar = onCancelarConfirmacaoPeriodo
        )
    }

    // Folha das faltas automáticas: só abre quando há o que listar (a linha do resumo só é link nesse caso).
    if (uiState.mostrarFaltas && ciclo != null && ciclo.faltasAutomaticas.isNotEmpty()) {
        FaltasDoCicloSheet(ciclo = ciclo, onAbrirDia = onAbrirDia, onDismiss = onFecharFaltas)
    }

    TelaAdaptativa(
        modifier = modifier,
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(
                title = ciclo?.let { stringResource(R.string.ferias_ciclo_numero, it.ciclo.numero) }
                    ?: stringResource(R.string.ferias_ciclo_titulo),
                subtitle = ciclo?.let {
                    stringResource(
                        R.string.ferias_intervalo_datas,
                        it.ciclo.inicioAquisitivo.format(FORMATO_DATA),
                        it.ciclo.fimAquisitivo.format(FORMATO_DATA)
                    )
                },
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) {
        when {
            uiState.carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.erro != null -> MensagemCentralComAcao(
                texto = uiState.erro,
                acao = stringResource(R.string.ferias_tentar_de_novo),
                onAcao = onTentarNovamente,
                horizontal = adaptive.screenHorizontalPadding
            )

            ciclo == null -> MensagemCentralComAcao(
                texto = stringResource(R.string.ferias_ciclo_nao_encontrado),
                acao = stringResource(R.string.btn_voltar),
                onAcao = onNavigateBack,
                horizontal = adaptive.screenHorizontalPadding
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = adaptive.screenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "resumo") {
                    SecaoResumo(
                        ciclo = ciclo,
                        mensagem = uiState.mensagemPara(OrigemMensagem.FALTAS),
                        salvandoFaltas = uiState.salvandoFaltas,
                        onAjustarFaltas = onAjustarFaltas,
                        onVerFaltas = onAbrirFaltas
                    )
                }

                item(key = "periodos_titulo") {
                    Text(
                        text = stringResource(R.string.ferias_periodos_de_gozo),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (ciclo.ferias.isEmpty()) {
                    item(key = "periodos_vazio") {
                        Text(
                            text = stringResource(R.string.ferias_nenhum_periodo),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(ciclo.ferias.sortedBy { it.dataInicio }, key = { "periodo_${it.id}" }) { ferias ->
                    LinhaPeriodo(
                        ferias = ferias,
                        descanso = ciclo.descanso?.ferias?.firstOrNull { it.ausenciaId == ferias.id },
                        onClick = { onAbrirAusencia(ferias.id) }
                    )
                }
                item(key = "periodos_acao") {
                    SecaoAdicionarPeriodo(
                        podeAdicionar = uiState.podeAdicionarPeriodo,
                        salvando = uiState.salvando,
                        mensagem = uiState.mensagemPara(OrigemMensagem.PERIODO),
                        onSalvarPeriodo = onSalvarPeriodo
                    )
                }

                item(key = "venda") {
                    SecaoVenda(
                        ciclo = ciclo,
                        avisoVenda = uiState.avisoVenda,
                        mensagem = uiState.mensagemPara(OrigemMensagem.VENDA),
                        salvandoVenda = uiState.salvandoVenda,
                        onAtualizarVenda = onAtualizarVenda
                    )
                }

                item(key = "informativo") {
                    Text(
                        text = stringResource(R.string.ferias_prazos_informativos),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
