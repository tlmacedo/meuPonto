// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCompartilharCsv.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Grava o CSV no cache e abre o compartilhamento do sistema. */
internal fun compartilharCsv(context: Context, evento: HistoryUiEvent.CompartilharCsv, assunto: String) {
    val file = File(context.cacheDir, evento.nomeArquivo)
    file.writeText(evento.csv)

    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, assunto)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Relatório"))
}
