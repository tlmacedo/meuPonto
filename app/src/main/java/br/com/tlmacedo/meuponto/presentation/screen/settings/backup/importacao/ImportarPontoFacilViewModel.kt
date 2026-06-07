package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.ImportacaoResultadoPendente
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.deserializar
import br.com.tlmacedo.meuponto.domain.model.importacao.serializar
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ImportarPontoFacilUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ParsearExtratoXlsxUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.SalvarLogImportacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class ImportarPontoFacilUiState(
    val isLoading: Boolean = false,
    val empregos: List<Emprego> = emptyList(),
    val empregoSelecionadoId: Long? = null,
    val extratoParseado: PontoFacilExtrato? = null,
    val previewInfo: PreviewInfo? = null,
    val resultado: ResultadoImportacaoPontoFacil? = null,
    val estrategia: EstrategiaConflitoPonto = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
    val fase: FaseImportacao = FaseImportacao.IDLE,
    val logSalvo: Boolean = false,
    val mensagemErro: String? = null,
)

data class PreviewInfo(
    val diasEncontrados: Int,
    val pontosEncontrados: Int,
    val eventosEspeciais: Int,
    val pendencias: Int,
    val periodoFormatado: String,
    val appOrigem: String,
    val geradoEm: String,
)

enum class FaseImportacao {
    IDLE,
    PARSEANDO,
    PREVIEW,
    IMPORTANDO,
    CONCLUIDO,
    ERRO,
}

sealed interface ImportarPontoFacilAction {
    data class SelecionarArquivo(val uri: Uri) : ImportarPontoFacilAction
    data class ConfirmarImportacao(
        val empregoId: Long,
        val estrategia: EstrategiaConflitoPonto,
    ) : ImportarPontoFacilAction
    data class AlterarEmprego(val empregoId: Long) : ImportarPontoFacilAction
    data class AlterarEstrategia(val estrategia: EstrategiaConflitoPonto) : ImportarPontoFacilAction
    object Reiniciar : ImportarPontoFacilAction
}

sealed interface ImportarPontoFacilEvent {
    data class MostrarMensagem(val mensagem: String) : ImportarPontoFacilEvent
    object SolicitarReinicio : ImportarPontoFacilEvent
}

