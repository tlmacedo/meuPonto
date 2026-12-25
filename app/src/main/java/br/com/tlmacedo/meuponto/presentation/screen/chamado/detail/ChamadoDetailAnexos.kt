package br.com.tlmacedo.meuponto.presentation.screen.chamado.detail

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.FotoFormato
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.io.File
import java.net.URLConnection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AttachmentItem(fileName: String, onClick: () -> Unit = {}) {
    val file = File(fileName)
    LinhaAnexo(
        info = buildChamadoAttachmentInfo(fileName),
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
    val infos = anexos.map { buildChamadoAttachmentInfo(it) }
    val tamanhoTotal = infos.sumOf { it.tamanhoBytes.coerceAtLeast(0L) }

    CartaoLeitura {
        TituloCartao(IconesApp.Anexo, "Anexos")
        Text(
            text = "${infos.size} ${pluralAnexo(infos.size)} • ${formatarTamanhoArquivoChamado(tamanhoTotal)} no total",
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
                    contentDescription = "Preview do anexo ${info.nome}",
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
                contentDescription = "Abrir ${info.nome}",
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

internal fun buildChamadoAttachmentInfo(path: String): ChamadoAttachmentInfo {
    val file = File(path)
    val exists = file.exists()
    val nome = file.name.ifBlank { path.substringAfterLast('/').ifBlank { "arquivo" } }
    val extensao = file.extension.ifBlank { "arquivo" }.uppercase()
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
        isImage -> "Imagem $extensao"
        isVideo -> "Vídeo $extensao"
        else -> "Arquivo $extensao"
    }
    val tamanhoTexto = formatarTamanhoArquivoChamado(tamanho)
    val duracaoTexto = duracaoVideo?.let { " • $it" }.orEmpty()
    val dataTexto = data?.let { "Criado/alterado em $it" } ?: "Data indisponível"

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
        statusLocal = if (exists) "Disponível neste aparelho" else "Arquivo não encontrado neste aparelho"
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

private fun formatarTamanhoArquivoChamado(bytes: Long): String {
    if (bytes <= 0L) return "0 B"

    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    return when {
        bytes < 1024L -> "$bytes B"
        kb < 1024.0 -> "${formatarUmaCasaChamado(kb)} KB"
        mb < 1024.0 -> "${formatarUmaCasaChamado(mb)} MB"
        else -> "${formatarUmaCasaChamado(gb)} GB"
    }
}

private fun formatarUmaCasaChamado(valor: Double): String =
    java.lang.String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f", valor)

private fun pluralAnexo(quantidade: Int): String =
    if (quantidade == 1) "anexo" else "anexos"
