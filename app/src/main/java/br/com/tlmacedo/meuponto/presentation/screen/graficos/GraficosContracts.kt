// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosContracts.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import java.time.LocalDate
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes

enum class TipoGraficoUi(
    @StringRes val tituloRes: Int,
    @StringRes val descricaoRes: Int
) {
    PRIMEIRO_PONTO(
        tituloRes = R.string.graf_tipo_primeiro_ponto,
        descricaoRes = R.string.graf_tipo_primeiro_ponto_descricao
    ),
    ULTIMO_PONTO(
        tituloRes = R.string.graf_tipo_ultimo_ponto,
        descricaoRes = R.string.graf_tipo_ultimo_ponto_descricao
    ),
    TRABALHADO_NO_DIA(
        tituloRes = R.string.graf_tipo_trabalhado,
        descricaoRes = R.string.graf_tipo_trabalhado_descricao
    ),
    SALDO_DO_DIA(
        tituloRes = R.string.graf_tipo_saldo_dia,
        descricaoRes = R.string.graf_tipo_saldo_dia_descricao
    ),
    BANCO_DE_HORAS(
        tituloRes = R.string.graf_tipo_banco,
        descricaoRes = R.string.graf_tipo_banco_descricao
    )
}

enum class ModoPeriodoGraficoUi(
    @StringRes val tituloRes: Int,
    @StringRes val descricaoRes: Int
) {
    MES_RH(
        tituloRes = R.string.graf_modo_mes_rh,
        descricaoRes = R.string.graf_modo_mes_rh_descricao
    ),
    CICLO_BANCO(
        tituloRes = R.string.graf_modo_ciclo_banco,
        descricaoRes = R.string.graf_modo_ciclo_banco_descricao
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
    @StringRes val labelRes: Int,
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

    val resumoTrabalhado: ResumoGraficoUi = ResumoGraficoUi(R.string.graf_trab_periodo, "--"),
    val resumoSaldoDia: ResumoGraficoUi = ResumoGraficoUi(R.string.graf_saldo_periodo, "--"),
    val resumoBancoHoras: ResumoGraficoUi = ResumoGraficoUi(R.string.graf_banco_horas, "--"),

    val dadosReais: Boolean = false,
    val pontoSelecionado: PontoGraficoUi? = null,
    val carregandoTipo: Boolean = false,
    val erro: String? = null
)
