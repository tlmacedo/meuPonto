// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/historicociclos/HistoricoCiclosUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import java.time.LocalDate

/**
 * Dia de saldo mais negativo e mais positivo dentro do período de um ciclo,
 * calculado sob demanda quando o ciclo é expandido no Histórico.
 */
data class ExtremosSaldoCiclo(
    val dataMaisNegativo: LocalDate?,
    val saldoMaisNegativoMinutos: Int?,
    val dataMaisPositivo: LocalDate?,
    val saldoMaisPositivoMinutos: Int?
)

/**
 * Estado da UI da tela de Histórico de Ciclos do Banco de Horas.
 *
 * @property ciclos Lista de ciclos do banco de horas
 * @property cicloExpandido ID do ciclo expandido (null se nenhum)
 * @property isLoading Indica se está carregando dados
 * @property errorMessage Mensagem de erro, se houver
 * @property empregoNome Nome do emprego atual
 * @property empregoApelido Apelido do emprego atual
 *
 * @author Thiago
 * @since 9.0.0
 */
data class HistoricoCiclosUiState(
    val ciclos: List<CicloBancoHoras> = emptyList(),
    val cicloExpandido: Int? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val empregoNome: String = "",
    val empregoApelido: String = "",
    val empregoLogo: String? = null,
    val extremosPorCiclo: Map<Int, ExtremosSaldoCiclo> = emptyMap(),
    val carregandoExtremos: Set<Int> = emptySet()
) {
    /**
     * Verifica se há ciclos para exibir.
     */
    val hasCiclos: Boolean
        get() = ciclos.isNotEmpty()

    /**
     * Retorna o ciclo atual (se existir).
     */
    val cicloAtual: CicloBancoHoras?
        get() = ciclos.firstOrNull { it.isCicloAtual }

    /**
     * Retorna apenas os ciclos históricos (fechados).
     */
    val ciclosHistoricos: List<CicloBancoHoras>
        get() = ciclos.filter { !it.isCicloAtual }

    /**
     * Total de ciclos fechados.
     */
    val totalCiclosFechados: Int
        get() = ciclos.count { it.isFechado }

    /**
     * Saldo total acumulado de todos os ciclos fechados.
     *
     * Usa `saldoAtualMinutos` (recalculado ao vivo pelo ViewModel), não
     * `fechamento.saldoAnteriorMinutos` (snapshot gravado no fechamento, que pode
     * ficar desatualizado — ver comentário em HistoricoCiclosViewModel.carregarCiclos).
     */
    val saldoTotalFechamentos: Int
        get() = ciclos.filter { it.isFechado }.sumOf { it.saldoAtualMinutos }
}
