// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ObterResumoPeriodoCompletoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.abs


private data class PeriodoCacheKey(
    val empregoId: Long,
    val modo: ModoPeriodoGraficoUi,
    val inicio: LocalDate,
    val fim: LocalDate
)

private data class PeriodoCacheValue(
    val periodo: PeriodoGraficoUi,
    val resumoPeriodo: GerarResumoPeriodoUseCase.ResumoPeriodo,
    val saldosAcumuladosPorDia: Map<LocalDate, Int>,
    val bancoFimPeriodo: Int
)

@HiltViewModel
class GraficosViewModel @Inject constructor(
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val obterResumoPeriodoCompletoUseCase: ObterResumoPeriodoCompletoUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(GraficosUiState(carregando = true))
    val uiState: StateFlow<GraficosUiState> = _uiState.asStateFlow()

    private var empregoAtual: Emprego? = null
    private var versaoAtual: VersaoJornada? = null
    private var carregarJob: Job? = null

    private var periodoCache: PeriodoGraficoUi? = null
    private var resumoPeriodoCache: GerarResumoPeriodoUseCase.ResumoPeriodo? = null
    private var saldosAcumuladosCache: Map<LocalDate, Int> = emptyMap()
    private val periodosCarregadosCache = linkedMapOf<PeriodoCacheKey, PeriodoCacheValue>()

    init {
        observarEmpregoAtivo()
    }

    private fun observarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                val mudouEmprego = empregoAtual?.id != emprego?.id
                empregoAtual = emprego
                versaoAtual = emprego?.let { versaoJornadaRepository.buscarVigente(it.id) }

                if (mudouEmprego) {
                    limparTodosCachesPeriodo()
                }

                val versao = versaoAtual

                _uiState.update { state ->
                    state.copy(
                        carregando = emprego != null,
                        nomeEmprego = emprego?.nome,
                        apelidoEmprego = emprego?.apelido,
                        logoEmprego = emprego?.logo,
                        primeiroDiaMesRh = versao?.diaInicioFechamentoRH ?: 1,
                        bancoHorasHabilitado = versao?.temBancoHoras == true,
                        inicioCicloBancoHoras = versao?.dataInicioCicloBancoAtual,
                        periodoBancoDias = versao?.periodoBancoDias ?: 0,
                        periodoBancoSemanas = versao?.periodoBancoSemanas ?: 0,
                        periodoBancoMeses = versao?.periodoBancoMeses ?: 0,
                        periodoBancoAnos = versao?.periodoBancoAnos ?: 0,
                        modoPeriodo = if (
                            state.modoPeriodo == ModoPeriodoGraficoUi.CICLO_BANCO &&
                            versao?.temBancoHoras != true
                        ) {
                            ModoPeriodoGraficoUi.MES_RH
                        } else {
                            state.modoPeriodo
                        },
                        erro = if (emprego == null) "Nenhum emprego ativo encontrado" else null
                    )
                }

                if (emprego != null) {
                    carregarDadosReais()
                } else {
                    _uiState.update {
                        it.copy(
                            carregando = false,
                            dadosReais = false,
                            serie = null,
                            periodo = null
                        )
                    }
                }
            }
        }
    }

    fun selecionarTipo(tipo: TipoGraficoUi) {
        _uiState.update {
            it.copy(
                tipoGrafico = tipo,
                pontoSelecionado = null,
                carregandoTipo = true
            )
        }
        reconstruirSerieDoCacheOuRecarregar()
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
        limparCachePeriodo()
        carregarDadosReais()
    }

    fun selecionarPonto(ponto: PontoGraficoUi?) {
        _uiState.update { it.copy(pontoSelecionado = ponto) }
    }

    fun periodoAnterior() {
        val state = _uiState.value
        val periodo = state.periodo

        val novaData = when {
            state.modoPeriodo == ModoPeriodoGraficoUi.CICLO_BANCO && periodo != null ->
                periodo.inicio.minusDays(1)

            else -> state.dataReferencia.minusMonths(1)
        }

        _uiState.update {
            it.copy(
                dataReferencia = novaData,
                pontoSelecionado = null
            )
        }
        limparCachePeriodo()
        carregarDadosReais()
    }

    fun proximoPeriodo() {
        val state = _uiState.value
        val periodo = state.periodo

        val novaData = when {
            state.modoPeriodo == ModoPeriodoGraficoUi.CICLO_BANCO && periodo != null ->
                periodo.fim.plusDays(1)

            else -> state.dataReferencia.plusMonths(1)
        }

        _uiState.update {
            it.copy(
                dataReferencia = novaData,
                pontoSelecionado = null
            )
        }
        limparCachePeriodo()
        carregarDadosReais()
    }

    fun irParaHoje() {
        _uiState.update {
            it.copy(
                dataReferencia = LocalDate.now(),
                pontoSelecionado = null
            )
        }
        limparCachePeriodo()
        carregarDadosReais()
    }

    fun irParaPontoAnterior() {
        val state = _uiState.value
        val pontos = state.serie?.pontos ?: return
        if (pontos.isEmpty()) return

        val indexAtual = pontos.indexOfFirst { it.data == state.pontoSelecionado?.data }
        val novoPonto = if (indexAtual > 0) {
            pontos[indexAtual - 1]
        } else {
            pontos.last()
        }
        _uiState.update { it.copy(pontoSelecionado = novoPonto) }
    }

    fun irParaProximoPonto() {
        val state = _uiState.value
        val pontos = state.serie?.pontos ?: return
        if (pontos.isEmpty()) return

        val indexAtual = pontos.indexOfFirst { it.data == state.pontoSelecionado?.data }
        val novoPonto = if (indexAtual >= 0 && indexAtual < pontos.lastIndex) {
            pontos[indexAtual + 1]
        } else {
            pontos.first()
        }
        _uiState.update { it.copy(pontoSelecionado = novoPonto) }
    }

    private fun carregarDadosReais() {
        carregarJob?.cancel()
        carregarJob = viewModelScope.launch {
            val emprego = empregoAtual
            val versao = versaoAtual

            if (emprego == null) {
                _uiState.update {
                    it.copy(
                        carregando = false,
                        erro = "Nenhum emprego ativo encontrado",
                        dadosReais = false
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(carregando = true, erro = null) }

            try {
                val state = _uiState.value
                val periodo = calcularPeriodo(
                    dataReferencia = state.dataReferencia,
                    modo = state.modoPeriodo,
                    versao = versao
                )

                val cacheKey = PeriodoCacheKey(
                    empregoId = emprego.id,
                    modo = periodo.modo,
                    inicio = periodo.inicio,
                    fim = periodo.fim
                )

                val cacheValue = periodosCarregadosCache[cacheKey] ?: run {
                    val resumoPeriodoCalculado = obterResumoPeriodoCompletoUseCase(
                        emprego.id,
                        periodo.inicio,
                        periodo.fim
                    )

                    val saldosCalculados = calcularSaldosAcumuladosPorDia(
                        empregoId = emprego.id,
                        periodo = periodo,
                        dias = resumoPeriodoCalculado.resumos
                    )

                    val bancoFimCalculado = saldosCalculados[periodo.fim]
                        ?: saldosCalculados.values.lastOrNull()
                        ?: 0

                    PeriodoCacheValue(
                        periodo = periodo,
                        resumoPeriodo = resumoPeriodoCalculado,
                        saldosAcumuladosPorDia = saldosCalculados,
                        bancoFimPeriodo = bancoFimCalculado
                    ).also { value ->
                        periodosCarregadosCache[cacheKey] = value

                        // Evita crescimento indefinido. Mantém os últimos 4 períodos visitados.
                        while (periodosCarregadosCache.size > 4) {
                            val primeiraChave = periodosCarregadosCache.keys.firstOrNull()
                            if (primeiraChave != null) {
                                periodosCarregadosCache.remove(primeiraChave)
                            } else {
                                break
                            }
                        }
                    }
                }

                val resumoPeriodo = cacheValue.resumoPeriodo
                val saldosAcumuladosPorDia = cacheValue.saldosAcumuladosPorDia
                val serie = construirSerie(
                    tipo = state.tipoGrafico,
                    resumos = resumoPeriodo.resumos,
                    saldosAcumuladosPorDia = saldosAcumuladosPorDia
                )
                val bancoFimPeriodo = cacheValue.bancoFimPeriodo

                periodoCache = cacheValue.periodo
                resumoPeriodoCache = resumoPeriodo
                saldosAcumuladosCache = saldosAcumuladosPorDia

                _uiState.update {
                    it.copy(
                        carregando = false,
                        carregandoTipo = false,
                        periodo = periodo,
                        serie = serie,
                        resumoTrabalhado = ResumoGraficoUi(
                            label = "Trab. período",
                            valor = resumoPeriodo.totalTrabalhadoMinutos.formatarDuracao()
                        ),
                        resumoSaldoDia = ResumoGraficoUi(
                            label = "Saldo período",
                            valor = resumoPeriodo.saldoPeriodoMinutos.formatarSaldo(),
                            positivo = resumoPeriodo.saldoPeriodoMinutos >= 0
                        ),
                        resumoBancoHoras = ResumoGraficoUi(
                            label = "Banco de horas",
                            valor = bancoFimPeriodo.formatarSaldo(),
                            positivo = bancoFimPeriodo >= 0
                        ),
                        dadosReais = true,
                        erro = null
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar dados reais dos gráficos")
                _uiState.update {
                    it.copy(
                        carregando = false,
                        dadosReais = false,
                        erro = e.message ?: "Erro ao carregar gráficos"
                    )
                }
            }
        }
    }

    private fun calcularPeriodo(
        dataReferencia: LocalDate,
        modo: ModoPeriodoGraficoUi,
        versao: VersaoJornada?
    ): PeriodoGraficoUi {
        return when (modo) {
            ModoPeriodoGraficoUi.MES_RH -> calcularPeriodoRh(
                dataReferencia = dataReferencia,
                primeiroDiaMesRh = versao?.diaInicioFechamentoRH ?: 1
            )

            ModoPeriodoGraficoUi.CICLO_BANCO -> {
                if (versao?.temBancoHoras == true && versao.dataInicioCicloBancoAtual != null) {
                    calcularPeriodoCicloBanco(
                        dataReferencia = dataReferencia,
                        versao = versao
                    )
                } else {
                    calcularPeriodoRh(
                        dataReferencia = dataReferencia,
                        primeiroDiaMesRh = versao?.diaInicioFechamentoRH ?: 1
                    )
                }
            }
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
        versao: VersaoJornada
    ): PeriodoGraficoUi {
        var inicio = versao.dataInicioCicloBancoAtual
            ?: return calcularPeriodoRh(dataReferencia, versao.diaInicioFechamentoRH)

        fun proximoInicio(data: LocalDate): LocalDate {
            return when {
                versao.periodoBancoAnos > 0 -> data.plusYears(versao.periodoBancoAnos.toLong())
                versao.periodoBancoMeses > 0 -> data.plusMonths(versao.periodoBancoMeses.toLong())
                versao.periodoBancoSemanas > 0 -> data.plusWeeks(versao.periodoBancoSemanas.toLong())
                versao.periodoBancoDias > 0 -> data.plusDays(versao.periodoBancoDias.toLong())
                else -> data.plusMonths(1)
            }
        }

        fun inicioAnterior(data: LocalDate): LocalDate {
            return when {
                versao.periodoBancoAnos > 0 -> data.minusYears(versao.periodoBancoAnos.toLong())
                versao.periodoBancoMeses > 0 -> data.minusMonths(versao.periodoBancoMeses.toLong())
                versao.periodoBancoSemanas > 0 -> data.minusWeeks(versao.periodoBancoSemanas.toLong())
                versao.periodoBancoDias > 0 -> data.minusDays(versao.periodoBancoDias.toLong())
                else -> data.minusMonths(1)
            }
        }

        var fim = proximoInicio(inicio).minusDays(1)

        while (dataReferencia.isBefore(inicio)) {
            inicio = inicioAnterior(inicio)
            fim = proximoInicio(inicio).minusDays(1)
        }

        while (dataReferencia.isAfter(fim)) {
            inicio = proximoInicio(inicio)
            fim = proximoInicio(inicio).minusDays(1)
        }

        return PeriodoGraficoUi(
            inicio = inicio,
            fim = fim,
            modo = ModoPeriodoGraficoUi.CICLO_BANCO
        )
    }

    private suspend fun calcularSaldosAcumuladosPorDia(
        empregoId: Long,
        periodo: PeriodoGraficoUi,
        dias: List<ResumoDiaCompleto>
    ): Map<LocalDate, Int> {
        if (dias.isEmpty()) return emptyMap()

        val hoje = LocalDate.now()
        val diasValidos = dias
            .filter { !it.data.isAfter(hoje) }
            .sortedBy { it.data }

        if (diasValidos.isEmpty()) return emptyMap()

        val primeiraData = diasValidos.first().data
        val ultimaData = diasValidos.last().data

        val saldoInicial = calcularBancoHorasUseCase
            .calcularAteData(empregoId, primeiraData.minusDays(1))
            .saldoTotal
            .toMinutes()
            .toInt()

        val ajustesPorData = ajusteSaldoRepository
            .buscarPorPeriodo(
                empregoId = empregoId,
                dataInicio = primeiraData,
                dataFim = ultimaData
            )
            .groupBy { it.data }
            .mapValues { (_, ajustes) -> ajustes.sumOf { it.minutos } }

        var saldoAcumulado = saldoInicial

        return buildMap {
            diasValidos.forEach { resumo ->
                saldoAcumulado += resumo.saldoDiaMinutos
                saldoAcumulado += ajustesPorData[resumo.data] ?: 0
                put(resumo.data, saldoAcumulado)
            }
        }
    }


    private fun limparCachePeriodo() {
        periodoCache = null
        resumoPeriodoCache = null
        saldosAcumuladosCache = emptyMap()
    }

    private fun limparTodosCachesPeriodo() {
        limparCachePeriodo()
        periodosCarregadosCache.clear()
    }

    private fun reconstruirSerieDoCacheOuRecarregar() {
        val resumoPeriodo = resumoPeriodoCache
        val periodo = periodoCache

        if (resumoPeriodo == null || periodo == null) {
            carregarDadosReais()
            return
        }

        val state = _uiState.value
        val serie = construirSerie(
            tipo = state.tipoGrafico,
            resumos = resumoPeriodo.resumos,
            saldosAcumuladosPorDia = saldosAcumuladosCache
        )

        _uiState.update {
            it.copy(
                periodo = periodo,
                serie = serie,
                pontoSelecionado = null,
                carregando = false,
                carregandoTipo = false,
                dadosReais = true
            )
        }
    }

    private fun construirSerie(
        tipo: TipoGraficoUi,
        resumos: List<ResumoDiaCompleto>,
        saldosAcumuladosPorDia: Map<LocalDate, Int>
    ): SerieGraficoUi {
        val hoje = LocalDate.now()

        val pontos = resumos
            .filter { !it.data.isAfter(hoje) }
            .sortedBy { it.data }
            .mapNotNull { resumo ->
                val pontosDia = resumo.pontos.sortedBy { it.dataHora }
                val bancoNoDia = saldosAcumuladosPorDia[resumo.data] ?: 0

                when (tipo) {
                    TipoGraficoUi.PRIMEIRO_PONTO -> {
                        pontosDia.firstOrNull()?.let { ponto ->
                            PontoGraficoUi(
                                data = resumo.data,
                                valorMinutos = ponto.dataHora.toLocalTime().toSecondOfDay() / 60,
                                referenciaMinutos = resumo.horarioDiaSemana?.entradaIdeal?.toSecondOfDay()
                                    ?.div(60),
                                trabalhadoMinutos = resumo.horasTrabalhadasMinutos,
                                saldoMinutos = resumo.saldoDiaMinutos,
                                bancoMinutos = bancoNoDia
                            )
                        }
                    }

                    TipoGraficoUi.ULTIMO_PONTO -> {
                        pontosDia.lastOrNull()?.let { ponto ->
                            PontoGraficoUi(
                                data = resumo.data,
                                valorMinutos = ponto.dataHora.toLocalTime().toSecondOfDay() / 60,
                                referenciaMinutos = resumo.horarioDiaSemana?.saidaIdeal?.toSecondOfDay()
                                    ?.div(60),
                                trabalhadoMinutos = resumo.horasTrabalhadasMinutos,
                                saldoMinutos = resumo.saldoDiaMinutos,
                                bancoMinutos = bancoNoDia
                            )
                        }
                    }

                    TipoGraficoUi.TRABALHADO_NO_DIA -> {
                        PontoGraficoUi(
                            data = resumo.data,
                            valorMinutos = resumo.horasTrabalhadasMinutos,
                            referenciaMinutos = resumo.cargaHorariaEfetivaMinutos,
                            trabalhadoMinutos = resumo.horasTrabalhadasMinutos,
                            saldoMinutos = resumo.saldoDiaMinutos,
                            bancoMinutos = bancoNoDia
                        )
                    }

                    TipoGraficoUi.SALDO_DO_DIA -> {
                        PontoGraficoUi(
                            data = resumo.data,
                            valorMinutos = resumo.saldoDiaMinutos,
                            referenciaMinutos = 0,
                            trabalhadoMinutos = resumo.horasTrabalhadasMinutos,
                            saldoMinutos = resumo.saldoDiaMinutos,
                            bancoMinutos = bancoNoDia
                        )
                    }

                    TipoGraficoUi.BANCO_DE_HORAS -> {
                        PontoGraficoUi(
                            data = resumo.data,
                            valorMinutos = bancoNoDia,
                            referenciaMinutos = 0,
                            trabalhadoMinutos = resumo.horasTrabalhadasMinutos,
                            saldoMinutos = resumo.saldoDiaMinutos,
                            bancoMinutos = bancoNoDia
                        )
                    }
                }
            }

        val referencia = when (tipo) {
            TipoGraficoUi.PRIMEIRO_PONTO,
            TipoGraficoUi.ULTIMO_PONTO -> null

            TipoGraficoUi.TRABALHADO_NO_DIA -> pontos
                .mapNotNull { it.referenciaMinutos }
                .takeIf { it.isNotEmpty() }
                ?.average()
                ?.toInt()

            TipoGraficoUi.SALDO_DO_DIA,
            TipoGraficoUi.BANCO_DE_HORAS -> 0
        }

        return SerieGraficoUi(
            tipo = tipo,
            pontos = pontos,
            referenciaPadraoMinutos = referencia
        )
    }

    private fun Int.formatarDuracao(): String {
        val sinal = if (this < 0) "-" else ""
        val total = abs(this)
        val horas = total / 60
        val minutos = total % 60
        return "$sinal%02dh %02dm".format(horas, minutos)
    }

    private fun Int.formatarSaldo(): String {
        val sinal = if (this >= 0) "+" else "-"
        val total = abs(this)
        val horas = total / 60
        val minutos = total % 60
        return "$sinal %02dh %02dm".format(horas, minutos)
    }
}
