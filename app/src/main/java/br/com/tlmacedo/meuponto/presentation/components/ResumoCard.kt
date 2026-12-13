// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelAmbar
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfim
import br.com.tlmacedo.meuponto.presentation.theme.PainelVerde
import br.com.tlmacedo.meuponto.presentation.theme.PainelVermelho
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun ResumoCard(
    resumoDia: ResumoDia,
    bancoHoras: BancoHoras,
    horaAtual: LocalTime = LocalTime.now(),
    versaoJornada: VersaoJornada? = null,
    dataHoraInicioContador: LocalDateTime? = null,
    mostrarContador: Boolean = false,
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
    // false quando o layout já fixa resumo e botão (Home em dois painéis): o alfinete some.
    exibirAlfineteFixar: Boolean = true,
    // Quando informado, mostra o ícone de compartilhar o dia no cabeçalho (CHM-20261110-DED31C20).
    onCompartilhar: (() -> Unit)? = null,
    // Horas retidas do dia (excedente acima do teto, aguardando conciliação); 0 não exibe nada.
    retidoMinutos: Int = 0,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current
    val isPainel = LocalVisualStyle.current == AppVisualStyle.PAINEL_AEROPORTO

    val minutosTrabalhados =
        horasTrabalhadasCalculadasMinutos ?: resumoDia.horasTrabalhadasComAndamentoMinutos
    val saldoDiaMinutos = saldoDiaCalculadoMinutos ?: resumoDia.saldoDiaComAndamentoMinutos
    val bancoTotalMinutos = bancoHorasCalculadoMinutos
        ?: (bancoHoras.saldoTotalMinutos + saldoDiaMinutos - resumoDia.saldoDiaMinutos)

    val temAbono = tempoAbonadoMinutos > 0
    val minutosComputados =
        if (temAbono) minutosTrabalhados + tempoAbonadoMinutos else minutosTrabalhados

    val valorCalculando = "--h --min"
    val jornadaMinutos = resumoDia.cargaHorariaEfetivaMinutos
    val progressoTrabalhado = if (jornadaMinutos > 0) {
        minutosComputados.toFloat() / jornadaMinutos.toFloat()
    } else {
        0f
    }

    val status = resumoDiaStatus(resumoDia)

    val workedDisplayValue = if (isResumoDiaCalculando) {
        valorCalculando
    } else {
        status.valorTrabalhado ?: formatarMinutos(minutosComputados)
    }

    val saldoDisplayValue = if (isResumoDiaCalculando) {
        valorCalculando
    } else {
        formatarSaldo(saldoDiaMinutos)
    }

    val bancoDisplayValue = if (isBancoHorasCalculando) {
        valorCalculando
    } else {
        formatarSaldo(bancoTotalMinutos)
    }

    val isMinimizado = estilo == EstiloResumoDia.MINIMIZADO
    val desligado = rememberAnimacoesDesligadas()
    val horizontalPadding = when {
        adaptive.isVeryLargeFont -> 14.dp
        theme.isPremium -> 18.dp
        else -> 16.dp
    }

    ThemedCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Troca de modo (expandido/resumido/minimizado): altura acompanha com spring padrão
                .animateContentSize(
                    animationSpec = MotionSpecs.respeitando(
                        desligado,
                        MotionSpecs.padrao(IntSize.VisibilityThreshold)
                    )
                )
                .padding(
                    horizontal = horizontalPadding,
                    // MINIMIZADO: card deve ficar com a menor altura possível (só alfinete,
                    // seta e barra de progresso) — respiro vertical bem menor que os outros
                    // estilos, sem cortar o alfinete (32dp) nem a seta de expandir (22dp).
                    vertical = if (isMinimizado) 4.dp else horizontalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    isMinimizado -> 4.dp
                    adaptive.isLargeFont -> 12.dp
                    else -> 14.dp
                }
            )
        ) {
            ResumoHeader(
                resumoDia = resumoDia,
                status = status,
                jornadaMinutos = jornadaMinutos,
                classificacaoDia = classificacaoDia,
                estilo = estilo,
                onToggle = onToggleExpandido,
                isResumoBotaoRegistroFixo = isResumoBotaoRegistroFixo,
                onToggleResumoBotaoRegistroFixo = onToggleResumoBotaoRegistroFixo,
                exibirAlfineteFixar = exibirAlfineteFixar,
                onCompartilhar = onCompartilhar
            )

            // MINIMIZADO não exibe nenhuma métrica — pular o AnimatedContent inteiro (em vez
            // de deixá-lo vazio) evita que o espaçamento entre itens do Column conte um gap
            // extra para um conteúdo que não desenha nada.
            if (!isMinimizado) {
            AnimatedContent(
                targetState = estilo,
                transitionSpec = {
                    fadeIn(MotionSpecs.respeitando(desligado, MotionSpecs.rapido())) togetherWith
                            fadeOut(MotionSpecs.respeitando(desligado, MotionSpecs.rapido())) using
                            SizeTransform(clip = false) { _, _ ->
                                MotionSpecs.respeitando(desligado, MotionSpecs.padrao(IntSize.VisibilityThreshold))
                            }
                },
                label = "ResumoCardMetrics"
            ) { estiloAtual ->
                if (estiloAtual == EstiloResumoDia.EXPANDIDO) {
                    ExpandedMetricCardsRow(
                        workedTitle = if (temAbono) "Total computado" else status.tituloTrabalhado,
                        workedValue = workedDisplayValue,
                        workedIcon = status.iconeTrabalhado,
                        workedColor = if (isPainel) PainelMarfim else corTrabalhadoDoDia(status.corTrabalhado, minutosComputados),
                        saldoValue = saldoDisplayValue,
                        saldoIcon = when {
                            saldoDiaMinutos > 0 -> Icons.Default.TrendingUp
                            saldoDiaMinutos < 0 -> Icons.Default.TrendingDown
                            else -> Icons.Default.TrendingFlat
                        },
                        saldoColor = when {
                            saldoDiaMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            saldoDiaMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelMarfim else MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        bancoValue = bancoDisplayValue,
                        bancoColor = when {
                            bancoTotalMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            bancoTotalMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelAmbar else MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                } else if (estiloAtual == EstiloResumoDia.COMPACTO) {
                    CompactMetricRow(
                        workedValue = workedDisplayValue,
                        saldoValue = saldoDisplayValue,
                        bancoValue = bancoDisplayValue,
                        corTrabalhado = if (isPainel) PainelMarfim else corTrabalhadoDoDia(status.corTrabalhado, minutosComputados),
                        corSaldo = when {
                            saldoDiaMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            saldoDiaMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelMarfim else MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        corBanco = when {
                            bancoTotalMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            bancoTotalMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelAmbar else MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            }

            if (!isMinimizado && !isResumoDiaCalculando) {
                LinhaRetidoAguardandoConciliacao(retidoMinutos)
            }

            // Barra de progresso única com escala de horas
            if (jornadaMinutos > 0 && !isResumoDiaCalculando) {
                ResumoProgressBar(
                    minutosComputados = minutosComputados,
                    jornadaMinutos = jornadaMinutos,
                    corProgresso = status.corTrabalhado,
                    compact = estilo != EstiloResumoDia.EXPANDIDO
                )
            }

        }
    }
}

/**
 * Cor do valor "Trabalhado": quando nada foi trabalhado ainda (00h 00min) o valor fica neutro, para não
 * parecer um resultado real na cor de destaque. Estados de aviso/ausência mantêm a cor própria.
 */
@Composable
private fun corTrabalhadoDoDia(corDoStatus: Color, minutosComputados: Int): Color =
    if (minutosComputados == 0 && corDoStatus == acentoSecundario())
        MaterialTheme.colorScheme.onSurfaceVariant
    else corDoStatus
