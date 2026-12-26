// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPainelDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Ação oferecida pelo painel inferior do dia. */
sealed interface AcaoDoDia {
    data class CorrigirPonto(val data: LocalDate) : AcaoDoDia
    data class EditarFeriado(val id: Long) : AcaoDoDia
    data class EditarAusencia(val id: Long) : AcaoDoDia
    data class Registrar(val data: LocalDate) : AcaoDoDia
}

/**
 * Botões do painel do dia, em ordem fixa: corrigir ponto (se há pontos), editar feriado (só se
 * ativo), uma edição por ausência e, com o dia sem pontos, registrar (por último, ação secundária:
 * trabalhar em feriado ou ausência é válido). [data] cobre o dia que não está
 * na janela carregada ([info] nulo); por padrão vem de [info].
 */
fun acoesDoDia(
    info: InfoDiaHistorico?,
    feriado: Feriado?,
    ausencias: List<Ausencia>,
    data: LocalDate? = info?.data
): List<AcaoDoDia> {
    val acoes = buildList {
        if (info != null && info.pontos.isNotEmpty()) add(AcaoDoDia.CorrigirPonto(info.data))
        if (feriado != null && feriado.ativo) add(AcaoDoDia.EditarFeriado(feriado.id))
        ausencias.forEach { add(AcaoDoDia.EditarAusencia(it.id)) }
        if ((info == null || info.pontos.isEmpty()) && data != null) add(AcaoDoDia.Registrar(data))
    }
    return acoes
}

@Composable
private fun AcaoDoDia.rotulo(): String = when (this) {
    is AcaoDoDia.CorrigirPonto -> stringResource(R.string.historico_corrigir_ponto)
    is AcaoDoDia.EditarFeriado -> stringResource(R.string.historico_editar_feriado)
    is AcaoDoDia.EditarAusencia -> stringResource(R.string.historico_editar_ausencia)
    is AcaoDoDia.Registrar -> stringResource(R.string.historico_registrar_ponto_neste_dia)
}

/**
 * Painel inferior do dia, em ordem de leitura: data, status, horas trabalhadas e saldo do dia em
 * destaque, pendências e detalhes (corpo reaproveitado de [DiaDetalhesCorpo], com o banco de horas),
 * e os botões de [acoes] - só o primeiro em destaque, os demais secundários.
 * [info] é nulo para dia sem dados na janela carregada; [data] identifica o dia nesse caso.
 */
