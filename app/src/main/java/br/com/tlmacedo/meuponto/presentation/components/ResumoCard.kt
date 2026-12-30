// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.LocalDateTime
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Resumo do dia da Home em três tamanhos (spec do redesenho, 2026-12-13). Os valores chegam
 * calculados; o que aparece no número grande é decidido por [destaqueResumo].
 */
@Composable
fun ResumoCard(
    resumoDia: ResumoDia,
    bancoHoras: BancoHoras,
    modifier: Modifier = Modifier,
    horasTrabalhadasCalculadasMinutos: Int? = null,
    tempoAbonadoMinutos: Int = 0,
    saldoDiaCalculadoMinutos: Int? = null,
    bancoHorasCalculadoMinutos: Int? = null,
    isResumoDiaCalculando: Boolean = false,
    isBancoHorasCalculando: Boolean = false,
    classificacaoDia: String? = null,
    estilo: EstiloResumoDia = EstiloResumoDia.EXPANDIDO,
    onToggleExpandido: () -> Unit = {},
    isResumoBotaoRegistroFixo: Boolean = false,
    onToggleResumoBotaoRegistroFixo: () -> Unit = {},
    exibirAlfineteFixar: Boolean = true,
    onCompartilhar: (() -> Unit)? = null,
    // Horas retidas do dia (excedente acima do teto, aguardando conciliação); 0 não exibe nada.
    retidoMinutos: Int = 0,
    temPontos: Boolean = false,
    isHoje: Boolean = false,
    // Início do turno ou do intervalo em andamento; nulo quando o contador não se aplica.
    turnoDesde: LocalDateTime? = null,
    intervaloDesde: LocalDateTime? = null,
    // Minutos dos turnos já fechados do dia, somados ao contador do turno em andamento (C-78).
    turnosFechadosMinutos: Int = 0,
    // Lido só onde o número é desenhado, para o segundo a segundo não recompor a tela toda.
    agora: () -> LocalDateTime = { LocalDateTime.now() },
) {
    val minutosTrabalhados =
        horasTrabalhadasCalculadasMinutos ?: resumoDia.horasTrabalhadasComAndamentoMinutos
    val saldoDiaMinutos = saldoDiaCalculadoMinutos ?: resumoDia.saldoDiaComAndamentoMinutos
    val bancoTotalMinutos = bancoHorasCalculadoMinutos
        ?: (bancoHoras.saldoTotalMinutos + saldoDiaMinutos - resumoDia.saldoDiaMinutos)
    val temAbono = tempoAbonadoMinutos > 0
    val minutosComputados = minutosTrabalhados + tempoAbonadoMinutos.coerceAtLeast(0)
    val jornadaMinutos = resumoDia.cargaHorariaEfetivaMinutos

    val entrada = EntradaDestaque(
        turnoDesde = turnoDesde,
        intervaloDesde = intervaloDesde,
        ausencia = if (resumoDia.isNormal) null else resumoDia.tipoAusencia?.let { stringResource(it.rotuloRes()) },
        classificacao = classificacaoDia,
        temPontos = temPontos,
        isHoje = isHoje,
        minutosComputados = minutosComputados,
        jornadaMinutos = jornadaMinutos,
        saldoMinutos = saldoDiaMinutos,
        temAbono = temAbono,
        calculando = isResumoDiaCalculando,
        turnosFechadosMinutos = turnosFechadosMinutos,
    )

    val expandido = estilo == EstiloResumoDia.EXPANDIDO
    val minimizado = estilo == EstiloResumoDia.MINIMIZADO
    val desligado = rememberAnimacoesDesligadas()
    val acoes = AcoesResumo(
        estilo, isResumoBotaoRegistroFixo, exibirAlfineteFixar,
        onToggleResumoBotaoRegistroFixo, onCompartilhar, onToggleExpandido
    )

    val saldo = ValorResumo(
        if (expandido) stringResource(R.string.comp_saldo_do_dia) else stringResource(R.string.comp_saldo),
        if (isResumoDiaCalculando) VALOR_CALCULANDO else formatarSaldo(saldoDiaMinutos),
        corDoSaldo(saldoDiaMinutos)
    )
    val banco = ValorResumo(
        stringResource(R.string.comp_banco),
        if (isBancoHorasCalculando) VALOR_CALCULANDO else formatarSaldo(bancoTotalMinutos),
        corDoSaldo(bancoTotalMinutos)
    )
    // A coluna mostra o que foi trabalhado de fato. Sem jornada (ou em ausência) ela só entra quando o
    // número grande não é o total do dia (contador do intervalo ou "—"), para não sumir com a informação.
    val contando = turnoDesde != null || intervaloDesde != null
    val jornadaNormal = resumoDia.isNormal && jornadaMinutos > 0
    val trabalhado = when {
        !jornadaNormal && (minutosTrabalhados <= 0 || turnoDesde != null ||
            (resumoDia.isNormal && intervaloDesde == null && !temAbono)) -> null
        else -> ValorResumo(
            // Espaço rígido: se quebrar, a jornada desce junto com o "de".
            if (jornadaNormal) stringResource(
                R.string.comp_trabalhado_de, jornadaCurta(jornadaMinutos).replace(' ', '\u00A0')
            ) else stringResource(R.string.comp_trabalhado),
            if (isResumoDiaCalculando) VALOR_CALCULANDO else formatarMinutos(minutosTrabalhados),
            MaterialTheme.colorScheme.onSurface
        )
    }

    ThemedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = MotionSpecs.respeitando(
                        desligado,
                        MotionSpecs.padrao(IntSize.VisibilityThreshold)
                    )
                )
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (minimizado) 4.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (minimizado) 4.dp else 10.dp)
        ) {
            if (minimizado) {
                ResumoCabecalho(rotulo = null, acoes = acoes)
            } else {
                val destaque = destaqueResumo(LocalContext.current.resources, entrada, agora())
                Column {
                    // No resumido o texto ao lado sobe para o rótulo, e o número fica sozinho.
                    ResumoCabecalho(
                        rotulo = if (expandido) destaque.rotulo
                        else listOfNotNull(destaque.rotulo, destaque.complemento).joinToString(" · "),
                        acoes = acoes
                    )
                    NumeroGrandeResumo(
                        valor = destaque.valor,
                        complemento = destaque.complemento.takeIf { expandido },
                        cor = if (resumoDia.temProblemas) MaterialTheme.appColors.warning
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (jornadaMinutos > 0 && !isResumoDiaCalculando) {
                ResumoProgressBar(
                    minutosComputados = minutosComputados,
                    jornadaMinutos = jornadaMinutos,
                    corProgresso = corDoDia(resumoDia),
                    mostrarEscala = minimizado
                )
            }

            if (expandido) {
                ValoresExpandidos(listOfNotNull(trabalhado, saldo, banco))
                if (temAbono) {
                    // Com o contador no alto, o total computado não aparece em outro lugar.
                    val total = if (contando) stringResource(R.string.comp_total_computado, formatarMinutos(minutosComputados)) else ""
                    Text(
                        text = stringResource(R.string.comp_abono_de, formatarMinutos(tempoAbonadoMinutos), total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!minimizado) {
                ValoresEmLinha(listOf(saldo, banco))
            }

            if (!minimizado && !isResumoDiaCalculando) {
                LinhaRetidoAguardandoConciliacao(retidoMinutos)
            }
        }
    }
}

/** "08h" para hora cheia; "08h 12min" nos demais casos. */
private fun jornadaCurta(minutos: Int): String =
    if (minutos % 60 == 0) "${(minutos / 60).toString().padStart(2, '0')}h" else formatarMinutos(minutos)
