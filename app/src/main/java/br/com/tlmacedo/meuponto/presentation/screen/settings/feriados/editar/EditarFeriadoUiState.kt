package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import java.time.LocalDate
import java.time.MonthDay

data class EditarFeriadoUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val feriadoId: Long? = null,
    val nome: String = "",
    val tipo: TipoFeriado = TipoFeriado.NACIONAL,
    val recorrencia: RecorrenciaFeriado = RecorrenciaFeriado.ANUAL,
    val abrangencia: AbrangenciaFeriado = AbrangenciaFeriado.GLOBAL,
    val diaMes: MonthDay? = null,
    val dataEspecifica: LocalDate? = null,
    val uf: String? = null,
    val municipio: String? = null,
    val empregoSelecionado: Emprego? = null,
    val observacao: String = "",
    val ativo: Boolean = true,
    val showEmpregoSelector: Boolean = false,
    val showUfSelector: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val nomeError: String? = null,
    val dataError: String? = null,
    val ufError: String? = null,
    val municipioError: String? = null,
    val empregoError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val shouldNavigateBack: Boolean = false,
    val empregosDisponiveis: List<Emprego> = emptyList(),
    val empregoApelido: String = "",
    val empregoLogo: String? = null,
    /** Evento como foi carregado/gravado (só na edição); a contagem de alterações compara contra ele. */
    val salvo: FeriadoSalvo? = null
) {
    val isEditing: Boolean get() = feriadoId != null

    @get:StringRes
    val screenTitle: Int
        get() = if (isEditing) R.string.config_editar_evento_do_calendario else R.string.config_novo_evento_do_calendario

    @get:StringRes
    val tipoDescricao: Int
        get() = when (tipo.name) {
            "NACIONAL" -> R.string.config_valido_nacional
            "ESTADUAL" -> R.string.config_valido_estado
            "MUNICIPAL" -> R.string.config_valido_municipio
            "PONTO_FACULTATIVO" -> R.string.config_ponto_facultativo_opcional
            else -> R.string.config_feriado
        }

    val showUfField: Boolean get() = tipo.name == "ESTADUAL" || tipo.name == "MUNICIPAL"

    val showMunicipioField: Boolean get() = tipo.name == "MUNICIPAL"

    val showEmpregoField: Boolean get() = abrangencia.name == "EMPREGO_ESPECIFICO"

    val isFormValid: Boolean
        get() {
            if (nome.isBlank()) return false
            /*
             * Dia ponte é um evento móvel do calendário, normalmente definido ano a ano.
             * Mantê-lo como recorrência anual fixa pode aplicar a folga em datas erradas
             * nos próximos anos.
             */
            if (tipo == TipoFeriado.PONTE && recorrencia == RecorrenciaFeriado.ANUAL) return false
            if (recorrencia.name == "ANUAL" && diaMes == null) return false
            if (recorrencia.name == "UNICO" && dataEspecifica == null) return false
            if ((tipo.name == "ESTADUAL" || tipo.name == "MUNICIPAL") && uf.isNullOrBlank()) return false
            if (tipo.name == "MUNICIPAL" && municipio.isNullOrBlank()) return false
            if (abrangencia.name == "EMPREGO_ESPECIFICO" && empregoSelecionado == null) return false
            return true
        }

    val ufList: List<String> = listOf(
        "AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG",
        "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO"
    )
}
