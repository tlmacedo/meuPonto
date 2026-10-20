package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.OutlinedDatePicker
import br.com.tlmacedo.meuponto.presentation.components.OutlinedNumberField
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDateRangePickerDialog
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private const val TEXTO_FRACIONAMENTO =
    "Até 3 períodos; com mais de um, um deles precisa ter 14 dias ou mais e os outros 5 ou mais."

private const val TEXTO_VENDA =
    "Você pode vender até 1/3 das férias (art. 143). " +
        "O pedido deve ser feito até 15 dias antes do fim do período aquisitivo."

private const val TEXTO_INFORMATIVO = "Prazos e saldos são estimativas informativas (CLT)."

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
        DialogoConfirmarInicio(onConfirmar = onConfirmarPeriodo, onCancelar = onCancelarConfirmacaoPeriodo)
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
                title = ciclo?.let { "Ciclo ${it.ciclo.numero}" } ?: "Ciclo de férias",
                subtitle = ciclo?.let {
                    "${it.ciclo.inicioAquisitivo.format(FORMATO_DATA)} a ${it.ciclo.fimAquisitivo.format(FORMATO_DATA)}"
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

            uiState.erro != null -> MensagemCentral(
                texto = uiState.erro,
                acao = "Tentar de novo",
                onAcao = onTentarNovamente,
                horizontal = adaptive.screenHorizontalPadding
            )

            ciclo == null -> MensagemCentral(
                texto = "Este ciclo de férias não foi encontrado.",
                acao = "Voltar",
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
                        text = "Períodos de gozo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (ciclo.ferias.isEmpty()) {
                    item(key = "periodos_vazio") {
                        Text(
                            text = "Nenhum período registrado neste ciclo.",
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
                        text = TEXTO_INFORMATIVO,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Pergunta se registra mesmo com o início nos 2 dias antes de descanso/feriado (art. 134 §3º). */
@Composable
private fun DialogoConfirmarInicio(onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Início perto de descanso ou feriado") },
        text = { Text(MENSAGEM_CONFIRMAR_INICIO_PROXIMO_DESCANSO, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirmar, modifier = Modifier.heightIn(min = 48.dp)) { Text("Registrar mesmo assim") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
        }
    )
}

@Composable
private fun MensagemCentral(texto: String, acao: String, onAcao: () -> Unit, horizontal: androidx.compose.ui.unit.Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onAcao) { Text(acao) }
    }
}

// ───────────────────────── Resumo ─────────────────────────

@Composable
private fun SecaoResumo(
    ciclo: CicloComSaldo,
    mensagem: String?,
    salvandoFaltas: Boolean,
    onAjustarFaltas: (Int?) -> Unit,
    onVerFaltas: () -> Unit
) {
    val saldo = ciclo.saldo
    val c = ciclo.ciclo
    var mostrarDialogo by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Resumo (estimativa informativa)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            LinhaResumo("Direito", "${saldo.diasDeDireito} dias")
            LinhaFaltas(
                faltas = saldo.faltasConsideradas,
                ajustadas = c.faltasAjuste != null,
                temLista = ciclo.faltasAutomaticas.isNotEmpty(),
                onVerFaltas = onVerFaltas
            )
            LinhaResumo("Gozados", "${saldo.gozados} dias")
            LinhaResumo("Marcados (futuros)", "${saldo.marcados} dias")
            LinhaResumo("Vendidos", "${saldo.vendidos} dias")
            LinhaResumo("Restante", "${saldo.restante} dias")
            LinhaResumo("Período aquisitivo", TextosDescansoCiclo.aquisitivo(c))
            LinhaResumo("Período concessivo", TextosDescansoCiclo.concessivo(c))
            ResumoDescanso(ciclo)

            when (ciclo.estado) {
                EstadoCiclo.VENCIDO -> Text(
                    text = "Prazo concessivo vencido: as férias não gozadas podem ser pagas em dobro (informativo).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.SEM_DIREITO -> Text(
                    text = "Com mais de 32 faltas injustificadas no período aquisitivo não há direito a férias (art. 130 da CLT).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.IGNORADO -> Text(
                    text = "Este ciclo está ignorado e não entra em alertas nem no saldo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> Unit
            }

            MensagemValidacao(mensagem)
            // Ciclo ignorado não entra no saldo: ajustar faltas nele só geraria recusa.
            OutlinedButton(
                onClick = { mostrarDialogo = true },
                enabled = !c.estaIgnorado && !salvandoFaltas,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Ajustar faltas") }
        }
    }

    if (mostrarDialogo) {
        DialogoAjustarFaltas(
            faltasAtuais = saldo.faltasConsideradas,
            ajusteManual = c.faltasAjuste != null,
            onConfirmar = { onAjustarFaltas(it); mostrarDialogo = false },
            onUsarAutomatico = { onAjustarFaltas(null); mostrarDialogo = false },
            onDismiss = { mostrarDialogo = false }
        )
    }
}

/**
 * "Faltas consideradas: N (...)". Com faltas automáticas a linha inteira é um botão e termina em
 * "ver quais ›", sublinhado e em negrito (não depende só da cor); sem elas é só texto.
 */
@Composable
private fun LinhaFaltas(faltas: Int, ajustadas: Boolean, temLista: Boolean, onVerFaltas: () -> Unit) {
    val base = "Faltas consideradas: $faltas" + if (ajustadas) " (ajustadas manualmente)" else " (contagem automática)"
    if (!temLista) {
        Text(base, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val textoLink = buildAnnotatedString {
        append("$base ")
        withStyle(
            SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) { append(TextosFaltasCiclo.VER_QUAIS) }
    }
    Text(
        text = textoLink,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "Ver quais faltas foram contadas", onClick = onVerFaltas)
            .wrapContentHeight(Alignment.CenterVertically)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinhaResumo(rotulo: String, valor: String) {
    // FlowRow: com fonte grande o valor desce para a linha de baixo em vez de quebrar o rótulo no meio da palavra.
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(rotulo, style = MaterialTheme.typography.bodyMedium)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DialogoAjustarFaltas(
    faltasAtuais: Int,
    ajusteManual: Boolean,
    onConfirmar: (Int) -> Unit,
    onUsarAutomatico: () -> Unit,
    onDismiss: () -> Unit
) {
    var texto by rememberSaveable { mutableStateOf(faltasAtuais.toString()) }
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustar faltas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Faltas injustificadas no período aquisitivo. Elas definem os dias de direito (art. 130).",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedNumberField(
                    value = texto,
                    onValueChange = { if (it.length <= 3) texto = it },
                    label = "Faltas",
                    modifier = Modifier.fillMaxWidth()
                )
                if (ajusteManual) {
                    TextButton(onClick = onUsarAutomatico, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Usar contagem automática")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { texto.toIntOrNull()?.let(onConfirmar) },
                enabled = texto.toIntOrNull() != null,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
        }
    )
}

// ───────────────────────── Períodos de gozo ─────────────────────────

/** "Descanso no ciclo: ganho X · total Y" e a legenda; sem cálculo disponível, avisa em vez de sumir. */
@Composable
private fun ResumoDescanso(ciclo: CicloComSaldo) {
    val descanso = ciclo.descanso
    when {
        descanso == null && ciclo.ferias.isNotEmpty() -> Text(
            TextosDescansoCiclo.INDISPONIVEL,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        descanso != null && !descanso.vazio -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                TextosDescansoCiclo.resumoCiclo(descanso),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            LegendaDescanso(descanso)
        }
    }
}

@Composable
private fun LinhaPeriodo(ferias: Ausencia, descanso: DescansoFerias?, onClick: () -> Unit) {
    val dias = ChronoUnit.DAYS.between(ferias.dataInicio, ferias.dataFim) + 1
    val periodo = "${ferias.dataInicio.format(FORMATO_DATA)} a ${ferias.dataFim.format(FORMATO_DATA)}"
    val quantidade = if (dias == 1L) "1 dia" else "$dias dias"
    val descricao = descanso?.let { TextosDescansoCiclo.descricaoLinha(it) }
        ?: "Período de férias, $periodo, $quantidade. Toque para abrir."
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { contentDescription = descricao },
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Medio),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (descanso != null) {
            ConteudoPeriodoComDescanso(descanso, Modifier.fillMaxWidth().padding(12.dp))
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(periodo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    quantidade,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecaoAdicionarPeriodo(
    podeAdicionar: Boolean,
    salvando: Boolean,
    mensagem: String?,
    onSalvarPeriodo: (LocalDate, LocalDate) -> Unit
) {
    var mostrarSeletor by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MensagemValidacao(mensagem)
        Text(
            text = TEXTO_FRACIONAMENTO,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (podeAdicionar) {
            Button(
                onClick = { mostrarSeletor = true },
                enabled = !salvando,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (salvando) "Salvando..." else "Adicionar período") }
        }
    }

    if (mostrarSeletor) {
        val estado: DateRangePickerState = rememberDateRangePickerState()
        ThemedDateRangePickerDialog(
            state = estado,
            onConfirm = {
                val inicio = estado.selectedStartDateMillis?.toLocalDateFromDatePicker()
                val fim = estado.selectedEndDateMillis?.toLocalDateFromDatePicker()
                if (inicio != null && fim != null) {
                    mostrarSeletor = false
                    onSalvarPeriodo(inicio, fim)
                }
            },
            onDismiss = { mostrarSeletor = false },
            confirmEnabled = estado.selectedEndDateMillis != null
        )
    }
}

// ───────────────────────── Venda de dias ─────────────────────────

@Composable
private fun SecaoVenda(
    ciclo: CicloComSaldo,
    avisoVenda: String?,
    mensagem: String?,
    salvandoVenda: Boolean,
    onAtualizarVenda: (Int, LocalDate?) -> Unit
) {
    val c = ciclo.ciclo
    val limite = ciclo.saldo.limiteAbono
    val vendidos = c.diasVendidos
    // Bloqueia durante o envio (evita reenviar valor/data antigos) e em ciclo ignorado.
    val editavel = !c.estaIgnorado && !salvandoVenda
    // Acima do limite, a data é reenviada já ajustada ao limite, senão a recusa travaria a edição.
    val vendidosParaData = minOf(vendidos, limite)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Venda de dias (abono pecuniário)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        MensagemValidacao(mensagem)

        if (ciclo.vendaInconsistente) {
            CartaoVendaInconsistente(
                ciclo = ciclo,
                habilitado = editavel,
                onAjustar = { onAtualizarVenda(ciclo.saldo.alvoVendaAjustada, c.vendaSolicitadaEm) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { onAtualizarVenda(diasVendidosAoDiminuir(vendidos, ciclo.saldo.alvoVendaAjustada), c.vendaSolicitadaEm) },
                enabled = editavel && vendidos > 0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Icon(Icons.Default.Remove, contentDescription = "Vender um dia a menos") }
            Text(
                text = "Dias vendidos: $vendidos (máximo $limite)",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            IconButton(
                onClick = { onAtualizarVenda(vendidos + 1, c.vendaSolicitadaEm) },
                // Sem dias restantes (ex.: Quitado), vender mais só geraria recusa.
                enabled = editavel && vendidos < limite && ciclo.saldo.restante > 0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Vender um dia a mais") }
        }

        OutlinedDatePicker(
            value = c.vendaSolicitadaEm,
            onValueChange = { onAtualizarVenda(vendidosParaData, it) },
            label = "Pedido feito em (opcional)",
            enabled = editavel,
            modifier = Modifier.fillMaxWidth()
        )
        if (c.vendaSolicitadaEm != null) {
            TextButton(
                onClick = { onAtualizarVenda(vendidosParaData, null) },
                enabled = editavel,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Limpar data do pedido") }
        }

        Text(
            text = TEXTO_VENDA,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (avisoVenda != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(MeuPontoTokens.Raio.Medio),
                colors = CardDefaults.cardColors(containerColor = warningContainerColor())
            ) {
                Text(
                    text = avisoVenda,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

/** Mensagem de validação da seção, anunciada pelo leitor de tela (região ao vivo). */
@Composable
private fun MensagemValidacao(texto: String?) {
    if (texto == null) return
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

private fun CicloFeriasUiState.mensagemPara(origem: OrigemMensagem): String? =
    mensagemValidacao.takeIf { origemMensagem == origem }

/** Explica o estado inconsistente (direito reduzido depois da venda) e oferece reduzir a venda ao alvo. */
@Composable
private fun CartaoVendaInconsistente(ciclo: CicloComSaldo, habilitado: Boolean, onAjustar: () -> Unit) {
    val saldo = ciclo.saldo
    val alvo = saldo.alvoVendaAjustada
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Medio),
        // Cor de aviso: verde/vermelho são reservados a entrada/saída.
        colors = CardDefaults.cardColors(containerColor = warningContainerColor())
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Os dias de direito mudaram (agora ${saldo.diasDeDireito}, com até ${saldo.limiteAbono} " +
                    "vendidos), mas o ciclo tem ${saldo.vendidos} vendidos, ${saldo.gozados} gozados e " +
                    "${saldo.marcados} marcados. Revise a venda ou os períodos (informativo).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            if (saldo.vendidos > alvo) {
                TextButton(onClick = onAjustar, enabled = habilitado, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Ajustar para $alvo")
                }
            }
        }
    }
}
