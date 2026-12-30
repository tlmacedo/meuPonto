package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.PeriodoRH
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.paraLog
import br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ListarDiasComHoraExtraUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Origem do período: atalhos calculados pelo app ou escolha manual do usuário. */
enum class PeriodoHorasExtras { MES_RH, CICLO_BANCO, PERSONALIZADO }

data class HorasExtrasUiState(
    val isLoading: Boolean = false,
    val dataInicio: LocalDate? = null,
    val dataFim: LocalDate? = null,
    val dias: List<DiaComHoraExtra> = emptyList(),
    val periodoSelecionado: PeriodoHorasExtras = PeriodoHorasExtras.PERSONALIZADO,
    // Só é true quando o banco está ativo e existe data de início do ciclo atual.
    val cicloBancoDisponivel: Boolean = false,
    // Identidade do emprego ativo exibida na barra superior (padrão das demais telas).
    val empregoLogo: String? = null,
    val empregoNome: String? = null,
    // "Hoje" no fuso do aparelho, usado para não deixar o botão Próximo avançar ao futuro.
    val hoje: LocalDate? = null,
    val mensagemErro: String? = null
) {
    // Só há hora extra até hoje: Próximo fica desabilitado enquanto o período já contém hoje.
    val podeAvancar: Boolean
        get() = dataFim != null && hoje != null && dataFim.isBefore(hoje)
}

sealed interface HorasExtrasAction {
    /** As duas pontas chegam juntas (campo de período), para não buscar com um intervalo pela metade. */
    data class AlterarPeriodo(val inicio: LocalDate, val fim: LocalDate) : HorasExtrasAction
    data class SelecionarPeriodo(val periodo: PeriodoHorasExtras) : HorasExtrasAction
    data object PeriodoAnterior : HorasExtrasAction
    data object PeriodoProximo : HorasExtrasAction
}

sealed interface HorasExtrasEvent {
    data class MostrarMensagem(val mensagem: String) : HorasExtrasEvent
}

