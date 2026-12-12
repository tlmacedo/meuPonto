package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.CalcularDivergenciaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ListarDiasParaConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.RegistrarExtratoOficialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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
import java.time.LocalDateTime
import java.time.YearMonth
import javax.inject.Inject

/**
 * Estado e fluxo da tela de conciliação do excedente retido com o extrato oficial da empresa.
 *
 * Fluxo: lista de dias do mês → abrir dia → registrar eventos do extrato → ver app × oficial × diferença
 * → montar decisões → prévia (banco antes → depois) → aplicar. A gravação só acontece em [Aplicar] e
 * apenas com uma prévia vigente: qualquer edição das decisões (ou novo extrato) descarta a prévia.
 * Nenhuma exceção sai daqui: toda falha vira [ConciliacaoUiState.mensagemErro] em pt-BR.
 */
@HiltViewModel
class ConciliacaoViewModel @Inject constructor(
    private val obterEmpregoAtivo: ObterEmpregoAtivoUseCase,
    private val listarDias: ListarDiasParaConciliacaoUseCase,
    private val repository: ConciliacaoRepository,
    private val registrarExtrato: RegistrarExtratoOficialUseCase,
    private val calcularDivergencia: CalcularDivergenciaDiaUseCase,
    private val conciliar: ConciliarExcedenteUseCase,
    private val reverter: ReverterConciliacaoUseCase,
    private val clock: Clock
) : ViewModel() {

    private val hoje: LocalDate get() = LocalDate.now(clock)

    private val _uiState = MutableStateFlow(
        ConciliacaoUiState(mes = YearMonth.from(LocalDate.now(clock)))
    )
    val uiState: StateFlow<ConciliacaoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<ConciliacaoEvent>()
    val eventos: SharedFlow<ConciliacaoEvent> = _eventos.asSharedFlow()

    private var empregoId: Long? = null
    private var listaJob: Job? = null
    private var diaJob: Job? = null
    private var proximoIdLocal = 1L

    // Decisões (como digitadas) para as quais a prévia vigente foi calculada; defesa extra no Aplicar.
    private var decisoesDaPrevia: List<DecisaoForm>? = null

    init {
        viewModelScope.launch {
            when (val r = obterEmpregoAtivo()) {
                is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    empregoId = r.emprego.id
                    _uiState.update {
                        it.copy(empregoNome = r.emprego.apelido ?: r.emprego.nome, empregoLogo = r.emprego.logo)
                    }
                    carregarLista()
                }
                is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado ->
                    falhaInicial("Cadastre um emprego para conciliar o banco de horas.")
                is ObterEmpregoAtivoUseCase.Resultado.Erro -> falhaInicial(r.mensagem)
            }
        }
    }

    fun onAction(action: ConciliacaoAction) {
        when (action) {
            ConciliacaoAction.MesAnterior -> navegarMes(-1)
            ConciliacaoAction.MesProximo -> navegarMes(+1)
            ConciliacaoAction.Recarregar -> if (_uiState.value.diaSelecionado == null) carregarLista()
            is ConciliacaoAction.AbrirDia -> abrirDia(action.data)
            ConciliacaoAction.VoltarParaLista -> voltarParaLista()
            is ConciliacaoAction.AdicionarEvento -> _uiState.update {
                it.copy(eventosForm = it.eventosForm + action.evento.copy(id = proximoIdLocal++))
            }
            is ConciliacaoAction.EditarEvento -> _uiState.update { s ->
                s.copy(eventosForm = s.eventosForm.map { if (it.id == action.evento.id) action.evento else it })
            }
            is ConciliacaoAction.RemoverEvento -> _uiState.update { s ->
                s.copy(eventosForm = s.eventosForm.filterNot { it.id == action.id })
            }
            ConciliacaoAction.RegistrarExtrato -> registrarExtratoDoDia()
            is ConciliacaoAction.AdicionarDecisao -> alterarDecisoes { it + action.decisao.copy(id = proximoIdLocal++) }
            is ConciliacaoAction.EditarDecisao -> alterarDecisoes { lista ->
                lista.map { if (it.id == action.decisao.id) action.decisao else it }
            }
            is ConciliacaoAction.RemoverDecisao -> alterarDecisoes { lista -> lista.filterNot { it.id == action.id } }
            ConciliacaoAction.GerarPrevia -> gerarPrevia()
            ConciliacaoAction.DescartarPrevia -> descartarPrevia()
            ConciliacaoAction.Aplicar -> aplicar()
            is ConciliacaoAction.ReverterMovimento -> reverterMovimento(action.movimentoId, action.justificativa)
            ConciliacaoAction.LimparErro -> _uiState.update { it.copy(mensagemErro = null) }
        }
    }

    // ---------------------------------------------------------------- lista de dias

    private fun falhaInicial(mensagem: String) {
        Timber.w("evento=conciliacao_sem_emprego esperado=emprego_ativo recebido=%s", mensagem)
        _uiState.update { it.copy(carregandoLista = false, mensagemErro = mensagem) }
    }

    private fun navegarMes(delta: Long) {
        val s = _uiState.value
        val novo = s.mes.plusMonths(delta)
        // Não há conciliação de mês futuro: o "próximo" para no mês corrente.
        if (novo.isAfter(YearMonth.from(hoje))) return
        _uiState.update { it.copy(mes = novo) }
        voltarParaLista(recarregar = false)
        carregarLista()
    }

    private fun carregarLista() {
        val emprego = empregoId ?: return
        val mes = _uiState.value.mes
        // O fim é limitado a hoje: dias futuros não têm ponto nem retido para conciliar.
        val fim = minOf(mes.atEndOfMonth(), hoje)
        listaJob?.cancel()
        _uiState.update {
            it.copy(
                carregandoLista = true, mensagemErro = null,
                podeAvancarMes = mes.isBefore(YearMonth.from(hoje))
            )
        }
        listaJob = viewModelScope.launch {
            val resultado = listarDias(emprego, mes.atDay(1), fim)
            resultado.onSuccess { dias ->
                _uiState.update { it.copy(carregandoLista = false, dias = dias) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Timber.w("evento=conciliacao_lista_falha esperado=dias recebido=%s", e.message)
                _uiState.update {
                    it.copy(carregandoLista = false, dias = emptyList(), mensagemErro = e.message ?: MSG_LISTA)
                }
            }
        }
    }

    // ---------------------------------------------------------------- dia aberto

    private fun voltarParaLista(recarregar: Boolean = true) {
        diaJob?.cancel()
        decisoesDaPrevia = null
        _uiState.update {
            it.copy(
                diaSelecionado = null, carregandoDia = false, divergencia = null, extratoRegistrado = emptyList(),
                movimentos = emptyList(), eventosForm = emptyList(), decisoesForm = emptyList(), previa = null,
                ocupado = false, mensagemErro = null
            )
        }
        // Ao voltar, a lista reflete o que foi aplicado/revertido no dia.
        if (recarregar) carregarLista()
    }

    private fun abrirDia(data: LocalDate) {
        if (empregoId == null) return
        diaJob?.cancel()
        decisoesDaPrevia = null
        _uiState.update {
            it.copy(
                diaSelecionado = data, carregandoDia = true, divergencia = null, extratoRegistrado = emptyList(),
                movimentos = emptyList(), eventosForm = emptyList(), decisoesForm = emptyList(), previa = null,
                ocupado = false, mensagemErro = null
            )
        }
        diaJob = viewModelScope.launch { carregarDadosDoDia(data) }
    }

    /** Relê divergência, extrato e movimentos do dia aberto; falha vira mensagem sem derrubar a tela. */
    private suspend fun carregarDadosDoDia(data: LocalDate) {
        val emprego = empregoId ?: return
        try {
            val divergencia = calcularDivergencia(emprego, data)
            val extrato = repository.listarExtratoDoDia(emprego, data)
            val movimentos = repository.listarMovimentosDoDia(emprego, data)
            if (_uiState.value.diaSelecionado != data) return // o usuário já trocou de dia
            divergencia.onSuccess { div ->
                _uiState.update {
                    it.copy(carregandoDia = false, divergencia = div, extratoRegistrado = extrato, movimentos = movimentos)
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        carregandoDia = false, extratoRegistrado = extrato, movimentos = movimentos,
                        mensagemErro = e.message ?: MSG_DIA
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            _uiState.update { it.copy(carregandoDia = false, mensagemErro = e.message ?: MSG_DIA) }
        } catch (e: Exception) {
            Timber.e(e, "evento=conciliacao_dia_falha emprego=%d data=%s", emprego, data)
            _uiState.update { it.copy(carregandoDia = false, mensagemErro = MSG_DIA) }
        }
    }

    // ---------------------------------------------------------------- extrato oficial

    private fun registrarExtratoDoDia() {
        val emprego = empregoId ?: return
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.ocupado) return
        if (s.eventosForm.isEmpty()) {
            erro("Adicione ao menos um evento do extrato.")
            return
        }
        val agora = LocalDateTime.now(clock)
        val eventos = mutableListOf<ExtratoOficialEvento>()
        s.eventosForm.forEachIndexed { i, f ->
            val n = i + 1
            val credito = TextoMinutos.analisar(f.credito.ifBlank { "0:00" })
            val debito = TextoMinutos.analisar(f.debito.ifBlank { "0:00" })
            val saldo = if (f.saldoOficial.isBlank()) null else TextoMinutos.analisar(f.saldoOficial, permitirNegativo = true)
            val problema = when {
                credito == null -> "Evento $n do extrato: crédito inválido; use o formato HH:mm."
                debito == null -> "Evento $n do extrato: débito inválido; use o formato HH:mm."
                f.saldoOficial.isNotBlank() && saldo == null -> "Evento $n do extrato: saldo oficial inválido; use HH:mm (aceita sinal de menos)."
                f.status.isBlank() -> "Evento $n do extrato: informe o status."
                else -> null
            }
            if (problema != null) {
                erro(problema)
                return
            }
            eventos += ExtratoOficialEvento(
                empregoId = emprego, data = data, codigoEvento = f.codigo.trim(), descricao = f.descricao.trim(),
                minutosCredito = credito!!, minutosDebito = debito!!, saldoOficialMin = saldo,
                statusOficial = f.status.trim(), criadoEm = agora
            )
        }
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        viewModelScope.launch {
            registrarExtrato(eventos).onSuccess { gravados ->
                // O extrato muda a divergência: qualquer prévia anterior deixa de valer.
                invalidarPrevia()
                _uiState.update { it.copy(eventosForm = emptyList()) }
                carregarDadosDoDia(data)
                _uiState.update { it.copy(ocupado = false) }
                carregarLista()
                emitir(if (gravados == 0) "Esse extrato já estava registrado; nada novo foi gravado." else "Extrato registrado ($gravados evento(s)).")
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível gravar o extrato oficial.") }
            }
        }
    }

    // ---------------------------------------------------------------- decisões, prévia e aplicação

    private fun alterarDecisoes(transformar: (List<DecisaoForm>) -> List<DecisaoForm>) {
        // Mexer em qualquer decisão invalida a prévia: Aplicar só vale para o que foi simulado.
        decisoesDaPrevia = null
        _uiState.update { it.copy(decisoesForm = transformar(it.decisoesForm), previa = null) }
    }

    private fun invalidarPrevia() {
        decisoesDaPrevia = null
        _uiState.update { it.copy(previa = null) }
    }

    private fun descartarPrevia() = invalidarPrevia()

    /** Converte as linhas digitadas em decisões de domínio; a validação do domínio vira mensagem. */
    private fun montarDecisoes(formularios: List<DecisaoForm>): List<DecisaoConciliacao>? {
        val decisoes = mutableListOf<DecisaoConciliacao>()
        formularios.forEachIndexed { i, f ->
            val n = i + 1
            val minutos = TextoMinutos.analisar(f.minutos)
            if (minutos == null) {
                erro("Decisão $n: informe os minutos no formato HH:mm.")
                return null
            }
            try {
                decisoes += DecisaoConciliacao(
                    categoria = f.categoria, tipo = f.tipo, minutos = minutos,
                    justificativa = f.justificativa.trim(), competencia = f.competencia.trim().ifBlank { null }
                )
            } catch (e: IllegalArgumentException) {
                // O domínio já fala em pt-BR; só dizemos qual decisão é.
                erro("Decisão $n: ${e.message ?: "dados inválidos."}")
                return null
            }
        }
        return decisoes
    }

    private fun gerarPrevia() {
        val emprego = empregoId ?: return
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.ocupado) return
        if (s.decisoesForm.isEmpty()) {
            erro("Adicione ao menos uma decisão antes de gerar a prévia.")
            return
        }
        val formularios = s.decisoesForm
        val decisoes = montarDecisoes(formularios) ?: return
        _uiState.update { it.copy(ocupado = true, mensagemErro = null, previa = null) }
        decisoesDaPrevia = null
        viewModelScope.launch {
            conciliar.previa(emprego, data, decisoes).onSuccess { previa ->
                // Se o usuário editou as decisões enquanto calculava, a prévia já nasce velha.
                if (_uiState.value.decisoesForm == formularios) {
                    decisoesDaPrevia = formularios
                    _uiState.update { it.copy(ocupado = false, previa = previa) }
                } else {
                    _uiState.update { it.copy(ocupado = false) }
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível calcular a prévia da conciliação.") }
            }
        }
    }

    private fun aplicar() {
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.ocupado) return
        val previa = s.previa
        if (previa == null || decisoesDaPrevia != s.decisoesForm) {
            Timber.w("evento=conciliacao_aplicar_recusado esperado=previa_vigente recebido=%s", if (previa == null) "sem_previa" else "previa_desatualizada")
            invalidarPrevia()
            erro("Gere a prévia antes de aplicar.")
            return
        }
        if (previa.jaAplicado || previa.movimentos.isEmpty()) {
            invalidarPrevia()
            emitir("Essas decisões já estavam aplicadas; nada foi alterado.")
            return
        }
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        viewModelScope.launch {
            conciliar.aplicar(previa).onSuccess {
                decisoesDaPrevia = null
                _uiState.update { it.copy(previa = null, decisoesForm = emptyList()) }
                carregarDadosDoDia(data)
                _uiState.update { it.copy(ocupado = false) }
                carregarLista()
                emitir("Conciliação aplicada.")
            }.onFailure { e ->
                if (e is CancellationException) throw e
                // A recusa (ex.: ponto editado depois da prévia) torna a prévia inválida: refazer.
                decisoesDaPrevia = null
                _uiState.update {
                    it.copy(ocupado = false, previa = null, mensagemErro = e.message ?: "Não foi possível aplicar a conciliação.")
                }
            }
        }
    }

    // ---------------------------------------------------------------- reversão

    private fun reverterMovimento(movimentoId: Long, justificativa: String) {
        val data = _uiState.value.diaSelecionado ?: return
        if (_uiState.value.ocupado) return
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        viewModelScope.launch {
            reverter(movimentoId, justificativa).onSuccess {
                // O ajuste inverso muda o banco: a prévia anterior não vale mais.
                invalidarPrevia()
                carregarDadosDoDia(data)
                _uiState.update { it.copy(ocupado = false) }
                carregarLista()
                emitir("Conciliação revertida.")
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível reverter a conciliação.") }
            }
        }
    }

    // ---------------------------------------------------------------- utilitários

    private fun erro(mensagem: String) {
        _uiState.update { it.copy(mensagemErro = mensagem) }
    }

    private fun emitir(mensagem: String) {
        viewModelScope.launch { _eventos.emit(ConciliacaoEvent.MostrarMensagem(mensagem)) }
    }

    private companion object {
        const val MSG_LISTA = "Não foi possível listar os dias para conciliação."
        const val MSG_DIA = "Não foi possível carregar o dia."
    }
}
