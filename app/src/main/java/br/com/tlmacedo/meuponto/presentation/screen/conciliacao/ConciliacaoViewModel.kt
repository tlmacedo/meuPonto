package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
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
 * Nenhuma exceção sai daqui: toda falha vira mensagem em pt-BR ([ConciliacaoUiState.mensagemErro] para o
 * dia e as ações; [ConciliacaoUiState.erroLista] para a lista).
 *
 * Corrida: há dois escopos de trabalho, a lista ([listaJob]) e o dia ([diaJob]). Trocar de dia/mês cancela o
 * job antigo e incrementa a geração do escopo; toda escrita de estado depois de um `await` confere se a
 * geração ainda é a da operação e, se não for, descarta o resultado. Assim uma operação antiga nunca
 * zera `ocupado`, limpa formulários ou mostra erro no dia/mês novo.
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
    private val simulador: SimuladorDoDia,
    private val clock: Clock
) : ViewModel() {

    private val hoje: LocalDate get() = LocalDate.now(clock)

    private val _uiState = MutableStateFlow(
        ConciliacaoUiState(mes = YearMonth.from(LocalDate.now(clock)))
    )
    val uiState: StateFlow<ConciliacaoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<ConciliacaoEvent>(extraBufferCapacity = EVENTOS_EM_FILA)
    val eventos: SharedFlow<ConciliacaoEvent> = _eventos.asSharedFlow()

    private var empregoId: Long? = null
    private var listaJob: Job? = null
    private var diaJob: Job? = null // operações de gravação do dia (registrar, prévia, aplicar, reverter)
    private var cargaJob: Job? = null // carga do dia: separada, para nenhuma operação a cancelar no meio
    private var geracaoLista = 0L
    private var geracaoDia = 0L
    private var proximoIdLocal = 1L

    // Decisões (como digitadas) para as quais a prévia vigente foi calculada; defesa extra no Aplicar.
    private var decisoesDaPrevia: List<DecisaoForm>? = null

    init {
        carregarLista()
        observarSimulacao()
    }

    fun onAction(action: ConciliacaoAction) {
        when (action) {
            ConciliacaoAction.MesAnterior -> navegarMes(-1)
            ConciliacaoAction.MesProximo -> navegarMes(+1)
            ConciliacaoAction.Recarregar -> if (_uiState.value.diaSelecionado == null) carregarLista()
            is ConciliacaoAction.AbrirDia -> abrirDia(action.data)
            // Com gravação em andamento o voltar é recusado (a UI também o desabilita): cancelar no meio de
            // uma transação e recarregar a lista logo em seguida poderia mostrar o estado de antes.
            ConciliacaoAction.VoltarParaLista -> if (!_uiState.value.ocupado) voltarParaLista()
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
            ConciliacaoAction.UsarSugestao -> usarSugestao()
            ConciliacaoAction.GerarPrevia -> gerarPrevia()
            ConciliacaoAction.DescartarPrevia -> descartarPrevia()
            ConciliacaoAction.Aplicar -> aplicar()
            is ConciliacaoAction.ReverterMovimento -> reverterMovimento(action.movimentoId, action.justificativa)
            is ConciliacaoAction.AlterarSalarioSimulacao -> _uiState.update { it.copy(salarioTexto = action.texto) }
            is ConciliacaoAction.AlterarContracheque -> _uiState.update { it.copy(contrachequeTexto = action.texto) }
            ConciliacaoAction.LimparErro -> _uiState.update { it.copy(mensagemErro = null) }
        }
    }

    // ---------------------------------------------------------------- lista de dias

    private fun navegarMes(delta: Long) {
        // Trocar de mês fecha o dia aberto: com gravação ou carga em andamento seria o mesmo que "voltar", recusado.
        if (_uiState.value.bloqueado) return
        val novo = _uiState.value.mes.plusMonths(delta)
        // Não há conciliação de mês futuro: o "próximo" para no mês corrente.
        if (novo.isAfter(YearMonth.from(hoje))) return
        _uiState.update { it.copy(mes = novo) }
        voltarParaLista(recarregar = false)
        carregarLista()
    }

    /**
     * Carrega os dias do mês atual. Se o emprego ativo ainda não foi obtido (falhou antes), tenta de novo
     * aqui, então "Recarregar" também recupera de uma falha inicial.
     */
    private fun carregarLista() {
        val mes = _uiState.value.mes
        // O fim é limitado a hoje: dias futuros não têm ponto nem retido para conciliar.
        val fim = minOf(mes.atEndOfMonth(), hoje)
        listaJob?.cancel()
        val geracao = ++geracaoLista
        _uiState.update {
            it.copy(carregandoLista = true, erroLista = null, podeAvancarMes = mes.isBefore(YearMonth.from(hoje)))
        }
        listaJob = viewModelScope.launch {
            val emprego = empregoId ?: obterEmprego(geracao) ?: return@launch
            val resultado = listarDias(emprego, mes.atDay(1), fim)
            if (geracao != geracaoLista) return@launch // mês trocado enquanto calculava: resultado velho
            resultado.onSuccess { dias ->
                _uiState.update { it.copy(carregandoLista = false, dias = dias) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Timber.w(e, "evento=conciliacao_lista_falha esperado=dias recebido=%s", e.message)
                _uiState.update { it.copy(carregandoLista = false, dias = emptyList(), erroLista = mensagemDaListaComAcao(e)) }
            }
        }
    }

    /** Obtém o emprego ativo; nulo (com erro da lista já no estado) se não houver ou se a geração caducou. */
    private suspend fun obterEmprego(geracao: Long): Long? {
        val r = obterEmpregoAtivo()
        if (geracao != geracaoLista) return null
        return when (r) {
            is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> {
                empregoId = r.emprego.id
                _uiState.update { it.copy(empregoNome = r.emprego.apelido ?: r.emprego.nome, empregoLogo = r.emprego.logo) }
                r.emprego.id
            }
            is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado ->
                falhaInicial("Cadastre um emprego para conciliar o banco de horas.")
            is ObterEmpregoAtivoUseCase.Resultado.Erro -> falhaInicial("${r.mensagem} $ACAO_LISTA")
        }
    }

    private fun falhaInicial(mensagem: String): Long? {
        Timber.w("evento=conciliacao_sem_emprego esperado=emprego_ativo recebido=%s", mensagem)
        _uiState.update { it.copy(carregandoLista = false, erroLista = mensagem) }
        return null
    }

    // ---------------------------------------------------------------- dia aberto

    /** Encerra o escopo do dia: cancela o job e invalida (por geração) qualquer escrita que ainda chegue. */
    private fun encerrarEscopoDia(): Long {
        diaJob?.cancel()
        cargaJob?.cancel()
        decisoesDaPrevia = null
        return ++geracaoDia
    }

    /** Escreve no estado só se a operação ainda é a vigente do dia; devolve se escreveu. */
    private fun atualizarDia(geracao: Long, bloco: (ConciliacaoUiState) -> ConciliacaoUiState): Boolean {
        if (geracao != geracaoDia) return false
        _uiState.update(bloco)
        return true
    }

    /**
     * Lança uma operação de gravação do dia. Só cancela a operação anterior de gravação: a carga do dia
     * ([cargaJob]) nunca é cancelada por aqui (era ela quem zerava `carregandoDia`), e as ações só chegam
     * a este ponto com a carga já concluída (ver [ConciliacaoUiState.bloqueado]).
     */
    private fun lancarNoDia(bloco: suspend () -> Unit) {
        diaJob?.cancel()
        diaJob = viewModelScope.launch { bloco() }
    }

    private fun voltarParaLista(recarregar: Boolean = true) {
        encerrarEscopoDia()
        _uiState.update { it.limparDia() }
        // Ao voltar, a lista reflete o que foi aplicado/revertido no dia.
        if (recarregar) carregarLista()
    }

    private fun abrirDia(data: LocalDate) {
        if (data.isAfter(hoje)) {
            erro("Não é possível conciliar um dia futuro.")
            return
        }
        if (empregoId == null) {
            // Sem emprego a lista nem deveria existir; sem este erro o dia ficaria sem carga nem explicação.
            Timber.w("evento=conciliacao_abrir_dia_sem_emprego esperado=emprego_ativo recebido=nulo data=%s", data)
            erro("Não foi possível abrir o dia: o emprego ativo ainda não foi carregado. Volte e toque em Tentar de novo.")
            return
        }
        val geracao = encerrarEscopoDia()
        _uiState.update { it.limparDia(selecionado = data, carregando = true) }
        cargaJob = viewModelScope.launch { carregarDadosDoDia(data, geracao) }
    }

    /**
     * Relê divergência, extrato e movimentos do dia aberto (cada um lido uma vez só); falha vira erro de
     * divergência sem derrubar a tela. Descarta o resultado se o dia/geração já não for o desta operação.
     * Em QUALQUER falha a divergência é zerada (e os dados não lidos também): depois de uma gravação, o que
     * a tela mostrava antes ficou velho e não pode continuar passando por atual.
     * [aposGravacao] só muda o texto: a gravação foi feita, o que falhou foi reler o dia.
     */
    private suspend fun carregarDadosDoDia(data: LocalDate, geracao: Long, aposGravacao: Boolean = false) {
        val emprego = empregoId ?: run {
            // Defesa: sem emprego a carga não pode seguir; zera o carregando e mostra o erro (nunca um return mudo).
            Timber.w("evento=conciliacao_dia_sem_emprego esperado=emprego_ativo recebido=nulo data=%s", data)
            atualizarDia(geracao) { it.copy(carregandoDia = false, divergencia = null, erroDivergencia = MSG_DIA) }
            return
        }
        fun falha(causa: String) =
            if (aposGravacao) "A gravação foi feita, mas não foi possível reler o dia ($causa). Volte à lista e abra o dia de novo."
            else causa
        try {
            val extrato = repository.listarExtratoDoDia(emprego, data)
            val movimentos = repository.listarMovimentosDoDia(emprego, data)
            val divergencia = calcularDivergencia(emprego, data, extrato, movimentos)
            divergencia.onSuccess { div ->
                atualizarDia(geracao) {
                    it.copy(
                        carregandoDia = false, divergencia = div, erroDivergencia = null,
                        extratoRegistrado = extrato, movimentos = movimentos
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Timber.w(e, "evento=conciliacao_divergencia_falha emprego=%d data=%s esperado=divergencia recebido=falha", emprego, data)
                atualizarDia(geracao) {
                    it.copy(
                        carregandoDia = false, divergencia = null, extratoRegistrado = extrato, movimentos = movimentos,
                        erroDivergencia = falha(e.message ?: MSG_DIA)
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            Timber.w(e, "evento=conciliacao_dia_recusado emprego=%d data=%s esperado=movimentos_conhecidos recebido=desconhecido", emprego, data)
            atualizarDia(geracao) {
                it.copy(
                    carregandoDia = false, divergencia = null, extratoRegistrado = emptyList(), movimentos = emptyList(),
                    erroDivergencia = falha(e.message ?: MSG_DIA)
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "evento=conciliacao_dia_falha emprego=%d data=%s", emprego, data)
            atualizarDia(geracao) {
                it.copy(
                    carregandoDia = false, divergencia = null, extratoRegistrado = emptyList(), movimentos = emptyList(),
                    erroDivergencia = falha(MSG_DIA)
                )
            }
        }
    }

    // ---------------------------------------------------------------- extrato oficial

    private fun registrarExtratoDoDia() {
        val emprego = empregoId ?: return
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.bloqueado) return
        if (s.eventosForm.isEmpty()) {
            erro("Adicione ao menos um evento do extrato.")
            return
        }
        val eventos = when (val c = converterEventosDoExtrato(s.eventosForm, emprego, data, LocalDateTime.now(clock))) {
            is ConversaoExtrato.Invalido -> {
                erro(c.mensagem)
                return
            }
            is ConversaoExtrato.Valido -> c.eventos
        }
        val geracao = geracaoDia
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        lancarNoDia {
            registrarExtrato(eventos).onSuccess { gravados ->
                if (geracao != geracaoDia) return@onSuccess
                // O extrato muda a divergência: qualquer prévia anterior deixa de valer.
                decisoesDaPrevia = null
                atualizarDia(geracao) { it.copy(previa = null, eventosForm = emptyList()) }
                carregarDadosDoDia(data, geracao, aposGravacao = true)
                if (!atualizarDia(geracao) { it.copy(ocupado = false) }) return@onSuccess
                carregarLista()
                emitir(if (gravados == 0) "Esse extrato já estava registrado; nada novo foi gravado." else "Extrato registrado ($gravados evento(s)).")
            }.onFailure { e ->
                if (e is CancellationException) throw e
                atualizarDia(geracao) { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível gravar o extrato oficial.") }
            }
        }
    }

    // ---------------------------------------------------------------- decisões, prévia e aplicação

    private fun alterarDecisoes(transformar: (List<DecisaoForm>) -> List<DecisaoForm>) {
        // Mexer em qualquer decisão invalida a prévia: Aplicar só vale para o que foi simulado.
        decisoesDaPrevia = null
        _uiState.update { it.copy(decisoesForm = transformar(it.decisoesForm), previa = null) }
    }

    /** Copia a sugestão para as decisões, uma vez só: tocar de novo não repete a mesma linha. */
    private fun usarSugestao() {
        val s = _uiState.value
        if (s.bloqueado) return
        val sugestao = s.sugestaoDecisao ?: return
        if (s.decisoesForm.any { it.mesmaDecisaoQue(sugestao) }) return
        alterarDecisoes { it + sugestao.copy(id = proximoIdLocal++) }
    }

    private fun invalidarPrevia() {
        decisoesDaPrevia = null
        _uiState.update { it.copy(previa = null) }
    }

    private fun descartarPrevia() = invalidarPrevia()

    /** Converte as linhas digitadas em decisões de domínio; a recusa vira mensagem e devolve nulo. */
    private fun montarDecisoes(formularios: List<DecisaoForm>): List<DecisaoConciliacao>? =
        when (val c = converterDecisoes(formularios)) {
            is ConversaoDecisoes.Invalida -> {
                erro(c.mensagem)
                null
            }
            is ConversaoDecisoes.Valida -> c.decisoes
        }

    private fun gerarPrevia() {
        val emprego = empregoId ?: return
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.bloqueado) return
        if (s.decisoesForm.isEmpty()) {
            erro("Adicione ao menos uma decisão antes de gerar a prévia.")
            return
        }
        val formularios = s.decisoesForm
        val decisoes = montarDecisoes(formularios) ?: return
        val geracao = geracaoDia
        _uiState.update { it.copy(ocupado = true, mensagemErro = null, previa = null) }
        decisoesDaPrevia = null
        lancarNoDia {
            conciliar.previa(emprego, data, decisoes).onSuccess { previa ->
                if (geracao != geracaoDia) return@onSuccess
                // Se o usuário editou as decisões enquanto calculava, a prévia já nasce velha.
                if (_uiState.value.decisoesForm == formularios) {
                    decisoesDaPrevia = formularios
                    atualizarDia(geracao) { it.copy(ocupado = false, previa = previa) }
                } else {
                    atualizarDia(geracao) { it.copy(ocupado = false) }
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                atualizarDia(geracao) { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível calcular a prévia da conciliação.") }
            }
        }
    }

    private fun aplicar() {
        val s = _uiState.value
        val data = s.diaSelecionado ?: return
        if (s.bloqueado) return
        val previa = s.previa
        if (previa == null || decisoesDaPrevia != s.decisoesForm) {
            Timber.w("evento=conciliacao_aplicar_recusado esperado=previa_vigente recebido=%s", if (previa == null) "sem_previa" else "previa_desatualizada")
            invalidarPrevia()
            erro("Gere a prévia antes de aplicar.")
            return
        }
        if (previa.jaAplicado) {
            invalidarPrevia()
            emitir("Essas decisões já estavam aplicadas; nada foi alterado.")
            return
        }
        if (previa.movimentos.isEmpty()) {
            invalidarPrevia()
            erro("A prévia não tem movimentos para aplicar; revise as decisões.")
            return
        }
        val geracao = geracaoDia
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        lancarNoDia {
            conciliar.aplicar(previa).onSuccess {
                if (geracao != geracaoDia) return@onSuccess
                decisoesDaPrevia = null
                atualizarDia(geracao) { it.copy(previa = null, decisoesForm = emptyList()) }
                carregarDadosDoDia(data, geracao, aposGravacao = true)
                if (!atualizarDia(geracao) { it.copy(ocupado = false) }) return@onSuccess
                carregarLista()
                emitir("Conciliação aplicada.")
            }.onFailure { e ->
                if (e is CancellationException) throw e
                // A recusa (ex.: ponto editado depois da prévia) torna a prévia inválida: refazer.
                if (geracao != geracaoDia) return@onFailure
                decisoesDaPrevia = null
                atualizarDia(geracao) {
                    it.copy(ocupado = false, previa = null, mensagemErro = e.message ?: "Não foi possível aplicar a conciliação.")
                }
            }
        }
    }

    // ---------------------------------------------------------------- reversão

    private fun reverterMovimento(movimentoId: Long, justificativa: String) {
        val data = _uiState.value.diaSelecionado ?: return
        if (_uiState.value.bloqueado) {
            // Pedido recusado: sem aviso o usuário acharia que reverteu (o diálogo da tela segue aberto).
            emitir("Aguarde a operação em andamento.")
            return
        }
        val geracao = geracaoDia
        _uiState.update { it.copy(ocupado = true, mensagemErro = null) }
        lancarNoDia {
            reverter(movimentoId, justificativa).onSuccess { resultado ->
                if (geracao != geracaoDia) return@onSuccess
                // O ajuste inverso muda o banco: a prévia anterior não vale mais.
                decisoesDaPrevia = null
                atualizarDia(geracao) { it.copy(previa = null) }
                carregarDadosDoDia(data, geracao, aposGravacao = true)
                if (!atualizarDia(geracao) { it.copy(ocupado = false) }) return@onSuccess
                carregarLista()
                emitir(mensagemDaReversao(resultado))
            }.onFailure { e ->
                if (e is CancellationException) throw e
                atualizarDia(geracao) { it.copy(ocupado = false, mensagemErro = e.message ?: "Não foi possível reverter a conciliação.") }
            }
        }
    }

    // ---------------------------------------------------------------- simulação (só cálculo, nunca grava)

    /**
     * Recalcula a simulação quando muda o que a alimenta (dia, minutos PAGO, salário digitado). É um coletor
     * próprio: não usa [diaJob]/[cargaJob] nem mexe em `ocupado`, então não trava nem compete com gravações.
     * O resultado só entra se o dia (geração) ainda for o mesmo.
     */
    private fun observarSimulacao() {
        viewModelScope.launch {
            _uiState.coletarSimulacao(simulador, empregoDoDia = { empregoId }, geracaoAtual = { geracaoDia }, escrever = ::atualizarDia)
        }
    }

    // ---------------------------------------------------------------- utilitários

    private fun erro(mensagem: String) {
        _uiState.update { it.copy(mensagemErro = mensagem) }
    }

    /**
     * Sem suspender: o buffer (ver [EVENTOS_EM_FILA]) só segura mensagens para coletores já inscritos e
     * mais lentos. Sem nenhum coletor (tela fora da composição) o evento é descartado; o estado da
     * tela continua correto, só o snackbar se perde. Troque por um Channel se isso passar a importar.
     */
    private fun emitir(mensagem: String) {
        if (!_eventos.tryEmit(ConciliacaoEvent.MostrarMensagem(mensagem))) {
            Timber.w("evento=conciliacao_mensagem_descartada esperado=fila_livre recebido=cheia mensagem=%s", mensagem)
        }
    }

    private companion object {
        const val MSG_DIA = "Não foi possível carregar o dia."
        const val EVENTOS_EM_FILA = 8
    }
}
