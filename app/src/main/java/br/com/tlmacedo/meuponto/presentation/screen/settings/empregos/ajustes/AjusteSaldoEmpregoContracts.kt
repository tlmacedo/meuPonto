package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ListarAjustesUseCase
import java.time.LocalDate

data class AjusteSaldoEmpregoUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val empregoApelido: String = "",
    val ajustes: List<AjusteSaldo> = emptyList(),
    val resumo: ListarAjustesUseCase.ResumoAjustes? = null,
    val ajusteParaExcluir: AjusteSaldo? = null,
    val mostrarDialogNovo: Boolean = false,
    val mostrarDialogEditar: Boolean = false,
    val ajusteEmEdicao: AjusteSaldo? = null,
    val formData: LocalDate = LocalDate.now(),
    val formHoras: Int = 0,
    val formMinutos: Int = 0,
    val formIsCredito: Boolean = true,
    val formTipo: TipoAjusteSaldo = TipoAjusteSaldo.MANUAL,
    val formJustificativa: String = "",
    val formErro: String? = null,
) {
    val formMinutosTotal: Int
        get() = (formHoras * 60 + formMinutos).let { if (formIsCredito) it else -it }

    val podeSalvarForm: Boolean
        get() = (formHoras > 0 || formMinutos > 0) &&
            formJustificativa.length >= 10 &&
            formJustificativa.length <= 500
}

sealed interface AjusteSaldoEmpregoAction {
    data object NovoAjuste : AjusteSaldoEmpregoAction
    data class EditarAjuste(val ajuste: AjusteSaldo) : AjusteSaldoEmpregoAction
    data class SolicitarExclusao(val ajuste: AjusteSaldo) : AjusteSaldoEmpregoAction
    data object ConfirmarExclusao : AjusteSaldoEmpregoAction
    data object CancelarExclusao : AjusteSaldoEmpregoAction
    data object FecharDialog : AjusteSaldoEmpregoAction
    data object SalvarAjuste : AjusteSaldoEmpregoAction
    data class AlterarData(val data: LocalDate) : AjusteSaldoEmpregoAction
    /** Duração total do ajuste em minutos (sem sinal); o ViewModel separa em horas e minutos. */
    data class AlterarDuracao(val minutos: Int) : AjusteSaldoEmpregoAction
    data class AlterarIsCredito(val credito: Boolean) : AjusteSaldoEmpregoAction
    data class AlterarTipo(val tipo: TipoAjusteSaldo) : AjusteSaldoEmpregoAction
    data class AlterarJustificativa(val texto: String) : AjusteSaldoEmpregoAction
}

sealed interface AjusteSaldoEmpregoEvent {
    data class MostrarMensagem(val mensagem: String) : AjusteSaldoEmpregoEvent
    data object Voltar : AjusteSaldoEmpregoEvent
}
