// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/foto/DocumentScannerWrapper.kt
package br.com.tlmacedo.meuponto.util.foto

import android.app.Activity
import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import br.com.tlmacedo.meuponto.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_JPEG
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentScannerWrapper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val options = GmsDocumentScannerOptions.Builder()
        .setGalleryImportAllowed(true)
        .setPageLimit(1)
        .setResultFormats(RESULT_FORMAT_JPEG)
        .setScannerMode(SCANNER_MODE_FULL)
        .build()

    private val scanner = GmsDocumentScanning.getClient(options)

    /**
     * Verifica se o Google Play Services está disponível e atualizado para usar o Scanner.
     */
    fun isScannerAvailable(): Boolean {
        val resultCode = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        return resultCode == ConnectionResult.SUCCESS
    }

    fun startScan(
        activity: Activity,
        scannerLauncher: ActivityResultLauncher<IntentSenderRequest>,
        onFailure: (Exception) -> Unit = {}
    ) {
        if (!isScannerAvailable()) {
            onFailure(Exception(context.getString(R.string.foto_erro_scanner)))
            return
        }

        scanner.getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e ->
                Timber.e(e, "Erro ao iniciar scanner de documentos")
                onFailure(e)
            }
    }
}
