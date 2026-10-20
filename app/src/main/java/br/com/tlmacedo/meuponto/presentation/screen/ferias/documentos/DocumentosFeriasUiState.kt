// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/DocumentosFeriasUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias

/** Arquivo recebido (câmera, escaneador ou seletor) esperando o usuário escolher tipo e nome. */
data class DocumentoPendente(
    val uri: Uri,
    val tipoSugerido: TipoDocumentoFerias
)

data class DocumentosFeriasUiState(
    val carregando: Boolean = true,
    val ausenciaId: Long = 0,
    val documentos: List<DocumentoFerias> = emptyList(),
    val adicionando: Boolean = false,
    val mensagem: String? = null,
    val documentoAberto: DocumentoFerias? = null,
    val pendente: DocumentoPendente? = null
)
