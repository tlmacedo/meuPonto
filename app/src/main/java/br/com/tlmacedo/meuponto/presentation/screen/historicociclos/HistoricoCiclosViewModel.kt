// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/historicociclos/HistoricoCiclosViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.CalcularSaldosDiariosPeriodoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ObterResumoPeriodoCompletoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context

/**
 * ViewModel da tela de Histórico de Ciclos do Banco de Horas.
 *
 * Gerencia a listagem e exibição de todos os ciclos do banco de horas,
 * incluindo o ciclo atual e os ciclos históricos (fechados).
 *
 * @author Thiago
 * @since 9.0.0
 */
@HiltViewModel
class HistoricoCiclosViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val fechamentoPeriodoRepository: FechamentoPeriodoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val obterResumoPeriodoCompletoUseCase: ObterResumoPeriodoCompletoUseCase,
    private val calcularSaldosDiariosPeriodoUseCase: CalcularSaldosDiariosPeriodoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoricoCiclosUiState())
    val uiState: StateFlow<HistoricoCiclosUiState> = _uiState.asStateFlow()

    private var empregoIdAtual: Long? = null

    init {
        carregarCiclos()
    }

    /**
     * Carrega todos os ciclos do banco de horas.
     */
    fun carregarCiclos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                obterEmpregoAtivoUseCase.observar().collect { emprego ->
                    if (emprego == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = context.resources.getString(R.string.ciclos_sem_emprego)
                            )
                        }
                        return@collect
                    }

                    empregoIdAtual = emprego.id

                    // Buscar versão vigente para obter configuração do ciclo
                    val versaoVigente = versaoJornadaRepository.buscarVigente(emprego.id)

                    // Calcular duração do ciclo baseado na configuração
                    val duracaoCicloDias = calcularDuracaoCicloDias(versaoVigente)

                    // Buscar todos os fechamentos de banco de horas (manual e automático de ciclo)
                    val fechamentos = fechamentoPeriodoRepository
                        .buscarPorEmpregoId(emprego.id)
                        .filter {
                            it.tipo == TipoFechamento.BANCO_HORAS ||
                                    it.tipo == TipoFechamento.CICLO_BANCO_AUTOMATICO
                        }
                        .sortedByDescending { it.dataFimPeriodo }

                    // Construir lista de ciclos
                    val ciclos = mutableListOf<CicloBancoHoras>()

                    // Adicionar ciclos históricos (fechados). O saldo exibido é recalculado
                    // ao vivo (mesmo motor usado pela Home/min-max do ciclo) em vez de usar
                    // fechamento.saldoAnteriorMinutos: esse campo é um snapshot gravado no
                    // momento do fechamento e pode ficar desatualizado (ex.: se ausências ou
                    // pontos do período foram editados depois), causando divergência entre o
                    // "Saldo final do ciclo" e o "Dia com maior/menor saldo" do mesmo período.
                    fechamentos.forEach { fechamento ->
                        val saldoFinalRecalculado = calcularBancoHorasUseCase
                            .calcularSerieBancoHistoricoNoIntervalo(
                                empregoId = emprego.id,
                                dataInicioIntervalo = fechamento.dataInicioPeriodo,
                                dataFimIntervalo = fechamento.dataFimPeriodo
                            )
                            .values
                            .lastOrNull()
                            ?: fechamento.saldoAnteriorMinutos

                        ciclos.add(
                            CicloBancoHoras(
                                dataInicio = fechamento.dataInicioPeriodo,
                                dataFim = fechamento.dataFimPeriodo,
                                saldoInicialMinutos = 0, // Após fechamento, começa do zero
                                saldoAtualMinutos = saldoFinalRecalculado,
                                fechamento = fechamento,
                                isCicloAtual = false
                            )
                        )
                    }

                    // Calcular e adicionar ciclo atual
                    val cicloAtual = calcularCicloAtual(
                        empregoId = emprego.id,
                        versaoVigente = versaoVigente,
                        ultimoFechamento = fechamentos.firstOrNull(),
                        duracaoCicloDias = duracaoCicloDias
                    )
                    if (cicloAtual != null) {
                        ciclos.add(0, cicloAtual) // Adiciona no início da lista
                    }

                    _uiState.update { state ->
                        state.copy(
                            ciclos = ciclos,
                            empregoNome = emprego.nome,
                            empregoApelido = emprego.apelido ?: "",
                            empregoLogo = emprego.logo,
                            isLoading = false
                        )
                    }
                }

            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar ciclos do banco de horas")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = context.resources.getString(R.string.ciclos_erro_carregar, textos.deFalha(e))
                    )
                }
            }
        }
    }

    /**
     * Calcula a duração do ciclo em dias baseado na configuração da versão.
     */
    private fun calcularDuracaoCicloDias(versao: VersaoJornada?): Int {
        if (versao == null) return 30 // Padrão: 30 dias

        return when {
            versao.periodoBancoSemanas > 0 -> versao.periodoBancoSemanas * 7
            versao.periodoBancoMeses > 0 -> versao.periodoBancoMeses * 30
            else -> 30 // Padrão: 30 dias
        }
    }

    /**
     * Calcula o ciclo atual com base no último fechamento e configuração.
     */
    private suspend fun calcularCicloAtual(
        empregoId: Long,
        versaoVigente: VersaoJornada?,
        ultimoFechamento: FechamentoPeriodo?,
        duracaoCicloDias: Int
    ): CicloBancoHoras? {
        val hoje = LocalDate.now()

        // Determinar data de início do ciclo atual
        val dataInicioCiclo = when {
            // Se tem data de início configurada na versão, usar ela
            versaoVigente?.dataInicioCicloBancoAtual != null -> {
                versaoVigente.dataInicioCicloBancoAtual
            }
            // Se tem último fechamento, próximo ciclo começa no dia seguinte
            ultimoFechamento != null -> {
                ultimoFechamento.dataFimPeriodo.plusDays(1)
            }
            // Sem fechamento e sem configuração, usar padrão
            else -> {
                hoje.minusDays((duracaoCicloDias - 1).toLong())
            }
        }

        // Se a data de início do ciclo atual é futura, não há ciclo atual
        if (dataInicioCiclo.isAfter(hoje)) {
            return null
        }

        // Calcular data de fim do ciclo
        val dataFimCiclo = when {
            versaoVigente?.periodoBancoSemanas != null && versaoVigente.periodoBancoSemanas > 0 -> {
                dataInicioCiclo.plusWeeks(versaoVigente.periodoBancoSemanas.toLong()).minusDays(1)
            }

            versaoVigente?.periodoBancoMeses != null && versaoVigente.periodoBancoMeses > 0 -> {
                dataInicioCiclo.plusMonths(versaoVigente.periodoBancoMeses.toLong()).minusDays(1)
            }

            else -> {
                dataInicioCiclo.plusDays((duracaoCicloDias - 1).toLong())
            }
        }

        // Saldo do ciclo atual (C-20): último valor da série do CICLO do banco, de dataInicioCiclo até
        // hoje (ou o fim do ciclo, se já passou). É a mesma rotina dos ciclos fechados e bate com o
        // "Banco" da Home e com o modo "Ciclo do banco" do Histórico. NÃO usar `calcularAteData`:
        // ele aplica o zeramento por período de RH e devolvia só o saldo desde o último dia de RH.
        val fimCalculo = minOf(dataFimCiclo, hoje)
        val saldoAtual = try {
            calcularBancoHorasUseCase
                .calcularSerieBancoHistoricoNoIntervalo(
                    empregoId = empregoId,
                    dataInicioIntervalo = dataInicioCiclo,
                    dataFimIntervalo = fimCalculo
                )
                .values
                .lastOrNull() ?: 0
        } catch (e: Exception) {
            Timber.e(e, "Erro ao calcular saldo do ciclo atual")
            0
        }
        Timber.i(
            "Ciclo atual: emprego=%s inicio=%s fim=%s calculadoAte=%s saldoMinutos=%s",
            empregoId, dataInicioCiclo, dataFimCiclo, fimCalculo, saldoAtual
        )

        return CicloBancoHoras(
            dataInicio = dataInicioCiclo,
            dataFim = dataFimCiclo,
            saldoInicialMinutos = 0,
            saldoAtualMinutos = saldoAtual,
            fechamento = null,
            isCicloAtual = true
        )
    }

    /**
     * Alterna a expansão de um ciclo na lista. Ao expandir, calcula sob demanda
     * (e cacheia) o dia de saldo mais negativo e mais positivo do período do ciclo —
     * calcular isso para todos os ciclos no carregamento inicial seria caro demais
     * (reprocessa o período dia a dia com o motor completo de cálculo).
     */
    fun toggleCicloExpandido(index: Int) {
        val estadoAnterior = _uiState.value
        val expandindo = estadoAnterior.cicloExpandido != index

        _uiState.update { state ->
            state.copy(
                cicloExpandido = if (state.cicloExpandido == index) null else index
            )
        }

        if (!expandindo) return
        if (estadoAnterior.extremosPorCiclo.containsKey(index)) return
        val ciclo = estadoAnterior.ciclos.getOrNull(index) ?: return
        val empregoId = empregoIdAtual ?: return

        carregarExtremosCiclo(empregoId, index, ciclo.dataInicio, ciclo.dataFim)
    }

    private fun carregarExtremosCiclo(
        empregoId: Long,
        index: Int,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(carregandoExtremos = it.carregandoExtremos + index) }

            val extremos = try {
                val resumoPeriodo =
                    obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim)
                val saldosDiarios =
                    calcularSaldosDiariosPeriodoUseCase(empregoId, resumoPeriodo.resumos)

                val maisNegativo = saldosDiarios.minByOrNull { it.value }
                val maisPositivo = saldosDiarios.maxByOrNull { it.value }

                ExtremosSaldoCiclo(
                    dataMaisNegativo = maisNegativo?.key,
                    saldoMaisNegativoMinutos = maisNegativo?.value,
                    dataMaisPositivo = maisPositivo?.key,
                    saldoMaisPositivoMinutos = maisPositivo?.value
                )
            } catch (e: Exception) {
                Timber.e(e, "Erro ao calcular extremos de saldo do ciclo $dataInicio ~ $dataFim")
                ExtremosSaldoCiclo(null, null, null, null)
            }

            _uiState.update {
                it.copy(
                    extremosPorCiclo = it.extremosPorCiclo + (index to extremos),
                    carregandoExtremos = it.carregandoExtremos - index
                )
            }
        }
    }

    /**
     * Limpa a mensagem de erro.
     */
    fun limparErro() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Recarrega os dados.
     */
    fun recarregar() {
        carregarCiclos()
    }
}