@HiltViewModel
class HorasExtrasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val listarDiasComHoraExtraUseCase: ListarDiasComHoraExtraUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow(HorasExtrasUiState())
    val uiState: StateFlow<HorasExtrasUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<HorasExtrasEvent>()
    val eventos: SharedFlow<HorasExtrasEvent> = _eventos.asSharedFlow()

    // Referência à busca em andamento, para cancelar buscas antigas quando uma nova é iniciada.
    private var buscaJob: Job? = null

    // Versão de jornada vigente hoje; null quando o emprego ainda não tem versão cadastrada.
    private var versaoVigente: VersaoJornada? = null
    private val hoje: LocalDate get() = LocalDate.now(clock)

    init {
        carregarPeriodoPadrao()
    }

    fun onAction(action: HorasExtrasAction) {
        when (action) {
            is HorasExtrasAction.AlterarPeriodo -> {
                // Edição manual desmarca o atalho: o período deixa de ser o calculado pelo app.
                _uiState.update {
                    it.copy(
                        dataInicio = action.inicio,
                        dataFim = action.fim,
                        periodoSelecionado = PeriodoHorasExtras.PERSONALIZADO
                    )
                }
                buscarSePeriodoCompleto()
            }

            is HorasExtrasAction.SelecionarPeriodo -> aplicarPeriodo(action.periodo)
            HorasExtrasAction.PeriodoAnterior -> navegarPeriodo(-1)
            HorasExtrasAction.PeriodoProximo -> navegarPeriodo(+1)
        }
    }

    /**
     * Abre a tela já no mês vigente do RH (regra do chamado CHM-20261110-41305769).
     * Sem versão de jornada cai no mês civil; sem emprego, a tela fica sem datas.
     */
    private fun carregarPeriodoPadrao() {
        _uiState.update { it.copy(hoje = hoje) }
        viewModelScope.launch {
            when (val resultado = obterEmpregoAtivoUseCase()) {
                is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    _uiState.update {
                        it.copy(
                            empregoLogo = resultado.emprego.logo,
                            empregoNome = resultado.emprego.apelido ?: resultado.emprego.nome
                        )
                    }
                    // Falha ao ler a versão não pode derrubar a tela: cai no mês civil, sem atalho do banco.
                    versaoVigente = try {
                        versaoJornadaRepository.buscarPorEmpregoEData(resultado.emprego.id, hoje)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Timber.e(e, "HorasExtras: falha ao buscar versão da jornada; usando mês civil")
                        null
                    }
                    val cicloDisponivel = versaoVigente?.let { periodoDoCicloBanco(hoje, it) } != null
                    _uiState.update { it.copy(cicloBancoDisponivel = cicloDisponivel) }
                    Timber.d(
                        "HorasExtras: período padrão emprego=%d versao=%s cicloBancoDisponivel=%s",
                        resultado.emprego.id, versaoVigente?.id, cicloDisponivel
                    )
                    aplicarPeriodo(PeriodoHorasExtras.MES_RH)
                }

                is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado ->
                    Timber.w("HorasExtras: sem emprego cadastrado; tela abre sem datas")

                is ObterEmpregoAtivoUseCase.Resultado.Erro -> {
                    Timber.w("HorasExtras: erro ao obter emprego: %s", resultado.texto.paraLog())
                    _eventos.emit(HorasExtrasEvent.MostrarMensagem(textos.de(resultado.texto)))
                }
            }
        }
    }

    /** Mês do RH que contém [referencia]; sem versão (sem dia de fechamento) usa o mês civil. */
    private fun intervaloMesRh(referencia: LocalDate): Pair<LocalDate, LocalDate> {
        val versao = versaoVigente
        return if (versao != null) {
            PeriodoRH.criarPara(referencia, versao.diaInicioFechamentoRH).let { it.dataInicio to it.dataFim }
        } else {
            YearMonth.from(referencia).let { it.atDay(1) to it.atEndOfMonth() }
        }
    }

    /** Ciclo do banco que contém [referencia]; null sem banco ativo ou sem data de início do ciclo. */
    private fun intervaloCicloBanco(referencia: LocalDate): Pair<LocalDate, LocalDate>? =
        versaoVigente?.let { periodoDoCicloBanco(referencia, it) }?.let { it.dataInicio to it.dataFim }

    /** Preenche o período com o intervalo calculado e refaz a busca. PERSONALIZADO não é um atalho. */
    private fun aplicarPeriodo(periodo: PeriodoHorasExtras) {
        val intervalo: Pair<LocalDate, LocalDate>? = when (periodo) {
            PeriodoHorasExtras.MES_RH -> intervaloMesRh(hoje)
            PeriodoHorasExtras.CICLO_BANCO -> intervaloCicloBanco(hoje)
            PeriodoHorasExtras.PERSONALIZADO -> null
        }
        if (intervalo == null) {
            Timber.w("HorasExtras: período %s indisponível; mantendo datas atuais", periodo)
            return
        }
        Timber.d("HorasExtras: período %s aplicado %s a %s", periodo, intervalo.first, intervalo.second)
        _uiState.update {
            it.copy(dataInicio = intervalo.first, dataFim = intervalo.second, periodoSelecionado = periodo)
        }
        buscarSePeriodoCompleto()
    }

    /**
     * Anda um período para trás (-1) ou para a frente (+1) conforme o atalho ativo: mês do RH,
     * ciclo do banco, ou, no período personalizado, o mesmo número de dias do intervalo.
     * Para a frente nunca passa do período que contém hoje (não existe hora extra futura).
     */
    private fun navegarPeriodo(direcao: Int) {
        val estado = _uiState.value
        val inicio = estado.dataInicio
        val fim = estado.dataFim
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            Timber.w("HorasExtras: navegação ignorada, período incompleto ou inválido (%s a %s)", inicio, fim)
            return
        }
        if (direcao > 0 && !estado.podeAvancar) {
            Timber.d("HorasExtras: Próximo ignorado, o período %s a %s já contém hoje", inicio, fim)
            return
        }
        // Dia logo antes do início (anterior) ou logo depois do fim (próximo) cai no período vizinho.
        val referencia = if (direcao < 0) inicio.minusDays(1) else fim.plusDays(1)
        val intervalo: Pair<LocalDate, LocalDate>? = when (estado.periodoSelecionado) {
            PeriodoHorasExtras.MES_RH -> intervaloMesRh(referencia)
            PeriodoHorasExtras.CICLO_BANCO -> intervaloCicloBanco(referencia)
            PeriodoHorasExtras.PERSONALIZADO -> {
                val dias = ChronoUnit.DAYS.between(inicio, fim) + 1
                inicio.plusDays(direcao * dias) to fim.plusDays(direcao * dias)
            }
        }
        if (intervalo == null) {
            Timber.w("HorasExtras: sem período vizinho para %s", estado.periodoSelecionado)
            return
        }
        Timber.d(
            "HorasExtras: navegação %d em %s: %s a %s → %s a %s",
            direcao, estado.periodoSelecionado, inicio, fim, intervalo.first, intervalo.second
        )
        _uiState.update { it.copy(dataInicio = intervalo.first, dataFim = intervalo.second) }
        buscarSePeriodoCompleto()
    }

    private fun buscarSePeriodoCompleto() {
        val estadoAtual = _uiState.value
        val dataInicio = estadoAtual.dataInicio
        val dataFim = estadoAtual.dataFim
        if (dataInicio == null || dataFim == null) return

        if (dataFim.isBefore(dataInicio)) {
            viewModelScope.launch {
                _eventos.emit(
                    HorasExtrasEvent.MostrarMensagem(context.resources.getString(R.string.horasextras_data_final_invalida))
                )
            }
            return
        }

        buscaJob?.cancel()
        buscaJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, mensagemErro = null) }

            when (val resultado = obterEmpregoAtivoUseCase()) {
                is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    try {
                        val dias = listarDiasComHoraExtraUseCase(
                            empregoId = resultado.emprego.id,
                            dataInicio = dataInicio,
                            dataFim = dataFim
                        )
                        _uiState.update { it.copy(isLoading = false, dias = dias) }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isLoading = false, mensagemErro = textos.deFalha(e)) }
                        _eventos.emit(
                            HorasExtrasEvent.MostrarMensagem(context.resources.getString(R.string.horasextras_erro_relatorio, textos.deFalha(e)))
                        )
                    }
                }

                is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(HorasExtrasEvent.MostrarMensagem(context.resources.getString(R.string.horasextras_nenhum_emprego)))
                }

                is ObterEmpregoAtivoUseCase.Resultado.Erro -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(HorasExtrasEvent.MostrarMensagem(textos.de(resultado.texto)))
                }
            }
        }
    }
}
