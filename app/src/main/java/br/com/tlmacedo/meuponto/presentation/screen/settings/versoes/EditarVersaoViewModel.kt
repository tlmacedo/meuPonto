package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.DefinirSaldoInicialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.VersaoJornadaUseCases
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.math.abs

/**
 * ViewModel da tela de edição de versão de jornada.
 *
 * Recebe tanto empregoId quanto versaoId via navegação para garantir
 * consistência e permitir criação de novas versões diretamente.
 *
 * @author Thiago
 * @since 4.0.0
 */
@HiltViewModel
class EditarVersaoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val empregoRepository: EmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val versaoJornadaUseCases: VersaoJornadaUseCases,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val definirSaldoInicialUseCase: DefinirSaldoInicialUseCase,
    private val gerenciarCicloBancoHorasUseCase: GerenciarCicloBancoHorasUseCase,
    private val recalcularToleranciasPontosUseCase: RecalcularToleranciasPontosUseCase
) : ViewModel() {

    private val empregoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L

    private val versaoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_VERSAO_ID) ?: -1L

    private val _uiState = MutableStateFlow(EditarVersaoUiState())
    val uiState: StateFlow<EditarVersaoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<EditarVersaoEvent>()
    val eventos: SharedFlow<EditarVersaoEvent> = _eventos.asSharedFlow()

    init {
        validarArgumentosECarregar()
    }

    private fun validarArgumentosECarregar() {
        when {
            empregoId <= 0L -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Emprego inválido"
                    )
                }
            }

            versaoId > 0L -> {
                carregarVersao(versaoId)
            }

            else -> {
                carregarDadosEmprego(empregoId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isNovaVersao = true,
                        empregoId = empregoId
                    )
                }
            }
        }
    }

    private fun carregarDadosEmprego(id: Long) {
        viewModelScope.launch {
            try {
                val emprego = empregoRepository.buscarPorId(id)
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido ?: emprego?.nome,
                        empregoLogo = emprego?.logo
                    )
                }
                // Nova versão herda modo do limite e hora noturna da versão base (CHM-20261130-3F748AF8)
                try {
                    versaoJornadaRepository.buscarVersaoBase(id)?.let { b -> _uiState.update { it.comExtrasDe(b) } }
                } catch (e: Exception) {
                    Timber.w(e, "Falha ao carregar a versão base do emprego %d; mantendo padrões", id)
                }
                carregarSaldoInicial(id)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar dados do emprego")
            }
        }
    }

    /**
     * Carrega o saldo inicial do banco de horas do emprego, se existir,
     * e popula os campos correspondentes no estado da UI.
     */
    private suspend fun carregarSaldoInicial(empId: Long) {
        try {
            val saldoInicial = ajusteSaldoRepository.buscarPorEmprego(empId)
                .firstOrNull { it.tipo == TipoAjusteSaldo.SALDO_INICIAL }

            if (saldoInicial != null) {
                val minutos = saldoInicial.minutos
                val isCredito = minutos >= 0
                val totalAbs = abs(minutos)
                val horas = totalAbs / 60
                val mins = totalAbs % 60
                _uiState.update {
                    it.copy(
                        saldoInicialHoras = horas,
                        saldoInicialMinutos = mins,
                        saldoInicialIsCredito = isCredito,
                        originalSaldoInicialHoras = horas,
                        originalSaldoInicialMinutos = mins,
                        originalSaldoInicialIsCredito = isCredito
                    )
                }
            } else {
                // Sem saldo inicial salvo (ex.: o evento foi removido ao desligar o banco): zera atual e original,
                // senão o valor antigo ficaria preso no estado e a contagem de alterações não zeraria.
                _uiState.update {
                    it.copy(
                        saldoInicialHoras = 0, saldoInicialMinutos = 0, saldoInicialIsCredito = true,
                        originalSaldoInicialHoras = 0, originalSaldoInicialMinutos = 0, originalSaldoInicialIsCredito = true
                    )
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao carregar saldo inicial do emprego %d", empId)
        }
    }

    fun onAction(action: EditarVersaoAction) {
        when (action) {
            is EditarVersaoAction.AlterarDescricao -> alterarDescricao(action.descricao)
            is EditarVersaoAction.AlterarDataInicio -> alterarDataInicio(action.data)
            is EditarVersaoAction.AlterarDataFim -> alterarDataFim(action.data)
            is EditarVersaoAction.AlterarJornadaMaxima -> alterarJornadaMaxima(action.minutos)
            is EditarVersaoAction.AlterarExcedenteJornadaNaoContabilizaBanco -> _uiState.update {
                it.copy(excedenteJornadaNaoContabilizaBanco = action.ativo)
            }
            is EditarVersaoAction.AlterarIntervaloInterjornada -> alterarIntervaloInterjornada(
                action.minutos
            )

            is EditarVersaoAction.AlterarIntervaloAlmoco -> _uiState.update { it.copy(intervaloMinimoAlmocoMinutos = action.minutos) }

            is EditarVersaoAction.AlterarIntervaloDescanso -> _uiState.update { it.copy(intervaloMinimoDescansoMinutos = action.minutos) }

            is EditarVersaoAction.AlterarToleranciaRetornoIntervalo -> _uiState.update { it.copy(toleranciaRetornoIntervaloMinutos = action.minutos) }

            is EditarVersaoAction.AlterarToleranciaAplicadaPrimeiroIntervalo -> _uiState.update {
                it.copy(toleranciaAplicadaPrimeiroIntervalo = action.ativo)
            }

            is EditarVersaoAction.AlterarTurnoMaximo -> _uiState.update { it.copy(turnoMaximoMinutos = action.minutos) }

            // Carga horária
            is EditarVersaoAction.AlterarCargaHorariaDiaria -> _uiState.update { it.copy(cargaHorariaDiariaMinutos = action.minutos) }

            is EditarVersaoAction.AlterarAcrescimoDiasPontes -> _uiState.update { it.copy(acrescimoMinutosDiasPontes = action.minutos) }

            is EditarVersaoAction.AlterarCargaHorariaSemanal -> _uiState.update { it.copy(cargaHorariaSemanalMinutos = action.minutos) }

            // Período/Saldo
            is EditarVersaoAction.AlterarPrimeiroDiaSemana -> _uiState.update { it.copy(primeiroDiaSemana = action.dia) }

            is EditarVersaoAction.AlterarDiaInicioFechamentoRH -> _uiState.update {
                it.copy(diaInicioFechamentoRH = action.dia.coerceIn(1, 28), diaInicioFechamentoTexto = action.dia.coerceIn(1, 28).toString())
            }

            is EditarVersaoAction.AlterarDiaInicioFechamentoTexto -> alterarDiaInicioFechamentoTexto(action.texto)

            is EditarVersaoAction.AlterarZerarSaldoSemanal -> _uiState.update {
                it.copy(
                    zerarSaldoSemanal = action.zerar
                )
            }

            is EditarVersaoAction.AlterarZerarSaldoPeriodoRH -> _uiState.update {
                it.copy(
                    zerarSaldoPeriodoRH = action.zerar
                )
            }

            is EditarVersaoAction.AlterarOcultarSaldoTotal -> _uiState.update {
                it.copy(
                    ocultarSaldoTotal = action.ocultar
                )
            }

            // Banco de Horas
            is EditarVersaoAction.AlterarBancoHorasHabilitado -> _uiState.update {
                it.copy(
                    bancoHorasHabilitado = action.habilitar
                )
            }

            is EditarVersaoAction.AlterarPeriodoBancoDias -> _uiState.update {
                it.copy(
                    periodoBancoDias = action.dias
                )
            }

            is EditarVersaoAction.AlterarPeriodoBancoSemanas -> _uiState.update {
                it.copy(
                    periodoBancoSemanas = action.semanas
                )
            }

            is EditarVersaoAction.AlterarPeriodoBancoMeses -> _uiState.update {
                it.copy(
                    periodoBancoMeses = action.meses
                )
            }

            is EditarVersaoAction.AlterarPeriodoBancoAnos -> _uiState.update {
                it.copy(
                    periodoBancoAnos = action.anos
                )
            }

            is EditarVersaoAction.AlterarDataInicioCicloBancoAtual -> _uiState.update {
                it.copy(dataInicioCicloBancoAtual = action.data)
            }

            is EditarVersaoAction.AlterarProgressoCicloBanco -> alterarProgressoCicloBanco(action.progresso)
            is EditarVersaoAction.AlterarZerarBancoAntesPeriodo -> _uiState.update {
                it.copy(
                    zerarBancoAntesPeriodo = action.zerar
                )
            }

            is EditarVersaoAction.AlterarHabilitarSugestaoAjuste -> _uiState.update {
                it.copy(
                    habilitarSugestaoAjuste = action.habilitar
                )
            }

            is EditarVersaoAction.AlterarDiasUteisLembreteFechamento -> _uiState.update {
                it.copy(
                    diasUteisLembreteFechamento = action.dias
                )
            }

            // Saldo Inicial
            is EditarVersaoAction.AlterarSaldoInicialHoras -> _uiState.update {
                it.copy(saldoInicialHoras = action.horas)
            }

            is EditarVersaoAction.AlterarSaldoInicialMinutos -> _uiState.update {
                it.copy(saldoInicialMinutos = action.minutos)
            }

            is EditarVersaoAction.AlterarSaldoInicialIsCredito -> _uiState.update {
                it.copy(saldoInicialIsCredito = action.credito)
            }

            // Validação
            is EditarVersaoAction.AlterarExigeJustificativaInconsistencia -> _uiState.update {
                it.copy(
                    exigeJustificativaInconsistencia = action.exige
                )
            }

            is EditarVersaoAcaoExtras -> _uiState.update { it.comAcaoExtras(action) }

            is EditarVersaoAction.ToggleSecao -> toggleSecao(action.secao)
            is EditarVersaoAction.Salvar -> salvarTudo()
            is EditarVersaoAction.SalvarESair -> salvarTudo(sair = true)
            is EditarVersaoAction.Descartar -> descartar()
            is EditarVersaoAction.Cancelar -> cancelar()
            is EditarVersaoAction.LimparErro -> limparErro()
            is EditarVersaoAction.ConfigurarHorarios -> configurarHorarios()
        }
    }

    private fun carregarVersao(id: Long, mostrarCarregando: Boolean = true) {
        viewModelScope.launch {
            if (mostrarCarregando) _uiState.update { it.copy(isLoading = true) }

            try {
                val versao = versaoJornadaRepository.buscarPorId(id)
                val emprego = empregoRepository.buscarPorId(empregoId)

                if (versao != null) {
                    if (versao.empregoId != empregoId) {
                        Timber.w(
                            "Versão %d pertence ao emprego %d, mas foi solicitada para emprego %d",
                            id, versao.empregoId, empregoId
                        )
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Versão não pertence a este emprego"
                            )
                        }
                        return@launch
                    }

                    val horarios = horarioDiaSemanaRepository.buscarPorVersaoJornada(id)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isNovaVersao = false,
                            empregoId = versao.empregoId,
                            versaoId = versao.id,
                            descricao = versao.descricao ?: "",
                            dataInicio = versao.dataInicio,
                            dataFim = versao.dataFim,
                            numeroVersao = versao.numeroVersao,
                            vigente = versao.vigente,
                            empregoApelido = emprego?.apelido ?: emprego?.nome,
                            empregoLogo = emprego?.logo,
                            jornadaMaximaDiariaMinutos = versao.jornadaMaximaDiariaMinutos,
                            excedenteJornadaNaoContabilizaBanco = versao.excedenteJornadaNaoContabilizaBanco,
                            intervaloMinimoInterjornadaMinutos = versao.intervaloMinimoInterjornadaMinutos,
                            intervaloMinimoAlmocoMinutos = versao.intervaloMinimoAlmocoMinutos,
                            intervaloMinimoDescansoMinutos = versao.intervaloMinimoDescansoMinutos,
                            toleranciaRetornoIntervaloMinutos = versao.toleranciaRetornoIntervaloMinutos,
                            toleranciaAplicadaPrimeiroIntervalo = versao.toleranciaAplicadaPrimeiroIntervalo,
                            turnoMaximoMinutos = versao.turnoMaximoMinutos,

                            // Carga horária
                            cargaHorariaDiariaMinutos = versao.cargaHorariaDiariaMinutos,
                            acrescimoMinutosDiasPontes = versao.acrescimoMinutosDiasPontes,
                            cargaHorariaSemanalMinutos = versao.cargaHorariaSemanalMinutos,

                            // Período/Saldo
                            primeiroDiaSemana = versao.primeiroDiaSemana,
                            diaInicioFechamentoRH = versao.diaInicioFechamentoRH,
                            diaInicioFechamentoTexto = versao.diaInicioFechamentoRH.toString(),
                            zerarSaldoSemanal = versao.zerarSaldoSemanal,
                            zerarSaldoPeriodoRH = versao.zerarSaldoPeriodoRH,
                            ocultarSaldoTotal = versao.ocultarSaldoTotal,

                            // Banco de Horas
                            bancoHorasHabilitado = versao.bancoHorasHabilitado,
                            periodoBancoDias = versao.periodoBancoDias,
                            periodoBancoSemanas = versao.periodoBancoSemanas,
                            periodoBancoMeses = versao.periodoBancoMeses,
                            periodoBancoAnos = versao.periodoBancoAnos,
                            dataInicioCicloBancoAtual = versao.dataInicioCicloBancoAtual,
                            diasUteisLembreteFechamento = versao.diasUteisLembreteFechamento,
                            habilitarSugestaoAjuste = versao.habilitarSugestaoAjuste,
                            zerarBancoAntesPeriodo = versao.zerarBancoAntesPeriodo,

                            // Validação
                            exigeJustificativaInconsistencia = versao.exigeJustificativaInconsistencia,

                            originalDescricao = versao.descricao ?: "",
                            originalDataInicio = versao.dataInicio,
                            originalDataFim = versao.dataFim,
                            originalJornadaMaximaDiariaMinutos = versao.jornadaMaximaDiariaMinutos,
                            originalExcedenteJornadaNaoContabilizaBanco = versao.excedenteJornadaNaoContabilizaBanco,
                            originalIntervaloMinimoInterjornadaMinutos = versao.intervaloMinimoInterjornadaMinutos,
                            originalIntervaloMinimoAlmocoMinutos = versao.intervaloMinimoAlmocoMinutos,
                            originalIntervaloMinimoDescansoMinutos = versao.intervaloMinimoDescansoMinutos,
                            originalToleranciaRetornoIntervaloMinutos = versao.toleranciaRetornoIntervaloMinutos,
                            originalToleranciaAplicadaPrimeiroIntervalo = versao.toleranciaAplicadaPrimeiroIntervalo,
                            originalTurnoMaximoMinutos = versao.turnoMaximoMinutos,
                            originalCargaHorariaDiariaMinutos = versao.cargaHorariaDiariaMinutos,
                            originalAcrescimoMinutosDiasPontes = versao.acrescimoMinutosDiasPontes,
                            originalCargaHorariaSemanalMinutos = versao.cargaHorariaSemanalMinutos,
                            originalPrimeiroDiaSemana = versao.primeiroDiaSemana,
                            originalDiaInicioFechamentoRH = versao.diaInicioFechamentoRH,
                            originalZerarSaldoSemanal = versao.zerarSaldoSemanal,
                            originalZerarSaldoPeriodoRH = versao.zerarSaldoPeriodoRH,
                            originalOcultarSaldoTotal = versao.ocultarSaldoTotal,
                            originalBancoHorasHabilitado = versao.bancoHorasHabilitado,
                            originalPeriodoBancoDias = versao.periodoBancoDias,
                            originalPeriodoBancoSemanas = versao.periodoBancoSemanas,
                            originalPeriodoBancoMeses = versao.periodoBancoMeses,
                            originalPeriodoBancoAnos = versao.periodoBancoAnos,
                            originalDataInicioCicloBancoAtual = versao.dataInicioCicloBancoAtual,
                            originalDiasUteisLembreteFechamento = versao.diasUteisLembreteFechamento,
                            originalHabilitarSugestaoAjuste = versao.habilitarSugestaoAjuste,
                            originalZerarBancoAntesPeriodo = versao.zerarBancoAntesPeriodo,
                            originalExigeJustificativaInconsistencia = versao.exigeJustificativaInconsistencia,

                            horarios = horarios
                        ).comExtrasDe(versao)
                    }
                    // Carrega o saldo inicial separadamente (AjusteSaldo)
                    carregarSaldoInicial(empregoId)
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(EditarVersaoEvent.MostrarMensagem("Versão não encontrada"))
                    _eventos.emit(EditarVersaoEvent.Voltar)
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar versão %d", id)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Erro ao carregar versão"
                    )
                }
            }
        }
    }

    private fun alterarDescricao(descricao: String) {
        _uiState.update { it.copy(descricao = descricao) }
    }

    private fun alterarDataInicio(data: java.time.LocalDate) {
        _uiState.update { it.copy(dataInicio = data) }
    }

    private fun alterarDataFim(data: java.time.LocalDate?) {
        _uiState.update { it.copy(dataFim = data) }
    }

    private fun alterarJornadaMaxima(minutos: Int) {
        _uiState.update { it.copy(jornadaMaximaDiariaMinutos = minutos) }
    }

    private fun alterarIntervaloInterjornada(minutos: Int) {
        _uiState.update { it.copy(intervaloMinimoInterjornadaMinutos = minutos) }
    }

    private fun toggleSecao(secao: SecaoVersao) {
        _uiState.update { state ->
            state.copy(
                secaoExpandida = if (state.secaoExpandida == secao) null else secao
            )
        }
    }

    private suspend fun recalcularToleranciasDoEmpregoAtual(origem: String) {
        val empregoIdAtual = _uiState.value.empregoId

        if (empregoIdAtual <= 0L) return

        runCatching {
            val resultado = recalcularToleranciasPontosUseCase.recalcularPorEmprego(empregoIdAtual)

            Timber.i(
                "Tolerâncias recalculadas após %s: empregoId=%d, dias=%d, pontos=%d, atualizados=%d",
                origem,
                empregoIdAtual,
                resultado.totalDiasProcessados,
                resultado.totalPontosProcessados,
                resultado.totalPontosAtualizados
            )
        }.onFailure { erro ->
            Timber.e(erro, "Erro ao recalcular tolerâncias após $origem")
        }
    }

    private fun alterarProgressoCicloBanco(progresso: Float) {
        val p = progresso.toInt()
        _uiState.update { state ->
            when {
                p <= 5 -> state.copy(
                    periodoBancoDias = p + 1,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 0
                )

                p <= 8 -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = p - 5,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 0
                )

                p <= 19 -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = p - 8,
                    periodoBancoAnos = 0
                )

                else -> state.copy(
                    periodoBancoDias = 0,
                    periodoBancoSemanas = 0,
                    periodoBancoMeses = 0,
                    periodoBancoAnos = 1
                )
            }
        }
    }


    /**
     * Salvar da tela inteira (padrão de salvar, C-92): na CRIAÇÃO cria a versão e navega; na EDIÇÃO grava TODAS as
     * seções numa só chamada de atualização (o estado atual completo, não campo a campo), então nenhuma edição
     * pendente de uma seção se perde ao salvar outra. Com [sair] verdadeiro, volta à tela anterior só se o
     * salvamento der certo; sem ele, a tela fica aberta, recarrega o salvo e a barra de salvar some.
     *
     * Qualquer campo inválido (extras, dia do RH, data fim) bloqueia o salvar com o erro no próprio campo.
     */
    fun salvarTudo(sair: Boolean = false) {
        val state = _uiState.value
        if (state.isSaving) return

        if (state.empregoId <= 0L) {
            viewModelScope.launch { _eventos.emit(EditarVersaoEvent.MostrarMensagem("Emprego inválido")) }
            return
        }
        if (!state.podeSalvar) {
            viewModelScope.launch {
                _eventos.emit(EditarVersaoEvent.MostrarMensagem("Corrija os campos destacados antes de salvar"))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            try {
                val resultado = if (state.isNovaVersao) {
                    versaoJornadaUseCases.criar(state.paramsParaCriar())
                } else {
                    versaoJornadaUseCases.atualizar(state.paramsParaAtualizar())
                }

                resultado.onSuccess {
                    // Saldo inicial e ciclo do banco: na criação sempre; na edição só quando algo do banco de horas
                    // mudou (como o antigo salvar da seção), para não apagar o saldo inicial existente ao salvar,
                    // por exemplo, só a descrição com o banco desligado.
                    if (state.isNovaVersao || state.alteracoesDaSecao(SecaoVersao.BANCO_HORAS) > 0) {
                        definirSaldoInicialUseCase(
                            empregoId = state.empregoId,
                            minutos = if (state.bancoHorasHabilitado && state.temSaldoInicial) {
                                state.saldoInicialMinutosTotal
                            } else {
                                0
                            },
                            dataInicioCiclo = state.dataInicio
                        )

                        if (state.bancoHorasHabilitado) {
                            gerenciarCicloBancoHorasUseCase(state.empregoId)
                        }
                    }

                    recalcularToleranciasDoEmpregoAtual("salvar versão")

                    _eventos.emit(EditarVersaoEvent.MostrarMensagem("Versão salva com sucesso"))
                    when {
                        state.isNovaVersao -> _eventos.emit(EditarVersaoEvent.SalvoComSucesso)
                        sair -> _eventos.emit(EditarVersaoEvent.Voltar)
                        // Recarrega o salvo sem passar por "carregando": mantém rolagem e campos; a contagem zera.
                        else -> carregarVersao(state.versaoId!!, mostrarCarregando = false)
                    }
                }.onFailure { e ->
                    _eventos.emit(EditarVersaoEvent.MostrarMensagem(e.message ?: "Erro ao salvar"))
                }
            } catch (e: Exception) {
                // Falha no meio (ex.: depois de gravar a versão): as edições da tela ficam como estão e um novo
                // Salvar regrava tudo (a gravação é idempotente), sem perder nada.
                Timber.e(e, "Erro ao salvar versão")
                _eventos.emit(EditarVersaoEvent.MostrarMensagem("Erro ao salvar: ${e.message}"))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Descartar: volta todos os campos ao valor salvo; a contagem de alterações zera e a barra some. */
    fun descartar() {
        _uiState.update { it.descartado() }
    }

    /**
     * Texto digitado do dia de início do mês RH: guarda sempre o texto (para o campo mostrar o erro) e só altera o
     * valor numérico quando está entre 1 e 28.
     */
    private fun alterarDiaInicioFechamentoTexto(texto: String) {
        _uiState.update { state ->
            val dia = texto.toIntOrNull()?.takeIf { it in 1..28 }
            state.copy(diaInicioFechamentoTexto = texto, diaInicioFechamentoRH = dia ?: state.diaInicioFechamentoRH)
        }
    }

    private fun cancelar() {
        viewModelScope.launch {
            _eventos.emit(EditarVersaoEvent.Voltar)
        }
    }

    private fun limparErro() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun configurarHorarios() {
        val versaoId = _uiState.value.versaoId ?: return

        viewModelScope.launch {
            _eventos.emit(EditarVersaoEvent.NavegarParaHorarios(versaoId))
        }
    }
}
