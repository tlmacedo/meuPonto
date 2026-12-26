// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardBlocos.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.corConcluido
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Estilo "Blocos" (PR 6 do redesenho da Home): um cartão por turno, com o número e a duração no
 * cabeçalho e Entrada e Saída lado a lado (empilhadas com fonte grande). Entre os turnos, uma linha
 * fina de intervalo; com intervalo aberto, o contador dele fecha a lista.
 *
 * Cada batida tem o seu ⋮ e os mesmos indicadores da linha do tempo (comprovante, localização,
 * observação, editado e ✦ de OCR), todos vindos das peças compartilhadas de [LinhaDoTempo].
 */
@Composable
internal fun IntervaloCardBloco(
    intervalo: IntervaloPonto,
    numeroTurno: Int,
    modifier: Modifier = Modifier,
    mostrarContadorTempoReal: Boolean,
    mostrarNsr: Boolean,
    horaPrevisaoSaida: LocalTime?,
    dataHoraInicioIntervalo: LocalDateTime?,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit
) {
    val recursos = LocalContext.current.resources
    val desligado = rememberAnimacoesDesligadas()
    val textoIntervalo = textoDoIntervalo(recursos, intervalo)

    Column(
        // Saída registrada / intervalo aberto mudam a altura do turno: cresce com spring padrão.
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(MotionSpecs.respeitando(desligado, MotionSpecs.padrao(IntSize.VisibilityThreshold))),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        textoIntervalo?.let { LinhaDeIntervaloDoBloco(it, intervalo.tipoPausa ?: TipoPausa.ALMOCO) }

        CartaoDoTurno(
            numeroTurno = numeroTurno,
            emAndamento = intervalo.aberto && mostrarContadorTempoReal,
            duracao = { DuracaoDoTurno(intervalo, mostrarContadorTempoReal) }
        ) { empilhar ->
            val entrada: @Composable (Modifier) -> Unit = { m ->
                ParDoBloco(
                    ponto = intervalo.entrada,
                    tipo = TipoRegistroTimeline.Entrada,
                    horaReal = intervalo.formatarHoraEntradaReal(),
                    horaConsiderada = if (intervalo.toleranciaAplicada && intervalo.temHoraEntradaConsideradaDiferenteDaReal) {
                        intervalo.formatarHoraEntradaConsiderada()
                    } else {
                        null
                    },
                    nsr = if (mostrarNsr) intervalo.entrada.nsr else null,
                    onEditar = onEditar,
                    onExcluir = onExcluir,
                    onVerFoto = onVerFoto,
                    onVerLocalizacao = onVerLocalizacao,
                    modifier = m
                )
            }
            val saida: @Composable (Modifier) -> Unit = { m ->
                val saidaPonto = intervalo.saida
                if (saidaPonto != null) {
                    ParDoBloco(
                        ponto = saidaPonto,
                        tipo = TipoRegistroTimeline.Saida,
                        // Saída depois da meia-noite mostra "00:33 +1" (regra do domínio).
                        horaReal = intervalo.formatarHoraSaidaComDia() ?: "--:--",
                        horaConsiderada = null,
                        nsr = if (mostrarNsr) saidaPonto.nsr else null,
                        onEditar = onEditar,
                        onExcluir = onExcluir,
                        onVerFoto = onVerFoto,
                        onVerLocalizacao = onVerLocalizacao,
                        modifier = m
                    )
                } else {
                    ParPrevistoDoBloco(
                        titulo = stringResource(R.string.comp_saida_prevista),
                        hora = horaPrevisaoSaida?.format(DateFormatters.HORA),
                        modifier = m
                    )
                }
            }
            ParesDoBloco(empilhar, entrada, saida)
        }

        dataHoraInicioIntervalo?.let { LinhaDeIntervaloAbertoDoBloco(it) }
    }
}

/** Cartão do turno: borda verde-água enquanto o turno está em andamento. [conteudo] recebe se deve empilhar. */
@Composable
internal fun CartaoDoTurno(
    numeroTurno: Int,
    emAndamento: Boolean,
    duracao: @Composable () -> Unit,
    conteudo: @Composable (empilhar: Boolean) -> Unit
) {
    // Fonte grande em telefone: as duas batidas não cabem lado a lado (C-53), então empilham.
    val adaptive = LocalAdaptiveInfo.current
    val empilhar = adaptive.isLargeFont && adaptive.isCompactWidth
    val borda = if (emAndamento) corConcluido().copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borda),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.comp_turno, numeroTurno),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false
                )
                Spacer(modifier = Modifier.weight(1f))
                duracao()
            }
            conteudo(empilhar)
        }
    }
}

