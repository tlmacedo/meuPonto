package br.com.tlmacedo.meuponto.domain.model.ferias

import java.time.LocalDate
import kotlin.math.max

enum class OrigemCiclo { AUTOMATICO, MANUAL }

enum class EstadoCiclo { EM_AQUISICAO, DISPONIVEL, PARCIAL, QUITADO, VENCIDO, SEM_DIREITO, IGNORADO }

/**
 * Ciclo de férias de um emprego (período aquisitivo de 12 meses e concessivo de mais 12).
 * [id] nulo = ciclo derivado da admissão ainda não gravado (materialização preguiçosa).
 */
data class CicloFerias(
    val id: Long?,
    val empregoId: Long,
    val numero: Int,
    val inicioAquisitivo: LocalDate,
    val fimAquisitivo: LocalDate,
    val fimConcessivo: LocalDate,
    val faltasAjuste: Int? = null,
    val ignorado: Boolean = false,
    val motivoIgnorado: String? = null,
    val origem: OrigemCiclo = OrigemCiclo.AUTOMATICO,
    val diasVendidos: Int = 0,
    val vendaSolicitadaEm: LocalDate? = null,
    val observacao: String? = null,
    /** Calculado pelo ponto de corte ("controlar a partir de"); não é persistido. */
    val ignoradoPorCorte: Boolean = false
) {
    val estaIgnorado: Boolean get() = ignorado || ignoradoPorCorte
    val persistido: Boolean get() = id != null
}

/** Saldo de dias de um ciclo. */
data class SaldoCiclo(
    val diasDeDireito: Int,
    val faltasConsideradas: Int,
    val gozados: Int,
    val marcados: Int,
    val vendidos: Int
) {
    val consumidos: Int get() = gozados + marcados + vendidos
    val restante: Int get() = max(0, diasDeDireito - consumidos)
    val limiteAbono: Int get() = br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias.limiteAbono(diasDeDireito)
}

/** Configuração de férias por emprego (ponto de corte e avisos opt-in da Fase 4). */
data class ConfiguracaoFerias(
    val empregoId: Long,
    val controlarAPartirDe: LocalDate? = null,
    val avisoMarcarFerias: Boolean = false,
    val avisoPrazoVenda: Boolean = false,
    val avisoConcessivoVencendo: Boolean = false,
    val avisoPagamento: Boolean = false,
    val antecedenciaConcessivoDias: Int = 90
)
