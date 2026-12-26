// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/historicociclos/HistoricoCicloCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Cor de um valor de saldo (significado do app, via tokens do tema): positivo = verde, negativo = vermelho,
 * exatamente zero = texto principal (deixou de ser azul no redesenho C-80).
 */
@Composable
private fun corValorSaldo(minutos: Int): Color = when {
    minutos > 0 -> MaterialTheme.appColors.positive
    minutos < 0 -> MaterialTheme.appColors.negative
    else -> MaterialTheme.colorScheme.onSurface
}

/** Ícone de tendência que acompanha [corValorSaldo]: seta para cima/baixo, ou reta se zero. */
private fun iconeTendenciaSaldo(minutos: Int): ImageVector = when {
    minutos > 0 -> IconesApp.TendenciaAlta
    minutos < 0 -> IconesApp.TendenciaBaixa
    else -> IconesApp.TendenciaEstavel
}

/** Fonte grande (>1,3×): saldo e pares chave/valor empilham em vez de espremer o texto. */
@Composable
private fun fonteGrande(): Boolean = LocalDensity.current.fontScale > 1.3f

/**
 * Linha de um ciclo dentro do cartão único da lista: cabeçalho clicável (ícone, título, período, saldo, seta)
 * e, expandido, detalhes e fechamento como linhas chave/valor.
 */
@Composable
internal fun LinhaCiclo(
    ciclo: CicloBancoHoras,
    isExpandido: Boolean,
    onToggleExpansao: () -> Unit,
    extremos: ExtremosSaldoCiclo?,
    carregandoExtremos: Boolean
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val diasRestantes = if (ciclo.isCicloAtual) {
        ChronoUnit.DAYS.between(LocalDate.now(), ciclo.dataFim).toInt()
    } else null
    val empilhar = fonteGrande()
    val estadoLeitor = stringResource(
        if (isExpandido) R.string.ciclos_expandido else R.string.ciclos_recolhido
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggleExpansao)
                .semantics { stateDescription = estadoLeitor }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = if (ciclo.isCicloAtual) IconesApp.Atualizacao else IconesApp.UsarItem,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (ciclo.isCicloAtual) R.string.ciclos_ciclo_atual else R.string.ciclos_ciclo_fechado
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ciclo.isCicloAtual) {
                    EtiquetaEmAndamento(modifier = Modifier.padding(vertical = 4.dp))
                }
                Text(
                    text = ciclo.periodoDescricao,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.ciclos_duracao_dias, ciclo.duracaoDias),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (diasRestantes != null && diasRestantes >= 0) {
                    AvisoDiasRestantes(diasRestantes, Modifier.padding(top = 4.dp))
                }
                if (empilhar) {
                    SaldoDoCiclo(ciclo, Alignment.Start, Modifier.padding(top = 8.dp))
                }
            }
            if (!empilhar) SaldoDoCiclo(ciclo, Alignment.End)
            Icon(
                imageVector = if (isExpandido) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = stringResource(if (isExpandido) R.string.ciclos_colapsar else R.string.ciclos_expandir),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = isExpandido,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetalhesCiclo(ciclo, dateFormatter, extremos, carregandoExtremos)
                ciclo.fechamento?.let { fechamento ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    InfoFechamento(
                        dataFechamento = fechamento.dataFechamento,
                        observacao = fechamento.observacao,
                        dateFormatter = dateFormatter
                    )
                }
            }
        }
    }
}

/** Etiqueta neutra com contorno ("EM ANDAMENTO"), sem azul de marca. */
@Composable
private fun EtiquetaEmAndamento(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.ciclos_em_andamento_etiqueta),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** Aviso de prazo: tom de alerta só quando faltam 3 dias ou menos (regra de antes), neutro nos demais. */
@Composable
private fun AvisoDiasRestantes(diasRestantes: Int, modifier: Modifier = Modifier) {
    val alerta = diasRestantes <= 3
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = IconesApp.Alarme,
            contentDescription = null,
            tint = if (alerta) MaterialTheme.appColors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = when (diasRestantes) {
                0 -> stringResource(R.string.ciclos_ultimo_dia)
                1 -> stringResource(R.string.ciclos_falta_um_dia)
                else -> stringResource(R.string.ciclos_faltam_dias, diasRestantes)
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (alerta) MaterialTheme.appColors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (alerta) FontWeight.Medium else FontWeight.Normal
        )
    }
}

