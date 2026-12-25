// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardTimeline.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.screen.home.rememberHoraAtualSegundoASegundo
import br.com.tlmacedo.meuponto.presentation.theme.corConcluido
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Estilo "Linha do tempo" (PR 5 do redesenho da Home): uma linha por batida e, entre elas, uma linha
 * fina com a duração do turno ou do intervalo. A ordem é: intervalo anterior (se houve), Entrada,
 * duração do turno, Saída (ou "Saída prevista" se o turno está aberto) e, se há intervalo aberto,
 * o contador dele.
 *
 * Os contadores usam o mesmo relógio de segundo cheio do resumo (C-70): os dois mostram o mesmo
 * segundo ao mesmo tempo.
 */
@Composable
internal fun IntervaloCardTimeline(
    intervalo: IntervaloPonto,
    modifier: Modifier = Modifier,
    mostrarContadorTempoReal: Boolean,
    mostrarNsr: Boolean,
    horaPrevisaoSaida: LocalTime?,
    dataHoraInicioIntervalo: LocalDateTime?,
    isPrimeiroDaTimeline: Boolean,
    isUltimoDaTimeline: Boolean,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit
) {
    val recursos = LocalContext.current.resources
    val textoIntervalo = textoDoIntervalo(recursos, intervalo)
    // A Saída (ou a previsão) tem batida depois dela se há intervalo aberto ou outro item na lista.
    val temAlgoDepois = dataHoraInicioIntervalo != null || !isUltimoDaTimeline

    Column(modifier = modifier.fillMaxWidth()) {
        textoIntervalo?.let { LigacaoDoIntervalo(it, intervalo.tipoPausa ?: TipoPausa.ALMOCO) }

        LinhaDaBatida(
            ponto = intervalo.entrada,
            tipo = TipoRegistroTimeline.Entrada,
            horaReal = intervalo.formatarHoraEntradaReal(),
            horaConsiderada = if (intervalo.toleranciaAplicada && intervalo.temHoraEntradaConsideradaDiferenteDaReal) {
                intervalo.formatarHoraEntradaConsiderada()
            } else {
                null
            },
            nsr = if (mostrarNsr) intervalo.entrada.nsr else null,
            temAnterior = textoIntervalo != null || !isPrimeiroDaTimeline,
            temProximo = true,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        )

        LigacaoDoTurno(intervalo = intervalo, contarAoVivo = mostrarContadorTempoReal)

        val saida = intervalo.saida
        if (saida != null) {
            LinhaDaBatida(
                ponto = saida,
                tipo = TipoRegistroTimeline.Saida,
                // Saída depois da meia-noite mostra "00:33 +1" (regra do domínio).
                horaReal = intervalo.formatarHoraSaidaComDia() ?: "--:--",
                horaConsiderada = null,
                nsr = if (mostrarNsr) saida.nsr else null,
                temAnterior = true,
                temProximo = temAlgoDepois,
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao
            )
        } else {
            LinhaDaBatidaPrevista(
                titulo = stringResource(R.string.comp_saida_prevista),
                hora = horaPrevisaoSaida?.format(DateFormatters.HORA),
                temAnterior = true,
                temProximo = temAlgoDepois
            )
        }

        // O fio segue até a previsão quando há turnos previstos depois (isUltimoDaTimeline já considera isso).
        dataHoraInicioIntervalo?.let { LigacaoDoIntervaloAberto(inicio = it, ultima = isUltimoDaTimeline) }
    }
}

/** "Almoço · 01h 12min → 01h 00min · tolerância": o valor real riscado só quando a tolerância o mudou. */
@Composable
private fun LigacaoDoIntervalo(texto: TextoIntervalo, tipo: TipoPausa) {
    val recursos = LocalContext.current.resources
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    LinhaDeLigacao {
        Icon(imageVector = iconeDaPausa(tipo), contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Text(
            text = textoAnotadoDoIntervalo(recursos, texto),
            style = MaterialTheme.typography.labelLarge,
            color = cor
        )
    }
}

/** Duração do turno: "04h 03min trabalhados" (fechado) ou o cronômetro "em andamento" (aberto e de hoje). */
@Composable
private fun LigacaoDoTurno(intervalo: IntervaloPonto, contarAoVivo: Boolean) {
    val recursos = LocalContext.current.resources
    val cor = corConcluido()
    LinhaDeLigacao {
        if (intervalo.aberto && contarAoVivo) {
            val agora = agoraSegundoASegundo()
            Text(
                text = textoTurnoEmAndamento(recursos, Duration.between(intervalo.entrada.dataHoraEfetiva, agora)),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cor
            )
        } else {
            Text(
                text = textoTurnoFechado(recursos, intervalo.formatarDuracaoCompacta()),
                style = MaterialTheme.typography.labelLarge,
                color = cor
            )
        }
    }
}

/** Intervalo em curso (saiu e ainda não voltou): contador com segundos. Fecha a lista do dia. */
@Composable
private fun LigacaoDoIntervaloAberto(inicio: LocalDateTime, ultima: Boolean) {
    val recursos = LocalContext.current.resources
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    val agora = agoraSegundoASegundo()
    LinhaDeLigacao(ultima = ultima) {
        Icon(imageVector = IconesApp.HorasExtras, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Text(
            text = textoIntervaloEmAndamento(recursos, Duration.between(inicio, agora)),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = cor
        )
    }
}

/** Agora, atualizado na virada de cada segundo (mesmo relógio do resumo). */
@Composable
internal fun agoraSegundoASegundo(): LocalDateTime {
    val hora by rememberHoraAtualSegundoASegundo()
    return LocalDateTime.of(LocalDate.now(), hora)
}

internal fun iconeDaPausa(tipo: TipoPausa): ImageVector = when (tipo) {
    TipoPausa.ALMOCO, TipoPausa.JANTAR -> IconesApp.Refeicao
    TipoPausa.CAFE, TipoPausa.LANCHE -> IconesApp.Cafe
    TipoPausa.SAIDA_RAPIDA, TipoPausa.SAIDA_COM_RETORNO -> IconesApp.Caminhada
}
