// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosContracts.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import java.time.LocalDate

/**
 * Define qual informação será exibida no gráfico.
 *
 * Nesta primeira etapa, o gráfico é visual/conceitual e preparado para receber
 * os dados reais do domínio no próximo script.
 */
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
        descricao = "Total de horas trabalhadas por dia."
    ),
    SALDO_DO_DIA(
        titulo = "Saldo do dia",
        descricao = "Diferença diária entre jornada prevista e realizada."
    ),
    BANCO_DE_HORAS(
        titulo = "Banco de horas",
        descricao = "Evolução acumulada do banco de horas no período."
    )
}

/**
 * Define o recorte usado no gráfico.
 *
 * MES_RH:
 * Usa o primeiro dia do mês configurado pelo RH do emprego atual.
 *
 * CICLO_BANCO:
 * Usa o ciclo configurado para banco de horas do emprego atual.
 */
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
    val referenciaMinutos: Int? = null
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
    val apelidoEmprego: String = "Emprego atual",
    val dataReferencia: LocalDate = LocalDate.now(),
    val primeiroDiaMesRh: Int = 11,
    val bancoHorasHabilitado: Boolean = true,
    val inicioCicloBancoHoras: LocalDate = LocalDate.of(2026, 2, 11),
    val duracaoCicloBancoHorasMeses: Int = 6,
    val modoPeriodo: ModoPeriodoGraficoUi = ModoPeriodoGraficoUi.MES_RH,
    val tipoGrafico: TipoGraficoUi = TipoGraficoUi.BANCO_DE_HORAS,
    val periodo: PeriodoGraficoUi? = null,
    val serie: SerieGraficoUi? = null,
    val resumoTrabalhado: ResumoGraficoUi = ResumoGraficoUi("Trab. no dia", "08h 30m"),
    val resumoSaldoDia: ResumoGraficoUi = ResumoGraficoUi("Saldo do dia", "+ 00h 18m", positivo = true),
    val resumoBancoHoras: ResumoGraficoUi = ResumoGraficoUi("Banco de horas", "+ 01h 28m", positivo = true),
    val pontoSelecionado: PontoGraficoUi? = null,
    val erro: String? = null
)
