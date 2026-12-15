// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeDespachanteDeAcoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Roteia cada [HomeAction] da Home para o colaborador responsável (ou aplica a mudança simples
 * de estado/evento diretamente).
 *
 * Extraído do [HomeViewModel.onAction] sem alterar a lógica: o `when` é o original.
 */
internal class HomeDespachanteDeAcoes(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val ajustes: HomeAjustesSaldo,
    private val ciclo: HomeCicloBancoHoras,
    private val carga: HomeCargaDoDia,
    private val observadores: HomeObservadoresDaTela,
    private val preferencias: HomePreferenciasESincronizacao,
    private val navegacaoData: HomeNavegacaoPorData,
    private val empregos: HomeEmpregosENavegacao,
    private val modaisPonto: HomeModaisPonto,
    private val fotoComprovante: HomeFotoComprovante,
    private val fotoOcr: HomeFotoOcrModais,
    private val registroPonto: HomeRegistroPontoModal,
    private val avisoRegistro: HomeAvisoRegistro,
    private val ausencias: HomeAusencias,
    private val compartilharDia: HomeCompartilharDia
) {
    fun tratar(action: HomeAction) {
        when (action) {
            is HomeAction.RecarregarConfiguracaoEmprego -> {
                carga.recarregarConfiguracaoEmprego()
                // Toda retomada da Home passa aqui; a marca é consumida uma única vez (CHM-20261113-B0A07551).
                navegacaoData.aoRetornarAoPrimeiroPlano(HomeMarcadorSegundoPlano.consumirSaida())
            }
            is HomeAction.RetornouAoPrimeiroPlano -> navegacaoData.aoRetornarAoPrimeiroPlano(action.instanteSaidaMs)
            is HomeAction.RegistrarPontoAgora -> registroPonto.abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    LocalTime.now()
                )
            )

            is HomeAction.EditarAjusteSaldo -> ajustes.editarAjusteSaldo(
                ajuste = action.ajuste,
                horas = action.horas,
                minutos = action.minutos
            )

            is HomeAction.ExcluirAjusteSaldo -> ajustes.excluirAjusteSaldo(action.ajuste)

            is HomeAction.AbrirNovoAjusteSaldo -> ajustes.abrirNovoAjusteSaldo()
            is HomeAction.FecharNovoAjusteSaldo -> ajustes.fecharNovoAjusteSaldo()
            is HomeAction.AlterarNovoAjusteIsCredito ->
                _uiState.update { it.copy(novoAjusteIsCredito = action.isCredito) }

            is HomeAction.AlterarNovoAjusteHoras ->
                _uiState.update { it.copy(novoAjusteHoras = action.horas) }

            is HomeAction.AlterarNovoAjusteMinutos ->
                _uiState.update { it.copy(novoAjusteMinutos = action.minutos) }

            is HomeAction.AlterarNovoAjusteJustificativa ->
                _uiState.update { it.copy(novoAjusteJustificativa = action.justificativa) }

            is HomeAction.SalvarNovoAjusteSaldo -> ajustes.salvarNovoAjusteSaldo()

            is HomeAction.AbrirTimePickerDialog -> registroPonto.abrirTimePicker()
            is HomeAction.FecharTimePickerDialog -> registroPonto.fecharTimePicker()
            is HomeAction.RegistrarPontoManual -> registroPonto.abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    action.hora
                )
            )

            // ══════════════════════════════════════════════════════════════════════
            // MODAIS DE PONTO
            // ══════════════════════════════════════════════════════════════════════
            is HomeAction.AbrirEdicaoModal -> modaisPonto.abrirEdicaoModal(action.ponto)
            is HomeAction.FecharEdicaoModal -> modaisPonto.fecharEdicaoModal()
            is HomeAction.AtualizarFotoEdicaoModal -> fotoOcr.atualizarFotoEdicaoModal(
                action.uri,
                action.origem
            )

            is HomeAction.RemoverFotoEdicaoModal -> fotoOcr.removerFotoEdicaoModal()
            is HomeAction.ReprocessarOcrEdicaoModal -> fotoOcr.reprocessarOcrEdicaoModal()
            is HomeAction.SalvarEdicaoModal -> modaisPonto.salvarEdicaoModal(
                action.pontoId,
                action.hora,
                action.nsr,
                action.motivo,
                action.detalhes,
                action.observacao
            )

            is HomeAction.AbrirExclusaoModal -> modaisPonto.abrirExclusaoModal(action.ponto)
            is HomeAction.FecharExclusaoModal -> modaisPonto.fecharExclusaoModal()
            is HomeAction.ConfirmarExclusaoModal -> modaisPonto.confirmarExclusaoModal(
                action.pontoId,
                action.motivo
            )

            is HomeAction.AbrirLocalizacaoModal -> modaisPonto.abrirLocalizacaoModal(action.ponto)
            is HomeAction.FecharLocalizacaoModal -> modaisPonto.fecharLocalizacaoModal()
            is HomeAction.AbrirFotoModal -> modaisPonto.abrirFotoModal(action.ponto)
            is HomeAction.FecharFotoModal -> modaisPonto.fecharFotoModal()
            is HomeAction.SalvarFotoModal -> modaisPonto.salvarFotoModal(action.pontoId, action.path)
            is HomeAction.SalvarImagemEditadaAusencia -> ausencias.salvarImagemEditadaAusencia(
                action.ausenciaId,
                action.path
            )

            // Editar ponto (navegação para tela completa)
            is HomeAction.EditarPonto -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaEditarPonto(action.pontoId))
                }
            }

            // Navegação por data
            is HomeAction.DiaAnterior -> navegacaoData.navegarDiaAnterior()
            is HomeAction.ProximoDia -> navegacaoData.navegarProximoDia()
            is HomeAction.IrParaHoje -> navegacaoData.irParaHoje()
            is HomeAction.SelecionarData -> navegacaoData.selecionarData(action.data)
            is HomeAction.SelecionarDataEDestacarItem ->
                navegacaoData.selecionarDataEDestacarItem(action.data, action.itemKey, action.pontoId)

            is HomeAction.LimparItemDestacado ->
                _uiState.update { it.copy(itemKeyParaDestacar = null) }
            is HomeAction.AbrirSeletorEmprego -> empregos.abrirSeletorEmprego()
            is HomeAction.FecharSeletorEmprego -> empregos.fecharSeletorEmprego()
            is HomeAction.SelecionarEmprego -> empregos.selecionarEmprego(action.emprego)
            is HomeAction.NavegarParaHistorico -> empregos.navegarParaHistorico()
            is HomeAction.NavegarParaConfiguracoes -> empregos.navegarParaConfiguracoes()
            is HomeAction.NavegarParaBackup -> empregos.navegarParaBackup()
            is HomeAction.AtualizarHora -> observadores.atualizarHora()
            is HomeAction.LimparErro -> empregos.limparErro()
            is HomeAction.SetErroInline -> _uiState.update { it.copy(erro = action.mensagem) }
            is HomeAction.RecarregarDados -> carga.recarregarDados()
            is HomeAction.MostrarMensagem -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(action.mensagem))
                }
            }
            is HomeAction.DefinirEstiloResumoDia -> preferencias.definirEstiloResumoDia(action.estilo)
            is HomeAction.DefinirResumoBotaoRegistroFixos -> preferencias.definirResumoBotaoRegistroFixos(action.fixo)
            is HomeAction.CompartilharDia -> compartilharDia.compartilhar(action.opcoes)

            is HomeAction.AbrirDatePicker -> navegacaoData.abrirDatePicker()
            is HomeAction.FecharDatePicker -> navegacaoData.fecharDatePicker()
            is HomeAction.NavegarParaNovoEmprego -> empregos.navegarParaNovoEmprego()
            is HomeAction.NavegarParaEditarEmprego -> empregos.navegarParaEditarEmprego()
            is HomeAction.AbrirMenuEmprego -> empregos.abrirMenuEmprego()
            is HomeAction.FecharMenuEmprego -> empregos.fecharMenuEmprego()
            is HomeAction.AbrirDialogFechamentoCiclo -> ciclo.abrirDialogFechamentoCiclo()
            is HomeAction.FecharDialogFechamentoCiclo -> ciclo.fecharDialogFechamentoCiclo()
            is HomeAction.ConfirmarFechamentoCiclo -> ciclo.confirmarFechamentoCiclo()
            is HomeAction.NavegarParaHistoricoCiclos -> ciclo.navegarParaHistoricoCiclos()
            is HomeAction.NavegarParaGraficosDoCiclo -> ciclo.navegarParaGraficosDoCiclo()
            is HomeAction.NavegarParaEditarJornada -> empregos.navegarParaEditarJornada()

            // NOVO MODAL DE REGISTRO
            is HomeAction.AbrirRegistrarPontoModal -> registroPonto.abrirRegistrarPontoModal(action.dataHora)
            is HomeAction.FecharRegistrarPontoModal -> registroPonto.fecharRegistrarPontoModal()
            is HomeAction.FecharAvisoRegistro -> modaisPonto.fecharAvisoRegistro()
            is HomeAction.ConfirmarDataComprovante -> avisoRegistro.registrarNaDataDoComprovante()
            is HomeAction.ConfirmarSaidaDiaSeguinte -> avisoRegistro.registrarComoSaidaDoDiaSeguinte()
            is HomeAction.CancelarDataComprovante -> avisoRegistro.descartarComprovante()
            is HomeAction.AtualizarNsrRegistroModal -> registroPonto.atualizarNsrRegistroModal(action.nsr)
            is HomeAction.AtualizarFotoRegistroModal -> fotoOcr.atualizarFotoRegistroModal(
                action.uri,
                action.origem
            )

            is HomeAction.AtualizarHoraRegistroModal -> registroPonto.atualizarHoraRegistroModal(action.hora)
            is HomeAction.AjustarHoraRegistroModal -> registroPonto.ajustarHoraRegistroModal(action.ajuste)
            is HomeAction.DefinirDiaSeguinteRegistroModal -> registroPonto.definirDiaSeguinteRegistroModal(action.ativo)
            is HomeAction.AbrirTimePickerRegistroModal -> registroPonto.abrirTimePickerRegistroModal()
            is HomeAction.FecharTimePickerRegistroModal -> registroPonto.fecharTimePickerRegistroModal()
            is HomeAction.CapturarLocalizacaoRegistroModal -> registroPonto.capturarLocalizacaoRegistroModal()
            is HomeAction.ConfirmarRegistroPontoModal -> registroPonto.confirmarRegistroPontoModal()
            is HomeAction.AtualizarObservacaoRegistroModal -> registroPonto.atualizarObservacaoRegistroModal(
                action.observacao
            )

            is HomeAction.ReprocessarOcrRegistroModal -> {
                val uri = _uiState.value.registrarPontoModal?.fotoUri
                val origem = _uiState.value.registrarPontoModal?.fotoOrigem
                    ?: br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
                if (uri != null) {
                    fotoOcr.atualizarFotoRegistroModal(uri, origem)
                }
            }

            // FOTO DE COMPROVANTE
            is HomeAction.AbrirFotoSourceDialog -> fotoComprovante.abrirFotoSourceDialog()
            is HomeAction.FecharFotoSourceDialog -> fotoComprovante.fecharFotoSourceDialog()
            is HomeAction.AbrirCameraCapture -> fotoComprovante.abrirCameraCapture()
            is HomeAction.FecharCameraCapture -> fotoComprovante.fecharCameraCapture()
            is HomeAction.ConfirmarFotoCamera -> {
                if (_uiState.value.registrarPontoModal != null) {
                    fotoOcr.atualizarFotoRegistroModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.edicaoModal != null) {
                    fotoOcr.atualizarFotoEdicaoModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    _uiState.value.cameraUri?.let { ausencias.salvarImagemDeAusencia(it) }
                } else {
                    fotoComprovante.confirmarFotoCamera()
                }
            }

            is HomeAction.SelecionarFotoComprovante -> {
                if (_uiState.value.registrarPontoModal != null) {
                    fotoOcr.atualizarFotoRegistroModal(action.uri, action.origem)
                } else if (_uiState.value.edicaoModal != null) {
                    fotoOcr.atualizarFotoEdicaoModal(action.uri, action.origem)
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    ausencias.salvarImagemDeAusencia(action.uri)
                } else {
                    fotoComprovante.selecionarFotoComprovante(action.uri)
                }
            }
            // ══════════════════════════════════════════════════════════════════════
            // AÇÕES DE AUSÊNCIA
            // ══════════════════════════════════════════════════════════════════════

            HomeAction.AdicionarAusencia -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaNovaAusencia(_uiState.value.dataSelecionada.toString()))
                }
            }

            HomeAction.AdicionarFeriado -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaNovoFeriado(_uiState.value.dataSelecionada.toString()))
                }
            }

            is HomeAction.EditarFeriado -> ausencias.editarFeriado(action.feriado)
            is HomeAction.ExcluirFeriado -> ausencias.excluirFeriado(action.feriado)

            HomeAction.FecharVisualizacaoAnexoAusencia -> ausencias.fecharVisualizacaoAnexoAusencia()

            is HomeAction.SolicitarRemocaoImagemAusencia -> ausencias.solicitarRemocaoImagemAusencia(action.ausencia)
            HomeAction.CancelarRemocaoImagemAusencia -> ausencias.cancelarRemocaoImagemAusencia()
            is HomeAction.ConfirmarRemocaoImagemAusencia -> ausencias.confirmarRemocaoImagemAusencia(action.ausencia)

            is HomeAction.EditarAusencia -> ausencias.editarAusencia(action.ausencia)
            is HomeAction.AbrirFerias -> ausencias.abrirFerias()

            is HomeAction.SolicitarExcluirAusencia -> ausencias.solicitarExcluirAusencia(action.ausencia)
            HomeAction.CancelarExcluirAusencia -> ausencias.cancelarExcluirAusencia()
            is HomeAction.ConfirmarExcluirAusencia -> ausencias.confirmarExcluirAusencia(action.ausencia)

            is HomeAction.AdicionarImagemAusenciaCamera -> ausencias.adicionarImagemAusenciaCamera(action.ausencia)

            is HomeAction.AdicionarImagemAusenciaGaleria -> ausencias.adicionarImagemAusenciaGaleria(action.ausencia)

            is HomeAction.RemoverImagemAusencia -> ausencias.removerImagemAusencia(action.ausencia)

            is HomeAction.VerAnexoAusencia -> ausencias.verAnexoAusencia(action.ausencia)

            is HomeAction.EditarImagemAusencia -> ausencias.editarImagemAusencia(action.ausencia)

            is HomeAction.AdicionarAnexoAusencia -> ausencias.adicionarAnexoAusencia(action.ausencia)

            is HomeAction.ExcluirAusencia -> ausencias.excluirAusencia(action.ausencia)
            is HomeAction.AbrirDocumentosFerias ->
                _uiState.update { it.copy(ausenciaComDocumentosAbertos = action.ausencia) }
            HomeAction.FecharDocumentosFerias ->
                _uiState.update { it.copy(ausenciaComDocumentosAbertos = null) }
        }
    }
}
