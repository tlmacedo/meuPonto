// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeListaDoDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.components.FeriadoBanner
import br.com.tlmacedo.meuponto.presentation.components.IntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.PrevisaoIntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.entradaEscalonada
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate

/**
 * Lista rolável do dia (resumo rolável, avisos, ausências, inconsistências, ajustes, intervalos
 * e previsões). Extraída de [HomeContent] sem alterar comportamento; [listState],
 * [highlightedItemKey] e [ultimoIntervaloAberto] continuam sendo criados em [HomeContent]
 * para preservar a ordem de composição e o escopo dos efeitos.
 */
@Composable
internal fun ColumnScope.HomeListaDoDia(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
    resumoEstaFixo: Boolean,
    listState: LazyListState,
    highlightedItemKey: String?,
    inconsistencias: List<Pair<LocalDate, InconsistenciaDetectada>>,
    ultimoIntervaloAberto: IntervaloPonto?,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase?,
    ausenciaRepository: AusenciaRepository?,
    onNavigateToPendencias: () -> Unit,
    animarEntrada: Boolean = false,
    // Em dois painéis o ThemedScaffold já deu o respiro lateral: o painel passa 0.dp.
    paddingHorizontal: Dp = adaptive.screenHorizontalPadding,
) {
LazyColumn(
    state = listState,
    modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    contentPadding = PaddingValues(
        start = paddingHorizontal,
        // Sem espaço extra aqui: o gap até o card de resumo já vem do bottom do
        // card de data (HomeDateCardSpacing), não some com este top.
        top = 0.dp,
        end = paddingHorizontal,
        // Só com o telefone deitado há botões flutuando sobre o fim da lista.
        bottom = if (barraDeAcoesFixa(adaptive)) HomeCardSpacing else 96.dp
    ),
    verticalArrangement = Arrangement.spacedBy(HomeCardSpacing)
) {
    // Posição visual de cada item na cascata de entrada; com o resumo fixo ele é a posição 0
    // (aparecer()), e a lista começa na 1. Local ao bloco: o LazyColumn pode reexecutá-lo.
    var posicao = if (resumoEstaFixo) 1 else 0

    if (!resumoEstaFixo) {
        val i = posicao++
        item(key = "home_resumo_botao_rolavel") {
            EntradaDoItem(i, animarEntrada) {
                HomeResumoEAcaoRolavel(
                    uiState = uiState,
                    onAction = onAction,
                    adaptive = adaptive
                )
            }
        }
    }

    uiState.feriasCountdown?.let { countdown ->
        val i = posicao++
        item(key = "ferias_countdown") {
            EntradaDoItem(i, animarEntrada) {
                FeriasCountdownHomeCard(
                    countdown = countdown,
                    onClick = { onAction(HomeAction.AbrirFerias) },
                    onEditar = {
                        onAction(HomeAction.EditarAusencia(countdown.ausencia))
                    },
                    onExcluir = {
                        onAction(HomeAction.SolicitarExcluirAusencia(countdown.ausencia))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (uiState.feriadosDoDia.isNotEmpty()) {
        val i = posicao++
        item(key = "feriados") {
            EntradaDoItem(i, animarEntrada) {
                FeriadoBanner(
                    feriados = uiState.feriadosDoDia,
                    onEditar = { feriado ->
                        onAction(HomeAction.EditarFeriado(feriado))
                    },
                    onExcluir = { feriado ->
                        onAction(HomeAction.ExcluirFeriado(feriado))
                    },
                    modifier = Modifier.searchTargetHighlight(
                        highlightedItemKey == "feriados",
                        acentoSecundario()
                    )
                )
            }
        }
    }

    val baseAusencias = posicao
    posicao += uiState.ausenciasDoDia.size
    items(
        items = uiState.ausenciasDoDia,
        key = { ausencia -> "ausencia-${ausencia.id}" }
    ) { ausencia ->
        EntradaDoItem(baseAusencias + uiState.ausenciasDoDia.indexOf(ausencia), animarEntrada) {
            AusenciaBanner(
                ausencia = ausencia,
                metadataFerias = if (ausencia.tipo == TipoAusencia.Ferias) {
                    uiState.metadataFerias
                } else {
                    null
                },
                minutosAlemJornada = if (ausencia.tipo == TipoAusencia.Declaracao) {
                    uiState.resumoDiaCompleto?.minutosAbonadoAlemJornada ?: 0
                } else {
                    0
                },
                verificarDiaEspecialUseCase = verificarDiaEspecialUseCase,
                ausenciaRepository = ausenciaRepository,
                modifier = Modifier
                    .fillMaxWidth()
                    .searchTargetHighlight(
                        highlightedItemKey == "ausencia-${ausencia.id}",
                        acentoSecundario()
                    ),
                onVerAnexo = {
                    onAction(HomeAction.VerAnexoAusencia(ausencia))
                },
                onEditarImagem = {
                    onAction(HomeAction.EditarImagemAusencia(ausencia))
                },
                onAdicionarImagemCamera = {
                    onAction(HomeAction.AdicionarImagemAusenciaCamera(ausencia))
                },
                onAdicionarImagemGaleria = {
                    onAction(HomeAction.AdicionarImagemAusenciaGaleria(ausencia))
                },
                onRemoverImagem = {
                    onAction(HomeAction.SolicitarRemocaoImagemAusencia(ausencia))
                },
                onEditar = {
                    onAction(HomeAction.EditarAusencia(ausencia))
                },
                onExcluir = {
                    onAction(HomeAction.SolicitarExcluirAusencia(ausencia))
                },
                quantidadeDocumentos = uiState.contagemDocumentosFerias[ausencia.id] ?: 0,
                onAbrirDocumentos = if (ausencia.tipo == TipoAusencia.Ferias) {
                    { onAction(HomeAction.AbrirDocumentosFerias(ausencia)) }
                } else {
                    null
                }
            )
        }
    }

    // Alerta de erro inline (dismissável — vem de MostrarErro)
    uiState.erro?.let { erro ->
        val i = posicao++
        item(key = "erro_inline") {
            EntradaDoItem(i, animarEntrada) {
                AlertaInlineCard(
                    tipo = TipoAlertaInline.BLOQUEANTE,
                    mensagem = erro,
                    onDismiss = { onAction(HomeAction.LimparErro) }
                )
            }
        }
    }

    // Aviso agregado de dias úteis sem registro
    val qtdSemRegistro = uiState.diasSemRegistro.size
    if (qtdSemRegistro > 0 && !uiState.isFuturo) {
        val i = posicao++
        item(key = "aviso_dias_sem_registro") {
            EntradaDoItem(i, animarEntrada) {
                AvisoDiasSemRegistro(qtdSemRegistro, onNavigateToPendencias)
            }
        }
    }

    // Inconsistências (do dia e de outros dias)
    if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
        val baseInconsistencias = posicao
        posicao += inconsistencias.size
        items(
            items = inconsistencias,
            key = { "${it.first}_${it.second.inconsistencia.name}" }
        ) { (data, detectada) ->
            EntradaDoItem(baseInconsistencias + inconsistencias.indexOf(data to detectada), animarEntrada) {
                val isOutroDia = data != uiState.dataSelecionada
                val titulo = if (isOutroDia) {
                    "${detectada.inconsistencia.descricao} (${data.format(DateFormatters.DATA)})"
                } else {
                    detectada.inconsistencia.descricao
                }

                val tipo = when {
                    detectada.isBloqueante -> TipoAlertaInline.BLOQUEANTE
                    detectada.isPendente -> TipoAlertaInline.PENDENTE
                    else -> TipoAlertaInline.INFO
                }

                AlertaInlineCard(
                    tipo = tipo,
                    titulo = titulo,
                    mensagem = detectada.detalhes ?: "",
                    modifier = Modifier.searchTargetHighlight(
                        highlightedItemKey == "${data}_${detectada.inconsistencia.name}",
                        acentoSecundario()
                    ),
                    onClick = if (isOutroDia) {
                        /*
                         * Inconsistência exibida em dia posterior:
                         * primeiro leva o usuário para o dia real da
                         * inconsistência. Ao clicar nela no próprio dia,
                         * o fluxo de correção/justificativa é aberto.
                         */
                        { onAction(HomeAction.SelecionarData(data)) }
                    } else {
                        /*
                         * Inconsistência do próprio dia selecionado:
                         * reutiliza a tela de Pendências, que já possui
                         * visualização e justificativa/correção.
                         */
                        { onNavigateToPendencias() }
                    }
                )
            }
        }
    }

    if (uiState.ajustesSaldoDoDia.isNotEmpty()) {
        val i = posicao++
        item(key = "eventos_saldo_dia") {
            EntradaDoItem(i, animarEntrada) {
                EventosSaldoDiaCard(
                    eventos = uiState.ajustesSaldoDoDia,
                    onEditarConfirm = { evento, horas, minutos ->
                        onAction(HomeAction.EditarAjusteSaldo(evento, horas, minutos))
                    },
                    onExcluirConfirm = { evento ->
                        onAction(HomeAction.ExcluirAjusteSaldo(evento))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .searchTargetHighlight(
                            highlightedItemKey == "eventos_saldo_dia",
                            acentoSecundario()
                        )
                )
            }
        }
    }

    if (
        uiState.pontosHoje.isEmpty() &&
        uiState.ajustesSaldoDoDia.isEmpty() &&
        uiState.ausenciasDoDia.isEmpty() &&
        uiState.feriadosDoDia.isEmpty() &&
        !uiState.isLoading
    ) {
        val i = posicao++
        item(key = "empty") {
            EntradaDoItem(i, animarEntrada) {
                ThemedOutlinedSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ThemedIconTile(
                            icon = Icons.Default.History,
                            tint = acentoSecundario().copy(alpha = 0.72f),
                            size = 72.dp,
                            iconSize = 34.dp
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Nenhum registro para esta data",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Orientação no dia de hoje: diz qual é a próxima ação em vez de só constatar o vazio.
                        // Em datas passadas/futuras (ou sem permissão de registrar) só vale a constatação.
                        if (uiState.isHoje && uiState.podeRegistrarPonto) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Toque em Registrar para começar o dia",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    val baseIntervalos = posicao
    posicao += uiState.intervalos.size
    items(
        items = uiState.intervalos,
        key = { intervalo -> "intervalo-${intervalo.entrada.id}" }
    ) { intervalo ->
        EntradaDoItem(baseIntervalos + uiState.intervalos.indexOf(intervalo), animarEntrada) {
            val isPrimeiroIntervalo = intervalo == uiState.intervalos.firstOrNull()
            val isUltimoIntervalo = intervalo == uiState.intervalos.lastOrNull()
            val existePrevisaoDepois =
                uiState.previsaoPontos?.proximosShifts?.isNotEmpty() == true
            val numeroTurno = uiState.intervalos.indexOf(intervalo) + 1

            IntervaloCard(
                intervalo = intervalo,
                modifier = Modifier.searchTargetHighlight(
                    highlightedItemKey == "intervalo-${intervalo.entrada.id}",
                    acentoSecundario()
                ),
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                mostrarContadorTempoReal = uiState.isHoje,
                mostrarNsr = uiState.nsrHabilitado,
                horaPrevisaoSaida = if (intervalo == ultimoIntervaloAberto) {
                    uiState.previsaoPontos?.saidaShiftAtual
                } else null,
                dataHoraInicioIntervalo = if (
                    isUltimoIntervalo &&
                    uiState.deveExibirCardIntervaloAberto
                ) {
                    uiState.dataHoraInicioIntervaloParaCard
                } else null,
                isPrimeiroDaTimeline = isPrimeiroIntervalo,
                isUltimoDaTimeline = isUltimoIntervalo && !existePrevisaoDepois,
                estilo = EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurno),
                numeroTurno = numeroTurno,
                onEditar = { ponto -> onAction(HomeAction.AbrirEdicaoModal(ponto)) },
                onExcluir = { ponto -> onAction(HomeAction.AbrirExclusaoModal(ponto)) },
                onVerFoto = { ponto -> onAction(HomeAction.AbrirFotoModal(ponto)) },
                onVerLocalizacao = { ponto ->
                    onAction(HomeAction.AbrirLocalizacaoModal(ponto))
                }
            )
        }
    }

    uiState.previsaoPontos?.proximosShifts?.let { shifts ->
        val basePrevisoes = posicao
        posicao += shifts.size
        items(
            items = shifts,
            key = { shift -> "previsao-${shift.horaEntrada}" }
        ) { shift ->
            EntradaDoItem(basePrevisoes + shifts.indexOf(shift), animarEntrada) {
                val numeroTurnoPrevisto = uiState.intervalos.size + shifts.indexOf(shift) + 1

                PrevisaoIntervaloCard(
                    previsaoShift = shift,
                    modifier = Modifier.fillMaxWidth(),
                    // Fio da linha do tempo: sobe se há turno real antes e termina na última previsão.
                    isPrimeiroDaTimeline = uiState.intervalos.isEmpty() && shifts.indexOf(shift) == 0,
                    isUltimoDaTimeline = shift == shifts.last(),
                    estilo = EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurno),
                    numeroTurno = numeroTurnoPrevisto
                )
            }
        }
    }
}
}

/**
 * Entrada escalonada de um item da lista do dia (só os primeiros animam). O Box só envolve:
 * não muda o layout do item. Com [animar] falso o item aparece direto.
 */
@Composable
private fun EntradaDoItem(indice: Int, animar: Boolean, conteudo: @Composable () -> Unit) {
    Box(modifier = if (animar) Modifier.entradaEscalonada(indice) else Modifier) {
        conteudo()
    }
}