/** Saldo do ciclo com ícone de tendência; a cor segue o sinal do saldo. */
@Composable
private fun SaldoDoCiclo(ciclo: CicloBancoHoras, alinhamento: Alignment.Horizontal, modifier: Modifier = Modifier) {
    val cor = corValorSaldo(ciclo.saldoAtualMinutos)
    Column(horizontalAlignment = alinhamento, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = iconeTendenciaSaldo(ciclo.saldoAtualMinutos),
                contentDescription = null,
                tint = cor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = ciclo.saldoAtualFormatado,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = stringResource(if (ciclo.isCicloAtual) R.string.ciclos_saldo_atual else R.string.ciclos_saldo_final),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Linha chave/valor; com fonte grande o valor desce para baixo do rótulo. */
@Composable
private fun LinhaChaveValor(
    rotulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    corValor: Color = MaterialTheme.colorScheme.onSurface,
    negrito: Boolean = true
) {
    val peso = if (negrito) FontWeight.SemiBold else FontWeight.Normal
    if (fonteGrande()) {
        Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = peso, color = corValor)
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
            modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = valor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = peso,
                color = corValor,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DetalhesCiclo(
    ciclo: CicloBancoHoras,
    dateFormatter: DateTimeFormatter,
    extremos: ExtremosSaldoCiclo?,
    carregandoExtremos: Boolean
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        LinhaChaveValor(stringResource(R.string.ciclos_inicio), ciclo.dataInicio.format(dateFormatter))
        LinhaChaveValor(stringResource(R.string.ciclos_fim), ciclo.dataFim.format(dateFormatter))
        LinhaChaveValor(
            rotulo = stringResource(
                if (ciclo.isCicloAtual) R.string.ciclos_saldo_atual_ciclo else R.string.ciclos_saldo_final_ciclo
            ),
            valor = ciclo.saldoAtualFormatado,
            corValor = corValorSaldo(ciclo.saldoAtualMinutos)
        )
        when {
            carregandoExtremos -> Text(
                text = stringResource(R.string.ciclos_calculando_extremos),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            extremos != null && extremos.dataMaisNegativo != null && extremos.dataMaisPositivo != null -> {
                LinhaExtremoSaldo(stringResource(R.string.ciclos_dia_menor_saldo), extremos.dataMaisNegativo, extremos.saldoMaisNegativoMinutos ?: 0, dateFormatter)
                LinhaExtremoSaldo(stringResource(R.string.ciclos_dia_maior_saldo), extremos.dataMaisPositivo, extremos.saldoMaisPositivoMinutos ?: 0, dateFormatter)
            }
        }
    }
}

/** Dia de saldo extremo: data e saldo juntos no valor, na cor do saldo. */
@Composable
private fun LinhaExtremoSaldo(
    rotulo: String,
    data: LocalDate,
    saldoMinutos: Int,
    dateFormatter: DateTimeFormatter
) {
    LinhaChaveValor(
        rotulo = rotulo,
        valor = "${data.format(dateFormatter)} · ${formatarSaldoMinutos(saldoMinutos)}",
        corValor = corValorSaldo(saldoMinutos),
        negrito = false
    )
}

private fun formatarSaldoMinutos(minutos: Int): String {
    val sinal = if (minutos >= 0) "+" else "-"
    val total = kotlin.math.abs(minutos)
    return "$sinal${String.format("%02d:%02d", total / 60, total % 60)}"
}

/** Fechamento do ciclo como linhas chave/valor no mesmo cartão (sem bloco colorido). */
@Composable
private fun InfoFechamento(
    dataFechamento: LocalDate,
    observacao: String?,
    dateFormatter: DateTimeFormatter
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            Icon(
                imageVector = IconesApp.UsarItem,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.ciclos_fechamento),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinhaChaveValor(stringResource(R.string.ciclos_data_fechamento), dataFechamento.format(dateFormatter))
        observacao?.let { LinhaChaveValor(stringResource(R.string.ciclos_observacao), it) }
    }
}
