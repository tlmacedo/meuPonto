package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.formatarDuracaoMetricaChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.screen.chamado.metricasPrincipais
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/**
 * Métrica de andamento mais relevante para o usuário no momento (tempo aberto,
 * tempo até resolver, tempo até a versão de correção ou tempo até fechar),
 * com um ícone de info que abre o detalhamento completo (CHM-20260721-15B78882).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChamadoMetricasIndicator(chamado: Chamado, modifier: Modifier = Modifier) {
    val metricas = chamado.metricas ?: return

    var agora by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chamado.id) {
        while (true) {
            delay(60_000L)
            agora = System.currentTimeMillis()
        }
    }

    val criadoEmMillis = chamado.criadoEm.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val tempoAbertoMillis = if (metricas.tempoResolucaoSegundos == null) {
        (agora - criadoEmMillis).coerceAtLeast(0)
    } else {
        metricas.tempoAbertoSegundos * 1000
    }

    val metricasPrincipais = metricasPrincipais(chamado.status, metricas, tempoAbertoMillis)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Column(modifier = Modifier.padding(4.dp)) {
                    Text("Tempo aberto: ${formatarDuracaoMetricaChamado(tempoAbertoMillis)}")
                    Text(
                        "Tempo até resolvido: " + (metricas.tempoResolucaoSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "ainda não resolvido")
                    )
                    Text(
                        "Tempo até a versão de correção: " + (metricas.tempoParaVersaoSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "não se aplica")
                    )
                    Text(
                        "Tempo até o usuário fechar: " + (metricas.tempoParaFecharSegundos?.let {
                            formatarDuracaoMetricaChamado(it * 1000)
                        } ?: "ainda não fechado")
                    )
                }
            }
        },
        state = rememberTooltipState(),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = IconesApp.Informacao,
                contentDescription = "Métricas de andamento do chamado",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            metricasPrincipais.forEach { (rotulo, valorMillis) ->
                Text(
                    text = "$rotulo ${formatarDuracaoMetricaChamado(valorMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Cartão neutro "Histórico de atualizações": linha do tempo com ponto cheio só no mais recente. */
@Composable
internal fun ChamadoHistoricoSecao(
    historico: List<HistoricoChamado>,
    dateFormatter: DateTimeFormatter
) {
    val maisRecente = historico.maxByOrNull { it.criadoEm }
    CartaoLeitura {
        TituloCartao(IconesApp.Historico, "Histórico de atualizações")
        Text(
            text = "${historico.size} ${if (historico.size == 1) "atualização" else "atualizações"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            historico.forEachIndexed { index, item ->
                TimelineItem(
                    item = item,
                    isLast = index == historico.size - 1,
                    dateFormatter = dateFormatter,
                    maisRecente = item === maisRecente
                )
            }
        }
    }
}

/** Item da linha do tempo; status por ícone + texto (sem cor), ponto cheio só no [maisRecente]. */
@Composable
fun TimelineItem(
    item: HistoricoChamado,
    isLast: Boolean,
    dateFormatter: DateTimeFormatter,
    maisRecente: Boolean = false
) {
    val acento = acentoSecundario()
    val data: @Composable () -> Unit = {
        Text(
            text = item.criadoEm.format(dateFormatter),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .then(
                        if (maisRecente) Modifier.background(acento)
                        else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = item.statusNovo.icone(),
                    contentDescription = null,
                    tint = if (maisRecente) acento else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = item.statusNovo.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                // Fonte grande: a data desce para a linha de baixo, para não espremer o status.
                if (LocalDensity.current.fontScale <= 1.3f) data()
            }
            if (LocalDensity.current.fontScale > 1.3f) data()

            if (item.mensagem.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.mensagem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Atualizado por: ${item.autor}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
