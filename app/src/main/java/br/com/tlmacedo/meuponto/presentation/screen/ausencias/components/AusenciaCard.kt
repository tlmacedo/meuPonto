// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/components/AusenciaCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.theme.AmberDark
import br.com.tlmacedo.meuponto.presentation.theme.MaterialBlue
import br.com.tlmacedo.meuponto.presentation.theme.MaterialGreenDark
import br.com.tlmacedo.meuponto.presentation.theme.MaterialPurple
import br.com.tlmacedo.meuponto.presentation.theme.MaterialRed
import br.com.tlmacedo.meuponto.presentation.theme.MediumGray
import java.time.format.TextStyle
import java.util.Locale

/**
 * Card que exibe informações de uma ausência na lista.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.6.0 - Menu dropdown com ações
 * @updated 1.2.20 - Removidas ações visíveis e ampliadas descrição e observação
 * @updated 1.2.20 - Ações agrupadas em menu de três pontos
 */
@Composable
fun AusenciaCard(
    ausencia: Ausencia,
    onEditar: () -> Unit,
    // null oculta o item "Excluir ausência" do menu (ex.: Histórico, sem exclusão direta)
    onExcluir: (() -> Unit)? = null,
    onVisualizarImagem: (() -> Unit)? = null,
    onAdicionarImagem: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    // Cartão neutro (sem verde); o corpo todo é o alvo de toque e o ⋮ fica à direita com alvo de 48dp.
    CartaoNeutro(modifier = modifier.alpha(if (ausencia.ativo) 1f else 0.55f)) {
        // Informações da ausência (agrupadas para acessibilidade)
        val descAcessibilidade = stringResource(
            R.string.ausencia_acessibilidade_card,
            ausencia.tipo.descricao,
            formatarDataComDiaSemana(ausencia)
        )
        val descIcone = stringResource(R.string.ausencia_icone_de, ausencia.tipo.descricao)

        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = descAcessibilidade
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicador de tipo (emoji)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ausencia.tipo.cor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ausencia.emoji,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics {
                        contentDescription = descIcone
                    }
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Informações da ausência
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Nome do tipo
                Text(
                    text = if (ausencia.tipo == TipoAusencia.Abono) {
                        "Abono"
                    } else {
                        stringResource(
                            when (ausencia.tipo) {
                                TipoAusencia.Ferias -> R.string.tipo_ausencia_ferias
                                TipoAusencia.Atestado -> R.string.tipo_ausencia_atestado
                                TipoAusencia.Declaracao -> R.string.tipo_ausencia_declaracao
                                TipoAusencia.Falta.Justificada -> R.string.tipo_ausencia_falta_justificada
                                TipoAusencia.DayOff -> R.string.tipo_ausencia_folga
                                TipoAusencia.Falta.Injustificada -> R.string.tipo_ausencia_falta_injustificada
                                else -> R.string.tipo_ausencia_declaracao // Fallback
                            }
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Data com dia da semana
                Text(
                    text = formatarDataComDiaSemana(ausencia),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Detalhes específicos por tipo
                when (ausencia.tipo) {
                    TipoAusencia.Ferias -> {
                        // Mostrar período aquisitivo se houver
                        if (ausencia.dataInicioPeriodoAquisitivo != null && ausencia.dataFimPeriodoAquisitivo != null) {
                            val inicioStr = ausencia.dataInicioPeriodoAquisitivo.format(
                                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
                            )
                            val fimStr = ausencia.dataFimPeriodoAquisitivo.format(
                                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
                            )
                            Text(
                                text = "${stringResource(R.string.ausencia_periodo_aquisitivo)}: $inicioStr - $fimStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (!ausencia.periodoAquisitivo.isNullOrBlank()) {
                            Text(
                                text = "${stringResource(R.string.ausencia_periodo_aquisitivo)}: ${ausencia.periodoAquisitivo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (ausencia.quantidadeDias == 1)
                                    stringResource(R.string.ausencia_periodo_dias_singular, 1)
                                else
                                    stringResource(
                                        R.string.ausencia_periodo_dias_plural,
                                        ausencia.quantidadeDias
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = acentoSecundario(),
                                fontWeight = FontWeight.SemiBold
                            )

                            // Badge de período se for férias e tiver PA
                            if (ausencia.dataInicioPeriodoAquisitivo != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = acentoSecundario().copy(alpha = 0.1f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.ausencia_ferias_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = acentoSecundario(),
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 2.dp
                                        ),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    TipoAusencia.Declaracao,
                    TipoAusencia.Abono -> {
                        ausencia.horaInicio?.let { horaInicio ->
                            val horaStr = horaInicio.toString().substring(0, 5)
                            val duracaoStr =
                                formatarMinutosString(ausencia.duracaoDeclaracaoMinutos ?: 0)
                            Text(
                                text = "🕐 $horaStr • $duracaoStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ausencia.duracaoAbonoMinutos?.let { abono ->
                            val abonoStr = formatarMinutosString(abono)
                            Text(
                                text = stringResource(R.string.ausencia_abono_valor, abonoStr),
                                style = MaterialTheme.typography.bodySmall,
                                color = acentoSecundario(),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    else -> {
                        // Mostrar quantidade de dias para períodos
                        if (ausencia.quantidadeDias > 1 || ausencia.isPeriodo) {
                            Text(
                                text = if (ausencia.quantidadeDias == 1)
                                    stringResource(R.string.ausencia_periodo_dias_singular, 1)
                                else
                                    stringResource(
                                        R.string.ausencia_periodo_dias_plural,
                                        ausencia.quantidadeDias
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = acentoSecundario(),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                /*
                 * A descrição recebe a largura antes ocupada pelas ações.
                 * Valores equivalentes ao título são ignorados para evitar repetição.
                 */
                ausencia.descricao
                    ?.takeIf { descricao ->
                        descricao.isNotBlank() &&
                                !descricao.equals(ausencia.tipoDescricao, ignoreCase = true) &&
                                !descricao.equals(ausencia.tipo.descricao, ignoreCase = true)
                    }
                    ?.let { descricao ->
                        Text(
                            text = descricao,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                // A observação pode ocupar até duas linhas dentro do card.
                ausencia.observacao
                    ?.takeIf { it.isNotBlank() }
                    ?.let { observacao ->
                        Text(
                            text = observacao,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
            }
        }

        // O card mantém somente um acionador compacto; as operações ficam no menu ⋮.
        BotaoMaisAcoes(
            nome = "ausência",
            aberto = showMenu,
            onAbrir = { showMenu = true },
            onFechar = { showMenu = false }
        ) {
            if (ausencia.imagemUri.isNullOrBlank()) {
                if (onAdicionarImagem != null) {
                    ItemMenuAcao("Adicionar imagem", IconesApp.Camera) {
                        showMenu = false
                        onAdicionarImagem()
                    }
                }
            } else if (onVisualizarImagem != null) {
                ItemMenuAcao("Ver imagem", IconesApp.VerImagem) {
                    showMenu = false
                    onVisualizarImagem()
                }
            }
            ItemMenuAcao("Editar ausência", IconesApp.Editar) {
                showMenu = false
                onEditar()
            }
            if (onExcluir != null) {
                ItemMenuAcao("Excluir ausência", IconesApp.Lixeira, erro = true) {
                    showMenu = false
                    onExcluir()
                }
            }
        }
    }
}

/**
 * Formata a data da ausência incluindo o dia da semana.
 */
private fun formatarDataComDiaSemana(ausencia: Ausencia): String {
    val locale = Locale.forLanguageTag("pt-BR")
    val dataInicio = ausencia.dataInicio
    val dataFim = ausencia.dataFim

    val diaSemanaInicio = dataInicio.dayOfWeek
        .getDisplayName(TextStyle.SHORT, locale)
        .replaceFirstChar { it.uppercase() }
        .removeSuffix(".")

    val diaInicio = dataInicio.dayOfMonth.toString().padStart(2, '0')
    val mesInicio = dataInicio.monthValue.toString().padStart(2, '0')
    val anoInicio = dataInicio.year

    return if (ausencia.isDiaUnico) {
        "$diaInicio/$mesInicio/$anoInicio ($diaSemanaInicio)"
    } else {
        val diaFim = dataFim.dayOfMonth.toString().padStart(2, '0')
        val mesFim = dataFim.monthValue.toString().padStart(2, '0')
        val anoFim = dataFim.year

        if (anoInicio == anoFim) {
            "$diaInicio/$mesInicio - $diaFim/$mesFim/$anoInicio"
        } else {
            "$diaInicio/$mesInicio/$anoInicio - $diaFim/$mesFim/$anoFim"
        }
    }
}

@Composable
private fun formatarMinutosString(minutos: Int): String {
    val horas = minutos / 60
    val mins = minutos % 60
    return when {
        horas > 0 && mins > 0 -> stringResource(R.string.ausencia_minutos_completo, horas, mins)
        horas > 0 -> stringResource(R.string.ausencia_minutos_apenas_horas, horas)
        else -> stringResource(R.string.ausencia_minutos_apenas_minutos, mins)
    }
}

/**
 * Cor associada a cada tipo de ausência.
 */
private val TipoAusencia.cor: Color
    get() = when (this) {
        TipoAusencia.Ferias -> MaterialBlue            // Azul
        TipoAusencia.Atestado -> MaterialRed          // Vermelho
        TipoAusencia.Declaracao,
        TipoAusencia.Abono -> MaterialPurple        // Roxo
        TipoAusencia.Falta.Justificada -> AmberDark // Âmbar
        TipoAusencia.DayOff -> MaterialGreenDark             // Verde
        TipoAusencia.Falta.Injustificada -> MediumGray // Cinza
        else -> Color.Gray
    }
