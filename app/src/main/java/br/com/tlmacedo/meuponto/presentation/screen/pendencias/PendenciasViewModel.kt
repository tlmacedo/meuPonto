package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.backup.SincronizarBackupNuvemUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ModoLote
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResolverDiasEmLoteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResolverInconsistenciaUseCase
import kotlin.coroutines.cancellation.CancellationException
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.SugerirJustificativaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context

@HiltViewModel
class PendenciasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val listarPendenciasPontoUseCase: ListarPendenciasPontoUseCase,
    private val sugerirJustificativaUseCase: SugerirJustificativaUseCase,
    private val resolverInconsistenciaUseCase: ResolverInconsistenciaUseCase,
    private val calcularSaudeDoEmpregoUseCase: CalcularSaudeDoEmpregoUseCase,
    private val sincronizarBackupNuvemUseCase: SincronizarBackupNuvemUseCase,
    private val resolverDiasEmLoteUseCase: ResolverDiasEmLoteUseCase,
    private val textos: ResolvedorTextos,
) : ViewModel() {

    private val recursos get() = context.resources
    private val _uiState = MutableStateFlow(PendenciasUiState())
    val uiState: StateFlow<PendenciasUiState> = _uiState.asStateFlow()

    init {
        onEvent(PendenciasEvent.Carregar)
    }

    fun onEvent(event: PendenciasEvent) {
        when (event) {
            PendenciasEvent.Carregar -> carregarPendencias()
            is PendenciasEvent.AlterarMes -> {
                _uiState.update { it.copy(mesReferencia = it.mesReferencia.plusMonths(event.delta)) }
                carregarPendencias()
            }

            PendenciasEvent.LimparErro -> _uiState.update { it.copy(mensagemErro = null) }
            PendenciasEvent.LimparSucesso -> _uiState.update { it.copy(mensagemSucesso = null) }
            is PendenciasEvent.AbrirDialogoJustificativa -> abrirDialogoJustificativa(event.pendencia)
            PendenciasEvent.FecharDialogoJustificativa -> _uiState.update {
                it.copy(
                    dialogoJustificativa = null
                )
            }

            is PendenciasEvent.AlterarTextoJustificativa -> {
                _uiState.update { state ->
                    state.copy(
                        dialogoJustificativa = state.dialogoJustificativa?.copy(textoAtual = event.texto)
                    )
                }
            }

            is PendenciasEvent.SelecionarSugestao -> {
                _uiState.update { state ->
                    state.copy(
                        dialogoJustificativa = state.dialogoJustificativa?.copy(textoAtual = event.sugestao)
                    )
                }
            }

            is PendenciasEvent.ConfirmarJustificativa -> salvarJustificativa(
                event.data,
                event.justificativa
            )

            PendenciasEvent.AbrirLote -> _uiState.update { it.copy(lote = LoteState()) }
            PendenciasEvent.FecharLote -> _uiState.update { it.copy(lote = null) }
            is PendenciasEvent.AlterarPeriodoLote -> alterarLote { it.copy(inicio = event.inicio, fim = event.fim) }
            is PendenciasEvent.AlterarMotivoLote -> alterarLote { it.copy(motivo = event.texto) }
            is PendenciasEvent.AlterarModoLote -> alterarLote { it.copy(modo = event.modo) }
            PendenciasEvent.ConfirmarLote -> confirmarLote()
            PendenciasEvent.DesfazerLote -> desfazerLote()
        }
    }

    private fun alterarLote(bloco: (LoteState) -> LoteState) {
        _uiState.update { s -> s.copy(lote = s.lote?.let(bloco)) }
    }

    private fun confirmarLote() {
        val s = _uiState.value
        val lote = s.lote ?: return
        val empregoId = s.empregoId ?: return
        val inicio = lote.inicio ?: return
        val fim = lote.fim ?: return
        if (s.isAplicandoLote) return

        viewModelScope.launch {
            _uiState.update { it.copy(isAplicandoLote = true) }
            try {
                val r = when (lote.modo) {
                    ModoLote.JUSTIFICATIVA -> resolverDiasEmLoteUseCase.justificar(empregoId, inicio, fim, lote.motivo)
                    ModoLote.AUSENCIA -> resolverDiasEmLoteUseCase.registrarAusencia(empregoId, inicio, fim, lote.motivo)
                }
                val erro = r.erro
                if (erro != null) {
                    _uiState.update { it.copy(isAplicandoLote = false, mensagemErro = textos.de(erro)) }
                } else if (r.aplicados.isEmpty() && r.recusados > 0) {
                    // Recusa total: é erro; mantém o sheet aberto (com o motivo) e o último lote anterior.
                    _uiState.update { it.copy(isAplicandoLote = false, mensagemErro = textoResultadoLote(r, recursos, textos)) }
                } else {
                    _uiState.update {
                        it.copy(
                            isAplicandoLote = false,
                            lote = null,
                            // Sem nada aplicado (e sem recusa) o Desfazer do lote anterior continua valendo.
                            ultimoLote = if (r.aplicados.isNotEmpty()) r else it.ultimoLote,
                            ultimoLoteEmpregoId = if (r.aplicados.isNotEmpty()) empregoId else it.ultimoLoteEmpregoId,
                            mensagemSucesso = textoResultadoLote(r, recursos, textos)
                        )
                    }
                    carregarPendencias()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isAplicandoLote = false, mensagemErro = recursos.getString(R.string.pend_erro_lote))
                }
                // Parte do lote pode ter sido gravada antes da falha: recarrega sem apagar o erro.
                carregarPendencias(manterErro = true)
            }
        }
    }

    private fun desfazerLote() {
        val s = _uiState.value
        val ultimo = s.ultimoLote ?: return
        val empregoId = s.ultimoLoteEmpregoId ?: return
        viewModelScope.launch {
            try {
                resolverDiasEmLoteUseCase.desfazer(empregoId, ultimo)
                // Só limpa depois de concluir, para permitir nova tentativa em caso de falha.
                _uiState.update { it.copy(ultimoLote = null, ultimoLoteEmpregoId = null, mensagemSucesso = recursos.getString(R.string.pend_lote_desfeito)) }
                carregarPendencias()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(mensagemErro = recursos.getString(R.string.pend_erro_desfazer)) }
            }
        }
    }

    private fun carregarPendencias(manterErro: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, mensagemErro = if (manterErro) it.mensagemErro else null) }

            try {
                /*
                 * O Painel de pendências é aberto diretamente pelo menu de Relatórios.
                 * Por isso, todas as dependências de carregamento inicial precisam ficar
                 * protegidas aqui. Antes, a sincronização de backup e a leitura do emprego
                 * ativo executavam fora do try/catch, permitindo que uma falha escapasse
                 * do viewModelScope e derrubasse o app durante a abertura da tela.
                 */
                sincronizarBackupNuvemUseCase()

                val emprego = obterEmpregoAtivoUseCase.observar().first()
                if (emprego == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            mensagemErro = recursos.getString(R.string.pend_sem_emprego)
                        )
                    }
                    return@launch
                }

                val mes = _uiState.value.mesReferencia
                val resultado = listarPendenciasPontoUseCase(
                    empregoId = emprego.id,
                    dataInicio = mes.atDay(1),
                    dataFim = mes.atEndOfMonth()
                )
                val saude = calcularSaudeDoEmpregoUseCase(emprego.id, mes)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        resultado = resultado,
                        saude = saude,
                        empregoId = emprego.id
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mensagemErro = recursos.getString(R.string.pend_erro_carregar)
                    )
                }
            }
        }
    }

    private fun abrirDialogoJustificativa(pendencia: PendenciaDia) {
        // As sugestões saem no idioma do app; a que a pessoa tocar é gravada como texto, igual a uma digitada.
        val sugestoes =
            sugerirJustificativaUseCase(pendencia.inconsistencias.map { it.inconsistencia }).map(textos::de)
        _uiState.update {
            it.copy(
                dialogoJustificativa = DialogoJustificativaState(
                    pendencia = pendencia,
                    sugestoes = sugestoes,
                    textoAtual = pendencia.justificativa.orEmpty()
                )
            )
        }
    }

    private fun salvarJustificativa(data: LocalDate, justificativa: String) {
        val empregoId = _uiState.value.empregoId ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSalvandoJustificativa = true) }

            when (val resultado = resolverInconsistenciaUseCase(empregoId, data, justificativa)) {
                is ResolverInconsistenciaUseCase.Resultado.Sucesso -> {
                    _uiState.update {
                        it.copy(
                            isSalvandoJustificativa = false,
                            dialogoJustificativa = null,
                            ultimoLote = null,
                            ultimoLoteEmpregoId = null,
                            mensagemSucesso = if (justificativa.isBlank()) {
                                recursos.getString(R.string.pend_justificativa_removida)
                            } else {
                                recursos.getString(R.string.pend_justificativa_salva)
                            }
                        )
                    }
                    carregarPendencias()
                }

                is ResolverInconsistenciaUseCase.Resultado.Erro -> {
                    _uiState.update {
                        it.copy(
                            isSalvandoJustificativa = false,
                            mensagemErro = textos.de(resultado.texto)
                        )
                    }
                }
            }
        }
    }
}
