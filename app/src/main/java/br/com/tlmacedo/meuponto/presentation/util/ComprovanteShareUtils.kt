package br.com.tlmacedo.meuponto.presentation.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.util.foto.ExifDataWriter
import br.com.tlmacedo.meuponto.util.foto.FotoExifMetadata
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

private fun uriParaArquivo(context: Context, file: File) =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

/**
 * Copia [original] para o cache e grava [metadata] como legenda EXIF na cópia,
 * sem alterar o arquivo original salvo pelo app. Em caso de falha (cópia ou
 * gravação EXIF), retorna o [original] para não impedir o compartilhamento.
 */
fun prepararArquivoParaCompartilhar(
    context: Context,
    original: File,
    exifWriter: ExifDataWriter,
    metadata: FotoExifMetadata
): File {
    return try {
        val copia = File(context.cacheDir, "share_${System.currentTimeMillis()}_${original.name}")
        original.inputStream().use { input ->
            FileOutputStream(copia).use { output -> input.copyTo(output) }
        }
        exifWriter.writeMetadata(copia, metadata)
        copia
    } catch (e: Exception) {
        Timber.e(e, "Falha ao preparar cópia com legenda EXIF para compartilhamento")
        original
    }
}

fun criarIntentCompartilhamento(context: Context, file: File, subject: String): Intent {
    val uri = uriParaArquivo(context, file)
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        clipData = ClipData.newUri(context.contentResolver, subject, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

fun criarIntentCompartilhamentoMultiplo(
    context: Context,
    files: List<File>,
    subject: String
): Intent {
    val uris = ArrayList(files.map { uriParaArquivo(context, it) })
    return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "image/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        clipData = ClipData.newUri(context.contentResolver, subject, uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/**
 * Intent para compartilhar um documento (imagem ou PDF) das férias com o MIME real do arquivo.
 * Usa sempre o URI do `FileProvider` (nunca o caminho interno) e concede leitura temporária.
 */
fun criarIntentCompartilhamentoDocumento(
    context: Context,
    file: File,
    mimeType: String,
    subject: String
): Intent {
    val uri = uriParaArquivo(context, file)
    return Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        clipData = ClipData.newUri(context.contentResolver, subject, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** Intent para abrir o documento no leitor do aparelho (URI do `FileProvider`, leitura temporária). */
fun criarIntentAbrirDocumento(context: Context, file: File, mimeType: String): Intent {
    val uri = uriParaArquivo(context, file)
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/**
 * Intent de "Compartilhar o dia" (CHM-20261110-DED31C20): o [texto] sempre vai em `EXTRA_TEXT`.
 * - sem fotos: `ACTION_SEND` de texto puro;
 * - 1 foto: `ACTION_SEND` de imagem (o texto vira legenda nos apps que suportam);
 * - 2+ fotos: `ACTION_SEND_MULTIPLE`. Atenção: alguns apps (WhatsApp) podem descartar o
 *   `EXTRA_TEXT` nesse modo; quem chama deve cobrir esse caso (ex.: copiar o texto).
 * Usa sempre URIs do `FileProvider` (nunca o caminho interno) com leitura temporária.
 */
fun criarIntentCompartilhamentoDia(context: Context, texto: String, fotos: List<File>): Intent {
    val assunto = context.getString(R.string.home_ponto_do_dia)
    val uris = ArrayList(fotos.map { uriParaArquivo(context, it) })
    val intent = when (uris.size) {
        0 -> Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        1 -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
    }
    return intent.apply {
        putExtra(Intent.EXTRA_TEXT, texto)
        putExtra(Intent.EXTRA_SUBJECT, assunto)
        if (uris.isNotEmpty()) {
            clipData = ClipData.newUri(context.contentResolver, assunto, uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
