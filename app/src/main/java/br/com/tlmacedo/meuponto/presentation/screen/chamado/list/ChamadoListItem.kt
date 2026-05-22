package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.DeepPurple
import br.com.tlmacedo.meuponto.presentation.theme.Error
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.Success
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ChamadoListItem(chamado: Chamado, onItemClick: (Long) -> Unit) {
    val statusColor = getStatusColor(chamado.status)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onItemClick(chamado.id) },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(statusColor)
            )

            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = chamado.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatusChip(status = chamado.status, color = statusColor)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = chamado.identificador,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text("•", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = chamado.tipo?.label ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    chamado.severidade?.let { sev ->
                        Text("•", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SeveridadeChip(severidade = sev)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Criado em: ${chamado.criadoEm.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun StatusChip(status: StatusChamado, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = status.label.uppercase(Locale.getDefault()),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 9.sp
        )
    }
}

@Composable
fun SeveridadeChip(severidade: SeveridadeChamado) {
    val color = getSeveridadeColor(severidade)
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = severidade.name.take(2),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 9.sp
        )
    }
}

@Composable
fun getSeveridadeColor(severidade: SeveridadeChamado): Color = when (severidade) {
    SeveridadeChamado.S0_BLOQUEANTE -> Error
    SeveridadeChamado.S1_ALTA -> Warning
    SeveridadeChamado.S2_MEDIA -> Amber
    SeveridadeChamado.S3_BAIXA -> Info
    SeveridadeChamado.S4_IDEIA -> DeepPurple
}

@Composable
fun getStatusColor(status: StatusChamado): Color = when (status) {
    StatusChamado.ABERTO -> Info
    StatusChamado.EM_TRIAGEM_QA -> DeepPurple
    StatusChamado.PRECISA_EVIDENCIAS -> Warning
    StatusChamado.REPRODUZIDO -> Amber
    StatusChamado.NAO_REPRODUZIDO -> MaterialTheme.colorScheme.outline
    StatusChamado.DUPLICADO -> MaterialTheme.colorScheme.outline
    StatusChamado.PRIORIZADO -> Info
    StatusChamado.EM_DESENVOLVIMENTO -> Warning
    StatusChamado.AGUARDANDO_CODE_REVIEW -> DeepPurple
    StatusChamado.EM_QA_INTERNO -> Amber
    StatusChamado.AGUARDANDO_BUILD -> Warning
    StatusChamado.DISPONIVEL_EM_BUILD -> Success
    StatusChamado.VALIDADO -> Success
    StatusChamado.CONCLUIDO -> MaterialTheme.colorScheme.outline
    StatusChamado.REABERTO -> Error
    StatusChamado.CANCELADO -> Error
    // Legado
    StatusChamado.EM_ANALISE -> DeepPurple
    StatusChamado.EM_PROGRESSO -> Warning
    StatusChamado.AGUARDANDO_USUARIO -> Amber
    StatusChamado.RESOLVIDO -> Success
    StatusChamado.FECHADO -> MaterialTheme.colorScheme.outline
}

@Preview(showBackground = true)
@Composable
fun ChamadoListItemPreview() {
    val sampleChamado = Chamado(
        id = 1,
        identificador = "MP-CRASH-011",
        titulo = "App fecha ao clicar em Ajuda",
        descricao = "Crash ao abrir a tela de ajuda.",
        tipo = TipoChamado.CRASH,
        severidade = SeveridadeChamado.S0_BLOQUEANTE,
        status = StatusChamado.ABERTO,
        prioridade = PrioridadeChamado.P0_AGORA,
        empregoId = null,
        usuarioEmail = "qa@meuponto.internal",
        usuarioNome = "QA",
        resposta = null,
        criadoEm = LocalDateTime.now().minusDays(2),
        atualizadoEm = LocalDateTime.now()
    )
    MaterialTheme {
        ChamadoListItem(chamado = sampleChamado) {}
    }
}
