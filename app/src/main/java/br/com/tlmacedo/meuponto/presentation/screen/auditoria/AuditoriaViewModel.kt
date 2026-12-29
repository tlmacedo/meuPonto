// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.OutputStream
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context

/**
 * ViewModel da tela de Auditoria.
 *
 * @author Thiago
 * @since 11.0.0
 * @updated 12.1.1 - Adicionado suporte ao job metadata
 */
@HiltViewModel
class AuditoriaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val auditLogRepository: AuditLogRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val assinaturaRepository: AssinaturaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaUiState())
    val uiState: StateFlow<AuditoriaUiState> = _uiState.asStateFlow()

    private val _uiEvento = MutableSharedFlow<AuditoriaUiEvento>()
    val uiEvento: SharedFlow<AuditoriaUiEvento> = _uiEvento.asSharedFlow()

    init {
        observarAssinatura()
        carregarLogs()
        carregarEmpregoAtivo()
    }

    fun onEvent(event: AuditoriaEvent) {
        when (event) {
            is AuditoriaEvent.CarregarLogs -> carregarLogs()
            is AuditoriaEvent.ToggleFiltros -> toggleFiltros()
            is AuditoriaEvent.AtualizarFiltro -> atualizarFiltro(event.filtro)
            is AuditoriaEvent.LimparFiltros -> limparFiltros()
            is AuditoriaEvent.SelecionarLog -> selecionarLog(event.log)
            is AuditoriaEvent.FecharDetalhes -> fecharDetalhes()
            is AuditoriaEvent.LimparMensagem -> limparMensagem()
        }
    }

    private fun observarAssinatura() {
        viewModelScope.launch {
            assinaturaRepository.observarAssinatura().collectLatest { assinatura ->
                val isPremium = assinatura.isPremiumAtivo
                _uiState.update { it.copy(isPremiumAtivo = isPremium) }
                carregarLogs()
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    private fun carregarLogs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                auditLogRepository.observarTodos().collect { logs ->
                    val logsFiltrados = aplicarFiltros(logs, _uiState.value.filtroAtivo)
                    val logsAgrupados = agruparPorData(logsFiltrados)

                    _uiState.update {
                        it.copy(
                            logs = logsFiltrados,
                            logsAgrupados = logsAgrupados,
                            isLoading = false
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar logs de auditoria")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mensagemErro = context.resources.getString(R.string.audit_erro_carregar, textos.deFalha(e))
                    )
                }
            }
        }
    }

    private fun aplicarFiltros(logs: List<AuditLog>, filtro: FiltroAuditoria): List<AuditLog> {
        val limiteFreemium = if (!_uiState.value.isPremiumAtivo) {
            LocalDate.now().minusDays(7)
        } else null

        return logs.filter { log ->
            val logDate = log.data

            // Gate Free: apenas últimos 7 dias
            val passaGateFree = limiteFreemium == null || logDate >= limiteFreemium

            // Filtro por data início (manual)
            val passaDataInicio = filtro.dataInicio?.let { logDate >= it } ?: true

            // Filtro por data fim (manual)
            val passaDataFim = filtro.dataFim?.let { logDate <= it } ?: true

            // Filtro por ações
            val passaAcao = filtro.acoes.isEmpty() || log.acao in filtro.acoes

            // Filtro por tipo de entidade
            val passaEntityType = filtro.entityTypes.isEmpty() || log.entidade in filtro.entityTypes

            // Filtro por termo de busca
            val passaBusca = filtro.termoBusca.isBlank() ||
                    descricaoDe(log).contains(filtro.termoBusca, ignoreCase = true) ||
                    log.entidade.contains(filtro.termoBusca, ignoreCase = true) ||
                    log.acao.name.contains(filtro.termoBusca, ignoreCase = true)

            passaGateFree && passaDataInicio && passaDataFim && passaAcao && passaEntityType && passaBusca
        }
    }

    /** Descrição mostrada, buscada e exportada: o motivo gravado ou a frase padrão no idioma do app. */
    private fun descricaoDe(log: AuditLog): String = log.motivo ?: textos.de(log.descricaoPadrao)

    private fun agruparPorData(logs: List<AuditLog>): Map<java.time.LocalDate, List<AuditLog>> {
        return logs.groupBy { it.data }
            .toSortedMap(compareByDescending { it })
    }

    private fun toggleFiltros() {
        _uiState.update { it.copy(showFiltros = !it.showFiltros) }
    }

    private fun atualizarFiltro(filtro: FiltroAuditoria) {
        _uiState.update { it.copy(filtroAtivo = filtro) }
        carregarLogs()
    }

    private fun limparFiltros() {
        _uiState.update { it.copy(filtroAtivo = FiltroAuditoria()) }
        carregarLogs()
    }

    private fun selecionarLog(log: AuditLog) {
        _uiState.update { it.copy(logSelecionado = log) }
    }

    private fun fecharDetalhes() {
        _uiState.update { it.copy(logSelecionado = null) }
    }

    private fun limparMensagem() {
        _uiState.update { it.copy(mensagemErro = null) }
    }

    fun solicitarExportacao() {
        viewModelScope.launch {
            _uiEvento.emit(AuditoriaUiEvento.SolicitarArquivoExportacao)
        }
    }

    fun salvarCsvEmStream(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportando = true) }
            try {
                val conteudo = gerarCsvAuditoria(_uiState.value.logs)
                outputStream.use { it.write(conteudo.toByteArray(Charsets.UTF_8)) }
                _uiEvento.emit(AuditoriaUiEvento.ExportacaoConcluida)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar auditoria")
                _uiState.update { it.copy(mensagemErro = context.resources.getString(R.string.audit_erro_exportar, textos.deFalha(e))) }
            } finally {
                _uiState.update { it.copy(isExportando = false) }
            }
        }
    }

    private fun gerarCsvAuditoria(logs: List<AuditLog>): String {
        val sb = StringBuilder()
        sb.appendLine("Data,Hora,Ação,Entidade,Descrição")
        logs.forEach { log ->
            val data = log.data.toString()
            val hora = log.criadoEm.toLocalTime().toString().take(5)
            val acao = log.acao.name
            val entidade = log.entidade.replace(",", ";")
            val descricao = descricaoDe(log).replace(",", ";").replace("\n", " ")
            sb.appendLine("$data,$hora,$acao,$entidade,$descricao")
        }
        return sb.toString()
    }
}
