package br.com.tlmacedo.meuponto.presentation.screen.ferias.hub

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import java.time.LocalDate

/** Estado do hub de férias de um emprego. */
data class FeriasHubUiState(
    val carregando: Boolean = true,
    val empregoId: Long = 0,
    val admissao: LocalDate? = null,
    val ciclosAtivos: List<CicloComSaldo> = emptyList(),
    val ciclosIgnorados: List<CicloComSaldo> = emptyList(),
    val feriasSemCiclo: List<Ausencia> = emptyList(),
    val mostrarIgnorados: Boolean = false,
    val erro: String? = null
) {
    val precisaDeAdmissao: Boolean get() = !carregando && erro == null && admissao == null

    /** Admissão informada mas nenhum ciclo ainda (admissão futura): a data em que o 1º ciclo começa. */
    val primeiroCicloEm: LocalDate?
        get() = admissao?.takeIf { !carregando && erro == null && ciclosAtivos.isEmpty() && ciclosIgnorados.isEmpty() }

    /**
     * Ciclo vencido sem nenhum período registrado parece dívida, mas costuma ser de antes do uso do
     * app: o hub sugere definir o ponto de corte ("Controlar a partir de") nos ajustes.
     */
    val mostrarDicaPontoDeCorte: Boolean
        get() = ciclosAtivos.any { it.estado == EstadoCiclo.VENCIDO && it.ferias.isEmpty() }
}
