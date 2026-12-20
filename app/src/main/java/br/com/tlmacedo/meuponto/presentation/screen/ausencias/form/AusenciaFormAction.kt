// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/form/AusenciaFormAction.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.ModoPeriodo
import java.time.LocalDate
import java.time.LocalTime

/**
 * Ações do formulário de ausência.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 6.1.0 - Adicionado SelecionarTipoFolga
 */
sealed interface AusenciaFormAction {
    // ========================================================================
    // TIPO DE AUSÊNCIA
    // ========================================================================
    data class SelecionarTipo(val tipo: TipoAusencia) : AusenciaFormAction
    data class SelecionarTipoFolga(val tipoFolga: TipoFolga) : AusenciaFormAction
    data object AbrirTipoSelector : AusenciaFormAction
    data object FecharTipoSelector : AusenciaFormAction

    // ========================================================================
    // PERÍODO
    // ========================================================================
    data class SelecionarModoPeriodo(val modo: ModoPeriodo) : AusenciaFormAction
    data class SelecionarDataInicio(val data: LocalDate) : AusenciaFormAction
    data class SelecionarDataFim(val data: LocalDate) : AusenciaFormAction
    data class AtualizarQuantidadeDias(val dias: Int) : AusenciaFormAction
    data object AbrirDatePickerInicio : AusenciaFormAction
    data object FecharDatePickerInicio : AusenciaFormAction
    data object AbrirDatePickerFim : AusenciaFormAction
    data object FecharDatePickerFim : AusenciaFormAction

    // ========================================================================
    // HORÁRIOS (DECLARAÇÃO)
    // ========================================================================
    data class SelecionarHoraInicio(val hora: LocalTime) : AusenciaFormAction
    data class AtualizarDuracaoDeclaracao(val horas: Int, val minutos: Int) : AusenciaFormAction
    data class AtualizarDuracaoAbono(val horas: Int, val minutos: Int) : AusenciaFormAction
    data object AbrirTimePickerInicio : AusenciaFormAction
    data object FecharTimePickerInicio : AusenciaFormAction
    data object AbrirDuracaoDeclaracaoPicker : AusenciaFormAction
    data object FecharDuracaoDeclaracaoPicker : AusenciaFormAction
    data object AbrirDuracaoAbonoPicker : AusenciaFormAction
    data object FecharDuracaoAbonoPicker : AusenciaFormAction

    // ========================================================================
    // PERÍODO AQUISITIVO (FERIAS)
    // ========================================================================
    data class SelecionarDataInicioPeriodoAquisitivo(val data: LocalDate) : AusenciaFormAction
    data class SelecionarDataFimPeriodoAquisitivo(val data: LocalDate) : AusenciaFormAction
    data object AbrirDatePickerInicioPeriodoAquisitivo : AusenciaFormAction
    data object FecharDatePickerInicioPeriodoAquisitivo : AusenciaFormAction
    data object AbrirDatePickerFimPeriodoAquisitivo : AusenciaFormAction
    data object FecharDatePickerFimPeriodoAquisitivo : AusenciaFormAction

    /** Seletor de ciclos reais (substitui o combo de strings quando há admissão). */
    data class SelecionarCicloFerias(val ciclo: CicloComSaldo) : AusenciaFormAction

    /** Edição de férias sem ciclo: liga a férias ao ciclo escolhido. */
    data class VincularAoCiclo(val ciclo: CicloComSaldo) : AusenciaFormAction

    // ========================================================================
    // TEXTOS
    // ========================================================================
    data class AtualizarDescricao(val descricao: String) : AusenciaFormAction
    data class AtualizarObservacao(val observacao: String) : AusenciaFormAction
    data class AtualizarPeriodoAquisitivo(val periodo: String) : AusenciaFormAction
    data class ToggleContadorFerias(val enabled: Boolean) : AusenciaFormAction

    // ========================================================================
    // ANEXO DE IMAGEM
    // ========================================================================
    data class SelecionarImagem(val uri: String, val nome: String?) : AusenciaFormAction
    data object RemoverImagem : AusenciaFormAction
    data object AbrirImagePicker : AusenciaFormAction
    data object FecharImagePicker : AusenciaFormAction
    data object AbrirCamera : AusenciaFormAction
    data class OnCameraCaptureResult(val success: Boolean) : AusenciaFormAction
    data object AbrirGaleria : AusenciaFormAction
    data object AbrirDeleteImagemDialog : AusenciaFormAction
    data object FecharDeleteImagemDialog : AusenciaFormAction
    data object ConfirmarDeleteImagem : AusenciaFormAction
    data object AbrirImagemFullScreen : AusenciaFormAction
    data object FecharImagemFullScreen : AusenciaFormAction

    // ========================================================================
    // ABONO AUTOMÁTICO
    // ========================================================================
    data object ToggleAbonoAutoCompletar : AusenciaFormAction

    // ========================================================================
    // AÇÕES PRINCIPAIS
    // ========================================================================
    data object Salvar : AusenciaFormAction

    /** Grava e volta; só volta se gravar (aviso de saída: "Salvar e sair"). */
    data object SalvarESair : AusenciaFormAction

    /** Descarta as alterações e releia a ausência gravada. */
    data object Descartar : AusenciaFormAction
    data object Cancelar : AusenciaFormAction
    data object LimparErro : AusenciaFormAction

    /** Confirma o aviso do art. 134 §3º (início na véspera de descanso/feriado) e registra. */
    data object ConfirmarInicioProximoDescanso : AusenciaFormAction
    data object CancelarConfirmacaoInicio : AusenciaFormAction
}
