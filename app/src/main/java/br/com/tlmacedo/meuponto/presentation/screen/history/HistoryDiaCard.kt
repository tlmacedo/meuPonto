// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.LinhaRetidoAguardandoConciliacao
import br.com.tlmacedo.meuponto.presentation.components.corDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.corDePendencia
import br.com.tlmacedo.meuponto.presentation.components.corTextoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.formatarBancoMinutos
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import java.time.format.TextStyle
import java.util.Locale

/** Largura da faixa fina lateral dos dias com categoria ou pendência. */
private val LARGURA_FAIXA_DO_DIA = 3.dp

/** Minutos no formato curto da lista ("8h00"); o sinal do saldo vem de [formatarBancoMinutos]. */
private fun horaCurta(minutos: Int): String = "${minutos / 60}h${(minutos % 60).toString().padStart(2, '0')}"

/**
 * Cartão do dia na Lista: cartão neutro com borda (o mesmo da Home e das Configurações). À esquerda o dia grande e o
 * dia da semana; ao centro turnos e meta (ou o rótulo do dia) e as etiquetas de categoria/aviso, que quebram de
 * linha; à direita o trabalhado, o saldo colorido e a seta. Falta, feriado, férias e pendência ganham só uma faixa
 * fina lateral na cor do tipo (sem preencher o cartão).
 */
@Composable
internal fun DiaCard(
    infoDia: InfoDiaHistorico,
    onAbrirDia: () -> Unit,
    modifier: Modifier = Modifier,
    marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    val categoria = categoriaDoDia(infoDia)
    val pendencia = pendenciaHistorico(infoDia)
    val temPendencia = infoDia.temMarcaDePendencia()
    val corPendencia = when (pendencia?.status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.INFO -> MaterialTheme.appColors.info
        else -> corDePendencia()
    }
    // A faixa fina é a única marca de cor do cartão: categoria vence a pendência.
    val corFaixa: Color? = when {
        categoria != null -> corDaCategoria(categoria)
        temPendencia -> corPendencia
        else -> null
    }
    val adaptive = LocalAdaptiveInfo.current
    val corApoio = MaterialTheme.colorScheme.onSurfaceVariant
    val recursos = LocalContext.current.resources
    val fraseDoLeitor = descreverDiaDaLista(recursos, infoDia, categoria, marcaPeriodo)
    val temPontos = infoDia.pontos.isNotEmpty()

    CartaoNeutro(
        onClick = onAbrirDia,
        modifier = modifier.then(
            // A frase da categoria/período complementa a leitura dos filhos (o cartão já é um botão).
            if (fraseDoLeitor.isEmpty()) Modifier else Modifier.semantics { stateDescription = fraseDoLeitor }
        )
    ) {
        Row(modifier = Modifier.weight(1f).height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            if (corFaixa != null) {
                Box(Modifier.width(LARGURA_FAIXA_DO_DIA).fillMaxHeight().background(corFaixa))
            }
            // Dia grande com o dia da semana abreviado em caixa alta embaixo.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp).widthIn(min = 40.dp)
            ) {
                Text(
                    text = resumo.data.dayOfMonth.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = resumo.data.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR"))
                        .trimEnd('.').uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = corApoio,
                    maxLines = 1,
                    softWrap = false
                )
            }
            // Centro: turnos e meta, etiquetas e (fonte grande) os valores do dia logo abaixo.
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f).padding(vertical = 10.dp)
            ) {
                Column {
                    if (temPontos) {
                        Text(
                            text = if (infoDia.temDeclaracaoAbonada) {
                                infoDia.labelComAusenciaParcial(recursos)
                            } else {
                                pluralStringResource(
                                    R.plurals.historico_turnos, formaPlural(infoDia.intervalos.size), infoDia.intervalos.size
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (resumo.jornadaPrevistaMinutos > 0) {
                            Text(
                                text = stringResource(R.string.historico_meta_do_dia, horaCurta(resumo.jornadaPrevistaMinutos)),
                                style = MaterialTheme.typography.bodySmall,
                                color = corApoio
                            )
                        }
                    } else {
                        textoHistoricoSemRegistro(recursos, infoDia).takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (adaptive.isLargeFont) ValoresDoDia(infoDia, Alignment.Start)
                LinhaDeEtiquetas {
                    if (categoria != null) {
                        EtiquetaDoDia(
                            texto = textoDaCategoriaNaLista(recursos, infoDia, categoria),
                            cor = corTextoDaCategoria(categoria),
                            icone = if (categoria == CategoriaDia.FERIADO) IconesApp.Feriado else null,
                            // A frase do leitor já diz a categoria; a etiqueta é só visual.
                            modifier = Modifier.semantics { invisibleToUser() }
                        )
                    }
                    // Descrição curta: a pendência vira etiqueta de aviso; o resto (declaração abonada) fica neutro.
                    infoDia.descricaoCurta(recursos)
                        ?.takeUnless { descricaoCurtaRepetePorCategoria(infoDia, categoria) }
                        ?.takeUnless { infoDia.isFolgaSemanal && !temPontos }
                        ?.let { texto ->
                            val ehFaltaInjustificada = infoDia.ausenciaPrincipal?.tipo == TipoAusencia.Falta.Injustificada
                            when {
                                ehFaltaInjustificada -> EtiquetaDoDia(texto, MaterialTheme.colorScheme.error, icone = IconesApp.Erro)
                                temPendencia -> EtiquetaDoDia(texto, corPendencia, icone = iconeDaPendencia(pendencia?.status))
                                else -> EtiquetaDoDia(texto, corApoio)
                            }
                        }
                }
                // Horas retidas (acima do teto diário) aguardando conciliação; some quando 0.
                LinhaRetidoAguardandoConciliacao(retidoMinutos = resumoCompleto.retidoMinutos)
            }
            if (!adaptive.isLargeFont) {
                ValoresDoDia(infoDia, Alignment.End, Modifier.padding(start = 8.dp))
            }
            // O toque abre o painel do dia (não expande o cartão): seta para o lado.
            Icon(
                IconesApp.Avancar,
                contentDescription = stringResource(R.string.historico_abrir_detalhes_do_dia),
                tint = corApoio,
                modifier = Modifier.padding(horizontal = 8.dp).size(20.dp)
            )
        }
    }
}

/**
 * Trabalhado e saldo do dia (verde positivo, vermelho negativo). Sem ponto o trabalhado vira "—"; dia futuro e dia
 * sem saldo não mostram o segundo número. Com declaração/abono o total é o computado para a jornada.
 */
@Composable
private fun ValoresDoDia(infoDia: InfoDiaHistorico, alinhamento: Alignment.Horizontal, modifier: Modifier = Modifier) {
    val resumoCompleto = infoDia.resumoCompleto
    if (infoDia.pontos.isEmpty()) {
        if (!resumoCompleto.isFuturo) {
            Text(
                text = "—",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier
            )
        }
        return
    }
    val trabalhado = if (infoDia.temDeclaracaoAbonada) {
        infoDia.totalComputadoHistoricoMinutos
    } else {
        resumoCompleto.horasTrabalhadasMinutos
    }
    Column(horizontalAlignment = alinhamento, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (infoDia.isAutoFilled) {
                Icon(
                    imageVector = IconesApp.Historico,
                    contentDescription = stringResource(R.string.historico_ponto_automatico),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = horaCurta(trabalhado),
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End
            )
        }
        if (infoDia.saldoDiaMinutos != 0) {
            Text(
                text = formatarBancoMinutos(infoDia.saldoDiaMinutos),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = saldoColor(infoDia.saldoDiaMinutos),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
