package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.importacao.AnaliseImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.ImportacaoResultadoPendente
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PontoFacilExtrato
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.deserializar
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.importacao.AnalisarImportacaoPontoFacilUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.AplicarImportacaoAssistidaPontoFacilUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ConstruirSessaoImportacaoAssistidaPontoFacilUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ParsearExtratoXlsxUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ResolverPendenciaImportacaoAssistidaPontoFacilUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.SalvarLogImportacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class ImportarPontoFacilUiState(
    val isLoading: Boolean = false,

    /**
     * Texto exibido enquanto um arquivo XLSX está sendo lido e analisado.
     *
     * O processamento ocorre fora da thread principal para permitir que o
     * Compose desenhe e atualize o indicador de progresso imediatamente.
     */
    val mensagemProcessamento: String? = null,
    val empregos: List<Emprego> = emptyList(),
    val empregoSelecionadoId: Long? = null,
    val extratoParseado: PontoFacilExtrato? = null,
    val analiseImportacao: AnaliseImportacaoPontoFacil? = null,
    val previewInfo: PreviewInfo? = null,
    val sessaoAssistida: SessaoImportacaoAssistidaPontoFacil? = null,
    val resultado: ResultadoImportacaoPontoFacil? = null,
    val estrategia: EstrategiaConflitoPonto = EstrategiaConflitoPonto.MANTER_ADICIONANDO,
    val fase: FaseImportacao = FaseImportacao.IDLE,
    val logSalvo: Boolean = false,
    val mensagemErro: String? = null,
    val diaSelecionado: LocalDate? = null,
    val pendenciaSelecionadaId: String? = null,
)

data class PreviewInfo(
    val diasEncontrados: Int,
    val pontosEncontrados: Int,
    val eventosEspeciais: Int,
    val pendencias: Int,
    val periodoFormatado: String,
    val appOrigem: String,
    val geradoEm: String,
    val diasComBatidas: Int = 0,
    val batidasImportaveis: Int = 0,
    val ausenciasImportaveis: Int = 0,
    val ignorados: Int = 0,
    val conflitos: Int = 0,
    val pendenciasBancoZerado: Int = 0,
    val pendenciasAjusteManual: Int = 0,
    val pendenciasBatidaImpar: Int = 0,
)

enum class FaseImportacao {
    IDLE,
    PARSEANDO,
    PREVIEW,
    REVISAO,
    IMPORTANDO,
    CONCLUIDO,
    ERRO,
}

sealed interface ImportarPontoFacilAction {
    data class SelecionarArquivo(val uri: Uri) : ImportarPontoFacilAction
    data class IniciarRevisao(
        val empregoId: Long,
        val estrategia: EstrategiaConflitoPonto,
    ) : ImportarPontoFacilAction

    data class ConcluirImportacao(
        val empregoId: Long,
    ) : ImportarPontoFacilAction

    data class AlterarEmprego(val empregoId: Long) : ImportarPontoFacilAction
    data class AlterarEstrategia(val estrategia: EstrategiaConflitoPonto) : ImportarPontoFacilAction
    data class AbrirPendencia(val data: LocalDate, val pendenciaId: String) :
        ImportarPontoFacilAction

    data object FecharPendencia : ImportarPontoFacilAction
    data class AplicarDecisao(val decisao: DecisaoPendenciaPontoFacil) : ImportarPontoFacilAction
    data object Reiniciar : ImportarPontoFacilAction
}

sealed interface ImportarPontoFacilEvent {
    data class MostrarMensagem(val mensagem: String) : ImportarPontoFacilEvent
    data object ImportacaoConcluida : ImportarPontoFacilEvent
}