@HiltViewModel
class ImportarPontoFacilViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val parsearExtratoXlsxUseCase: ParsearExtratoXlsxUseCase,
    private val importarPontoFacilUseCase: ImportarPontoFacilUseCase,
    private val salvarLogImportacaoUseCase: SalvarLogImportacaoUseCase,
    private val recalcularToleranciasPontosUseCase: RecalcularToleranciasPontosUseCase,
    private val empregoRepository: EmpregoRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportarPontoFacilUiState())
    val uiState: StateFlow<ImportarPontoFacilUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<ImportarPontoFacilEvent>()
    val eventos: SharedFlow<ImportarPontoFacilEvent> = _eventos.asSharedFlow()

    init {
        carregarEmpregos()
        restaurarResultadoPendente()
    }

    fun onAction(action: ImportarPontoFacilAction) {
        when (action) {
            is ImportarPontoFacilAction.SelecionarArquivo -> parsearArquivo(action.uri)
            is ImportarPontoFacilAction.ConfirmarImportacao -> importar(action.empregoId, action.estrategia)
            is ImportarPontoFacilAction.AlterarEmprego -> _uiState.update { it.copy(empregoSelecionadoId = action.empregoId) }
            is ImportarPontoFacilAction.AlterarEstrategia -> _uiState.update { it.copy(estrategia = action.estrategia) }
            is ImportarPontoFacilAction.Reiniciar -> reiniciar()
        }
    }

    fun solicitarReinicioAposImportacao() {
        val resultado = _uiState.value.resultado ?: return
        viewModelScope.launch {
            try {
                val json = Json.encodeToString(resultado.serializar())
                preferencesDataStore.salvarImportacaoPendente(json)
                _eventos.emit(ImportarPontoFacilEvent.SolicitarReinicio)
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar resultado pendente")
                _eventos.emit(ImportarPontoFacilEvent.SolicitarReinicio)
            }
        }
    }

    private fun restaurarResultadoPendente() {
        viewModelScope.launch {
            try {
                val json = preferencesDataStore.obterImportacaoPendente() ?: return@launch
                preferencesDataStore.limparImportacaoPendente()
                val resultado = Json.decodeFromString<ImportacaoResultadoPendente>(json).deserializar()
                _uiState.update {
                    it.copy(fase = FaseImportacao.CONCLUIDO, resultado = resultado, logSalvo = true)
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao restaurar resultado pendente")
                preferencesDataStore.limparImportacaoPendente()
            }
        }
    }

    private fun carregarEmpregos() {
        viewModelScope.launch {
            val empregos = empregoRepository.buscarAtivos()
            _uiState.update {
                it.copy(
                    empregos = empregos,
                    empregoSelecionadoId = empregos.firstOrNull()?.id,
                )
            }
        }
    }

    private fun parsearArquivo(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(fase = FaseImportacao.PARSEANDO, isLoading = true) }
            try {
                val fileSizeBytes = context.contentResolver.openFileDescriptor(uri, "r")
                    ?.use { it.statSize } ?: -1L

                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw Exception("Não foi possível ler o arquivo selecionado.")

                val resultado = parsearExtratoXlsxUseCase(inputStream, fileSizeBytes)
                resultado.fold(
                    onSuccess = { extrato ->
                        val preview = construirPreview(extrato)
                        _uiState.update {
                            it.copy(
                                fase = FaseImportacao.PREVIEW,
                                isLoading = false,
                                extratoParseado = extrato,
                                previewInfo = preview,
                                mensagemErro = null,
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update {
                            it.copy(fase = FaseImportacao.ERRO, isLoading = false, mensagemErro = e.message)
                        }
                        _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem(e.message ?: "Erro desconhecido ao ler o arquivo."))
                    },
                )
            } catch (e: Exception) {
                Timber.e(e, "Erro ao abrir arquivo")
                _uiState.update {
                    it.copy(fase = FaseImportacao.ERRO, isLoading = false, mensagemErro = e.message)
                }
                _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem("Erro ao abrir o arquivo: ${e.message}"))
            }
        }
    }

    private fun importar(empregoId: Long, estrategia: EstrategiaConflitoPonto) {
        val extrato = _uiState.value.extratoParseado ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(fase = FaseImportacao.IMPORTANDO, isLoading = true) }
            try {
                val resultado = importarPontoFacilUseCase(extrato, empregoId, estrategia)

                runCatching {
                    val recalc = recalcularToleranciasPontosUseCase.recalcularPorEmprego(empregoId)

                    Timber.i(
                        "Tolerâncias recalculadas após importação Ponto Fácil: empregoId=%d, dias=%d, pontos=%d, atualizados=%d",
                        empregoId,
                        recalc.totalDiasProcessados,
                        recalc.totalPontosProcessados,
                        recalc.totalPontosAtualizados
                    )
                }.onFailure { erro ->
                    Timber.e(erro, "Erro ao recalcular tolerâncias após importação Ponto Fácil")
                }

                val logResult = salvarLogImportacaoUseCase(resultado, empregoId, estrategia)
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.CONCLUIDO,
                        isLoading = false,
                        resultado = resultado,
                        logSalvo = logResult.isSuccess,
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro durante importação")
                _uiState.update {
                    it.copy(fase = FaseImportacao.ERRO, isLoading = false, mensagemErro = e.message)
                }
                _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem("Erro durante a importação: ${e.message}"))
            }
        }
    }

    private fun reiniciar() {
        _uiState.update {
            ImportarPontoFacilUiState(
                empregos = it.empregos,
                empregoSelecionadoId = it.empregoSelecionadoId,
            )
        }
    }

    fun formatarRelatorioTexto(resultado: ResultadoImportacaoPontoFacil): String {
        val fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
        return buildString {
            appendLine("Relatório de Importação — ${resultado.appOrigem}")
            appendLine("Gerado em: ${resultado.geradoEm}")
            val inicio = resultado.periodoInicio?.format(fmt) ?: "?"
            val fim = resultado.periodoFim?.format(fmt) ?: "?"
            appendLine("Período: $inicio a $fim")
            appendLine()
            appendLine("RESUMO")
            appendLine("- Dias processados: ${resultado.diasProcessados}")
            appendLine("- Batidas importadas: ${resultado.pontosImportados}")
            appendLine("- Batidas ignoradas: ${resultado.pontosIgnorados}")
            if (resultado.pontosSubstituidos > 0) {
                appendLine("- Batidas substituídas: ${resultado.pontosSubstituidos}")
            }
            appendLine("- Ausências importadas: ${resultado.ausenciasImportadas}")
            appendLine("- Ausências ignoradas: ${resultado.ausenciasIgnoradas}")
            if (resultado.temPendencias) {
                appendLine()
                appendLine("PENDÊNCIAS (${resultado.pendencias.size})")
                resultado.pendencias.forEach { p ->
                    appendLine("[${p.data.format(fmt)}] [${p.tipo.name}] ${p.descricao}")
                }
            }
            if (resultado.temErros) {
                appendLine()
                appendLine("ERROS (${resultado.erros.size})")
                resultado.erros.forEach { e ->
                    val data = e.data?.format(fmt) ?: "—"
                    appendLine("[$data] ${e.descricao}")
                }
            }
        }.trimEnd()
    }

    private fun construirPreview(extrato: PontoFacilExtrato): PreviewInfo {
        val dias = extrato.dias
        val totalPontos = dias.sumOf { it.batidas.size }
        val totalEventos = dias.count { it.eventoEspecial != null && it.batidas.isEmpty() }

        fun isPendencia(evento: br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF) =
            evento is br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF.AjusteManual ||
                    evento is br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF.BancoZerado ||
                    evento is br.com.tlmacedo.meuponto.domain.model.importacao.EventoEspecialPF.Desconhecido

        val totalPendencias = dias.sumOf { dia ->
            val principal = if (dia.eventoEspecial != null && isPendencia(dia.eventoEspecial)) 1 else 0
            val adicionais = dia.eventosAdicionais.count { isPendencia(it) }
            principal + adicionais
        }

        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
        val periodo = when {
            extrato.metadados.periodoInicio != null && extrato.metadados.periodoFim != null ->
                "${extrato.metadados.periodoInicio.format(fmt)} a ${extrato.metadados.periodoFim.format(fmt)}"
            else -> "Período não identificado"
        }

        return PreviewInfo(
            diasEncontrados = dias.size,
            pontosEncontrados = totalPontos,
            eventosEspeciais = totalEventos,
            pendencias = totalPendencias,
            periodoFormatado = periodo,
            appOrigem = "Ponto Fácil ${extrato.metadados.appVersao}",
            geradoEm = extrato.metadados.geradoEm,
        )
    }
}
