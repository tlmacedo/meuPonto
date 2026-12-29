// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeAjustesSaldo.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.VerificarAjusteEditavelUseCase
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import android.content.Context
import br.com.tlmacedo.meuponto.R

/**
 * Ajustes de saldo do dia na Home: observação dos ajustes do dia selecionado, formulário de
 * novo ajuste, edição e exclusão.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeAjustesSaldo(
    private val context: Context,
    private val textos: ResolvedorTextos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val uiState: StateFlow<HomeUiState>,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val registrarAjusteSaldoUseCase: RegistrarAjusteSaldoUseCase,
    private val verificarAjusteEditavel: VerificarAjusteEditavelUseCase,
    private val carregarBancoHoras: () -> Unit
) {
    internal fun observarAjustesSaldoDoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarAjustesSaldoDoDia")
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id to state.dataSelecionada }
                .distinctUntilChanged()
                .collectLatest { (empregoId, dataSelecionada) ->
                    if (empregoId == null || empregoId <= 0L) {
                        _uiState.update { it.copy(ajustesSaldoDoDia = emptyList()) }
                        return@collectLatest
                    }

                    val ajustesDoDia = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                        .filter { ajuste -> ajuste.data == dataSelecionada }
                        .sortedWith(compareBy({ it.data }, { it.criadoEm }))

                    _uiState.update { it.copy(ajustesSaldoDoDia = ajustesDoDia) }
                }
        }
    }

    internal fun editarAjusteSaldo(
        ajuste: br.com.tlmacedo.meuponto.domain.model.AjusteSaldo,
        horas: Int,
        minutos: Int
    ) {
        viewModelScope.launch {
            if (bloqueado(ajuste)) return@launch
            val sinal = if (ajuste.minutos < 0) -1 else 1
            val totalMinutos = (horas * 60 + minutos) * sinal

            ajusteSaldoRepository.atualizar(
                ajuste.copy(
                    minutos = totalMinutos,
                    atualizadoEm = LocalDateTime.now()
                )
            )

            recarregarAjustesSaldoDoDiaAtual()
            carregarBancoHoras()
        }
    }

    internal fun excluirAjusteSaldo(
        ajuste: br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
    ) {
        viewModelScope.launch {
            if (bloqueado(ajuste)) return@launch
            ajusteSaldoRepository.excluirPorId(ajuste.id)

            recarregarAjustesSaldoDoDiaAtual()
            carregarBancoHoras()
        }
    }

    /** Ajuste de conciliação ativo não pode ser editado nem excluído aqui: avisa o usuário e devolve true. */
    private suspend fun bloqueado(ajuste: br.com.tlmacedo.meuponto.domain.model.AjusteSaldo): Boolean {
        // motivoDoBloqueio já trata exceção como bloqueio (texto do domínio + Timber.e), nunca como liberação.
        val motivo = verificarAjusteEditavel.motivoDoBloqueio(ajuste) ?: return false
        _uiEvent.emit(HomeUiEvent.MostrarErro(textos.de(motivo)))
        return true
    }

    internal suspend fun recarregarAjustesSaldoDoDiaAtual() {
        val state = _uiState.value
        val empregoId = state.empregoAtivo?.id

        if (empregoId == null || empregoId <= 0L) {
            _uiState.update { it.copy(ajustesSaldoDoDia = emptyList()) }
            return
        }

        val ajustesDoDia = ajusteSaldoRepository.buscarPorEmprego(empregoId)
            .filter { ajuste -> ajuste.data == state.dataSelecionada }
            .sortedWith(compareBy({ it.data }, { it.criadoEm }))

        _uiState.update { it.copy(ajustesSaldoDoDia = ajustesDoDia) }
    }

    /** Abre o dialog de criação de ajuste de saldo, resetando o formulário. */
    internal fun abrirNovoAjusteSaldo() {
        _uiState.update {
            it.copy(
                mostrarDialogNovoAjusteSaldo = true,
                novoAjusteIsCredito = true,
                novoAjusteHoras = 0,
                novoAjusteMinutos = 0,
                novoAjusteJustificativa = "",
                novoAjusteErro = null
            )
        }
    }

    internal fun fecharNovoAjusteSaldo() {
        _uiState.update { it.copy(mostrarDialogNovoAjusteSaldo = false, novoAjusteErro = null) }
    }

    /**
     * Registra um novo ajuste de saldo para a data selecionada via [RegistrarAjusteSaldoUseCase],
     * reutilizando as mesmas validações de negócio (minutos != 0, justificativa 10-500 chars,
     * sem data futura, limite de 4h por ajuste) já aplicadas na tela de gestão de ajustes.
     */
    internal fun salvarNovoAjusteSaldo() {
        val state = _uiState.value
        val empregoId = state.empregoAtivo?.id
        if (empregoId == null || empregoId <= 0L) return

        val sinal = if (state.novoAjusteIsCredito) 1 else -1
        val minutos = (state.novoAjusteHoras * 60 + state.novoAjusteMinutos) * sinal

        viewModelScope.launch {
            Timber.i(
                "evento=home_ajuste_saldo_fluxo_inicio func=salvarNovoAjusteSaldo empregoId=%d data=%s minutos=%d",
                empregoId,
                state.dataSelecionada,
                minutos
            )
            _uiState.update { it.copy(novoAjusteSalvando = true, novoAjusteErro = null) }

            when (
                val resultado = registrarAjusteSaldoUseCase(
                    empregoId = empregoId,
                    data = state.dataSelecionada,
                    minutos = minutos,
                    justificativa = state.novoAjusteJustificativa.trim()
                )
            ) {
                is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso -> {
                    Timber.i(
                        "evento=home_ajuste_saldo_sucesso func=salvarNovoAjusteSaldo ajusteId=%d",
                        resultado.ajuste.id
                    )
                    _uiState.update {
                        it.copy(mostrarDialogNovoAjusteSaldo = false, novoAjusteSalvando = false)
                    }
                    recarregarAjustesSaldoDoDiaAtual()
                    carregarBancoHoras()
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_ajuste_de_saldo_registrado)))
                }

                is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro -> {
                    // Resolvida uma vez: a mesma frase vai para o log e para o diálogo, como antes.
                    val mensagem = textos.de(resultado.texto)
                    Timber.w(
                        "evento=home_ajuste_saldo_erro func=salvarNovoAjusteSaldo mensagem=%s",
                        mensagem
                    )
                    _uiState.update {
                        it.copy(novoAjusteSalvando = false, novoAjusteErro = mensagem)
                    }
                }
            }
        }
    }
}
