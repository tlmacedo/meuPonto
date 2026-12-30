// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/components/FeriadoCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components

import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.theme.AmberDark
import br.com.tlmacedo.meuponto.presentation.theme.MaterialBlue
import br.com.tlmacedo.meuponto.presentation.theme.MaterialGreenDark
import br.com.tlmacedo.meuponto.presentation.theme.MaterialPurple
import br.com.tlmacedo.meuponto.presentation.theme.MaterialRed
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Card que exibe informações de um feriado na lista.
 *
 * @author Thiago
 * @since 3.0.0
 */
@Composable
fun FeriadoCard(
    feriado: Feriado,
    onEditar: () -> Unit,
    // null oculta o item "Excluir" do menu (ex.: Histórico, sem exclusão direta)
    onExcluir: (() -> Unit)? = null,
    onToggleAtivo: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val recursos = LocalContext.current.resources

    val cardAlpha = if (feriado.ativo) 1f else 0.6f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .alpha(cardAlpha),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicador de tipo (emoji)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(feriado.tipo.cor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = feriado.tipo.emoji,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Informações do feriado
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = feriado.nome,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Data com dia da semana
                    Text(
                        text = formatarData(recursos, feriado),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Badge do tipo
                    TipoBadge(tipo = feriado.tipo)
                }

                // Observação (se houver)
                feriado.observacao?.let { obs ->
                    Text(
                        text = obs,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Menu de ações
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = IconesApp.MaisAcoes,
                        contentDescription = stringResource(R.string.config_mais_opcoes)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.config_editar_2)) },
                        onClick = {
                            showMenu = false
                            onEditar()
                        },
                        leadingIcon = {
                            Icon(IconesApp.Editar, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(if (feriado.ativo) R.string.config_desativar else R.string.config_ativar))
                        },
                        onClick = {
                            showMenu = false
                            onToggleAtivo()
                        },
                        leadingIcon = {
                            Switch(
                                checked = feriado.ativo,
                                onCheckedChange = null,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    )
                    if (onExcluir != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(R.string.config_excluir),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showMenu = false
                                onExcluir()
                            },
                            leadingIcon = {
                                Icon(
                                    IconesApp.Lixeira,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TipoBadge(tipo: TipoFeriado) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(tipo.cor.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = stringResource(tipo.rotuloRes()),
            style = MaterialTheme.typography.labelSmall,
            color = tipo.cor
        )
    }
}

/**
 * Formata a data do feriado incluindo o dia da semana.
 * - Feriados anuais: "25/12 (Quinta)" ou com ano atual para referência
 * - Feriados únicos: "15/11/2026 (Domingo)"
 */
private fun formatarData(resources: Resources, feriado: Feriado): String {
    val locale = Locale.forLanguageTag("pt-BR")

    return when (feriado.recorrencia) {
        RecorrenciaFeriado.ANUAL -> {
            feriado.diaMes?.let { diaMes ->
                // Para feriados anuais, usa o ano atual para calcular o dia da semana
                val anoAtual = LocalDate.now().year
                val dataNoAnoAtual = LocalDate.of(anoAtual, diaMes.month, diaMes.dayOfMonth)
                val diaSemana = dataNoAnoAtual.dayOfWeek
                    .getDisplayName(TextStyle.SHORT, locale)
                    .replaceFirstChar { it.uppercase() }
                    .removeSuffix(".")

                val dia = diaMes.dayOfMonth.toString().padStart(2, '0')
                val mes = diaMes.monthValue.toString().padStart(2, '0')

                resources.getString(R.string.config_data_anual, dia, mes, diaSemana)
            } ?: resources.getString(R.string.config_data_nao_definida)
        }

        RecorrenciaFeriado.UNICO -> {
            feriado.dataEspecifica?.let { data ->
                val diaSemana = data.dayOfWeek
                    .getDisplayName(TextStyle.SHORT, locale)
                    .replaceFirstChar { it.uppercase() }
                    .removeSuffix(".")

                val dia = data.dayOfMonth.toString().padStart(2, '0')
                val mes = data.monthValue.toString().padStart(2, '0')
                val ano = data.year

                "$dia/$mes/$ano ($diaSemana)"
            } ?: resources.getString(R.string.config_data_nao_definida)
        }
    }
}

/**
 * Cor associada a cada tipo de feriado.
 */
private val TipoFeriado.cor: Color
    get() = when (this) {
        TipoFeriado.NACIONAL -> MaterialBlue      // Azul
        TipoFeriado.ESTADUAL -> MaterialGreenDark      // Verde
        TipoFeriado.MUNICIPAL -> MaterialPurple     // Roxo
        TipoFeriado.FACULTATIVO -> AmberDark   // Âmbar
        TipoFeriado.PONTE -> MaterialRed         // Vermelho
    }
