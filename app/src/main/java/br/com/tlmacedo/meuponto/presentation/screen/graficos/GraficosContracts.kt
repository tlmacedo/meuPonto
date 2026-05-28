// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosContracts.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import java.time.LocalDate

enum class TipoGraficoUi(
    val titulo: String,
    val descricao: String
) {
    PRIMEIRO_PONTO(
        titulo = "Primeiro ponto do dia",
        descricao = "Horário do primeiro registro em cada dia do período."
    ),
    ULTIMO_PONTO(
        titulo = "Último ponto do dia",
        descricao = "Horário do último registro em cada dia do período."
    ),
    TRABALHADO_NO_DIA(
        titulo = "Trabalhado no dia",
        descricao = "Total real trabalhado por dia, considerando regras da jornada."
    ),
    SALDO_DO_DIA(
        titulo = "Saldo do dia",
        descricao = "Diferença real diária entre jornada prevista, abonos e trabalho."
    ),
    BANCO_DE_HORAS(
        titulo = "Banco de horas",
        descricao = "Saldo real acumulado do banco de horas ao longo do período."
    )
}

enum class ModoPeriodoGraficoUi(
    val titulo: String,
    val descricao: String
) {
    MES_RH(
        titulo = "Mês RH",
        descricao = "Período calculado pelo fechamento mensal do RH."
    ),
    CICLO_BANCO(
        titulo = "Ciclo banco",
        descricao = "Período calculado pelo ciclo atual do banco de horas."
    )
}

data class PeriodoGraficoUi(
    val inicio: LocalDate,
    val fim: LocalDate,
    val modo: ModoPeriodoGraficoUi
)

data class PontoGraficoUi(
    val data: LocalDate,
    val valorMinutos: Int,
    val referenciaMinutos: Int? = null,
    val trabalhadoMinutos: Int = 0,
    val saldoMinutos: Int = 0,
    val bancoMinutos: Int = 0
)

data class SerieGraficoUi(
    val tipo: TipoGraficoUi,
    val pontos: List<PontoGraficoUi>,
    val referenciaPadraoMinutos: Int? = null
) {
    val minimo: PontoGraficoUi?
        get() = pontos.minByOrNull { it.valorMinutos }

    val maximo: PontoGraficoUi?
        get() = pontos.maxByOrNull { it.valorMinutos }
}

data class ResumoGraficoUi(
    val label: String,
    val valor: String,
    val positivo: Boolean? = null
)

data class GraficosUiState(
    val carregando: Boolean = false,
    val nomeEmprego: String? = null,
    val apelidoEmprego: String? = null,
    val logoEmprego: String? = null,

    val dataReferencia: LocalDate = LocalDate.now(),
    val primeiroDiaMesRh: Int = 1,

    val bancoHorasHabilitado: Boolean = false,
    val inicioCicloBancoHoras: LocalDate? = null,
    val periodoBancoDias: Int = 0,
    val periodoBancoSemanas: Int = 0,
    val periodoBancoMeses: Int = 0,
    val periodoBancoAnos: Int = 0,

    val modoPeriodo: ModoPeriodoGraficoUi = ModoPeriodoGraficoUi.MES_RH,
    val tipoGrafico: TipoGraficoUi = TipoGraficoUi.BANCO_DE_HORAS,

    val periodo: PeriodoGraficoUi? = null,
    val serie: SerieGraficoUi? = null,

    val resumoTrabalhado: ResumoGraficoUi = ResumoGraficoUi("Trab. período", "--"),
    val resumoSaldoDia: ResumoGraficoUi = ResumoGraficoUi("Saldo período", "--"),
    val resumoBancoHoras: ResumoGraficoUi = ResumoGraficoUi("Banco de horas", "--"),

    val dadosReais: Boolean = false,
    val pontoSelecionado: PontoGraficoUi? = null,
    val carregandoTipo: Boolean = false,
    val erro: String? = null
)
