package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.formatarDuracaoMetricaChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.metricasPrincipais
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChamadoListItem(
    chamado: Chamado,
    onItemClick: (Long) -> Unit
) {
    val statusColor = getStatusColor(chamado.status)
    val priorityColor = getPriorityColor(chamado.prioridade)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    val shape = RoundedCornerShape(20.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .clickable { onItemClick(chamado.id) },
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ChamadoStatusHeader(chamado = chamado, color = statusColor)

            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = chamado.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = chamado.identificador,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = chamado.categoria.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PriorityChip(
                        prioridade = chamado.prioridade,
                        color = priorityColor
                    )

                    ChamadoAttachmentSummaryChip(chamado = chamado)
                }

                // Datas de criação e última atualização — sempre as duas, para deixar
                // claro (inclusive quando a ordenação é por atualização) por que um
                // chamado pode ter mudado de posição na lista.
                Text(
                    text = "Criado em ${chamado.criadoEm.format(formatter)} · " +
                            "Atualizado em ${chamado.atualizadoEm.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
                    fontSize = 11.sp
                )

                SyncStatusLabel(
                    syncStatus = chamado.syncStatus,
                    verificadoCompletoEm = chamado.verificadoCompletoEm,
                    estadoVerificacaoIntegridade = chamado.estadoVerificacaoIntegridade,
                    detalheVerificacaoIntegridade = chamado.detalheVerificacaoIntegridade,
                )
            }
        }
    }
}

@Composable
private fun ChamadoAttachmentSummaryChip(chamado: Chamado) {
    val anexos = chamado.anexos.orEmpty()
    if (anexos.isEmpty()) return

    val totalBytes = anexos.sumOf { path ->
        File(path).takeIf { it.exists() }?.length() ?: 0L
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AttachFile,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "${anexos.size} ${pluralAnexoChamadoList(anexos.size)} • ${
                    formatarTamanhoAnexosChamadoList(
                        totalBytes
                    )
                }",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

private fun pluralAnexoChamadoList(quantidade: Int): String =
    if (quantidade == 1) "anexo" else "anexos"

private fun formatarTamanhoAnexosChamadoList(bytes: Long): String {
    if (bytes <= 0L) return "0 B"

    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        bytes < 1024L -> "$bytes B"
        kb < 1024.0 -> "${formatarUmaCasaAnexosChamadoList(kb)} KB"
        mb < 1024.0 -> "${formatarUmaCasaAnexosChamadoList(mb)} MB"
        else -> "${formatarUmaCasaAnexosChamadoList(gb)} GB"
    }
}

private fun formatarUmaCasaAnexosChamadoList(valor: Double): String =
    java.lang.String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f", valor)


/**
 * Estado de sincronização com o backend, distinto do status do chamado:
 * o usuário precisa saber que o envio é automático e não requer ação.
 *
 * `SYNCED` significa que o backend confirmou a existência e o vínculo do
 * chamado por round-trip. A validação criptográfica de diagnóstico/anexos é
 * uma camada técnica adicional e não deve fazer o usuário acreditar que o
 * chamado deixou de estar com a equipe de suporte.
 */
@Composable
fun SyncStatusLabel(
    syncStatus: String,
    verificadoCompletoEm: String? = null,
    estadoVerificacaoIntegridade: String = "PENDENTE",
    detalheVerificacaoIntegridade: String? = null,
) {
    val (texto, cor) = when {
        syncStatus == "CONFLICT" ->
            "Reconfirmando vínculo do chamado automaticamente" to MaterialTheme.colorScheme.tertiary
        syncStatus == "PENDING" && estadoVerificacaoIntegridade == "DIVERGENTE" ->
            "Reconfirmando conteúdo e anexos automaticamente" to MaterialTheme.colorScheme.tertiary
        syncStatus == "PENDING" -> "Aguardando envio automático" to MaterialTheme.colorScheme.tertiary
        syncStatus == "SYNCED" ->
            "✓ Enviado — com a equipe de suporte" to MaterialTheme.colorScheme.primary
        syncStatus == "ERROR" -> "Falha no envio — nova tentativa automática" to MaterialTheme.colorScheme.error
        else -> return // LOCAL_ONLY: sem rótulo (fluxo ZIP/offline puro)
    }

    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = cor,
        fontSize = 10.sp,
        maxLines = 1
    )
}

