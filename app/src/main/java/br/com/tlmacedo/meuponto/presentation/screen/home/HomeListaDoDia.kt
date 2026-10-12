// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeListaDoDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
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
    resumoBotaoFixos: Boolean,
    listState: LazyListState,
    highlightedItemKey: String?,
    inconsistencias: List<Pair<LocalDate, InconsistenciaDetectada>>,
    ultimoIntervaloAberto: IntervaloPonto?,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase?,
    ausenciaRepository: AusenciaRepository?,
    onNavigateToPendencias: () -> Unit,
) {
LazyColumn(
    state = listState,
    modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    contentPadding = PaddingValues(
        start = adaptive.screenHorizontalPadding,
        // Sem espaço extra aqui: o gap até o card de resumo já vem do bottom do
        // card de data (HomeDateCardSpacing), não some com este top.
        top = 0.dp,
        end = adaptive.screenHorizontalPadding,
        bottom = 96.dp
    ),
    verticalArrangement = Arrangement.spacedBy(HomeCardSpacing)
) {
    if (!resumoBotaoFixos) {
        item(key = "home_resumo_botao_rolavel") {
            HomeResumoEAcaoRolavel(
                uiState = uiState,
                onAction = onAction,
                adaptive = adaptive
            )
        }
    }

    uiState.feriasCountdown?.let { countdown ->
        item(key = "ferias_countdown") {
            FeriasCountdownHomeCard(
                countdown = countdown,
                onClick = {
                    onAction(HomeAction.EditarAusencia(countdown.ausencia))
                },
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

    if (uiState.feriadosDoDia.isNotEmpty()) {
        item(key = "feriados") {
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
                    MaterialTheme.colorScheme.primary
                )
            )
        }
    }

    items(
        items = uiState.ausenciasDoDia,
        key = { ausencia -> "ausencia-${ausencia.id}" }
    ) { ausencia ->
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
                    MaterialTheme.colorScheme.primary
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
            }
        )
    }

    // Alerta de erro inline (dismissável — vem de MostrarErro)
    uiState.erro?.let { erro ->
        item(key = "erro_inline") {
            AlertaInlineCard(
                tipo = TipoAlertaInline.BLOQUEANTE,
                mensagem = erro,
                onDismiss = { onAction(HomeAction.LimparErro) }
            )
        }
    }

    // Inconsistências (do dia e de outros dias)
    if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
        items(
            items = inconsistencias,
            key = { "${it.first}_${it.second.inconsistencia.name}" }
        ) { (data, detectada) ->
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
                    MaterialTheme.colorScheme.primary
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

    if (uiState.ajustesSaldoDoDia.isNotEmpty()) {
        item(key = "eventos_saldo_dia") {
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
                        MaterialTheme.colorScheme.primary
                    )
            )
        }
    }

    if (
        uiState.pontosHoje.isEmpty() &&
        uiState.ajustesSaldoDoDia.isEmpty() &&
        uiState.ausenciasDoDia.isEmpty() &&
        uiState.feriadosDoDia.isEmpty() &&
        !uiState.isLoading
    ) {
        item(key = "empty") {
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
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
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
                }
            }
        }
    }

    items(
        items = uiState.intervalos,
        key = { intervalo -> "intervalo-${intervalo.entrada.id}" }
    ) { intervalo ->
        val isPrimeiroIntervalo = intervalo == uiState.intervalos.firstOrNull()
        val isUltimoIntervalo = intervalo == uiState.intervalos.lastOrNull()
        val existePrevisaoDepois =
            uiState.previsaoPontos?.proximosShifts?.isNotEmpty() == true
        val numeroTurno = uiState.intervalos.indexOf(intervalo) + 1

        IntervaloCard(
            intervalo = intervalo,
            modifier = Modifier.searchTargetHighlight(
                highlightedItemKey == "intervalo-${intervalo.entrada.id}",
                MaterialTheme.colorScheme.primary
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

    uiState.previsaoPontos?.proximosShifts?.let { shifts ->
        items(
            items = shifts,
            key = { shift -> "previsao-${shift.horaEntrada}" }
        ) { shift ->
            val numeroTurnoPrevisto = uiState.intervalos.size + shifts.indexOf(shift) + 1

            PrevisaoIntervaloCard(
                previsaoShift = shift,
                modifier = Modifier.fillMaxWidth(),
                estilo = EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurno),
                numeroTurno = numeroTurnoPrevisto
            )
        }
    }
}
}
