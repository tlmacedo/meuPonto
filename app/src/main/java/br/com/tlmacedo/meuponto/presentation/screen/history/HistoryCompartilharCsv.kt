// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCompartilharCsv.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.R
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import timber.log.Timber
import java.io.File
import java.io.IOException

/**
 * Grava o CSV no cache e abre o compartilhamento do sistema. Falha de gravação, arquivo fora do
 * `file_paths` do provider, permissão negada ou ausência de app para compartilhar vai ao log e avisa
 * o usuário por [onErro], com texto fixo (nenhuma delas pode derrubar o coletor de eventos).
 */
internal fun compartilharCsv(
    context: Context,
    evento: HistoryUiEvent.CompartilharCsv,
    assunto: String,
    onErro: (String) -> Unit
) {
    try {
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

        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.historico_compartilhar_relatorio)))
    } catch (e: IOException) {
        Timber.e(e, "Erro ao gravar o CSV para compartilhar")
        onErro(context.getString(R.string.historico_erro_compartilhar_csv))
    } catch (e: ActivityNotFoundException) {
        Timber.e(e, "Nenhum app para compartilhar o CSV")
        onErro(context.getString(R.string.historico_erro_compartilhar_csv))
    } catch (e: IllegalArgumentException) {
        // FileProvider.getUriForFile: arquivo fora das pastas declaradas em file_paths ou provider ausente.
        Timber.e(e, "FileProvider não cobre o CSV a compartilhar")
        onErro(context.getString(R.string.historico_erro_compartilhar_csv))
    } catch (e: SecurityException) {
        Timber.e(e, "Permissão negada ao abrir o compartilhamento do CSV")
        onErro(context.getString(R.string.historico_erro_compartilhar_csv))
    }
}
