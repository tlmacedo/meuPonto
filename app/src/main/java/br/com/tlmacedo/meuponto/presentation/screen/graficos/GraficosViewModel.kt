// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * ViewModel inicial da tela de gráficos.
 *
 * Nesta etapa a fonte de dados é mockada e determinística, apenas para validar:
 * - fluxo visual;
 * - navegação;
 * - tema;
 * - alternância de tipo de gráfico;
 * - cálculo de Mês RH;
 * - cálculo de Ciclo do Banco de Horas.
 *
 * O próximo script deve substituir a geração mockada por dados reais vindos
 * dos use cases de ponto, resumo diário, emprego ativo e configuração.
 */
class GraficosViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GraficosUiState())
    val uiState: StateFlow<GraficosUiState> = _uiState.asStateFlow()

    init {
        recalcular()
    }

    fun selecionarTipo(tipo: TipoGraficoUi) {
        _uiState.update {
            it.copy(
                tipoGrafico = tipo,
                pontoSelecionado = null
            )
        }
        recalcular()
    }

    fun selecionarModoPeriodo(modo: ModoPeriodoGraficoUi) {
        val state = _uiState.value
        if (modo == ModoPeriodoGraficoUi.CICLO_BANCO && !state.bancoHorasHabilitado) {
            return
        }

        _uiState.update {
            it.copy(
                modoPeriodo = modo,
                pontoSelecionado = null
            )
        }
        recalcular()
    }

    fun selecionarPonto(ponto: PontoGraficoUi?) {
        _uiState.update { it.copy(pontoSelecionado = ponto) }
    }

    fun periodoAnterior() {
        val state = _uiState.value
        val novaData = when (state.modoPeriodo) {
            ModoPeriodoGraficoUi.MES_RH -> state.dataReferencia.minusMonths(1)
            ModoPeriodoGraficoUi.CICLO_BANCO -> state.dataReferencia.minusMonths(
                state.duracaoCicloBancoHorasMeses.toLong().coerceAtLeast(1L)
            )
        }

        _uiState.update {
            it.copy(
                dataReferencia = novaData,
                pontoSelecionado = null
            )
        }
        recalcular()
    }

    fun proximoPeriodo() {
        val state = _uiState.value
        val novaData = when (state.modoPeriodo) {
            ModoPeriodoGraficoUi.MES_RH -> state.dataReferencia.plusMonths(1)
            ModoPeriodoGraficoUi.CICLO_BANCO -> state.dataReferencia.plusMonths(
                state.duracaoCicloBancoHorasMeses.toLong().coerceAtLeast(1L)
            )
        }

        _uiState.update {
            it.copy(
                dataReferencia = novaData,
                pontoSelecionado = null
            )
        }
        recalcular()
    }

    fun irParaHoje() {
        _uiState.update {
            it.copy(
                dataReferencia = LocalDate.now(),
                pontoSelecionado = null
            )
        }
        recalcular()
    }

    private fun recalcular() {
        val state = _uiState.value

        val periodo = when (state.modoPeriodo) {
            ModoPeriodoGraficoUi.MES_RH -> calcularPeriodoRh(
                dataReferencia = state.dataReferencia,
                primeiroDiaMesRh = state.primeiroDiaMesRh
            )

            ModoPeriodoGraficoUi.CICLO_BANCO -> calcularPeriodoCicloBanco(
                dataReferencia = state.dataReferencia,
                inicioCiclo = state.inicioCicloBancoHoras,
                duracaoMeses = state.duracaoCicloBancoHorasMeses
            )
        }

        val serie = gerarSerieMockada(
            tipo = state.tipoGrafico,
            periodo = periodo
        )

        _uiState.update {
            it.copy(
                periodo = periodo,
                serie = serie,
                resumoTrabalhado = ResumoGraficoUi("Trab. no dia", "08h 30m"),
                resumoSaldoDia = ResumoGraficoUi("Saldo do dia", "+ 00h 18m", positivo = true),
                resumoBancoHoras = ResumoGraficoUi("Banco de horas", "+ 01h 28m", positivo = true)
            )
        }
    }

    private fun calcularPeriodoRh(
        dataReferencia: LocalDate,
        primeiroDiaMesRh: Int
    ): PeriodoGraficoUi {
        val diaSeguro = primeiroDiaMesRh.coerceIn(1, 28)
        val anoMesReferencia = YearMonth.from(dataReferencia)

        val inicio = if (dataReferencia.dayOfMonth >= diaSeguro) {
            anoMesReferencia.atDay(diaSeguro)
        } else {
            anoMesReferencia.minusMonths(1).atDay(diaSeguro)
        }

        return PeriodoGraficoUi(
            inicio = inicio,
            fim = inicio.plusMonths(1).minusDays(1),
            modo = ModoPeriodoGraficoUi.MES_RH
        )
    }

    private fun calcularPeriodoCicloBanco(
        dataReferencia: LocalDate,
        inicioCiclo: LocalDate,
        duracaoMeses: Int
    ): PeriodoGraficoUi {
        val meses = duracaoMeses.coerceAtLeast(1)
        var inicio = inicioCiclo
        var fim = inicio.plusMonths(meses.toLong()).minusDays(1)

        while (dataReferencia.isBefore(inicio)) {
            inicio = inicio.minusMonths(meses.toLong())
            fim = inicio.plusMonths(meses.toLong()).minusDays(1)
        }

        while (dataReferencia.isAfter(fim)) {
            inicio = inicio.plusMonths(meses.toLong())
            fim = inicio.plusMonths(meses.toLong()).minusDays(1)
        }

        return PeriodoGraficoUi(
            inicio = inicio,
            fim = fim,
            modo = ModoPeriodoGraficoUi.CICLO_BANCO
        )
    }

    private fun gerarSerieMockada(
        tipo: TipoGraficoUi,
        periodo: PeriodoGraficoUi
    ): SerieGraficoUi {
        val dias = generateSequence(periodo.inicio) { it.plusDays(1) }
            .takeWhile { !it.isAfter(periodo.fim) }
            .toList()

        val seed = tipo.ordinal * 1000 + periodo.inicio.dayOfYear + periodo.inicio.year
        val random = Random(seed)

        var banco = if (periodo.modo == ModoPeriodoGraficoUi.CICLO_BANCO) 0 else 80

        val pontos = dias.mapIndexed { index, data ->
            val fimDeSemana = data.dayOfWeek.value >= 6
            val oscilacao = kotlin.math.sin(index / 3.0) * 22
            val ruido = random.nextInt(-18, 19)

            val valor = when (tipo) {
                TipoGraficoUi.PRIMEIRO_PONTO -> {
                    if (fimDeSemana && random.nextFloat() < 0.85f) null
                    else 8 * 60 + oscilacao.roundToInt() + ruido
                }

                TipoGraficoUi.ULTIMO_PONTO -> {
                    if (fimDeSemana && random.nextFloat() < 0.85f) null
                    else 17 * 60 + 12 + oscilacao.roundToInt() + ruido
                }

                TipoGraficoUi.TRABALHADO_NO_DIA -> {
                    if (fimDeSemana && random.nextFloat() < 0.85f) 0
                    else 8 * 60 + 12 + oscilacao.roundToInt() + ruido
                }

                TipoGraficoUi.SALDO_DO_DIA -> {
                    if (fimDeSemana && random.nextFloat() < 0.85f) 0
                    else 12 + oscilacao.roundToInt() + ruido
                }

                TipoGraficoUi.BANCO_DE_HORAS -> {
                    if (!(fimDeSemana && random.nextFloat() < 0.85f)) {
                        banco += 12 + (oscilacao / 2).roundToInt() + random.nextInt(-12, 13)
                    }
                    banco
                }
            }

            valor?.let {
                PontoGraficoUi(
                    data = data,
                    valorMinutos = it,
                    referenciaMinutos = referenciaPara(tipo)
                )
            }
        }.filterNotNull()

        return SerieGraficoUi(
            tipo = tipo,
            pontos = pontos,
            referenciaPadraoMinutos = referenciaPara(tipo)
        )
    }

    private fun referenciaPara(tipo: TipoGraficoUi): Int? {
        return when (tipo) {
            TipoGraficoUi.PRIMEIRO_PONTO -> 8 * 60
            TipoGraficoUi.ULTIMO_PONTO -> 17 * 60 + 12
            TipoGraficoUi.TRABALHADO_NO_DIA -> 8 * 60 + 12
            TipoGraficoUi.SALDO_DO_DIA -> 0
            TipoGraficoUi.BANCO_DE_HORAS -> 0
        }
    }
}
