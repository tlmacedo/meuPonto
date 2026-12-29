// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ferias/documentos/DocumentosFeriasSheet.kt
package br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos

import android.Manifest
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.util.criarIntentAbrirDocumento
import br.com.tlmacedo.meuponto.presentation.util.criarIntentCompartilhamentoDocumento
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.findActivity
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import timber.log.Timber

/**
 * Folha com os documentos de uma férias (aviso, recibo e outros). Stateful: cuida da câmera,
 * do escaneador, do seletor de arquivos e dos visualizadores; a lista em si é o
 * [DocumentosFeriasContent], que é puro.
 */
@Composable
fun DocumentosFeriasSheet(
    ausenciaId: Long,
    onDismiss: () -> Unit,
    // Uma instância por férias: nada do estado da férias anterior (lista, mensagem) reaparece ao reabrir.
    viewModel: DocumentosFeriasViewModel = hiltViewModel(key = "docs_$ausenciaId")
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(ausenciaId) { viewModel.carregar(ausenciaId) }

    // --- Importar imagem ou PDF (seletor do sistema; sem permissão ampla de armazenamento) ---
    val seletor = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::aoReceberArquivo)
    }

    // --- Câmera comum ---
    val tirarFoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { sucesso ->
        if (sucesso) {
            viewModel.capturaFoto.onCameraCaptureSuccess()
            viewModel.capturaFoto.getCapturedPhotoUri()?.let(viewModel::aoReceberArquivo)
        } else {
            viewModel.capturaFoto.onCameraCaptureCancelled()
        }
    }
    fun abrirCamera() {
        val uri = viewModel.capturaFoto.prepareForCameraCapture()
        if (uri == null) viewModel.mostrarMensagem(context.getString(R.string.ferias_docs_erro_camera)) else tirarFoto.launch(uri)
    }
    val permissaoCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) abrirCamera() else viewModel.mostrarMensagem(context.getString(R.string.ferias_docs_permissao_camera))
    }

    // --- Escaneador de documentos (com plano B na câmera comum) ---
    val escaneador = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(r.data)
                ?.pages?.firstOrNull()?.imageUri
                ?.let(viewModel::aoReceberArquivo)
        }
    }

    fun pedirCamera() = permissaoCamera.launch(Manifest.permission.CAMERA)

    fun digitalizar() {
        val activity = context.findActivity()
        FluxosDocumentosFerias.digitalizar(
            escaneadorDisponivel = activity != null && viewModel.escaneador.isScannerAvailable(),
            iniciarEscaneador = { aoFalhar ->
                viewModel.escaneador.startScan(
                    activity = activity!!,
                    scannerLauncher = escaneador,
                    onFailure = { e ->
                        Timber.w(e, "Escaneador indisponível; usando a câmera comum")
                        aoFalhar()
                    }
                )
            },
            abrirCamera = ::pedirCamera
        )
    }

    ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        DocumentosFeriasContent(
            uiState = uiState,
            resolverArquivo = viewModel::arquivoDe,
            aoEscolherOrigem = { origem ->
                when (origem) {
                    OrigemDocumento.DIGITALIZAR -> digitalizar()
                    OrigemDocumento.FOTO -> pedirCamera()
                    OrigemDocumento.IMPORTAR -> seletor.launch(arrayOf("image/*", "application/pdf"))
                }
            },
            aoConfirmarTipo = viewModel::confirmarAdicao,
            aoCancelarTipo = viewModel::cancelarAdicao,
            aoAbrirDocumento = viewModel::abrir,
            aoExcluirDocumento = viewModel::excluir,
            aoConsumirMensagem = viewModel::limparMensagem
        )
    }

    uiState.documentoAberto?.let { doc ->
        val arquivo = viewModel.arquivoDe(doc)
        if (arquivo == null) {
            LaunchedEffect(doc.id) {
                viewModel.mostrarMensagem(context.getString(R.string.ferias_docs_arquivo_nao_encontrado))
                viewModel.fecharDocumento()
            }
        } else {
            val subtitulo = stringResource(R.string.ferias_docs_incluido_em, doc.criadoEm.toLocalDate().format(DateFormatters.DATA))
            if (doc.ehPdf) {
                DocumentoPdfPreview(
                    titulo = TextosDocumentosFerias.tituloDocumento(context.resources, doc),
                    subtitulo = subtitulo,
                    arquivo = arquivo,
                    aoCompartilhar = {
                        compartilhar(context, doc, arquivo) { viewModel.mostrarMensagem(it) }
                    },
                    aoAbrirNoLeitor = {
                        FluxosDocumentosFerias.abrirNoLeitor(
                            iniciar = { context.startActivity(it) },
                            intent = criarIntentAbrirDocumento(context, arquivo, doc.mimeType),
                            aoFalhar = { viewModel.mostrarMensagem(context.getString(it)) }
                        )
                    },
                    aoFechar = viewModel::fecharDocumento
                )
            } else {
                // Imagem: o mesmo visualizador do comprovante do ponto (zoom, girar, compartilhar).
                FotoPontoModal(
                    tipoDescricao = TextosDocumentosFerias.tituloDocumento(context.resources, doc),
                    subtitulo = subtitulo,
                    fotoPath = arquivo.absolutePath,
                    onDismiss = viewModel::fecharDocumento
                )
            }
        }
    }
}

private fun compartilhar(
    context: android.content.Context,
    doc: DocumentoFerias,
    arquivo: java.io.File,
    aoFalhar: (String) -> Unit
) {
    try {
        val intent = criarIntentCompartilhamentoDocumento(context, arquivo, doc.mimeType, TextosDocumentosFerias.tituloDocumento(context.resources, doc))
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.ferias_docs_compartilhar)))
    } catch (e: Exception) {
        Timber.e(e, "Falha ao compartilhar documento das férias")
        aoFalhar(context.getString(R.string.ferias_docs_erro_compartilhar))
    }
}
