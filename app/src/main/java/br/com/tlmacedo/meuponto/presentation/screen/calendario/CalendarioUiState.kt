// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/calendario/CalendarioUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.calendario

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import java.time.YearMonth

/** Camadas filtráveis da tela Calendário unificada. */
enum class CamadaCalendario(val label: String) {
    DIAS_LETIVOS("Dias letivos"),
    FERIADOS("Feriados"),
    AUSENCIAS("Ausências"),
    TODOS("Todos")
}

data class CalendarioUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val nomeEmprego: String? = null,
    val camadasAtivas: Set<CamadaCalendario> = setOf(CamadaCalendario.TODOS),
    val visualizacaoLista: Boolean = false,
    val mesMaisAntigoCarregado: YearMonth = YearMonth.now(),
    val mesMaisRecenteCarregado: YearMonth = YearMonth.now(),
    val diasHistorico: List<InfoDiaHistorico> = emptyList(),
    /** Todos os feriados, inclusive inativos (para permitir reativação no modo lista). */
    val feriados: List<Feriado> = emptyList(),
    val ausencias: List<Ausencia> = emptyList(),
    val mostrarDialogoImportacao: Boolean = false,
    val importacaoEmAndamento: Boolean = false,
    /** Mensagem transitória (snackbar) de resultado de importação/atualização. */
    val mensagem: String? = null
) {
    /**
     * Meses carregados, do mais antigo (topo) ao mais recente/futuro (fundo) —
     * mesma ordem cronológica ascendente usada pelo calendário do Histórico.
     */
    val mesesCarregados: List<YearMonth>
        get() = generateSequence(mesMaisAntigoCarregado) { it.plusMonths(1) }
            .takeWhile { it <= mesMaisRecenteCarregado }
            .toList()

    val podeAvancarMes: Boolean
        get() = mesMaisRecenteCarregado < YearMonth.now().plusYears(1)

    /**
     * true quando o FAB deve criar diretamente o tipo (exatamente uma camada
     * específica ativa); false quando deve abrir o menu de escolha.
     */
    val fabCriaDiretamente: Boolean
        get() = camadasAtivas.size == 1 &&
            (camadasAtivas.contains(CamadaCalendario.FERIADOS) ||
                camadasAtivas.contains(CamadaCalendario.AUSENCIAS))
}
