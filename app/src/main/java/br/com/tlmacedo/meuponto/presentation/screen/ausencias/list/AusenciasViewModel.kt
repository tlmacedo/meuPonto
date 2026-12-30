// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/AusenciasViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.extensions.entraComoTipoPrincipalDoDia
import br.com.tlmacedo.meuponto.domain.extensions.prioridade
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.ListarAusenciasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.AtualizarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoAtualizarAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel da tela de listagem de ausências.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.6.0 - Filtros múltiplos e lista unificada
 * @updated 12.2.0 - Adicionada visualização de calendário anual
 */
@HiltViewModel
class AusenciasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val listarAusenciasUseCase: ListarAusenciasUseCase,
    private val excluirAusenciaUseCase: ExcluirAusenciaUseCase,
    private val atualizarAusenciaUseCase: AtualizarAusenciaUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val agendarLembretesUseCase: AgendarLembretesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AusenciasUiState())
    val uiState: StateFlow<AusenciasUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<AusenciasUiEvent>()
    val uiEvent: SharedFlow<AusenciasUiEvent> = _uiEvent.asSharedFlow()

    private var ausenciasJob: Job? = null

    init {
        carregarEmpregoAtivo()
    }

    fun onAction(action: AusenciasAction) {
        when (action) {
            // Filtros
            is AusenciasAction.ToggleTipo -> toggleTipo(action.tipo)
            is AusenciasAction.FiltroAnoChange -> filtrarPorAno(action.ano)
            is AusenciasAction.AplicarFiltros -> aplicarFiltros(
                action.tipos,
                action.ano,
                action.ordem
            )
            is AusenciasAction.ToggleOrdem -> toggleOrdem()
            is AusenciasAction.LimparFiltros -> limparFiltros()

            // Visualização
            AusenciasAction.ToggleVisualizacao -> {
                _uiState.update { it.copy(visualizacaoCalendario = !it.visualizacaoCalendario) }
                atualizarDiasCalendario()
            }

            is AusenciasAction.MesChange -> {
                _uiState.update { it.copy(mesVisualizacao = action.mes) }
                // No modo anual, MesChange pode ser usado para scroll, não precisa atualizar tudo
            }

            // CRUD
            is AusenciasAction.NovaAusencia -> {
                viewModelScope.launch {
                    _uiEvent.emit(AusenciasUiEvent.NavegarParaNovaAusencia)
                }
            }

            is AusenciasAction.EditarAusencia -> {
                viewModelScope.launch {
                    _uiEvent.emit(AusenciasUiEvent.NavegarParaEditarAusencia(action.ausencia.id))
                }
            }

            is AusenciasAction.SolicitarExclusao -> solicitarExclusao(action.ausencia)
            is AusenciasAction.ConfirmarExclusao -> confirmarExclusao()
            is AusenciasAction.CancelarExclusao -> cancelarExclusao()
            is AusenciasAction.ToggleAtivo -> toggleAtivo(action.ausencia)

            // Visualização de foto
            is AusenciasAction.VisualizarFoto -> visualizarFoto(action.ausencia)
            is AusenciasAction.FecharModalFoto -> fecharModalFoto()
            is AusenciasAction.SalvarFotoEditada -> salvarFotoEditada(action.ausencia, action.novoPath)

            // Geral
            is AusenciasAction.LimparErro -> limparErro()
            is AusenciasAction.Voltar -> {
                viewModelScope.launch {
                    _uiEvent.emit(AusenciasUiEvent.Voltar)
                }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                _uiState.update { it.copy(empregoAtivo = emprego) }
                if (emprego != null) {
                    carregarTodasAusencias(emprego.id)
                }
            }
        }
    }

    private fun carregarTodasAusencias(empregoId: Long) {
        ausenciasJob?.cancel()

        ausenciasJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                listarAusenciasUseCase.observarTodas(empregoId).collect { ausencias ->
                    _uiState.update {
                        it.copy(
                            ausencias = ausencias,
                            isLoading = false
                        )
                    }
                    atualizarDiasCalendario()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = context.resources.getString(R.string.ausencia_erro_carregar, textos.deFalha(e))
                    )
                }
            }
        }
    }

    private fun atualizarDiasCalendario() {
        val state = _uiState.value
        val ausencias = state.ausencias.filter { it.ativo }

        // Carregamos o ano inteiro
        val ano = state.filtroAno ?: LocalDate.now().year
        val dataInicioAno = LocalDate.of(ano, 1, 1)
        val dataFimAno = LocalDate.of(ano, 12, 31)

        val diasList = mutableListOf<InfoDiaHistorico>()
        var dataAtual = dataInicioAno
        while (dataAtual <= dataFimAno) {
            val ausenciasDoDia =
                ausencias.filter { it.dataInicio <= dataAtual && it.dataFim >= dataAtual }

            val tipoAusencia = ausenciasDoDia
                .filter { it.entraComoTipoPrincipalDoDia }
                .maxByOrNull { it.tipo.prioridade }
                ?.tipo

            diasList.add(
                InfoDiaHistorico(
                    resumoDia = ResumoDia(data = dataAtual, tipoAusencia = tipoAusencia),
                    ausencias = ausenciasDoDia
                )
            )
            dataAtual = dataAtual.plusDays(1)
        }

        _uiState.update { it.copy(diasHistorico = diasList) }
    }

    private fun aplicarFiltros(tipos: Set<TipoAusencia>, ano: Int?, ordem: OrdemData) {
        _uiState.update { state ->
            state.copy(
                filtroTipos = tipos,
                filtroAno = ano,
                ordemData = ordem
            )
        }
        atualizarDiasCalendario()
    }

    private fun toggleTipo(tipo: TipoAusencia) {
        _uiState.update { state ->
            val novosFiltros = if (tipo in state.filtroTipos) {
                state.filtroTipos - tipo
            } else {
                state.filtroTipos + tipo
            }
            state.copy(filtroTipos = novosFiltros)
        }
    }

    private fun filtrarPorAno(ano: Int?) {
        _uiState.update { it.copy(filtroAno = ano) }
        atualizarDiasCalendario()
    }

    private fun toggleOrdem() {
        _uiState.update { state ->
            state.copy(
                ordemData = when (state.ordemData) {
                    OrdemData.CRESCENTE -> OrdemData.DECRESCENTE
                    OrdemData.DECRESCENTE -> OrdemData.CRESCENTE
                }
            )
        }
    }

    private fun limparFiltros() {
        _uiState.update {
            it.copy(
                filtroTipos = emptySet(),
                filtroAno = LocalDate.now().year,
                ordemData = OrdemData.DECRESCENTE
            )
        }
        atualizarDiasCalendario()
    }

    private fun toggleAtivo(ausencia: Ausencia) {
        viewModelScope.launch {
            try {
                val ausenciaAtualizada = ausencia.copy(ativo = !ausencia.ativo)
                // Reativar férias revalida o fracionamento: a recusa não pode virar "Ausência ativada".
                val resultado = atualizarAusenciaUseCase(ausenciaAtualizada)
                if (resultado is ResultadoAtualizarAusencia.Erro) {
                    _uiEvent.emit(AusenciasUiEvent.MostrarErro(textos.de(resultado.texto)))
                    return@launch
                }
                reagendarLembretesDeHoje()

                val mensagem = context.resources.getString(
                    if (ausenciaAtualizada.ativo) R.string.ausencia_ativada else R.string.ausencia_desativada
                )
                _uiEvent.emit(AusenciasUiEvent.MostrarMensagem(mensagem))
            } catch (e: Exception) {
                _uiEvent.emit(AusenciasUiEvent.MostrarErro(context.resources.getString(R.string.ausencia_erro_atualizar, textos.deFalha(e))))
            }
        }
    }

    private fun solicitarExclusao(ausencia: Ausencia) {
        _uiState.update {
            it.copy(
                showDeleteDialog = true,
                ausenciaParaExcluir = ausencia
            )
        }
    }

    private fun cancelarExclusao() {
        _uiState.update {
            it.copy(
                showDeleteDialog = false,
                ausenciaParaExcluir = null
            )
        }
    }

    private fun confirmarExclusao() {
        val ausencia = _uiState.value.ausenciaParaExcluir ?: return

        viewModelScope.launch {
            when (val resultado = excluirAusenciaUseCase(ausencia)) {
                is ResultadoExcluirAusencia.Sucesso -> {
                    reagendarLembretesDeHoje()
                    _uiEvent.emit(AusenciasUiEvent.MostrarMensagem(context.resources.getString(R.string.ausencia_excluida)))
                }

                is ResultadoExcluirAusencia.Erro -> {
                    _uiEvent.emit(AusenciasUiEvent.MostrarErro(textos.de(resultado.texto)))
                }
            }
            cancelarExclusao()
        }
    }

    /**
     * Ver [AusenciaFormViewModel.reagendarLembretesDeHoje]: um alarme de
     * lembrete de hoje já armado antes da alteração precisa ser reavaliado
     * imediatamente, sem depender só da re-checagem no disparo do alarme.
     */
    private suspend fun reagendarLembretesDeHoje() {
        runCatching { agendarLembretesUseCase() }
            .onFailure { Timber.e(it, "Erro ao reagendar lembretes após alterar ausência") }
    }

    private fun visualizarFoto(ausencia: Ausencia) {
        val imagemUri = ausencia.imagemUri
        if (imagemUri.isNullOrBlank()) return
        val resolvedPath = resolverPathAusencia(imagemUri)
        _uiState.update {
            it.copy(ausenciaParaVerFoto = ausencia, ausenciaFotoPathResolvido = resolvedPath)
        }
    }

    private fun fecharModalFoto() {
        _uiState.update { it.copy(ausenciaParaVerFoto = null, ausenciaFotoPathResolvido = null) }
    }

    private fun salvarFotoEditada(ausencia: Ausencia, novoPath: String) {
        viewModelScope.launch {
            val atualizada = ausencia.copy(imagemUri = novoPath)
            val resultado = atualizarAusenciaUseCase(atualizada)
            _uiState.update { it.copy(ausenciaParaVerFoto = null, ausenciaFotoPathResolvido = null) }
            // Sem isso a foto editada era descartada em silêncio quando o Atualizar recusava.
            if (resultado is ResultadoAtualizarAusencia.Erro) {
                _uiEvent.emit(AusenciasUiEvent.MostrarErro(textos.de(resultado.texto)))
            }
        }
    }

    private fun resolverPathAusencia(imagemUri: String): String = when {
        imagemUri.startsWith("content://") || imagemUri.startsWith("file://") -> imagemUri
        imagemUri.startsWith("/") -> imagemUri
        else -> File(context.filesDir, "comprovantes/$imagemUri").absolutePath
    }

    private fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }

    fun recarregar() {
        _uiState.value.empregoAtivo?.let { emprego ->
            carregarTodasAusencias(emprego.id)
        }
    }
}
