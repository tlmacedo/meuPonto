package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

import android.content.res.Resources
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.FotoFormato
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import java.io.File
import java.net.URLConnection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AttachmentItem(fileName: String, onClick: () -> Unit = {}) {
    val file = File(fileName)
    LinhaAnexo(
        info = buildChamadoAttachmentInfo(LocalContext.current.resources, fileName),
        onClick = {
            if (file.exists()) {
                onClick()
            }
        }
    )
}

/** Cartão neutro "Anexos": uma linha por arquivo, com miniatura de 44dp e ícone de abrir. */
@Composable
internal fun ChamadoAttachmentsSection(
    anexos: List<String>,
    onAbrirAnexo: (File) -> Unit
) {
    val resources = LocalContext.current.resources
    val infos = anexos.map { buildChamadoAttachmentInfo(resources, it) }
    val tamanhoTotal = infos.sumOf { it.tamanhoBytes.coerceAtLeast(0L) }

    CartaoLeitura {
        TituloCartao(IconesApp.Anexo, stringResource(R.string.chamado_busca_campo_anexos))
        Text(
            text = pluralStringResource(
                R.plurals.chamado_anexos_total,
                formaPlural(infos.size),
                infos.size,
                formatarTamanhoArquivoChamado(resources, tamanhoTotal),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        infos.forEachIndexed { indice, info ->
            if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaAnexo(
                info = info,
                onClick = {
                    if (info.exists) {
                        onAbrirAnexo(info.file)
                    }
                }
            )
        }
    }
}

/** Linha de anexo; anexo ausente neste aparelho NÃO é clicável e fica atenuado. */
@Composable
private fun LinhaAnexo(
    info: ChamadoAttachmentInfo,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = info.exists, onClick = onClick, role = Role.Button),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            if (info.isImage && info.exists) {
                LocalImage(
                    imagePath = info.path,
                    contentDescription = stringResource(R.string.chamado_preview_anexo, info.nome),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (info.isImage) IconesApp.Imagem else IconesApp.Documento,
                        contentDescription = null,
                        tint = acentoSecundario().copy(alpha = if (info.exists) 1f else 0.5f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = info.nome,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = info.resumo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = info.statusLocal,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (info.exists) {
            Icon(
                imageVector = IconesApp.AbrirExterno,
                contentDescription = stringResource(R.string.chamado_abrir_anexo, info.nome),
                tint = acentoSecundario(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

internal data class ChamadoAttachmentInfo(
    val path: String,
    val file: File,
    val nome: String,
    val extensao: String,
    val isImage: Boolean,
    val isVideo: Boolean,
    val exists: Boolean,
    val tamanhoBytes: Long,
    val duracaoVideo: String?,
    val criadoOuModificadoEm: String?,
    val resumo: String,
    val statusLocal: String
)

internal fun buildChamadoAttachmentInfo(resources: Resources, path: String): ChamadoAttachmentInfo {
    val file = File(path)
    val exists = file.exists()
    val arquivo = resources.getString(R.string.chamado_anexo_arquivo)
    val nome = file.name.ifBlank { path.substringAfterLast('/').ifBlank { arquivo } }
    val extensao = file.extension.ifBlank { arquivo }.uppercase()
    val mimeType = URLConnection.guessContentTypeFromName(file.name)
    val isImage = FotoFormato.fromExtensao(file.extension) != null
    val isVideo = mimeType?.startsWith("video/") == true ||
            file.extension.lowercase() in setOf("mp4", "mov", "mkv", "webm", "3gp")
    val tamanho = if (exists) file.length() else 0L
    val duracaoVideo = if (exists && isVideo) obterDuracaoVideoChamado(file) else null

    val data = if (exists && file.lastModified() > 0L) {
        Instant.ofEpochMilli(file.lastModified())
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
    } else {
        null
    }

    val tipo = when {
        isImage -> resources.getString(R.string.chamado_anexo_tipo_imagem, extensao)
        isVideo -> resources.getString(R.string.chamado_anexo_tipo_video, extensao)
        else -> resources.getString(R.string.chamado_anexo_tipo_arquivo, extensao)
    }
    val tamanhoTexto = formatarTamanhoArquivoChamado(resources, tamanho)
    val duracaoTexto = duracaoVideo?.let { " • $it" }.orEmpty()
    val dataTexto = data?.let { resources.getString(R.string.chamado_anexo_data, it) }
        ?: resources.getString(R.string.chamado_anexo_data_indisponivel)

    return ChamadoAttachmentInfo(
        path = path,
        file = file,
        nome = nome,
        extensao = extensao,
        isImage = isImage,
        isVideo = isVideo,
        exists = exists,
        tamanhoBytes = tamanho,
        duracaoVideo = duracaoVideo,
        criadoOuModificadoEm = data,
        resumo = "$tipo • $tamanhoTexto$duracaoTexto • $dataTexto",
        statusLocal = resources.getString(
            if (exists) R.string.chamado_anexo_disponivel else R.string.chamado_anexo_ausente
        )
    )
}

private fun obterDuracaoVideoChamado(file: File): String? =
    runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val duracaoMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: return@runCatching null

            formatarDuracaoVideoChamado(duracaoMs)
        } finally {
            retriever.release()
        }
    }.getOrNull()

private fun formatarDuracaoVideoChamado(duracaoMs: Long): String {
    val totalSegundos = (duracaoMs / 1000L).coerceAtLeast(0L)
    val horas = totalSegundos / 3600L
    val minutos = (totalSegundos % 3600L) / 60L
    val segundos = totalSegundos % 60L

    return if (horas > 0L) {
        "%d:%02d:%02d".format(horas, minutos, segundos)
    } else {
        "%02d:%02d".format(minutos, segundos)
    }
}

private fun formatarTamanhoArquivoChamado(resources: Resources, bytes: Long): String {
    if (bytes <= 0L) return resources.getString(R.string.chamado_tamanho_b, 0L)

    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        bytes < 1024L -> resources.getString(R.string.chamado_tamanho_b, bytes)
        kb < 1024.0 -> resources.getString(R.string.chamado_tamanho_kb, formatarUmaCasaChamado(kb))
        mb < 1024.0 -> resources.getString(R.string.chamado_tamanho_mb, formatarUmaCasaChamado(mb))
        else -> resources.getString(R.string.chamado_tamanho_gb, formatarUmaCasaChamado(gb))
    }
}

private fun formatarUmaCasaChamado(valor: Double): String =
    java.lang.String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f", valor)
