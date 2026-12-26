package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.screen.chamado.formatarDuracaoMetricaChamado
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.screen.chamado.metricasPrincipais
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Chamado da lista em cartão neutro (padrão C-80): status por ícone + texto (sem cor por status), prioridade e
 * anexos em etiquetas de contorno. Sem Hilt: capturável com dados de exemplo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChamadoListItem(
    chamado: Chamado,
    onItemClick: (Long) -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    val fonteGrande = LocalDensity.current.fontScale > 1.3f

    CartaoNeutro(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        onClick = { onItemClick(chamado.id) }
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Status (ícone + texto) e tempo de andamento; com fonte grande empilha em coluna.
            if (fonteGrande) {
                ChamadoStatusLinha(chamado.status)
                ChamadoMetricasResumo(chamado)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ChamadoStatusLinha(chamado.status, Modifier.weight(1f))
                    ChamadoMetricasResumo(chamado)
                }
            }

            Text(
                text = chamado.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "${chamado.identificador} • ${chamado.categoria.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EtiquetaContornoChamado(
                    texto = chamado.prioridade.label,
                    icone = chamado.prioridade.icone()
                )
                ChamadoAttachmentSummaryChip(chamado = chamado)
            }

            // Datas de criação e última atualização — sempre as duas, para deixar
            // claro (inclusive quando a ordenação é por atualização) por que um
            // chamado pode ter mudado de posição na lista.
            Text(
                text = stringResource(
                    R.string.chamado_item_datas,
                    chamado.criadoEm.format(formatter),
                    chamado.atualizadoEm.format(formatter),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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

/** Status do chamado: ícone do mapa único + rótulo, na cor neutra do tema (nunca por status). */
@Composable
private fun ChamadoStatusLinha(status: StatusChamado, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = status.icone(),
            contentDescription = null,
            tint = acentoSecundario(),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Etiqueta de contorno neutra (prioridade, anexos): ícone opcional + texto, sem fundo preenchido. */
@Composable
internal fun EtiquetaContornoChamado(
    texto: String,
    icone: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icone != null) {
                Icon(
                    imageVector = icone,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = acentoSecundario()
                )
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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

    EtiquetaContornoChamado(
        texto = pluralStringResource(
            R.plurals.chamado_anexos_resumo,
            formaPlural(anexos.size),
            anexos.size,
            formatarTamanhoAnexosChamadoList(LocalContext.current.resources, totalBytes),
        ),
        icone = IconesApp.Anexo
    )
}

private fun formatarTamanhoAnexosChamadoList(resources: Resources, bytes: Long): String {
    if (bytes <= 0L) return resources.getString(R.string.chamado_tamanho_b, 0L)

    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        bytes < 1024L -> resources.getString(R.string.chamado_tamanho_b, bytes)
        kb < 1024.0 -> resources.getString(R.string.chamado_tamanho_kb, formatarUmaCasaAnexosChamadoList(kb))
        mb < 1024.0 -> resources.getString(R.string.chamado_tamanho_mb, formatarUmaCasaAnexosChamadoList(mb))
        else -> resources.getString(R.string.chamado_tamanho_gb, formatarUmaCasaAnexosChamadoList(gb))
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
 *
 * Visual neutro (C-80): ícone + texto; pendência em warning, falha em erro, enviado em cor neutra. Nunca verde.
 */
@Composable
fun SyncStatusLabel(
    syncStatus: String,
    verificadoCompletoEm: String? = null,
    estadoVerificacaoIntegridade: String = "PENDENTE",
    detalheVerificacaoIntegridade: String? = null,
) {
    val aviso = MaterialTheme.appColors.warning
    val neutra = MaterialTheme.colorScheme.onSurfaceVariant
    val (texto, cor, icone) = when {
        syncStatus == "CONFLICT" ->
            Triple(R.string.chamado_sync_reconfirmando_vinculo, aviso, IconesApp.Atualizacao)
        syncStatus == "PENDING" && estadoVerificacaoIntegridade == "DIVERGENTE" ->
            Triple(R.string.chamado_sync_reconfirmando_conteudo, aviso, IconesApp.Atualizacao)
        syncStatus == "PENDING" -> Triple(R.string.chamado_sync_aguardando_envio, aviso, IconesApp.Atualizacao)
        syncStatus == "SYNCED" ->
            Triple(R.string.chamado_sync_enviado, neutra, IconesApp.UsarItem)
        syncStatus == "ERROR" ->
            Triple(R.string.chamado_sync_falha, MaterialTheme.colorScheme.error, IconesApp.Alerta)
        else -> return // LOCAL_ONLY: sem rótulo (fluxo ZIP/offline puro)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icone, contentDescription = null, tint = cor, modifier = Modifier.size(14.dp))
        Text(
            text = stringResource(texto),
            style = MaterialTheme.typography.labelSmall,
            color = cor
        )
    }
}

/**
 * Tempo(s) de andamento alinhado(s) à direita, na mesma linha do status do
 * card (CHM-20260721-15B78882) — espelha o indicador do Desktop. O timer de 60 s é mantido.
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
                    imageVector = if (rotulo == R.string.chamado_metrica_fechado_em) IconesApp.UsarItem else IconesApp.Ponto,
                    contentDescription = stringResource(rotulo),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = formatarDuracaoMetricaChamado(LocalContext.current.resources, valorMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Rótulo de status em etiqueta neutra (ícone + texto). O parâmetro [color] é mantido só por compatibilidade
 * com chamadores antigos e é ignorado: status não tem cor própria.
 */
@Composable
fun StatusChip(status: StatusChamado, @Suppress("UNUSED_PARAMETER") color: Color = Color.Unspecified) {
    EtiquetaContornoChamado(texto = status.label, icone = status.icone())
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
