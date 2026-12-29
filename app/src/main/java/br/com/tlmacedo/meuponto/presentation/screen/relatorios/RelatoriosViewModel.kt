// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/relatorios/RelatoriosViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarEspelhoPontoPdfUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarRelatorioMensalUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class TipoExportacaoRelatorio {
    PDF,
    CSV
}

data class RelatoriosUiState(
    val isLoading: Boolean = false,
    val mesSelecionado: YearMonth = YearMonth.now(),
    val empregoNome: String = "",
    val exportandoTipo: TipoExportacaoRelatorio? = null,
    val tipoRelatorio: GerarRelatorioMensalUseCase.TipoRelatorio =
        GerarRelatorioMensalUseCase.TipoRelatorio.PERIODO_RH
) {
    val isExportando: Boolean
        get() = exportandoTipo != null

    val isExportandoPdf: Boolean
        get() = exportandoTipo == TipoExportacaoRelatorio.PDF

    val isExportandoCsv: Boolean
        get() = exportandoTipo == TipoExportacaoRelatorio.CSV

    val isPeriodoRhSelecionado: Boolean
        get() = tipoRelatorio == GerarRelatorioMensalUseCase.TipoRelatorio.PERIODO_RH

    val isCicloSelecionado: Boolean
        get() = tipoRelatorio == GerarRelatorioMensalUseCase.TipoRelatorio.CICLO_BANCO_HORAS
}

sealed interface RelatoriosAction {
    data class AlterarMes(val delta: Long) : RelatoriosAction
    data class AlterarTipoRelatorio(
        val tipo: GerarRelatorioMensalUseCase.TipoRelatorio
    ) : RelatoriosAction

    data class ExportarPDF(val outputStream: OutputStream, val uri: Uri) : RelatoriosAction
    data class ExportarCSV(val outputStream: OutputStream, val uri: Uri) : RelatoriosAction
}

sealed interface RelatoriosEvent {
    data class MostrarMensagem(val mensagem: String) : RelatoriosEvent
    data class ExportacaoConcluida(val uri: Uri, val mimeType: String) : RelatoriosEvent
}

@HiltViewModel
class RelatoriosViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val gerarRelatorioMensalUseCase: GerarRelatorioMensalUseCase,
    private val gerarEspelhoPontoPdfUseCase: GerarEspelhoPontoPdfUseCase,
    private val exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RelatoriosUiState())
    val uiState: StateFlow<RelatoriosUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<RelatoriosEvent>()
    val eventos: SharedFlow<RelatoriosEvent> = _eventos.asSharedFlow()

    init {
        carregarDados()
    }

    private fun carregarDados() {
        viewModelScope.launch {
            val emprego = obterEmpregoAtivoUseCase.observar().first()
            _uiState.update { it.copy(empregoNome = emprego?.nomeExibicao ?: context.resources.getString(R.string.relatorios_nenhum_emprego)) }
        }
    }

    fun onAction(action: RelatoriosAction) {
        when (action) {
            is RelatoriosAction.AlterarMes -> {
                if (_uiState.value.isPeriodoRhSelecionado) {
                    _uiState.update {
                        it.copy(mesSelecionado = it.mesSelecionado.plusMonths(action.delta))
                    }
                }
            }

            is RelatoriosAction.AlterarTipoRelatorio -> {
                _uiState.update { it.copy(tipoRelatorio = action.tipo) }
            }

            is RelatoriosAction.ExportarPDF -> exportarPDF(action.outputStream, action.uri)
            is RelatoriosAction.ExportarCSV -> exportarCSV(action.outputStream, action.uri)
        }
    }

    private suspend fun gerarRelatorioSelecionado(): GerarRelatorioMensalUseCase.RelatorioMensal {
        val emprego = obterEmpregoAtivoUseCase.observar().first()
            ?: throw IllegalStateException(context.resources.getString(R.string.relatorios_nenhum_emprego_ativo))

        return when (_uiState.value.tipoRelatorio) {
            GerarRelatorioMensalUseCase.TipoRelatorio.PERIODO_RH -> {
                gerarRelatorioMensalUseCase(emprego.id, _uiState.value.mesSelecionado)
            }

            GerarRelatorioMensalUseCase.TipoRelatorio.CICLO_BANCO_HORAS -> {
                gerarRelatorioMensalUseCase.gerarCicloAtual(
                    empregoId = emprego.id,
                    dataReferencia = LocalDate.now()
                )
            }
        }
    }

    private fun exportarPDF(outputStream: OutputStream, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportandoTipo = TipoExportacaoRelatorio.PDF) }

            try {
                val emprego = obterEmpregoAtivoUseCase.observar().first()
                    ?: throw IllegalStateException(context.resources.getString(R.string.relatorios_nenhum_emprego_ativo))

                val relatorio = gerarRelatorioSelecionado()
                val resultado =
                    gerarEspelhoPontoPdfUseCase.execute(relatorio, emprego, outputStream)

                if (resultado.isSuccess) {
                    _eventos.emit(RelatoriosEvent.MostrarMensagem(context.resources.getString(R.string.relatorios_pdf_gerado)))
                    _eventos.emit(RelatoriosEvent.ExportacaoConcluida(uri, "application/pdf"))
                } else {
                    _eventos.emit(
                        RelatoriosEvent.MostrarMensagem(
                            context.resources.getString(R.string.relatorios_erro_pdf, resultado.exceptionOrNull()?.let(textos::deFalha))
                        )
                    )
                }
            } catch (e: Exception) {
                _eventos.emit(RelatoriosEvent.MostrarMensagem(context.resources.getString(R.string.relatorios_erro_inesperado, textos.deFalha(e))))
            } finally {
                _uiState.update { it.copy(exportandoTipo = null) }
            }
        }
    }

    private fun exportarCSV(outputStream: OutputStream, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportandoTipo = TipoExportacaoRelatorio.CSV) }

            try {
                val relatorio = gerarRelatorioSelecionado()
                val csvContent = exportarRelatorioCsvUseCase(relatorio)

                outputStream.use {
                    it.write(csvContent.toByteArray(Charsets.UTF_8))
                }

                _eventos.emit(RelatoriosEvent.MostrarMensagem(context.resources.getString(R.string.relatorios_csv_gerado)))
                _eventos.emit(RelatoriosEvent.ExportacaoConcluida(uri, "text/csv"))
            } catch (e: Exception) {
                _eventos.emit(RelatoriosEvent.MostrarMensagem(context.resources.getString(R.string.relatorios_erro_csv, textos.deFalha(e))))
            } finally {
                _uiState.update { it.copy(exportandoTipo = null) }
            }
        }
    }
}
