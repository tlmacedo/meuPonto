// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeDialogs.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.presentation.components.AvisoRegistroDialog
import br.com.tlmacedo.meuponto.presentation.components.EdicaoModal
import br.com.tlmacedo.meuponto.presentation.components.ExclusaoModal
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import br.com.tlmacedo.meuponto.presentation.components.LocalizacaoModal
import br.com.tlmacedo.meuponto.presentation.components.RegistrarPontoModal
import br.com.tlmacedo.meuponto.presentation.components.foto.ComprovanteImagePicker
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.DocumentosFeriasSheet
import br.com.tlmacedo.meuponto.presentation.screen.home.components.FechamentoCicloDialog
import br.com.tlmacedo.meuponto.util.foto.DocumentScannerWrapper
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Componente interno para gerenciar todos os diálogos e modais da Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeDialogs(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    scannerLauncher: ActivityResultLauncher<IntentSenderRequest>,
    docScanner: DocumentScannerWrapper
) {
    LocalContext.current
    // 1. Date Picker
    if (uiState.showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.dataSelecionada.toDatePickerMillis()
        )
        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.let {
                    onAction(HomeAction.SelecionarData(it.toLocalDateFromDatePicker()))
                }
                onAction(HomeAction.FecharDatePicker)
            },
            onDismiss = { onAction(HomeAction.FecharDatePicker) }
        )
    }

    // 2. Fechamento de Ciclo
    if (uiState.showFechamentoCicloDialog) {
        (uiState.estadoCiclo as? EstadoCiclo.Pendente)?.let { estadoPendente ->
            FechamentoCicloDialog(
                estadoCiclo = estadoPendente,
                onConfirmar = {
                    onAction(
                        HomeAction.ConfirmarFechamentoCiclo(
                            estadoPendente.ciclo.saldoAtualMinutos.toLong(),
                            "Fechamento de ciclo"
                        )
                    )
                },
                onCancelar = { onAction(HomeAction.FecharDialogFechamentoCiclo) }
            )
        }
    }

    // 3. Image Picker ( Launcher Helper )
    ComprovanteImagePicker(
        showSourceDialog = uiState.showFotoSourceDialog,
        onDismissSourceDialog = { onAction(HomeAction.FecharFotoSourceDialog) },
        cameraUri = uiState.cameraUri,
        onCameraResult = { success, origem -> if (success) onAction(HomeAction.ConfirmarFotoCamera) },
        onGalleryResult = { uri, origem ->
            uri?.let {
                onAction(
                    HomeAction.SelecionarFotoComprovante(
                        it,
                        origem
                    )
                )
            }
        },
        onPermissionDenied = { onAction(HomeAction.MostrarMensagem(it)) },
        // A etiqueta de leitura só faz sentido fora do fluxo de ausências (foto de ausência não passa pelo OCR).
        ocrHabilitado = uiState.configuracaoEmprego?.fotoRegistrarPontoOcr == true &&
            uiState.ausenciaParaAdicionarImagem == null,
        docScanner = docScanner,
        scannerLauncher = scannerLauncher
    )

    // 4. Modais de Ponto
    uiState.edicaoModal?.let { modal ->
        EdicaoModal(
            ponto = modal.ponto,
            tipo = modal.tipoPonto,
            isSaving = modal.isSaving,
            nsrHabilitado = uiState.nsrHabilitado,
            tipoNsr = uiState.tipoNsr,
            fotoHabilitada = uiState.fotoHabilitada,
            fotoUri = modal.fotoUri,
            fotoPathAbsoluto = modal.fotoPathAbsoluto,
            fotoRemovida = modal.fotoRemovida,
            isProcessingOcr = modal.isProcessingOcr,
            onCapturarFoto = { onAction(HomeAction.AbrirFotoSourceDialog) },
            onRemoverFoto = { onAction(HomeAction.RemoverFotoEdicaoModal) },
            onReprocessarOcr = { onAction(HomeAction.ReprocessarOcrEdicaoModal) },
            onConfirmar = { h, n, m, d, o ->
                onAction(
                    HomeAction.SalvarEdicaoModal(
                        modal.ponto.id, h, n, m, d, o
                    )
                )
            },
            onDismiss = { onAction(HomeAction.FecharEdicaoModal) }
        )
    }

    // Aviso de trava por cima do modal de registro ou de edição.
    (uiState.registrarPontoModal?.aviso ?: uiState.edicaoModal?.aviso)?.let { aviso ->
        val noRegistro = uiState.registrarPontoModal != null
        AvisoRegistroDialog(
            aviso = aviso,
            onPrincipal = {
                when (aviso) {
                    is AvisoRegistro.IntervaloMinimo -> {
                        onAction(HomeAction.FecharAvisoRegistro)
                        if (noRegistro) onAction(HomeAction.AbrirTimePickerRegistroModal)
                    }
                    is AvisoRegistro.DataDivergente, is AvisoRegistro.DatasNoLote ->
                        onAction(HomeAction.ConfirmarDataComprovante)
                    is AvisoRegistro.DiaSeguinte -> onAction(HomeAction.ConfirmarSaidaDiaSeguinte)
                    is AvisoRegistro.DataFutura -> onAction(HomeAction.FecharAvisoRegistro)
                }
            },
            onSecundario = { onAction(HomeAction.ConfirmarDataComprovante) },
            onCancelar = {
                onAction(
                    when {
                        aviso is AvisoRegistro.DataFutura -> HomeAction.FecharAvisoRegistro
                        aviso !is AvisoRegistro.IntervaloMinimo -> HomeAction.CancelarDataComprovante
                        noRegistro -> HomeAction.FecharRegistrarPontoModal
                        else -> HomeAction.FecharEdicaoModal
                    }
                )
            }
        )
    }

    uiState.exclusaoModal?.let { modal -> HomeDialogoExclusao(modal, onAction) }

    uiState.localizacaoModal?.let { modal ->
        LocalizacaoModal(
            ponto = modal.ponto,
            tipoDescricao = stringResource(modal.tipoPonto.rotuloRes()),
            onDismiss = { onAction(HomeAction.FecharLocalizacaoModal) })
    }

    uiState.fotoModal?.let { modal ->
        val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
        val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
        FotoPontoModal(
            tipoDescricao = stringResource(R.string.home_comprovante, stringResource(modal.tipoPonto.rotuloRes())),
            subtitulo = "${modal.ponto.hora.format(timeFormatter)} • ${modal.ponto.dataHora.format(dateFormatter)}",
            fotoPath = modal.fotoPath,
            onDismiss = { onAction(HomeAction.FecharFotoModal) },
            onSalvarFoto = { path -> onAction(HomeAction.SalvarFotoModal(modal.ponto.id, path)) })
    }

    uiState.ausenciaParaVisualizarAnexo?.let { ausencia ->
        val path = uiState.ausenciaAnexoPathResolvido
        if (!path.isNullOrBlank()) {
            FotoPontoModal(
                tipoDescricao = ausencia.rotuloTipoCompleto(LocalContext.current.resources),
                fotoPath = path,
                onDismiss = { onAction(HomeAction.FecharVisualizacaoAnexoAusencia) },
                onSalvarFoto = { novoPath ->
                    onAction(
                        HomeAction.SalvarImagemEditadaAusencia(
                            ausenciaId = ausencia.id,
                            path = novoPath
                        )
                    )
                }
            )
        }
    }

    // Janela de documentos da férias (aviso, recibo e outros)
    uiState.ausenciaComDocumentosAbertos?.let { ausencia ->
        DocumentosFeriasSheet(
            ausenciaId = ausencia.id,
            onDismiss = { onAction(HomeAction.FecharDocumentosFerias) }
        )
    }

    // Vibração curta de confirmação quando o registro é salvo e o modal fecha.
    val haptic = LocalHapticFeedback.current
    val modalAberto = uiState.registrarPontoModal != null
    val salvandoRegistro = uiState.registrarPontoModal?.isSaving == true
    var registroEmSalvamento by remember { mutableStateOf(false) }
    LaunchedEffect(modalAberto, salvandoRegistro) {
        when {
            salvandoRegistro -> registroEmSalvamento = true
            !modalAberto && registroEmSalvamento -> {
                registroEmSalvamento = false
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            modalAberto -> registroEmSalvamento = false
        }
    }

    uiState.registrarPontoModal?.let { modal ->
        RegistrarPontoModal(
            state = modal,
            proximoTipo = uiState.proximoTipo,
            nsrHabilitado = uiState.nsrHabilitado,
            tipoNsr = uiState.tipoNsr,
            fotoHabilitada = uiState.fotoHabilitada,
            fotoObrigatoria = uiState.fotoObrigatoria,
            ocrHabilitado = uiState.configuracaoEmprego?.fotoRegistrarPontoOcr == true,
            configLocalizacaoHabilitada = uiState.localizacaoHabilitada,
            comentarioHabilitado = uiState.configuracaoEmprego?.comentarioHabilitado == true,
            comentarioObrigatorio = modal.isObservacaoObrigatoria,
            onNsrChange = { onAction(HomeAction.AtualizarNsrRegistroModal(it)) },
            onObservacaoChange = { onAction(HomeAction.AtualizarObservacaoRegistroModal(it)) },
            onCapturarFoto = { onAction(HomeAction.AbrirFotoSourceDialog) },
            onRemoverFoto = { onAction(HomeAction.AtualizarFotoRegistroModal(null)) },
            onReprocessarOcr = { onAction(HomeAction.ReprocessarOcrRegistroModal) },
            onCapturarLocalizacao = { onAction(HomeAction.CapturarLocalizacaoRegistroModal) },
            onAbrirTimePicker = { onAction(HomeAction.AbrirTimePickerRegistroModal) },
            onFecharTimePicker = { onAction(HomeAction.FecharTimePickerRegistroModal) },
            onHoraSelecionada = { onAction(HomeAction.AtualizarHoraRegistroModal(it)) },
            hoje = LocalDate.now(),
            onAjustarHora = { onAction(HomeAction.AjustarHoraRegistroModal(it)) },
            onDiaSeguinteChange = { onAction(HomeAction.DefinirDiaSeguinteRegistroModal(it)) },
            onConfirmar = { onAction(HomeAction.ConfirmarRegistroPontoModal) },
            onDismiss = { onAction(HomeAction.FecharRegistrarPontoModal) }
        )
    }

    // Criação de novo ajuste de saldo a partir do Resumo do Dia
    if (uiState.mostrarDialogNovoAjusteSaldo) {
        NovoAjusteSaldoDialog(uiState = uiState, onAction = onAction)
    }
}

/**
 * Janela de exclusão de ponto da Home. Fica separada de [HomeDialogs] para o teste de composição conferir o que ela
 * envia sem montar os outros diálogos.
 */
@Composable
internal fun HomeDialogoExclusao(
    modal: ExclusaoModalState,
    onAction: (HomeAction) -> Unit
) {
    ExclusaoModal(
        ponto = modal.ponto, tipoDescricao = stringResource(modal.tipoPonto.rotuloRes()), isDeleting = modal.isDeleting,
        // C-138: repassar o motivo digitado, nunca um texto fixo: é ele que a auditoria guarda.
        onConfirmar = { motivo -> onAction(HomeAction.ConfirmarExclusaoModal(modal.ponto.id, motivo)) },
        onDismiss = { onAction(HomeAction.FecharExclusaoModal) }
    )
}
