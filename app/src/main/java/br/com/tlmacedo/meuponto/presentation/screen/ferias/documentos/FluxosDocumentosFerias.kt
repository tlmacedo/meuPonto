// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/FluxosDocumentosFerias.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R

/** Decisões de fluxo da janela de documentos, sem depender de Compose (testáveis na JVM). */
object FluxosDocumentosFerias {

    @StringRes
    val MENSAGEM_SEM_LEITOR_PDF: Int = R.string.ferias_docs_sem_leitor_pdf

    /**
     * "Digitalizar documento": usa o escaneador quando disponível; se não estiver (sem Google Play
     * Services) ou falhar ao iniciar, cai na câmera comum.
     */
    fun digitalizar(
        escaneadorDisponivel: Boolean,
        iniciarEscaneador: (aoFalhar: () -> Unit) -> Unit,
        abrirCamera: () -> Unit
    ) {
        if (!escaneadorDisponivel) {
            abrirCamera()
            return
        }
        iniciarEscaneador { abrirCamera() }
    }

    /** "Abrir no leitor": sem aplicativo que abra o PDF, avisa em vez de quebrar. */
    fun abrirNoLeitor(
        iniciar: (Intent) -> Unit,
        intent: Intent,
        aoFalhar: (Int) -> Unit
    ) {
        try {
            iniciar(intent)
        } catch (e: ActivityNotFoundException) {
            aoFalhar(MENSAGEM_SEM_LEITOR_PDF)
        }
    }
}