@HiltViewModel
class ImportarPontoFacilViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val parsearExtratoXlsxUseCase: ParsearExtratoXlsxUseCase,
    private val analisarImportacaoPontoFacilUseCase: AnalisarImportacaoPontoFacilUseCase,
    private val construirSessaoImportacaoAssistidaPontoFacilUseCase: ConstruirSessaoImportacaoAssistidaPontoFacilUseCase,
    private val resolverPendenciaImportacaoAssistidaPontoFacilUseCase: ResolverPendenciaImportacaoAssistidaPontoFacilUseCase,
    private val aplicarImportacaoAssistidaPontoFacilUseCase: AplicarImportacaoAssistidaPontoFacilUseCase,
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
            is ImportarPontoFacilAction.AlterarEmprego -> _uiState.update { it.copy(empregoSelecionadoId = action.empregoId) }
            is ImportarPontoFacilAction.AlterarEstrategia -> _uiState.update { it.copy(estrategia = action.estrategia) }
            is ImportarPontoFacilAction.IniciarRevisao -> iniciarRevisao(
                action.empregoId,
                action.estrategia
            )

            is ImportarPontoFacilAction.ConcluirImportacao -> concluirImportacao(action.empregoId)
            is ImportarPontoFacilAction.AbrirPendencia -> _uiState.update {
                it.copy(diaSelecionado = action.data, pendenciaSelecionadaId = action.pendenciaId)
            }

            ImportarPontoFacilAction.FecharPendencia -> _uiState.update {
                it.copy(diaSelecionado = null, pendenciaSelecionadaId = null)
            }

            is ImportarPontoFacilAction.AplicarDecisao -> aplicarDecisao(action.decisao)
            ImportarPontoFacilAction.Reiniciar -> reiniciar()
        }
    }

    fun pendenciaSelecionada(): PendenciaImportacaoAssistidaPontoFacil? {
        val state = _uiState.value
        val sessao = state.sessaoAssistida ?: return null
        val data = state.diaSelecionado ?: return null
        val pendenciaId = state.pendenciaSelecionadaId ?: return null
        return sessao.dias
            .firstOrNull { it.data == data }
            ?.pendencias
            ?.firstOrNull { it.id == pendenciaId }
    }

    private fun restaurarResultadoPendente() {
        viewModelScope.launch {
            try {
                val json = preferencesDataStore.obterImportacaoPendente() ?: return@launch
                preferencesDataStore.limparImportacaoPendente()
                val resultado = Json.decodeFromString<ImportacaoResultadoPendente>(json).deserializar()
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.CONCLUIDO,
                        resultado = resultado,
                        logSalvo = true
                    )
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
        /*
         * O parser do XLSX percorre o ZIP interno, XMLs e centenas ou
         * milhares de registros. Ele não pode executar na thread principal,
         * pois isso impede o Compose de desenhar o spinner de processamento.
         */
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    fase = FaseImportacao.PARSEANDO,
                    isLoading = true,
                    mensagemProcessamento =
                        context.getString(R.string.importar_lendo_arquivo_do_ponto_facil),
                    mensagemErro = null,
                )
            }

            try {
                val extrato = withContext(Dispatchers.IO) {
                    val fileSizeBytes =
                        context.contentResolver
                            .openFileDescriptor(uri, "r")
                            ?.use { descriptor ->
                                descriptor.statSize
                            }
                            ?: -1L

                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { inputStream ->
                            parsearExtratoXlsxUseCase(
                                inputStream = inputStream,
                                fileSizeBytes = fileSizeBytes,
                            ).getOrThrow()
                        }
                        ?: throw IllegalStateException(
                            context.getString(R.string.importar_nao_foi_possivel_ler_o)
                        )
                }

                _uiState.update {
                    it.copy(
                        mensagemProcessamento =
                            context.getString(R.string.importar_analisando_registros)
                    )
                }

                val analiseEPreview = withContext(Dispatchers.Default) {
                    val analise =
                        analisarImportacaoPontoFacilUseCase(extrato)

                    analise to construirPreview(
                        extrato = extrato,
                        analise = analise,
                    )
                }

                val analise = analiseEPreview.first
                val preview = analiseEPreview.second

                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.PREVIEW,
                        isLoading = false,
                        mensagemProcessamento = null,
                        extratoParseado = extrato,
                        analiseImportacao = analise,
                        previewInfo = preview,
                        sessaoAssistida = null,
                        mensagemErro = null,
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao abrir ou analisar arquivo")

                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.ERRO,
                        isLoading = false,
                        mensagemProcessamento = null,
                        mensagemErro = textos.deFalha(e),
                    )
                }
                _eventos.emit(
                    ImportarPontoFacilEvent.MostrarMensagem(
                        context.getString(R.string.importar_erro_ao_abrir_o_arquivo) + textos.mensagem(e, R.string.importar_erro_desconhecido)
                    )
                )
            }
        }
    }

    private fun iniciarRevisao(empregoId: Long, estrategia: EstrategiaConflitoPonto) {
        val extrato = _uiState.value.extratoParseado ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val sessao = construirSessaoImportacaoAssistidaPontoFacilUseCase(
                    extrato,
                    empregoId,
                    estrategia
                )
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.REVISAO,
                        isLoading = false,
                        sessaoAssistida = sessao,
                        empregoSelecionadoId = empregoId,
                        estrategia = estrategia,
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao iniciar revisão assistida")
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.ERRO,
                        isLoading = false,
                        mensagemErro = textos.deFalha(e)
                    )
                }
                _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem(context.getString(R.string.importar_erro_ao_preparar_a_revisao, textos.deFalha(e))))
            }
        }
    }

    private fun aplicarDecisao(decisao: DecisaoPendenciaPontoFacil) {
        val stateAntes = _uiState.value
        val sessao = stateAntes.sessaoAssistida

        if (sessao == null) {
            Timber.e(
                "PontoFacilResolucao | sessão ausente ao aplicar decisão"
            )
            return
        }

        Timber.i(
            "PontoFacilResolucao | ViewModel antes: dia=%s " +
                    "selecionada=%s decisao=%s",
            stateAntes.diaSelecionado,
            stateAntes.pendenciaSelecionadaId,
            decisao.pendenciaId
        )

        val atualizada =
            resolverPendenciaImportacaoAssistidaPontoFacilUseCase(
                sessao,
                decisao
            )

        _uiState.update {
            it.copy(
                sessaoAssistida = atualizada,
                diaSelecionado = null,
                pendenciaSelecionadaId = null,
            )
        }

        val stateDepois = _uiState.value

        Timber.i(
            "PontoFacilResolucao | ViewModel depois: abertas=%d " +
                    "podeConcluir=%s sessaoAlterada=%s",
            stateDepois.sessaoAssistida?.pendenciasAbertas ?: -1,
            stateDepois.sessaoAssistida?.podeConcluirImportacao,
            atualizada != sessao
        )
    }

    private fun concluirImportacao(empregoId: Long) {
        val sessao = _uiState.value.sessaoAssistida ?: return
        if (!sessao.podeConcluirImportacao) {
            viewModelScope.launch {
                _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem(context.getString(R.string.importar_resolva_ou_ignore_todas_as)))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(fase = FaseImportacao.IMPORTANDO, isLoading = true) }
            try {
                val resultadoBase = aplicarImportacaoAssistidaPontoFacilUseCase(sessao)
                val diasParaRecalculo = sessao.dias
                    .filter { it.previa.batidasDetalhadasParaImportar.isNotEmpty() }
                    .map { it.data }
                    .distinct()
                    .sorted()

                var diasRecalculados = 0
                var pontosRecalculados = 0
                var pontosAtualizados = 0

                runCatching {
                    diasParaRecalculo.forEach { data ->
                        val res = recalcularToleranciasPontosUseCase.recalcularDia(
                            empregoId = empregoId,
                            data = data,
                        )
                        diasRecalculados++
                        pontosRecalculados += res.totalPontos
                        pontosAtualizados += res.pontosAtualizados
                    }
                }.onFailure {
                    Timber.e(
                        it,
                        "Erro ao recalcular tolerâncias após importação assistida"
                    )
                }

                val resultadoFinal = resultadoBase.copy(
                    diasRecalculados = diasRecalculados,
                    pontosRecalculados = pontosRecalculados,
                    pontosComHoraConsideradaAtualizada = pontosAtualizados
                )

                val logResult =
                    salvarLogImportacaoUseCase(resultadoFinal, empregoId, sessao.estrategia)
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.CONCLUIDO,
                        isLoading = false,
                        resultado = resultadoFinal,
                        logSalvo = logResult.isSuccess,
                        sessaoAssistida = null,
                    )
                }
                _eventos.emit(ImportarPontoFacilEvent.ImportacaoConcluida)
            } catch (e: Exception) {
                Timber.e(e, "Erro durante importação assistida")
                _uiState.update {
                    it.copy(
                        fase = FaseImportacao.ERRO,
                        isLoading = false,
                        mensagemErro = textos.deFalha(e)
                    )
                }
                _eventos.emit(ImportarPontoFacilEvent.MostrarMensagem(context.getString(R.string.importar_erro_durante_a_importacao, textos.deFalha(e))))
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

    fun formatarRelatorioTexto(resultado: ResultadoImportacaoPontoFacil): String =
        montarRelatorioImportacao(context.resources, resultado)

    fun construirPreview(
        extrato: PontoFacilExtrato,
        analise: AnaliseImportacaoPontoFacil = analisarImportacaoPontoFacilUseCase(extrato),
    ): PreviewInfo {
        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
        val periodo = when {
            extrato.metadados.periodoInicio != null && extrato.metadados.periodoFim != null ->
                context.getString(
                    R.string.importar_a_4,
                    extrato.metadados.periodoInicio.format(fmt),
                    extrato.metadados.periodoFim.format(fmt),
                )

            else -> context.getString(R.string.importar_periodo_nao_identificado)
        }

        return PreviewInfo(
            diasEncontrados = analise.diasEncontrados,
            pontosEncontrados = analise.batidasEncontradas,
            eventosEspeciais = analise.totalEventosReconhecidos,
            pendencias = analise.pendencias.size,
            periodoFormatado = periodo,
            appOrigem = context.getString(R.string.importar_ponto_facil, extrato.metadados.appVersao),
            geradoEm = extrato.metadados.geradoEm,
            diasComBatidas = analise.diasComBatidas,
            batidasImportaveis = analise.batidasImportaveis,
            ausenciasImportaveis = analise.ausenciasImportaveis,
            ignorados = analise.ignorados.size,
            conflitos = analise.conflitos.size,
            pendenciasBancoZerado = analise.pendenciasBancoZerado,
            pendenciasAjusteManual = analise.pendenciasAjusteManual,
            pendenciasBatidaImpar = analise.pendenciasBatidaImpar,
        )
    }
}
