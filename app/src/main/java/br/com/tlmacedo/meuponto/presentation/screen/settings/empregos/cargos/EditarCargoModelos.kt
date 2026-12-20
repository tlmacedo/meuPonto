package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import java.time.LocalDate

// Estado, ações e eventos da tela Editar cargo.

data class AjusteFormItem(
    val id: Long = 0L,
    val tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE,
    val dataAjuste: LocalDate,
    val valorCentavos: Long? = null,
    val percentual: Double? = null,
    val observacao: String? = null,
    /** Salário vigente imediatamente antes deste ajuste (calculado). */
    val baseVigente: Double = 0.0,
    /** Preenchido quando o valor gravado não bate com percentual × base (calculado). */
    val divergencia: CalculosSalariais.DivergenciaCascata? = null
)

data class EditarCargoUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isNovoCargo: Boolean = true,
    val nomeEmprego: String = "",
    val empregoLogo: String? = null,
    val cargoId: Long = 0L,
    val funcao: String = "",
    val funcaoErro: String? = null,
    val salarioInicialCentavos: Long? = null,
    val salarioErro: String? = null,
    val dataInicio: LocalDate? = null,
    val dataInicioErro: String? = null,
    val dataFim: LocalDate? = null,
    val isCargoAtual: Boolean = true,
    val ajustes: List<AjusteFormItem> = emptyList(),
    val formularioValido: Boolean = false,
    /** Cargo como foi carregado (só na edição); a contagem de alterações compara contra ele. */
    val salvo: CargoSalvo? = null
) {
    val totalDivergencias: Int get() = ajustes.count { it.divergencia != null }
}

// ════════════════════════════════════════════════════════════════════════════════
// ACTIONS
// ════════════════════════════════════════════════════════════════════════════════

sealed interface EditarCargoAction {
    data class AlterarFuncao(val valor: String) : EditarCargoAction
    data class AlterarSalarioInicial(val centavos: Long?) : EditarCargoAction
    data class AlterarDataInicio(val data: LocalDate) : EditarCargoAction
    data class AlterarDataFim(val data: LocalDate?) : EditarCargoAction
    data class ToggleCargoAtual(val isAtual: Boolean) : EditarCargoAction
    data class AdicionarAjuste(val tipo: TipoAjusteSalarial) : EditarCargoAction
    data class RemoverAjuste(val index: Int) : EditarCargoAction
    data class AlterarDataAjuste(val index: Int, val data: LocalDate) : EditarCargoAction
    data class AlterarTipoAjuste(val index: Int, val tipo: TipoAjusteSalarial) : EditarCargoAction
    data class AlterarPercentualAjuste(val index: Int, val percentual: Double?) : EditarCargoAction
    data class AlterarValorAjuste(val index: Int, val centavos: Long?) : EditarCargoAction
    data object Salvar : EditarCargoAction
    data object SalvarESair : EditarCargoAction
    data object Descartar : EditarCargoAction
    data object Cancelar : EditarCargoAction
}

// ════════════════════════════════════════════════════════════════════════════════
// EVENTS
// ════════════════════════════════════════════════════════════════════════════════

sealed interface EditarCargoEvent {
    data class SalvoComSucesso(val mensagem: String) : EditarCargoEvent
    data class MostrarErro(val mensagem: String) : EditarCargoEvent

    /** Edição gravada: a tela continua aberta (a barra de salvar some). */
    data class Salvo(val mensagem: String) : EditarCargoEvent
    data object Voltar : EditarCargoEvent
}
