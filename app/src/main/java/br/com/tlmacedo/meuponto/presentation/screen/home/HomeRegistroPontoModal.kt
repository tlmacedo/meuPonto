// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeRegistroPontoModal.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.DeveExibirAvaliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesProximoEventoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularResumoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ComentarioHoraExtraRegra
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import android.content.Context
import br.com.tlmacedo.meuponto.R

/**
 * Modal de registro de ponto da Home: abertura, campos (NSR, observação, hora, dia seguinte),
 * captura de localização, validações e confirmação do registro.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeRegistroPontoModal(
    private val context: Context,
    private val textos: ResolvedorTextos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val registrarPontoUseCase: RegistrarPontoUseCase,
    private val calcularResumoDiaUseCase: CalcularResumoDiaUseCase,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val locationService: LocationService,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val imageHashCalculator: ImageHashCalculator,
    private val deveExibirAvaliacaoUseCase: DeveExibirAvaliacaoUseCase,
    private val agendarLembretesProximoEventoUseCase: AgendarLembretesProximoEventoUseCase,
    private val atualizarWidget: () -> Unit,
    private val carregarBancoHoras: () -> Unit,
    private val carregarPontosDoDia: () -> Unit,
    private val salvarFotoComprovante: suspend (Uri, Long, Long, LocalDateTime, br.com.tlmacedo.meuponto.domain.model.FotoOrigem) -> Unit
) {
    internal fun abrirRegistrarPontoModal(dataHora: LocalDateTime) {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: 0L
            val dataCompetencia = _uiState.value.dataSelecionada
            val observacaoObrigatoria = exigeComentarioHoraExtra(empregoId, dataCompetencia, dataHora)

            _uiState.update {
                it.copy(
                    registrarPontoModal = RegistrarPontoModalState(
                        dataHora = dataHora,
                        dataCompetencia = dataCompetencia,
                        isObservacaoObrigatoria = observacaoObrigatoria
                    )
                )
            }

            // Iniciar captura de localização se habilitado e for automática
            if (_uiState.value.localizacaoHabilitada && _uiState.value.configuracaoEmprego?.localizacaoAutomatica == true) {
                capturarLocalizacaoRegistroModal()
            }
        }
    }

    /**
     * CHM-20261118-0DBE60C2: delega à regra única do domínio ([ComentarioHoraExtraRegra]), a mesma
     * usada por [br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase], para a UI
     * nunca exigir comentário que o domínio não exigiria. Usa a hora digitada (sem tolerância),
     * pois a hora considerada só é conhecida ao salvar; o domínio continua sendo a palavra final.
     * A jornada vem do repositório, na data de competência do ponto (como o domínio faz):
     * `HomeUiState.versaoJornadaAtual` nunca é preenchida, então não serve de fonte.
     * Sem versão de jornada, não exige (o domínio recusa o registro nesse caso).
     */
    private suspend fun exigeComentarioHoraExtra(
        empregoId: Long,
        dataCompetencia: LocalDate,
        dataHora: LocalDateTime
    ): Boolean {
        val config = _uiState.value.configuracaoEmprego ?: return false
        if (!config.comentarioObrigatorioHoraExtra) return false
        val jornada = versaoJornadaRepository
            .buscarPorEmpregoEData(empregoId, dataCompetencia)
            ?.jornadaTrabalhoDiariaMinutos ?: return false
        return ComentarioHoraExtraRegra.exigido(
            configuracaoObrigatoria = true,
            limiteHoraExtraSemComentario = config.limiteHoraExtraSemComentario,
            jornadaPrevistaMinutos = jornada,
            pontosNoDia = _uiState.value.pontosHoje,
            dataHoraNovoPonto = dataHora,
            horaConsideradaNovoPonto = dataHora.toLocalTime(),
            observacao = null
        )
    }

    internal fun fecharRegistrarPontoModal() {
        _uiState.update { it.copy(registrarPontoModal = null) }
    }

    internal fun atualizarNsrRegistroModal(nsr: String) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    nsr = nsr,
                    nsrAutoFilled = false
                )
            )
        }
    }

    internal fun atualizarObservacaoRegistroModal(observacao: String) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(observacao = observacao)
            )
        }
    }

    internal fun atualizarHoraRegistroModal(hora: LocalTime) = mudarHora { hora }

    internal fun ajustarHoraRegistroModal(ajuste: AjusteHora) {
        val modal = _uiState.value.registrarPontoModal ?: return
        val hora = aplicarAjuste(modal.dataHora, ajuste, LocalDateTime.now())
        if (hora != null) {
            mudarHora { hora }
        } else {
            // O modal pode ter ficado aberto na virada do dia, com o botão ainda habilitado.
            viewModelScope.launch {
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_agora_ja_e_outro_dia_marque)))
            }
        }
    }

    /**
     * A hora entra sobre o estado atual do modal; depois da consulta da jornada só a obrigatoriedade
     * do comentário é gravada, para não desfazer o que GPS, OCR ou o usuário escreveram no intervalo.
     */
    private fun mudarHora(novaHora: (LocalTime) -> LocalTime) {
        _uiState.update { state ->
            // Gravando: a hora já foi capturada, mudar o que aparece faria gravar diferente do visto.
            val modal = state.registrarPontoModal?.takeIf { !it.isSaving } ?: return@update state
            state.copy(registrarPontoModal = modal.comHora(novaHora(modal.dataHora.toLocalTime())))
        }
        viewModelScope.launch {
            val modal = _uiState.value.registrarPontoModal ?: return@launch
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch
            val obrigatoria = exigeComentarioHoraExtra(empregoId, modal.dataCompetencia, modal.dataHora)
            _uiState.update { state ->
                val atual = state.registrarPontoModal
                if (atual?.dataHora != modal.dataHora) return@update state
                state.copy(registrarPontoModal = atual.copy(isObservacaoObrigatoria = obrigatoria))
            }
        }
    }

    internal fun definirDiaSeguinteRegistroModal(ativo: Boolean) {
        _uiState.update { state ->
            val modal = state.registrarPontoModal ?: return@update state
            val novaDataHora = montarDataHoraRegistro(
                dataCompetencia = modal.dataCompetencia,
                hora = modal.dataHora.toLocalTime(),
                isDiaSeguinte = ativo
            )

            state.copy(
                registrarPontoModal = modal.copy(
                    dataHora = novaDataHora,
                    dataAutoFilled = false
                )
            )
        }
    }

    /** Libera o botão do modal quando o registro é recusado. */
    private fun pararSalvamento() {
        _uiState.update { state ->
            state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
        }
    }

    internal fun abrirTimePickerRegistroModal() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(showTimePicker = true)
            )
        }
    }

    internal fun fecharTimePickerRegistroModal() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(showTimePicker = false)
            )
        }
    }

    internal fun capturarLocalizacaoRegistroModal() {
        if (!_uiState.value.localizacaoHabilitada) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    registrarPontoModal = state.registrarPontoModal?.copy(
                        isCapturingLocation = true,
                        erroLocalizacao = null
                    )
                )
            }

            if (locationService.hasLocationPermission()) {
                try {
                    val localizacao = locationService.getCurrentLocation()
                    if (localizacao != null) {
                        val endereco = locationService.getAddressFromLocation(
                            localizacao.latitude,
                            localizacao.longitude
                        )
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    latitude = localizacao.latitude,
                                    longitude = localizacao.longitude,
                                    endereco = endereco,
                                    isCapturingLocation = false
                                )
                            )
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    isCapturingLocation = false,
                                    erroLocalizacao = context.getString(R.string.home_nao_foi_possivel_obter_a_localizacao)
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    _uiState.update { state ->
                        state.copy(
                            registrarPontoModal = state.registrarPontoModal?.copy(
                                isCapturingLocation = false, erroLocalizacao = context.getString(R.string.home_erro_ao_capturar_localizacao, textos.deFalha(e))
                            )
                        )
                    }
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        registrarPontoModal = state.registrarPontoModal?.copy(
                            isCapturingLocation = false,
                            erroLocalizacao = context.getString(R.string.home_permissao_de_localizacao_negada)
                        )
                    )
                }
                _uiEvent.emit(HomeUiEvent.SolicitarPermissaoLocalizacao)
            }
        }
    }

    internal fun confirmarRegistroPontoModal() {
        Timber.i("evento=home_registro_ponto_fluxo_inicio func=confirmarRegistroPontoModal")
        viewModelScope.launch {
            val modalState = _uiState.value.registrarPontoModal ?: return@launch
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch
            if (modalState.isSaving) return@launch
            // Antes da primeira suspensão: trava o cartão para a hora gravada ser a que está na tela.
            _uiState.update { state ->
                state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = true))
            }

            // Validar foto obrigatória
            if (_uiState.value.fotoObrigatoria && modalState.fotoUri == null) {
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_a_foto_do_comprovante_e_obrigatoria)))
                pararSalvamento()
                return@launch
            }

            // Validar NSR obrigatório.
            // NSR habilitado apenas exibe o campo; a obrigatoriedade é uma regra separada.
            if (_uiState.value.nsrObrigatorio && modalState.nsr.isBlank()) {
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_o_nsr_e_obrigatorio)))
                pararSalvamento()
                return@launch
            }

            // Validar comentário obrigatório
            val config = _uiState.value.configuracaoEmprego
            val diaSemana = DiaSemana.fromJavaDayOfWeek(modalState.dataCompetencia.dayOfWeek)
            val horarioDiaSemana =
                horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)

            val resumoComNovoPonto = calcularResumoDiaUseCase(
                pontos = _uiState.value.pontosHoje + Ponto(
                    id = 0,
                    empregoId = empregoId,
                    dataHora = modalState.dataHora,
                    horaConsiderada = modalState.dataHora.toLocalTime()
                ),
                data = modalState.dataCompetencia,
                horarioDiaSemana = horarioDiaSemana,
                tipoAusencia = _uiState.value.resumoDia.tipoAusencia
            )

            val comentarioObrigatorio = exigeComentarioHoraExtra(empregoId, modalState.dataCompetencia, modalState.dataHora)
            if (comentarioObrigatorio && modalState.observacao.isBlank()) {
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_a_observacao_e_obrigatoria_quando_ha, config?.limiteHoraExtraSemComentario)))
                pararSalvamento()
                return@launch
            }

            // Validar justificativa para inconsistência
            val versao = _uiState.value.versaoJornadaAtual
            if (versao?.exigeJustificativaInconsistencia == true &&
                resumoComNovoPonto.temProblemas &&
                modalState.observacao.isBlank()
            ) {
                val problemas = resumoComNovoPonto.listaInconsistencias.joinToString("\n• ", prefix = "• ") { textos.de(it.texto()) }
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_justificativa_obrigatoria_este_dia_apresenta_as, problemas)))
                pararSalvamento()
                return@launch
            }

            val parametros = RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = modalState.dataHora,
                dataCompetencia = modalState.dataCompetencia,
                observacao = modalState.observacao.takeIf { it.isNotBlank() },
                nsr = if (_uiState.value.nsrHabilitado) modalState.nsr else null,
                latitude = modalState.latitude,
                longitude = modalState.longitude,
                endereco = modalState.endereco,
                nsrAutoFilled = modalState.nsrAutoFilled,
                horaAutoFilled = modalState.horaAutoFilled,
                dataAutoFilled = modalState.dataAutoFilled
            )

            // 1. Verificação de Duplicidade por Hash (Última trava antes de salvar)
            modalState.fotoUri?.let { uri ->
                val hash = imageHashCalculator.calculateSha256(uri)
                if (hash != null) {
                    val fotoExistente = fotoComprovanteDao.buscarPorHash(hash)
                    if (fotoExistente != null) {
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    isSaving = false
                                )
                            )
                        }
                        val dataFormatada =
                            fotoExistente.data.format(DateFormatters.DATA)
                        _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_comprovante_duplicado_este_comprovante_ja_foi, dataFormatada)))
                        return@launch
                    }
                }
            }

            when (val resultado = registrarPontoUseCase(parametros)) {
                is RegistrarPontoUseCase.Resultado.Sucesso -> {
                    // Salvar foto se houver
                    modalState.fotoUri?.let { uri ->
                        salvarFotoComprovante(
                            uri,
                            resultado.pontoId,
                            empregoId,
                            modalState.dataHora,
                            modalState.fotoOrigem
                        )
                    }

                    _uiState.update { it.copy(registrarPontoModal = null) }

                    val horaFormatada =
                        modalState.dataHora.format(DateFormatters.HORA)
                    val sufixoDia = if (modalState.isDiaSeguinte) {
                        context.getString(R.string.home_do_dia_seguinte)
                    } else {
                        ""
                    }
                    // Não usar proximoTipo da tela: após gravar ele já aponta para o ponto seguinte.
                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem(context.getString(
                            R.string.home_registrada_as, textos.de(resultado.tipo.texto()), horaFormatada, sufixoDia, emQualDia(context.resources, modalState.dataCompetencia, LocalDate.now())
                        ))
                    )

                    AnalyticsHelper.logPontoRegistrado(_uiState.value.pontosHoje.size + 1)

                    if (deveExibirAvaliacaoUseCase()) {
                        _uiEvent.emit(HomeUiEvent.SolicitarReview)
                    }

                    carregarPontosDoDia()
                    carregarBancoHoras()
                    atualizarWidget()

                    // Reagenda notificações com base no horário real registrado
                    if (modalState.dataHora.toLocalDate() == LocalDate.now()) {
                        agendarLembretesProximoEventoUseCase(
                            empregoId = empregoId,
                            dataHoraRegistrada = modalState.dataHora
                        )
                    }
                }

                is RegistrarPontoUseCase.Resultado.LocalizacaoObrigatoria -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_a_localizacao_e_obrigatoria_para_este)))
                }

                is RegistrarPontoUseCase.Resultado.NsrObrigatorio -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_o_nsr_e_obrigatorio_para_este)))
                }

                is RegistrarPontoUseCase.Resultado.HorarioInvalido -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.motivo))
                }

                is RegistrarPontoUseCase.Resultado.LimiteAtingido -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_limite_de_registros_diarios_atingido)))
                }

                is RegistrarPontoUseCase.Resultado.IntervaloMinimo -> {
                    pararSalvamento()
                    val aviso = AvisoRegistro.IntervaloMinimo(resultado.conflito, modalState.dataHora)
                    _uiState.update { it.copy(registrarPontoModal = it.registrarPontoModal?.copy(aviso = aviso)) }
                }

                is RegistrarPontoUseCase.Resultado.VersaoNaoEncontrada -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_configuracao_de_jornada_nao_encontrada)))
                }

                is RegistrarPontoUseCase.Resultado.Validacao -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.erros.joinToString("\n") { textos.de(it) }))
                }

                is RegistrarPontoUseCase.Resultado.Erro -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(textos.de(resultado.texto)))
                }

                else -> {
                    pararSalvamento()
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_erro_ao_registrar_ponto)))
                }
            }
        }
    }

    internal fun abrirTimePicker() {
        _uiState.update { it.copy(showTimePickerDialog = true) }
    }

    internal fun fecharTimePicker() {
        _uiState.update { it.copy(showTimePickerDialog = false) }
    }

    private fun iniciarRegistroPonto(hora: LocalTime) {
        val empregoId = _uiState.value.empregoAtivo?.id
        if (empregoId == null) {
            viewModelScope.launch {
                _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_nenhum_emprego_ativo_selecionado)))
            }
            return
        }

        fecharTimePicker()

        val data = LocalDate.now()
        val dataHora = LocalDateTime.of(data, hora)

        if (_uiState.value.dataSelecionada != data) {
            _uiState.update { it.copy(dataSelecionada = data) }
        }

        abrirRegistrarPontoModal(dataHora)
    }
}