/** Entrada e Saída lado a lado, com uma seta entre elas; empilhadas (sem seta) com fonte grande. */
@Composable
internal fun ParesDoBloco(
    empilhar: Boolean,
    entrada: @Composable (Modifier) -> Unit,
    saida: @Composable (Modifier) -> Unit
) {
    if (empilhar) {
        Column(modifier = Modifier.fillMaxWidth()) {
            entrada(Modifier.fillMaxWidth())
            saida(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            entrada(Modifier.weight(1f))
            Icon(
                imageVector = IconesApp.Avancar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(top = 26.dp)
                    .size(18.dp)
            )
            saida(Modifier.weight(1f))
        }
    }
}

/** Duração no cabeçalho: "04h 03min" (fechado) ou o cronômetro em verde-água (aberto e de hoje). */
@Composable
private fun DuracaoDoTurno(intervalo: IntervaloPonto, contarAoVivo: Boolean) {
    if (intervalo.aberto && contarAoVivo) {
        val agora = agoraSegundoASegundo()
        Text(
            // Só o cronômetro: a borda e a cor verde-água já dizem "em andamento" e o texto longo quebrava a 360dp.
            text = formatarDuracaoTimelineHHMMSS(Duration.between(intervalo.entrada.dataHoraEfetiva, agora)),
            style = MaterialTheme.typography.labelLarge.tabular(),
            fontWeight = FontWeight.Bold,
            color = corConcluido(),
            softWrap = false,
            textAlign = TextAlign.End
        )
    } else {
        Text(
            text = intervalo.formatarDuracaoCompacta(),
            style = MaterialTheme.typography.labelLarge.tabular(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
}

/** Uma batida do bloco: tipo, horário (✦ se veio do OCR), NSR, indicadores e o ⋮ da própria batida. */
@Composable
private fun ParDoBloco(
    ponto: Ponto,
    tipo: TipoRegistroTimeline,
    horaReal: String,
    horaConsiderada: String?,
    nsr: String?,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by remember { mutableStateOf(false) }
    var observacaoAberta by remember { mutableStateOf(false) }

    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp)
        ) {
            Text(
                text = stringResource(tipo.label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tipo.color
            )
            HoraRegistroLinha(
                horaReal = horaReal,
                horaConsiderada = horaConsiderada,
                ocr = ponto.horaAutoFilled,
                corDestaque = tipo.color
            )
            if (!nsr.isNullOrBlank()) {
                NsrLinha(nsr = nsr, ocr = ponto.nsrAutoFilled)
            }
            IndicadoresDaBatida(
                ponto = ponto,
                onVerFoto = { onVerFoto(ponto) },
                onVerLocalizacao = { onVerLocalizacao(ponto) },
                onVerObservacao = { observacaoAberta = true }
            )
        }

        Box {
            IconButton(onClick = { menuAberto = true }) {
                Icon(
                    imageVector = IconesApp.MaisAcoes,
                    contentDescription = stringResource(R.string.comp_opcoes_do_ponto),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MenuDaBatida(
                aberto = menuAberto,
                ponto = ponto,
                onFechar = { menuAberto = false },
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao,
                onVerObservacao = { observacaoAberta = true }
            )
        }
    }

    if (observacaoAberta) {
        DialogoObservacao(texto = ponto.observacao.orEmpty(), onFechar = { observacaoAberta = false })
    }
}

/** Batida ainda prevista: texto apagado, sem menu nem indicadores. */
@Composable
internal fun ParPrevistoDoBloco(titulo: String, hora: String?, modifier: Modifier = Modifier) {
    val apagado = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Column(modifier = modifier.padding(top = 4.dp, bottom = 12.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = apagado
        )
        Text(
            text = hora ?: "--:--",
            style = MaterialTheme.typography.headlineSmall.tabular(),
            fontWeight = FontWeight.Black,
            color = apagado
        )
    }
}

/** Linha fina de intervalo entre dois turnos: "Almoço · 01h 12min → 01h 00min · tolerância". */
@Composable
private fun LinhaDeIntervaloDoBloco(texto: TextoIntervalo, tipo: TipoPausa) {
    val recursos = LocalContext.current.resources
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(imageVector = iconeDaPausa(tipo), contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Text(
            text = textoAnotadoDoIntervalo(recursos, texto),
            style = MaterialTheme.typography.labelLarge,
            color = cor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/** Intervalo em curso (saiu e ainda não voltou): contador com segundos, no relógio do resumo. */
@Composable
private fun LinhaDeIntervaloAbertoDoBloco(inicio: LocalDateTime) {
    val recursos = LocalContext.current.resources
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    val agora = agoraSegundoASegundo()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(imageVector = IconesApp.HorasExtras, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Text(
            text = textoIntervaloEmAndamento(recursos, Duration.between(inicio, agora)),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = cor
        )
    }
}
