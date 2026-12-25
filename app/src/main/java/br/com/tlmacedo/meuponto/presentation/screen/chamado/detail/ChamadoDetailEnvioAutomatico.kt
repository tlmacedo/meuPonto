package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.list.SyncStatusLabel
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import java.time.Instant
import java.time.LocalDateTime

/**
 * Card principal quando o chamado está no fluxo online: o envio ao suporte é
 * automático (outbox + WorkManager). O usuário só acompanha o estado e pode
 * forçar um ciclo de sync manualmente.
 */
@Composable
fun EnvioAutomaticoCard(
    chamado: Chamado,
    sincronizando: Boolean = false,
    pendenciasSync: Int = 0,
    onSincronizarAgora: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Envio automático",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            SyncStatusLabel(
                syncStatus = chamado.syncStatus,
                verificadoCompletoEm = chamado.verificadoCompletoEm,
                estadoVerificacaoIntegridade = chamado.estadoVerificacaoIntegridade,
                detalheVerificacaoIntegridade = chamado.detalheVerificacaoIntegridade,
            )

            Text(
                text = when (chamado.syncStatus) {
                    "PENDING" -> "Seu chamado foi salvo neste aparelho e será enviado à equipe assim que houver conexão com o servidor. Você não precisa fazer nada."
                    "ERROR" -> "O último envio falhou, mas o aplicativo continuará tentando automaticamente. Você também pode tentar agora."
                    "CONFLICT" -> "O aplicativo está reconfirmando automaticamente o vínculo deste chamado com o backend."
                    else -> "Este chamado é acompanhado automaticamente: mudanças de status e respostas da equipe aparecem aqui sem necessidade de trocar arquivos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (
                chamado.syncStatus == "SYNCED" &&
                chamado.estadoVerificacaoIntegridade == "DIVERGENTE"
            ) {
                Text(
                    text = "O suporte já recebeu o chamado. O aplicativo está reconferindo diagnóstico e anexos automaticamente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (pendenciasSync > 0) {
                Text(
                    text = if (pendenciasSync == 1) {
                        "1 operação aguardando envio"
                    } else {
                        "$pendenciasSync operações aguardando envio"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            chamado.codigoPublico?.takeIf { it != chamado.identificador }?.let { codigo ->
                Text(
                    text = "Código no suporte: $codigo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            chamado.recebidoEmRemoto?.let { recebidoEm ->
                Text(
                    text = "Recebido pelo suporte em ${formatarDataRemota(recebidoEm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            chamado.atualizadoEmRemoto?.let { atualizadoEm ->
                Text(
                    text = "Última atualização no suporte em ${formatarDataRemota(atualizadoEm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onSincronizarAgora,
                enabled = !sincronizando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sincronizando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = IconesApp.Reiniciar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (sincronizando) "Sincronizando..." else "Sincronizar agora")
            }
        }
    }
}

/** Formata datas do backend (Instant ISO com zona ou LocalDateTime cru) no fuso do aparelho. */
private fun formatarDataRemota(valor: String): String =
    UserDateTimeFormatter.formatRemote(valor)

/** Expansor discreto que esconde o fluxo manual de ZIP quando o envio é automático. */
@Composable
fun OpcoesAvancadasZip(content: @Composable () -> Unit) {
    var expandido by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = { expandido = !expandido },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (expandido) "Ocultar opções avançadas (pacote ZIP)" else "Opções avançadas (pacote ZIP)",
                style = MaterialTheme.typography.labelMedium
            )
        }

        if (expandido) {
            content()
        }
    }
}
