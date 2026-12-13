package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaReprocessado
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreverReprocessamentoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Estado da prévia de reprocessamento. [dias] só vale quando [calculado]; trocar o período volta a
 * [calculado] = false (a lista antiga não descreve o período novo). Nada aqui grava: levar um dia ao fluxo de
 * conciliação é feito pela tela ([ConciliacaoAction.AbrirDia]).
 */
data class ReprocessamentoUiState(
    val de: LocalDate,
    val ate: LocalDate,
    val carregando: Boolean = false,
    val calculado: Boolean = false,
    val dias: List<DiaReprocessado> = emptyList(),
    val erro: String? = null
) {
    /** Calculou, sem erro, e nenhum dia com decisão difere da regra vigente. */
    val nadaAReprocessar: Boolean
        get() = calculado && !carregando && erro == null && dias.isEmpty()

    val periodoInvalido: Boolean
        get() = ate.isBefore(de)
}

sealed interface ReprocessamentoAction {
    data class AlterarDe(val data: LocalDate) : ReprocessamentoAction
    data class AlterarAte(val data: LocalDate) : ReprocessamentoAction
    data object Calcular : ReprocessamentoAction

    /** A tela foi (re)aberta: um resultado de visita anterior pode estar velho e é recalculado. */
    data object AoEntrar : ReprocessamentoAction
}

/**
 * ViewModel da prévia de reprocessamento (spec 7.7). Separada da [ConciliacaoViewModel] de propósito: o
 * assunto é outro (somente leitura) e a ViewModel da conciliação já está no limite de tamanho. Toda falha
 * vira [ReprocessamentoUiState.erro] em pt-BR; nada é gravado.
 */
@HiltViewModel
class ReprocessamentoViewModel @Inject constructor(
    private val obterEmpregoAtivo: ObterEmpregoAtivoUseCase,
    private val preverReprocessamento: PreverReprocessamentoUseCase,
    clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LocalDate.now(clock).let { hoje -> ReprocessamentoUiState(de = hoje.withDayOfMonth(1), ate = hoje) }
    )
    val uiState: StateFlow<ReprocessamentoUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var geracao = 0L

    fun onAction(action: ReprocessamentoAction) {
        when (action) {
            is ReprocessamentoAction.AlterarDe -> alterarPeriodo { it.copy(de = action.data) }
            is ReprocessamentoAction.AlterarAte -> alterarPeriodo { it.copy(ate = action.data) }
            ReprocessamentoAction.Calcular -> calcular()
            ReprocessamentoAction.AoEntrar -> if (_uiState.value.calculado) calcular()
        }
    }

    /** Mudar o período invalida o resultado anterior e cancela um cálculo em andamento. */
    private fun alterarPeriodo(transformar: (ReprocessamentoUiState) -> ReprocessamentoUiState) {
        job?.cancel()
        geracao++
        _uiState.update { transformar(it).copy(carregando = false, calculado = false, dias = emptyList(), erro = null) }
    }

    private fun calcular() {
        val s = _uiState.value
        if (s.carregando) return
        if (s.periodoInvalido) {
            _uiState.update { it.copy(erro = "O período é inválido: o fim vem antes do início.") }
            return
        }
        job?.cancel()
        val minha = ++geracao
        _uiState.update { it.copy(carregando = true, calculado = false, dias = emptyList(), erro = null) }
        job = viewModelScope.launch {
            try {
                val emprego = when (val r = obterEmpregoAtivo()) {
                    is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> r.emprego.id
                    is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado -> {
                        falhar(minha, "Cadastre um emprego para reprocessar o banco de horas.")
                        return@launch
                    }
                    is ObterEmpregoAtivoUseCase.Resultado.Erro -> {
                        falhar(minha, r.mensagem)
                        return@launch
                    }
                }
                preverReprocessamento(emprego, s.de, s.ate)
                    .onSuccess { dias ->
                        if (minha == geracao) _uiState.update { it.copy(carregando = false, calculado = true, dias = dias) }
                    }
                    .onFailure { e ->
                        if (e is CancellationException) throw e
                        Timber.w(e, "evento=reprocessamento_tela_falha esperado=dias recebido=%s", e.message)
                        falhar(minha, e.message ?: MSG_FALHA)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "evento=reprocessamento_tela_falha_inesperada")
                falhar(minha, MSG_FALHA)
            }
        }
    }

    private fun falhar(minha: Long, mensagem: String) {
        if (minha == geracao) _uiState.update { it.copy(carregando = false, calculado = false, erro = mensagem) }
    }

    private companion object {
        const val MSG_FALHA = "Não foi possível calcular a prévia do reprocessamento."
    }
}
