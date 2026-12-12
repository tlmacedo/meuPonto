// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.LinhaRetidoAguardandoConciliacao
import br.com.tlmacedo.meuponto.presentation.components.corDePendencia
import br.com.tlmacedo.meuponto.presentation.components.corSobreFundoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.fundoTingidoDaCategoria
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.pluralizar
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun DiaCard(
    infoDia: InfoDiaHistorico,
    onAbrirDia: () -> Unit,
    modifier: Modifier = Modifier,
    marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA,
    periodoEhCiclo: Boolean = false
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    // Direção A (como a grade): texto neutro; só a pendência (aviso) e a falta (erro) ganham cor.
    val categoria = categoriaDoDia(infoDia)
    // Com categoria o fundo é tingido: as cores de apoio sobem até 4,5:1 sobre ele (sem categoria não mudam).
    val corApoio = corSobreFundoDaCategoria(MaterialTheme.colorScheme.onSurfaceVariant, categoria, true)
    val corStatus = when {
        infoDia.ausenciaPrincipal?.tipo == TipoAusencia.Falta.Injustificada ->
            corSobreFundoDaCategoria(MaterialTheme.colorScheme.error, categoria, true)
        infoDia.temMarcaDePendencia() -> corSobreFundoDaCategoria(corDePendencia(), categoria, true)
        else -> corApoio
    }
    val fraseDoLeitor = descreverDiaDaLista(infoDia, categoria, marcaPeriodo)

    Card(
        colors = if (categoria == null) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        } else {
            CardDefaults.cardColors(
                containerColor = fundoTingidoDaCategoria(categoria),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onAbrirDia() }
            .then(
                // A frase da categoria/período complementa a leitura dos filhos (o cartão já é um botão).
                if (fraseDoLeitor.isEmpty()) Modifier else Modifier.semantics { stateDescription = fraseDoLeitor }
            )
    ) {
        val conteudo: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(12.dp)) {
                val adaptive = LocalAdaptiveInfo.current
                val ladoEsquerdo: @Composable (Modifier) -> Unit = { mod ->
                    Row(verticalAlignment = Alignment.Top, modifier = mod) {
                        Column {
                            Text(
                                resumo.data.format(DateFormatters.DATA),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    append(
                                        resumo.data.dayOfWeek.getDisplayName(
                                            TextStyle.FULL,
                                            Locale.forLanguageTag("pt-BR")
                                        ).replaceFirstChar { it.uppercase() })
                                    if (infoDia.pontos.isNotEmpty()) {
                                        append(" (${resumo.jornadaPrevistaMinutos.minutosParaDuracaoCompacta()})")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = corApoio,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (categoria != null) {
                                LinhaCategoriaDoDia(infoDia, categoria, Modifier.semantics { invisibleToUser() })
                            }
                            infoDia.descricaoCurta?.takeUnless { descricaoCurtaRepetePorCategoria(infoDia, categoria) }?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = corStatus,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                val ladoDireito: @Composable (Alignment.Horizontal) -> Unit = { alinhamento ->
                    Row(verticalAlignment = Alignment.Top) {
                        Column(
                            horizontalAlignment = alinhamento,
                            // Fonte grande: o texto usa o espaço que sobra até o selo e a seta (sem teto de
                            // 160dp) e pode quebrar em 2 linhas; fonte normal mantém o teto e 1 linha.
                            modifier = if (adaptive.isLargeFont) {
                                Modifier.weight(1f, fill = false)
                            } else {
                                Modifier.widthIn(max = 160.dp)
                            }
                        ) {
                            if (infoDia.pontos.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (infoDia.isAutoFilled) {
                                        Icon(
                                            imageVector = Icons.Default.HistoryToggleOff,
                                            contentDescription = "Ponto automático",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        /*
                                         * Quando há declaração/ausência abonada no dia,
                                         * o total exibido no cabeçalho deve refletir o
                                         * total computado para a jornada.
                                         */
                                        if (infoDia.temDeclaracaoAbonada) {
                                            infoDia.totalComputadoHistoricoMinutos.minutosParaDuracaoCompacta()
                                        } else {
                                            resumoCompleto.horasTrabalhadasMinutos.minutosParaDuracaoCompacta()
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    if (infoDia.temDeclaracaoAbonada) {
                                        infoDia.labelComAusenciaParcial
                                    } else {
                                        pluralizar(infoDia.intervalos.size, "turno", "turnos")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = corApoio,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                val textoSemRegistro = textoHistoricoSemRegistro(infoDia)
                                if (textoSemRegistro.isNotBlank()) {
                                    Text(
                                        textoSemRegistro,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = corApoio,
                                        maxLines = if (adaptive.isLargeFont) 2 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        InconsistenciaBadge(pendenciaDia = pendenciaHistorico(infoDia))
                        Spacer(modifier = Modifier.width(2.dp))
                        // O toque abre o painel do dia (não expande mais o cartão): seta para o lado.
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Abrir detalhes do dia",
                            tint = corApoio,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (adaptive.isLargeFont) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ladoEsquerdo(Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        ladoDireito(Alignment.Start)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ladoEsquerdo(Modifier.weight(1f))
                        ladoDireito(Alignment.End)
                    }
                }
                // Horas retidas (acima do teto diário) aguardando conciliação; some quando 0.
                LinhaRetidoAguardandoConciliacao(
                    retidoMinutos = resumoCompleto.retidoMinutos,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        if (marcaPeriodo == MarcaPeriodo.NENHUMA) {
            conteudo()
        } else {
            // Barra do período à esquerda, dentro do Card (o shape não muda); o conteúdo ocupa o resto.
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                BarraPeriodoDoDia(periodoEhCiclo)
                Box(modifier = Modifier.weight(1f)) { conteudo() }
            }
        }
    }
}
