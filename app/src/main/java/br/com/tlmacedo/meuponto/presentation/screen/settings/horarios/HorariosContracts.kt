// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/horarios/HorariosContracts.kt

package br.com.tlmacedo.meuponto.presentation.screen.settings.horarios

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada

data class HorariosUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val versaoJornadaId: Long = 0L,
    val empregoId: Long = 0L,
    val empregoApelido: String? = null,
    val empregoLogo: String? = null,
    val versaoDescricao: String = "",
    val versaoJornada: VersaoJornada? = null,
    val horarios: List<HorarioDiaSemana> = emptyList(),
    val horarioEmEdicao: HorarioDiaSemana? = null,
    val mostrarDialogEdicao: Boolean = false,
    val mostrarDialogCopiar: Boolean = false,
    val diaSelecionadoParaCopiar: DiaSemana? = null,
    val errorMessage: String? = null
) {
    val totalCargaHorariaSemanal: Int
        get() = horarios.filter { it.ativo }.sumOf { it.cargaHorariaMinutos }

    val totalCargaHorariaSemanalFormatada: String
        get() {
            val horas = totalCargaHorariaSemanal / 60
            val minutos = totalCargaHorariaSemanal % 60
            return String.format("%02d:%02d", horas, minutos)
        }

    val diasAtivos: Int
        get() = horarios.count { it.ativo }

    val temAlteracoesPendentes: Boolean
        get() = horarioEmEdicao != null
}

sealed interface HorariosAction {
    data object Recarregar : HorariosAction
    data class SelecionarDia(val horario: HorarioDiaSemana) : HorariosAction
    data class ToggleAtivo(val diaSemana: DiaSemana) : HorariosAction
    data class SalvarHorario(val horario: HorarioDiaSemana) : HorariosAction
    data object FecharDialogEdicao : HorariosAction
    data class AbrirDialogCopiar(val diaSemana: DiaSemana) : HorariosAction
    data object FecharDialogCopiar : HorariosAction
    data class CopiarParaDias(val diasDestino: List<DiaSemana>) : HorariosAction
    data object LimparErro : HorariosAction
}

sealed interface HorariosEvent {
    data class MostrarMensagem(val mensagem: String) : HorariosEvent
    data object Voltar : HorariosEvent
}
