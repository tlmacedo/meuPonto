// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeFotoOcrModais.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.usecase.ocr.decidirDataComprovante
import br.com.tlmacedo.meuponto.domain.usecase.ocr.DecisaoDataComprovante
import android.net.Uri
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.content.Context
import br.com.tlmacedo.meuponto.R

/**
 * Foto e OCR dos modais de registro e de edição de ponto: bloqueio de duplicidade por hash,
 * leitura do comprovante e validações (data, trabalhador, empresa). Vários comprovantes
 * de uma mesma imagem ficam em [HomeMultiplosComprovantes].
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeFotoOcrModais(
    private val context: Context,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val ocrService: OcrService,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val imageHashCalculator: ImageHashCalculator,
    private val compartilhado: HomeEstadoCompartilhado,
    private val multiplosComprovantes: HomeMultiplosComprovantes
) {
    private val usuarioLogado get() = compartilhado.usuarioLogado

    internal fun atualizarFotoEdicaoModal(
        uri: Uri?,
        origem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        _uiState.update { state ->
            state.copy(
                edicaoModal = state.edicaoModal?.copy(
                    fotoUri = uri,
                    fotoOrigem = origem,
                    fotoRemovida = uri == null,
                    isProcessingOcr = uri != null && state.configuracaoEmprego?.fotoRegistrarPontoOcr == true
                ),
                showFotoSourceDialog = false
            )
        }

        if (uri != null && _uiState.value.configuracaoEmprego?.fotoRegistrarPontoOcr == true) {
            viewModelScope.launch {
                val configuracao = _uiState.value.configuracaoEmprego ?: return@launch
                val dataSelecionada = _uiState.value.dataSelecionada
                val dataEsperadaComprovante =
                    _uiState.value.registrarPontoModal?.dataHora?.toLocalDate()
                        ?: dataSelecionada
                val empregoAtivo = _uiState.value.empregoAtivo ?: return@launch
                val empregoId = empregoAtivo.id

                // Busca horários habituais
                val diaSemana = DiaSemana.fromJavaDayOfWeek(dataSelecionada.dayOfWeek)
                val horarioDia =
                    horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)
                val habituais = listOfNotNull(
                    horarioDia?.entradaIdeal,
                    horarioDia?.saidaIntervaloIdeal,
                    horarioDia?.voltaIntervaloIdeal,
                    horarioDia?.saidaIdeal
                )

                val resultadosOcr = ocrService.extrairDadosMultiplosComprovantes(
                    uri = uri,
                    horariosHabituais = habituais,
                    empregoId = empregoId
                )

                if (resultadosOcr.isNotEmpty()) {
                    val resultado = resultadosOcr.first()
                    val nsrLimpissimo = resultado.nsr?.replace(Regex("[^0-9]"), "")
                        ?.replaceFirst("^0+".toRegex(), "")
                    val finalUri =
                        resultado.imagemRecortadaPath?.let { Uri.fromFile(File(it)) } ?: uri

                    _uiState.update { state ->
                        state.copy(
                            edicaoModal = state.edicaoModal?.copy(
                                ocrSucesso = true,
                                isProcessingOcr = false,
                                fotoUri = finalUri,
                                ponto = state.edicaoModal.ponto.copy(
                                    nsr = if (configuracao.habilitarNsr) (nsrLimpissimo
                                        ?: state.edicaoModal.ponto.nsr) else state.edicaoModal.ponto.nsr,
                                    nsrAutoFilled = configuracao.habilitarNsr && nsrLimpissimo != null,
                                    dataHora = resultado.hora?.let {
                                        dataHoraEditada(state.edicaoModal.ponto, it)
                                    } ?: state.edicaoModal.ponto.dataHora,
                                    horaAutoFilled = resultado.hora != null,
                                    // Na edição a data não é aplicada: só marca quando a lida é a do ponto.
                                    dataAutoFilled = resultado.data == state.edicaoModal.ponto.dataReal
                                )
                            )
                        )
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_dados_extraidos_com_sucesso)))
                } else {
                    _uiState.update { state ->
                        state.copy(edicaoModal = state.edicaoModal?.copy(isProcessingOcr = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_nao_foi_possivel_extrair_dados_automaticamente)))
                }
            }
        }
    }

    internal fun removerFotoEdicaoModal() {
        _uiState.update { state ->
            state.copy(
                edicaoModal = state.edicaoModal?.copy(
                    fotoUri = null,
                    fotoPathAbsoluto = null,
                    fotoRemovida = true
                )
            )
        }
    }

    internal fun reprocessarOcrEdicaoModal() {
        val modal = _uiState.value.edicaoModal ?: return
        val uri = modal.fotoUri ?: modal.fotoPathAbsoluto?.let { Uri.fromFile(File(it)) }
        ?: return

        atualizarFotoEdicaoModal(uri, modal.fotoOrigem)
    }

    internal fun atualizarFotoRegistroModal(
        uri: Uri?,
        origem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    fotoUri = uri,
                    fotoOrigem = origem,
                    ocrFalhou = false,
                    // Foto trocada ou removida: a leitura anterior não vale mais.
                    ocrSucesso = false,
                    horaAutoFilled = false,
                    isProcessingOcr = uri != null && state.configuracaoEmprego?.fotoRegistrarPontoOcr == true
                ),
                showFotoSourceDialog = false
            )
        }

        // Bloqueio de duplicidade e OCR Real com Validações
        if (uri != null) {
            viewModelScope.launch {
                val configuracao = _uiState.value.configuracaoEmprego ?: return@launch
                val dataSelecionada = _uiState.value.dataSelecionada
                val empregoAtivo = _uiState.value.empregoAtivo ?: return@launch
                val empregoId = empregoAtivo.id

                // 1. SEMPRE verificar duplicidade pelo Hash MD5 (Independente da flag de validação)
                val hash = imageHashCalculator.calculateSha256(uri)
                if (hash != null) {
                    val fotoExistente = fotoComprovanteDao.buscarPorHash(hash)
                    if (fotoExistente != null) {
                        limparFotoOcrInvalida()
                        val dataFormatada =
                            fotoExistente.data.format(DateFormatters.DATA)
                        _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(
                            R.string.home_comprovante_duplicado_este_comprovante_ja_foi, dataFormatada
                        )))
                        return@launch
                    }
                }

                // Só prossegue se o OCR estiver habilitado
                if (configuracao.fotoRegistrarPontoOcr != true) return@launch

                // Busca horários habituais para o triplo-check de hora
                val diaSemana = DiaSemana.fromJavaDayOfWeek(dataSelecionada.dayOfWeek)
                val horarioDia =
                    horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)
                val habituais = listOfNotNull(
                    horarioDia?.entradaIdeal,
                    horarioDia?.saidaIntervaloIdeal,
                    horarioDia?.voltaIntervaloIdeal,
                    horarioDia?.saidaIdeal
                )

                // OCR Real (Suporte a múltiplos comprovantes)
                val resultadosOcr = ocrService.extrairDadosMultiplosComprovantes(
                    uri = uri,
                    horariosHabituais = habituais,
                    empregoId = empregoId
                )

                if (resultadosOcr.isNotEmpty()) {
                    val nomeUsuario = usuarioLogado?.nome ?: ""
                    val validarComprovante = configuracao.fotoValidarComprovante

                    // Se houver apenas um comprovante
                    if (resultadosOcr.size == 1) {
                        val resultado = resultadosOcr.first()

                        // Validações Condicionais (Somente se fotoValidarComprovante estiver ativa)
                        if (validarComprovante) {
                            // 2. Validação de Usuário
                            val nomeValido = resultado.nomeTrabalhador?.let { nomeExtraido ->
                                nomeExtraido.contains(nomeUsuario, ignoreCase = true) ||
                                        nomeUsuario.contains(nomeExtraido, ignoreCase = true)
                            } ?: true

                            if (!nomeValido) {
                                limparFotoOcrInvalida()
                                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(
                                    R.string.home_comprovante_invalido_este_comprovante_pertence_a, resultado.nomeTrabalhador
                                )))
                                return@launch
                            }

                            // 3. Validação de Empregador (CNPJ)
                            if (resultado.cnpj != null && !empregoAtivo.cnpj.isNullOrBlank()) {
                                val cnpjComprovante = resultado.cnpj.replace(Regex("[^0-9]"), "")
                                val cnpjEmprego = empregoAtivo.cnpj.replace(Regex("[^0-9]"), "")

                                if (cnpjComprovante != cnpjEmprego) {
                                    limparFotoOcrInvalida()
                                    val empresaNome = resultado.razaoSocial
                                        ?: resultado.nomeEmpresaOcr
                                        ?: context.getString(R.string.home_outra_empresa)
                                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(
                                        R.string.home_comprovante_invalido_este_comprovante_pertence_a_2, empresaNome, resultado.cnpj
                                    )))
                                    return@launch
                                }
                            }

                            // 4. Validação por nome da empresa (quando CNPJ não disponível)
                            if (resultado.cnpj.isNullOrBlank() && !resultado.nomeEmpresaOcr.isNullOrBlank()) {
                                val nomeEmpresaAtual = (empregoAtivo.razaoSocial
                                    ?: empregoAtivo.nome).uppercase()
                                val nomeEmpresaOcr = resultado.nomeEmpresaOcr.uppercase()
                                val empresaValida = nomeEmpresaOcr.contains(
                                    nomeEmpresaAtual.take(8),
                                    ignoreCase = true
                                ) ||
                                        nomeEmpresaAtual.contains(
                                            nomeEmpresaOcr.take(8),
                                            ignoreCase = true
                                        )

                                if (!empresaValida) {
                                    limparFotoOcrInvalida()
                                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(
                                        R.string.home_comprovante_invalido_este_comprovante_e_da, resultado.nomeEmpresaOcr, empregoAtivo.nomeExibicao
                                    )))
                                    return@launch
                                }
                            }
                        }

                        // Sucesso (ou validações ignoradas) -> Preencher campos
                        val nsrLimpissimo = resultado.nsr?.replace(Regex("[^0-9]"), "")
                            ?.replaceFirst("^0+".toRegex(), "")

                        // C-60: a data do comprovante decide se preenche direto ou pergunta antes.
                        val dataTela = _uiState.value.registrarPontoModal?.dataCompetencia ?: dataSelecionada
                        val decisao = decidirDataComprovante(resultado.data, dataTela, LocalDate.now())
                        if (decisao == DecisaoDataComprovante.FUTURA) {
                            limparFotoOcrInvalida()
                            val futura = AvisoRegistro.DataFutura(resultado.data!!)
                            _uiState.update { it.copy(registrarPontoModal = it.registrarPontoModal?.copy(aviso = futura)) }
                            return@launch
                        }
                        val aviso = when (decisao) {
                            DecisaoDataComprovante.DIVERGENTE ->
                                AvisoRegistro.DataDivergente(resultado.data!!, dataTela, resultado.hora)
                            DecisaoDataComprovante.DIA_SEGUINTE ->
                                AvisoRegistro.DiaSeguinte(resultado.data!!, dataTela, resultado.hora)
                            else -> null
                        }

                        // Substituir imagem pela imagem recortada se disponível
                        val finalUri =
                            resultado.imagemRecortadaPath?.let { Uri.fromFile(File(it)) }
                                ?: uri

                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    nsr = if (configuracao.habilitarNsr) (nsrLimpissimo
                                        ?: state.registrarPontoModal.nsr) else state.registrarPontoModal.nsr,
                                    nsrAutoFilled = configuracao.habilitarNsr && nsrLimpissimo != null,
                                    // Com aviso aberto, a hora lida só entra se o usuário confirmar.
                                    dataHora = if (aviso != null) {
                                        state.registrarPontoModal.dataHora
                                    } else {
                                        LocalDateTime.of(
                                            // Data igual à da tela desfaz um "dia seguinte" marcado antes.
                                            resultado.data ?: state.registrarPontoModal.dataHora.toLocalDate(),
                                            resultado.hora ?: state.registrarPontoModal.dataHora.toLocalTime()
                                        )
                                    },
                                    aviso = aviso,
                                    horaAutoFilled = aviso == null && resultado.hora != null,
                                    dataAutoFilled = resultado.data != null,
                                    fotoUri = finalUri,
                                    isProcessingOcr = false,
                                    ocrSucesso = true,
                                    confianca = resultado.confianca
                                )
                            )
                        }
                        val resumo = construirResumoOcr(resultado)
                        _uiEvent.emit(HomeUiEvent.MostrarMensagem(resumo))
                    } else {
                        multiplosComprovantes.avaliar(resultadosOcr)
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            registrarPontoModal = state.registrarPontoModal?.copy(
                                isProcessingOcr = false,
                                ocrFalhou = true
                            )
                        )
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_nao_foi_possivel_extrair_dados_automaticamente)))
                }
            }
        }
    }

    private fun limparFotoOcrInvalida() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    fotoUri = null,
                    isProcessingOcr = false
                )
            )
        }
    }

    private fun construirResumoOcr(resultado: br.com.tlmacedo.meuponto.domain.model.PontoOcrResult): String {
        val partes = mutableListOf<String>()
        resultado.hora?.let { partes.add(context.getString(R.string.home_hora, it.format(DateFormatters.HORA))) }
        resultado.data?.let { partes.add(context.getString(R.string.home_data, it.format(DateFormatters.DATA))) }
        resultado.nsr?.let { partes.add(context.getString(R.string.home_nsr, it)) }
        resultado.nomeTrabalhador?.let { partes.add(context.getString(R.string.home_trabalhador, it)) }
        val empresa = resultado.razaoSocial ?: resultado.nomeEmpresaOcr
        empresa?.let { partes.add(context.getString(R.string.home_empresa, it)) }

        return if (partes.isEmpty()) {
            context.getString(R.string.home_dados_extraidos_com_sucesso)
        } else {
            partes.joinToString(" • ")
        }
    }
}
