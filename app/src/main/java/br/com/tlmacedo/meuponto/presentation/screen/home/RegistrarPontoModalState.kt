package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Estado do modal de registro de ponto (Unificado).
 *
 * @author Thiago
 * @since 12.0.0
 */
data class RegistrarPontoModalState(
    val dataHora: LocalDateTime,
    val dataCompetencia: LocalDate = dataHora.toLocalDate(),
    val nsr: String = "",
    val observacao: String = "",
    val fotoUri: Uri? = null,
    val fotoOrigem: FotoOrigem = FotoOrigem.NENHUMA,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val endereco: String? = null,
    val isSaving: Boolean = false,
    val isCapturingLocation: Boolean = false,
    val isProcessingOcr: Boolean = false,
    val ocrSucesso: Boolean = false,
    val ocrFalhou: Boolean = false,
    val confianca: Float = 0f,
    val nsrAutoFilled: Boolean = false,
    val horaAutoFilled: Boolean = false,
    val dataAutoFilled: Boolean = false,
    val showTimePicker: Boolean = false,
    val isObservacaoObrigatoria: Boolean = false,
    val erroLocalizacao: String? = null,
    /** Aviso em diálogo sobre o registro em andamento (trava de horário ou data). */
    val aviso: AvisoRegistro? = null
) {
    val horaFormatada: String
        get() = dataHora.format(DateFormatters.HORA)

    val dataFormatada: String
        get() = dataHora.format(DateFormatters.DATA)

    val isDiaSeguinte: Boolean
        get() = dataHora.toLocalDate().isAfter(dataCompetencia)
}