@Composable
internal fun HistoryPainelDia(
    data: LocalDate,
    info: InfoDiaHistorico?,
    saldoAcumulado: Int?,
    acoes: List<AcaoDoDia>,
    onAcao: (AcaoDoDia) -> Unit,
    onDismiss: () -> Unit
) {
    val cores = MaterialTheme.colorScheme
    ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                // "Segunda, 05/10/2026": o "-feira" sai para o título caber em uma linha.
                data.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
                    .substringBefore("-feira").replaceFirstChar { it.uppercase() } + ", " + data.format(DateFormatters.DATA),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            val status = subtituloDoPainel(LocalContext.current.resources, info)
            // O subtítulo só some quando o aviso de inconsistências logo abaixo realmente aparece (mesma condição de
            // DiaDetalhesCorpo); falta ou saldo negativo sem aviso continuam com o subtítulo, senão a tela ficaria muda.
            val avisoVisivel = info != null &&
                (pendenciaHistorico(info) != null || inconsistenciasLegadoHistorico(info).isNotEmpty())
            if (!avisoVisivel) {
                Text(status, style = MaterialTheme.typography.bodyMedium, color = cores.onSurfaceVariant)
            }
            if (info != null) {
                Spacer(Modifier.height(16.dp))
                NumerosDoDia(info)
                Spacer(Modifier.height(12.dp))
                DiaDetalhesCorpo(info, saldoAcumulado, sempreSaldos = true, mostrarSaldoDoDia = false)
            }
            Spacer(Modifier.height(20.dp))
            // Um destaque por tela: a primeira ação (Corrigir ponto ou Registrar) é o botão cheio.
            acoes.forEachIndexed { indice, acao ->
                if (indice == 0) {
                    BotaoPrincipal(texto = acao.rotulo(), onClick = { onAcao(acao) }, modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedButton(onClick = { onAcao(acao) }, modifier = Modifier.fillMaxWidth()) {
                        Text(acao.rotulo(), textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Horas trabalhadas e saldo do dia lado a lado (empilhados com fonte grande). */
@Composable
private fun NumerosDoDia(info: InfoDiaHistorico) {
    // Dia futuro ainda não aconteceu: mostra a jornada prevista, não um saldo negativo de "falta".
    // Sem jornada a prever (feriado, ausência, folga), não mostra número algum: o subtítulo já explica.
    if (info.resumoCompleto.isFuturo && info.pontos.isEmpty()) {
        previstoDoPainel(info)?.let { previsto ->
            NumeroDoDia(stringResource(R.string.historico_previsto), previsto.minutosParaDuracaoCompacta(),
                MaterialTheme.colorScheme.onSurface, Modifier)
        }
        return
    }
    val numeros: @Composable (Modifier) -> Unit = { modificador ->
        NumeroDoDia(stringResource(R.string.historico_item_trabalhado), info.horasTrabalhadasMinutos.minutosParaDuracaoCompacta(),
            MaterialTheme.colorScheme.onSurface, modificador)
    }
    val saldo: @Composable (Modifier) -> Unit = { modificador ->
        NumeroDoDia(stringResource(R.string.historico_saldo_do_dia), info.saldoDiaMinutos.minutosParaSaldoFormatado(),
            saldoColor(info.saldoDiaMinutos), modificador)
    }
    // Dia passado útil sem registro não tem saldo a mostrar: só o "Trabalhado".
    val mostrarSaldo = mostrarSaldoDoPainel(info)
    if (LocalAdaptiveInfo.current.isLargeFont) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            numeros(Modifier)
            if (mostrarSaldo) saldo(Modifier)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            numeros(Modifier.weight(1f))
            if (mostrarSaldo) saldo(Modifier.weight(1f))
        }
    }
}

/** Falso para dia útil passado sem ponto e sem ausência: o saldo do dia seria um "+00h…" neutro, sem significado. */
internal fun mostrarSaldoDoPainel(info: InfoDiaHistorico): Boolean {
    return !info.resumoCompleto.isSemRegistroPassadoEmDiaUtil
}

@Composable
private fun NumeroDoDia(rotulo: String, valor: String, cor: Color, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            valor,
            style = MaterialTheme.typography.headlineMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = cor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Liga o painel ao estado: acha o dia aberto, calcula as ações e encaminha cada uma ao
 * destino já existente (Corrigir/Registrar levam ao dia na Home; feriado/ausência às telas de edição).
 */
@Composable
internal fun HistoryPainelDiaHost(
    uiState: HistoryUiState,
    onFechar: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit
) {
    val data = uiState.diaAberto ?: return
    val info = uiState.diasHistorico.firstOrNull { it.data == data }
    HistoryPainelDia(
        data = data,
        info = info,
        saldoAcumulado = uiState.saldoAcumuladoAte(data),
        acoes = acoesDoDia(info, info?.feriado, info?.ausencias.orEmpty(), data),
        onAcao = { acao ->
            onFechar()
            when (acao) {
                is AcaoDoDia.CorrigirPonto -> onNavigateToDay(acao.data)
                is AcaoDoDia.Registrar -> onNavigateToDay(acao.data)
                is AcaoDoDia.EditarFeriado -> onEditarFeriado(acao.id)
                is AcaoDoDia.EditarAusencia -> onEditarAusencia(acao.id)
            }
        },
        onDismiss = onFechar
    )
}

/**
 * Subtítulo do painel do dia. [InfoDiaHistorico.descricaoCurta] é nula num dia útil normal (sem
 * feriado, ausência, folga ou pendência), então o dia com pontos ganha a própria descrição; só o dia
 * sem nenhum ponto diz "Sem registros neste dia" (o futuro diz "Dia futuro").
 */
internal fun subtituloDoPainel(res: Resources, info: InfoDiaHistorico?): String {
    info?.descricaoCurta(res)?.let { return it }
    return when {
        info == null -> res.getString(R.string.historico_sem_registros_neste_dia)
        info.pontos.isNotEmpty() -> {
            val quantidade = info.intervalos.size.coerceAtLeast(1)
            val turnos = res.getQuantityString(R.plurals.historico_turnos, formaPlural(quantidade), quantidade)
            when {
                info.jornadaCompleta -> res.getString(R.string.historico_jornada_completa, turnos)
                // "Em andamento" só vale para hoje; dia passado incompleto sem inconsistência marcada
                // fica com o texto neutro, sem afirmar nada além do que foi registrado.
                info.resumoCompleto.isHoje -> res.getString(R.string.historico_em_andamento, turnos)
                else -> res.getQuantityString(
                    R.plurals.historico_turnos_registrados, formaPlural(quantidade), quantidade
                )
            }
        }
        info.resumoCompleto.isFuturo -> res.getString(R.string.historico_dia_futuro)
        else -> res.getString(R.string.historico_sem_registros_neste_dia)
    }
}

/** Jornada prevista do dia (minutos): a considerada no cálculo, ou a do horário do dia da semana. */
internal fun jornadaPrevistaDoDia(info: InfoDiaHistorico): Int =
    info.resumoCompleto.jornadaConsideradaMinutosCalculada
        ?: info.resumoCompleto.horarioDiaSemana?.cargaHorariaMinutos
        ?: info.resumoDia.jornadaPrevistaMinutos

/**
 * Jornada prevista a exibir no painel de um dia futuro sem pontos, ou nulo quando não há o que
 * prever: dia com feriado, ausência ou folga semanal, ou jornada de 0 minuto.
 */
internal fun previstoDoPainel(info: InfoDiaHistorico): Int? {
    if (!info.resumoCompleto.isFuturo || info.pontos.isNotEmpty()) return null
    if (info.temFeriado || info.temAusencia || info.isFolgaSemanal) return null
    return jornadaPrevistaDoDia(info).takeIf { it > 0 }
}