@Composable
private fun ChamadoStatusHeader(chamado: Chamado, color: Color) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(color, RoundedCornerShape(999.dp))
                )

                Text(
                    text = chamado.status.label.uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ChamadoMetricasResumo(chamado)
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = color.copy(alpha = 0.28f)
        )
    }
}

/**
 * Tempo(s) de andamento alinhado(s) à direita, na mesma linha do status do
 * card (CHM-20260721-15B78882) — espelha o indicador do Desktop.
 */
@Composable
private fun ChamadoMetricasResumo(chamado: Chamado) {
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

    val valores = metricasPrincipais(chamado.status, metricas, tempoAbertoMillis)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        valores.forEach { (rotulo, valorMillis) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (rotulo == "Fechado em") Icons.Filled.CheckCircle else Icons.Filled.AccessTime,
                    contentDescription = rotulo,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = formatarDuracaoMetricaChamado(valorMillis),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StatusChip(status: StatusChamado, color: Color) {
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Text(
            text = status.label.uppercase(locale),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PriorityChip(
    prioridade: PrioridadeChamado,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f))
    ) {
        Text(
            text = prioridade.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

/**
 * Cores semânticas derivadas do tema atual.
 *
 * A lista de chamados não usa mais a paleta fixa antiga como fonte principal.
 * Assim, os chips e barras laterais acompanham tema claro, escuro, premium,
 * darkula, amoled e futuras variações do app.
 */
@Composable
fun getStatusColor(status: StatusChamado): Color {
    return when (status) {
        StatusChamado.ABERTO,
        StatusChamado.PACOTE_EXPORTADO,
        StatusChamado.ENVIADO_PARA_EQUIPE -> MaterialTheme.colorScheme.primary

        StatusChamado.EM_ANALISE -> MaterialTheme.colorScheme.secondary
        StatusChamado.AGUARDANDO_USUARIO -> MaterialTheme.colorScheme.tertiary
        StatusChamado.RESPONDIDO_PELO_USUARIO -> MaterialTheme.colorScheme.secondary
        StatusChamado.REABERTO -> MaterialTheme.colorScheme.error

        StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> MaterialTheme.colorScheme.tertiary
        StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> MaterialTheme.colorScheme.secondary

        StatusChamado.RESOLVIDO -> MaterialTheme.colorScheme.outline
        StatusChamado.CANCELADO -> MaterialTheme.colorScheme.error
    }
}

@Composable
private fun getPriorityColor(prioridade: PrioridadeChamado): Color {
    return when (prioridade) {
        PrioridadeChamado.BAIXA -> MaterialTheme.colorScheme.secondary
        PrioridadeChamado.MEDIA -> MaterialTheme.colorScheme.tertiary
        PrioridadeChamado.ALTA -> MaterialTheme.colorScheme.error
        PrioridadeChamado.CRITICA -> MaterialTheme.colorScheme.error
    }
}

@Preview(showBackground = true, name = "Card com status longo")
@Composable
fun ChamadoListItemPreview() {
    val sampleChamado = Chamado(
        id = 1,
        identificador = "CH-2023-001",
        titulo = "Padrão de informações do histórico de registros de ponto",
        descricao = "Não consigo registrar meu ponto hoje.",
        categoria = CategoriaChamado.SUPORTE_TECNICO,
        status = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        prioridade = PrioridadeChamado.ALTA,
        empregoId = 101,
        usuarioEmail = "thiago@example.com",
        usuarioNome = "Thiago Macedo",
        resposta = null,
        anexos = null,
        avaliacaoNota = null,
        avaliacaoComentario = null,
        avaliadoEm = null,
        resolvidoEm = null,
        criadoEm = LocalDateTime.now().minusDays(2),
        atualizadoEm = LocalDateTime.now().minusHours(5)
    )

    MeuPontoTheme {
        ChamadoListItem(chamado = sampleChamado) {}
    }
}
