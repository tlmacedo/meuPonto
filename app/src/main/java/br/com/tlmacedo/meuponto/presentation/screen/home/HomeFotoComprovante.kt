// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeFotoComprovante.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.domain.extensions.toTipoJornadaDia
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import timber.log.Timber

/**
 * Foto do comprovante na Home: destino da câmera, diálogos de origem da foto, gravação do arquivo,
 * snapshot de auditoria (EXIF, hash e saldo) e fila de upload para a nuvem.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeFotoComprovante(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val pontoRepository: PontoRepository,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val cloudSyncQueueDao: CloudSyncQueueDao,
    private val imageHashCalculator: ImageHashCalculator,
    private val cloudImageSyncScheduler: CloudImageSyncScheduler,
    private val exifDataWriter: br.com.tlmacedo.meuponto.util.foto.ExifDataWriter,
    private val compartilhado: HomeEstadoCompartilhado,
    private val atualizarFotoEdicaoModal: (Uri?, br.com.tlmacedo.meuponto.domain.model.FotoOrigem) -> Unit,
    private val atualizarFotoRegistroModal: (Uri?, br.com.tlmacedo.meuponto.domain.model.FotoOrigem) -> Unit
) {
    private val usuarioLogado get() = compartilhado.usuarioLogado

    fun criarCameraUri(): Uri? {
        return try {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return null
            val data = _uiState.value.dataSelecionada

            val tempFile = comprovanteImageStorage.createTempFileForCamera(empregoId, data)
            FileProvider.getUriForFile(
                comprovanteImageStorage.appContext,
                "${comprovanteImageStorage.appContext.packageName}.fileprovider",
                tempFile
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao criar destino da câmera")
            null
        }
    }

    fun getComprovantesDirectory(): File? {
        return try {
            comprovanteImageStorage.getComprovantesDirectory()
        } catch (e: Exception) {
            null
        }
    }

    internal suspend fun registrarSnapshotFotoComprovante(
        pontoId: Long,
        relativePath: String,
        fotoOrigem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem
    ) {
        try {
            val baseDir = comprovanteImageStorage.getComprovantesDirectory()
            val file = if (relativePath.startsWith("/")) File(relativePath)
            else File(baseDir, relativePath)

            if (!file.exists()) {
                Timber.e("Arquivo não encontrado para snapshot")
                return
            }

            val hash = imageHashCalculator.calculateSha256(file) ?: ""
            val size = file.length()

            val ponto = pontoRepository.buscarPorId(pontoId) ?: return
            val empregoId = ponto.empregoId
            val data = ponto.data
            val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)

            val resumo = obterResumoDiaCompletoUseCase(empregoId, data)
            val pontosOrdenados = resumo.pontos.sortedBy { it.dataHora }
            val indice = pontosOrdenados.indexOfFirst { it.id == pontoId } + 1

            // Grava EXIF com contexto do registro (funcionário, empresa, tipo Entrada/Saída).
            // Falha aqui não deve impedir o snapshot/registro do ponto.
            try {
                val tipoDescricao = if (indice % 2 == 1) "Entrada" else "Saída"
                val nomeEmpresa = _uiState.value.empregoAtivo?.nomeExibicao
                exifDataWriter.writeMetadata(
                    file,
                    br.com.tlmacedo.meuponto.util.foto.FotoExifMetadata(
                        dateTime = ponto.dataHora,
                        userComment = "ponto:$pontoId;emprego:$empregoId",
                        description = "Comprovante de ponto - $tipoDescricao - $data" +
                                (nomeEmpresa?.let { " - $it" } ?: ""),
                        artist = usuarioLogado?.nome,
                        copyright = nomeEmpresa
                    )
                )
            } catch (e: Exception) {
                Timber.e(e, "Erro ao gravar EXIF do comprovante")
            }

            val saldoBanco = _uiState.value.bancoHoras.saldoTotalMinutos
            val existente = fotoComprovanteDao.buscarPorPontoId(pontoId)

            val entity = FotoComprovanteEntity(
                id = existente?.id ?: 0L,
                pontoId = pontoId,
                empregoId = empregoId,
                data = data,
                diaSemana = data.dayOfWeek,
                hora = ponto.dataHora.toLocalTime(),
                indicePontoDia = if (indice > 0) indice else 0,
                nsr = ponto.nsr,
                versaoJornada = versao?.numeroVersao ?: 0,
                tipoJornadaDia = resumo.tipoAusencia?.toTipoJornadaDia()
                    ?: br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia.NORMAL,
                horasTrabalhadasDiaMinutos = resumo.horasTrabalhadasMinutos.toLong(),
                saldoDiaMinutos = resumo.saldoDiaMinutos.toLong(),
                saldoBancoHorasMinutos = saldoBanco.toLong(),
                fotoPath = relativePath,
                fotoTimestamp = Instant.now(),
                fotoOrigem = fotoOrigem,
                fotoTamanhoBytes = size,
                fotoHashSha256 = hash,
                observacao = ponto.observacao,
                criadoEm = existente?.criadoEm ?: Instant.now(),
                atualizadoEm = Instant.now()
            )

            val fotoId = fotoComprovanteDao.inserir(entity)
            enfileirarUploadImagem(
                entityType = CloudSyncQueueWorker.ENTITY_FOTO_COMPROVANTE,
                entityId = fotoId,
                relativePath = relativePath
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao registrar snapshot")
        }
    }

    internal suspend fun salvarFotoComprovante(
        uri: Uri,
        pontoId: Long,
        empregoId: Long,
        dataHora: LocalDateTime,
        fotoOrigem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        try {
            val relativePath = comprovanteImageStorage.saveFromUri(
                uri = uri,
                empregoId = empregoId,
                pontoId = pontoId,
                dataHora = dataHora
            )

            if (relativePath != null) {
                // 1. Atualiza o path no PontoEntity (legado/compatibilidade)
                pontoRepository.atualizarFotoComprovante(pontoId, relativePath, fotoOrigem)

                // 2. Criar Snapshot completo na FotoComprovanteEntity para Auditoria
                registrarSnapshotFotoComprovante(pontoId, relativePath, fotoOrigem)

                Timber.d("Foto salva e snapshot criado")
            } else {
                Timber.w("Falha ao salvar foto")
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao salvar foto comprovante")
        }
    }

    internal fun abrirFotoSourceDialog() {
        _uiState.update { it.copy(showFotoSourceDialog = true) }
    }

    internal fun fecharFotoSourceDialog() {
        _uiState.update { it.copy(showFotoSourceDialog = false) }
    }

    internal fun abrirCameraCapture() {
        _uiState.update { it.copy(showCameraCapture = true, showFotoSourceDialog = false) }
    }

    internal fun fecharCameraCapture() {
        _uiState.update { it.copy(showCameraCapture = false, ausenciaParaAdicionarImagem = null) }
    }

    internal fun confirmarFotoCamera() {
        val uri = _uiState.value.cameraUri ?: return
        fecharFotoSourceDialog()

        if (_uiState.value.registrarPontoModal != null) {
            atualizarFotoRegistroModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA)
        } else if (_uiState.value.edicaoModal != null) {
            atualizarFotoEdicaoModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA)
        }
    }

    internal fun selecionarFotoComprovante(uri: Uri) {
        fecharFotoSourceDialog()

        if (_uiState.value.registrarPontoModal != null) {
            atualizarFotoRegistroModal(
                uri,
                br.com.tlmacedo.meuponto.domain.model.FotoOrigem.GALERIA
            )
        } else if (_uiState.value.edicaoModal != null) {
            atualizarFotoEdicaoModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.GALERIA)
        }
    }

    internal suspend fun enfileirarUploadImagem(
        entityType: String,
        entityId: Long,
        relativePath: String
    ) {
        cloudSyncQueueDao.inserir(
            br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity(
                entityType = entityType,
                entityId = entityId,
                operation = CloudSyncQueueWorker.OP_UPLOAD_IMAGEM,
                payload = relativePath
            )
        )
        cloudImageSyncScheduler.enqueueIfAutomaticBackupEnabled()
    }
}
