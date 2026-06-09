package br.com.tlmacedo.meuponto.domain.model.importacao

import java.time.LocalDate
import java.time.LocalTime

/**
 * Resultado da análise do extrato Ponto Fácil antes de gravar qualquer coisa no banco.
 *
 * Esta estrutura é a base do fluxo 17C:
 * - Preview claro
 * - Importação somente dos registros seguros
 * - Pendências resolvidas depois
 */
data class AnaliseImportacaoPontoFacil(
    val diasEncontrados: Int,
    val diasComBatidas: Int,
    val batidasEncontradas: Int,
    val totalEventosReconhecidos: Int,
    val importaveis: List<ItemImportavelPontoFacil>,
    val ignorados: List<ItemIgnoradoPontoFacil>,
    val pendencias: List<PendenciaAnalisePontoFacil>,
    val conflitos: List<ConflitoAnalisePontoFacil> = emptyList(),
) {
    val batidasImportaveis: Int
        get() = importaveis.filterIsInstance<ItemImportavelPontoFacil.Batida>().size

    val ausenciasImportaveis: Int
        get() = importaveis.count { it is ItemImportavelPontoFacil.AusenciaReconhecida }

    val diasSemRegistroIgnorados: Int
        get() = ignorados.count { it.motivo == MotivoIgnoradoPontoFacil.SEM_PONTO_REGISTRADO }

    val pendenciasBancoZerado: Int
        get() = pendencias.count { it.tipo == TipoPendenciaAnalisePontoFacil.BANCO_ZERADO }

    val pendenciasAjusteManual: Int
        get() = pendencias.count { it.tipo == TipoPendenciaAnalisePontoFacil.AJUSTE_MANUAL }

    val pendenciasEventoDesconhecido: Int
        get() = pendencias.count { it.tipo == TipoPendenciaAnalisePontoFacil.EVENTO_DESCONHECIDO }

    val pendenciasBatidaImpar: Int
        get() = pendencias.count { it.tipo == TipoPendenciaAnalisePontoFacil.BATIDA_IMPAR }
}

sealed interface ItemImportavelPontoFacil {
    val data: LocalDate

    data class Batida(
        override val data: LocalDate,
        val hora: LocalTime,
        val nsr: String?,
        val isEntrada: Boolean,
    ) : ItemImportavelPontoFacil

    data class AusenciaReconhecida(
        override val data: LocalDate,
        val tipo: TipoAusenciaReconhecidaPontoFacil,
        val descricao: String,
    ) : ItemImportavelPontoFacil
}

data class ItemIgnoradoPontoFacil(
    val data: LocalDate?,
    val motivo: MotivoIgnoradoPontoFacil,
    val descricao: String,
)

data class PendenciaAnalisePontoFacil(
    val data: LocalDate,
    val tipo: TipoPendenciaAnalisePontoFacil,
    val descricao: String,
    val horario: LocalTime? = null,
)

data class ConflitoAnalisePontoFacil(
    val data: LocalDate,
    val descricao: String,
    val horarioImportado: LocalTime? = null,
    val horarioExistente: LocalTime? = null,
)

enum class TipoAusenciaReconhecidaPontoFacil {
    FERIADO,
    FERIAS,
    FOLGA,
    DAY_OFF,
    FALTA_SEM_ABONO,
}

enum class MotivoIgnoradoPontoFacil {
    SEM_PONTO_REGISTRADO,
    LINHA_ESTRUTURAL,
    DURACAO_AUXILIAR,
    FORA_DO_PERIODO_PERMITIDO,
}

enum class TipoPendenciaAnalisePontoFacil {
    BANCO_ZERADO,
    AJUSTE_MANUAL,
    EVENTO_DESCONHECIDO,
    BATIDA_IMPAR,
}
