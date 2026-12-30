package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Grupo "Registros salariais" dentro do cartão de um cargo (sem `CartaoDeGrupos`, para não virar cartão dentro de
 * cartão). O resumo traz a quantidade e, quando algum registro altera o salário, o salário atual (premiações são
 * pontuais e não contam). O aviso de divergência de cascata aparece no cabeçalho mesmo com o grupo fechado.
 */
@Composable
internal fun GrupoRegistrosSalariais(
    ajustes: List<AjusteSalarial>,
    salarioAtual: Double,
    divergencias: Map<Long, CalculosSalariais.DivergenciaCascata>,
    expandido: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
    val quantidade = pluralStringResource(R.plurals.config_registros_resumo, formaPlural(ajustes.size), ajustes.size)
    val resumo = if (ajustes.any { it.alteraSalario }) {
        stringResource(R.string.config_registros_resumo_atual, quantidade, currencyFormat.format(salarioAtual))
    } else {
        quantidade
    }
    val temDivergencia = ajustes.any { divergencias.containsKey(it.id) }

    GrupoRecolhivel(
        titulo = stringResource(R.string.config_registros_salariais_titulo),
        icone = IconesApp.Dinheiro,
        expandido = expandido,
        onAlternar = onAlternar,
        modifier = modifier,
        resumo = resumo,
        resumoQuandoAberto = true,
        indicador = if (temDivergencia) {
            {
                Icon(
                    imageVector = IconesApp.Alerta,
                    contentDescription = stringResource(R.string.config_ha_divergencia_de_cascata),
                    tint = MaterialTheme.appColors.warning,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            null
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            ajustes.sortedWith(compareBy({ it.dataAjuste }, { it.id })).forEach { ajuste ->
                AjusteRow(
                    ajuste = ajuste,
                    divergencia = divergencias[ajuste.id],
                    dateFormatter = dateFormatter,
                    currencyFormat = currencyFormat
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AjusteRow(
    ajuste: AjusteSalarial,
    divergencia: CalculosSalariais.DivergenciaCascata?,
    dateFormatter: DateTimeFormatter,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    var mostrarDetalhe by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        // FlowRow: com fonte 2.0× o valor desce para a linha de baixo e a data não quebra no meio.
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = ajuste.dataAjuste.format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val rotuloPontual = stringResource(R.string.config_pontual)
                val rotuloTipo = stringResource(ajuste.tipo.rotuloRes())
                Text(
                    text = buildString {
                        append(rotuloTipo)
                        if (!ajuste.alteraSalario) append(rotuloPontual)
                        ajuste.percentual?.let {
                            append(" · ${MascaraCampo.formatarPercentual((it * 100).roundToInt())}%")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (divergencia != null) {
                    IconButton(
                        onClick = { mostrarDetalhe = !mostrarDetalhe },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = IconesApp.Alerta,
                            contentDescription = divergencia.texto(LocalContext.current.resources),
                            tint = MaterialTheme.appColors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = currencyFormat.format(ajuste.novoSalario),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (divergencia != null && mostrarDetalhe) {
            Text(
                text = divergencia.texto(LocalContext.current.resources),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.appColors.warning,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
