package br.com.tlmacedo.meuponto.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Modelo de domínio que representa o histórico de cargos e salários em um emprego.
 */
data class HistoricoCargo(
    val id: Long = 0,
    val empregoId: Long,
    val funcao: String,
    val salarioInicial: Double,
    val dataInicio: LocalDate,
    val dataFim: LocalDate? = null,
    val ajustes: List<AjusteSalarial> = emptyList(),
    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val atualizadoEm: LocalDateTime = LocalDateTime.now()
)

/**
 * Tipo de um lançamento salarial. Só [PREMIACAO] é pontual: não altera o
 * salário vigente, apenas registra o valor pago na data.
 */
enum class TipoAjusteSalarial(val rotulo: String, val alteraSalario: Boolean) {
    AUMENTO("Aumento", true),
    AJUSTE("Ajuste", true),
    PREMIACAO("Premiação", false),
    DISSIDIO("Dissídio", true)
}

/**
 * Modelo que representa um aumento, ajuste, premiação ou dissídio salarial.
 *
 * [novoSalario] guarda o salário já com o ajuste; para [TipoAjusteSalarial.PREMIACAO]
 * guarda o valor pago. [percentual] é opcional (nulo em ajustes legados).
 */
data class AjusteSalarial(
    val id: Long = 0,
    val historicoCargoId: Long,
    val dataAjuste: LocalDate,
    val novoSalario: Double,
    val observacao: String? = null,
    val tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE,
    val percentual: Double? = null
) {
    val alteraSalario: Boolean get() = tipo.alteraSalario
}
