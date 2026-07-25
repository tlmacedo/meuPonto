// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/CloudBackupRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.CloudBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.paraLogSeguro
import br.com.tlmacedo.meuponto.util.google.googleDriveAuthorizationRequest
import br.com.tlmacedo.meuponto.util.google.googleDriveScopes
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.api.client.auth.oauth2.BearerToken
import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.http.FileContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File as JavaFile

/**
 * Implementação do repositório de backup na nuvem usando Google Drive REST API.
 *
 * @author Thiago
 * @since 12.0.0
 * @updated 14.2.0 - Melhorada integridade de restauração e adicionada sincronização de status.
 */
@Singleton
class GoogleDriveBackupRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val checkpointManager: DatabaseCheckpointManager,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val preferencesRepository: PreferenciasRepository
) : CloudBackupRepository {

    override suspend fun obterEmailContaAutenticada(accessToken: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val credential = Credential(BearerToken.authorizationHeaderAccessMethod())
                    .setAccessToken(accessToken)
                Drive.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
                    .setApplicationName("MeuPonto")
                    .build()
                    .about().get().setFields("user(emailAddress)").execute()
                    ?.user?.emailAddress
            }.onFailure {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .w(it, "evento=backup_nuvem_email_falha provider=GOOGLE_DRIVE")
            }.getOrNull()
        }

    private suspend fun driveService(): Drive? {
        val token = obterAccessTokenSilencioso() ?: return null
        val credential = Credential(BearerToken.authorizationHeaderAccessMethod())
            .setAccessToken(token)

        return Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("MeuPonto").build()
    }

    private suspend fun obterAccessTokenSilencioso(): String? {
        val contaGoogle = preferencesDataStore.preferenciasGlobais.first().contaGoogleConectada
        val result = Identity.getAuthorizationClient(context)
            .authorize(googleDriveAuthorizationRequest(contaGoogle))
            .await()

        if (result.hasResolution()) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                "evento=backup_nuvem_token_falha provider=GOOGLE_DRIVE motivo=requer_autorizacao_interativa conta=%s",
                contaGoogle.paraLogSeguro()
            )
            return null
        }

        return result.accessToken
    }

    override suspend fun isUsuarioAutenticado(): Boolean = withContext(Dispatchers.IO) {
        runCatching { obterAccessTokenSilencioso() != null }.getOrDefault(false)
    }

    override suspend fun getContaConectada(): String? = withContext(Dispatchers.IO) {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        prefs.contaGoogleConectada?.takeIf { it.isNotBlank() }
    }

    override suspend fun testarConexao(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val service = driveService()
                ?: return@withContext Result.failure(Exception("Usuário não autenticado"))
            service.files().list().setPageSize(1).execute()
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_teste_conexao_sucesso provider=GOOGLE_DRIVE")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_teste_conexao_falha provider=GOOGLE_DRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun sincronizarStatusUltimoBackup(): Result<Long> =
        withContext(Dispatchers.IO) {
            try {
                val backups = listarBackupsNuvem().getOrNull() ?: emptyList()
                // Filtra apenas arquivos de banco de dados válidos
                val ultimoBackup = backups.filter { it.name.contains("meuponto_db") }
                    .maxByOrNull { it.modifiedTime }

                val ultimoTimestamp = ultimoBackup?.modifiedTime ?: 0L

                if (ultimoTimestamp > 0) {
                    val prefs = preferencesDataStore.preferenciasGlobais.first()
                    // Garante que o DataStore reflita a realidade da nuvem
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                        backupNuvemAtivo = prefs.backupNuvemAtivo,
                        ultimoBackupNuvem = ultimoTimestamp
                    )
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_status_sincronizado provider=GOOGLE_DRIVE ultimoTimestamp=%d",
                        ultimoTimestamp
                    )
                }
                Result.success(ultimoTimestamp)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_status_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun uploadBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM)
            .i("evento=backup_nuvem_upload_inicio provider=GOOGLE_DRIVE")
        try {
            val service = driveService()
                ?: return@withContext Result.failure(Exception("Usuário não autenticado"))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(Exception("Nenhum emprego ativo encontrado"))

            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(Exception("Emprego não encontrado no banco"))

            val hashEmprego = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val folderMeuPontoId = getOrCreateFolder(service, "Meu Ponto", "root")
            val folderEmpregoId = getOrCreateFolder(service, hashEmprego, folderMeuPontoId)
            val folderBackupsId = getOrCreateFolder(service, "backups", folderEmpregoId)

            checkpointManager.prepareForBackup()
            val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
            if (!dbFile.exists()) {
                return@withContext Result.failure(Exception("Arquivo de banco não encontrado"))
            }

            val timestamp = System.currentTimeMillis()
            val zipFileName = "meuponto_db_$timestamp.zip"
            val tempZipFile = JavaFile(context.cacheDir, zipFileName)
            var tamanhoZipBytes = 0L

            try {
                ZipOutputStream(FileOutputStream(tempZipFile)).use { zos ->
                    val dbEntry = ZipEntry(MeuPontoDatabase.DATABASE_NAME)
                    zos.putNextEntry(dbEntry)
                    FileInputStream(dbFile).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
                tamanhoZipBytes = tempZipFile.length()

                val dbMetadata = File().apply {
                    name = zipFileName
                    parents = listOf(folderBackupsId)
                }
                val mediaContent = FileContent("application/zip", tempZipFile)
                service.files().create(dbMetadata, mediaContent)
                    .setFields("id, name, size, modifiedTime")
                    .execute()
            } finally {
                if (tempZipFile.exists()) tempZipFile.delete()
            }

            limparBackupsAntigosNuvem(service, folderBackupsId)
            sincronizarFotos()
            preferencesDataStore.registrarBackupRealizado(isNuvem = true)

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_upload_sucesso provider=GOOGLE_DRIVE arquivo=%s tamanhoBytes=%d",
                zipFileName, tamanhoZipBytes
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_upload_falha provider=GOOGLE_DRIVE motivo=%s", e.message)
            Result.failure(e)
        }
    }

    override suspend fun downloadERestaurarBackup(fileId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_download_inicio provider=GOOGLE_DRIVE")
            try {
                val service = driveService()
                    ?: return@withContext Result.failure(Exception("Usuário não autenticado"))

                val targetFileId = fileId ?: run {
                    val query = "name contains 'meuponto_db' and trashed = false"
                    val files = service.files().list().setQ(query).setOrderBy("modifiedTime desc")
                        .setPageSize(1).execute()
                    files.files?.firstOrNull()?.id
                }
                ?: return@withContext Result.failure(Exception("Nenhum backup encontrado na nuvem"))

                val targetFile =
                    service.files().get(targetFileId).setFields("name, mimeType").execute()
                val isZip =
                    targetFile.name.endsWith(".zip") || targetFile.mimeType == "application/zip"

                val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
                val backupDeSeguranca = JavaFile(dbFile.path + ".pre_restore")

                try {
                    dbFile.copyTo(backupDeSeguranca, overwrite = true)
                } catch (e: Exception) {
                    Timber.w("Não foi possível criar backup de segurança antes da restauração")
                }

                try {
                    if (isZip) {
                        val tempZipFile = JavaFile(context.cacheDir, "temp_restore.zip")
                        FileOutputStream(tempZipFile).use { output ->
                            service.files().get(targetFileId).executeMediaAndDownloadTo(output)
                        }

                        database.close()

                        ZipInputStream(FileInputStream(tempZipFile)).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                if (entry.name == MeuPontoDatabase.DATABASE_NAME) {
                                    JavaFile(dbFile.path + "-wal").delete()
                                    JavaFile(dbFile.path + "-shm").delete()
                                    FileOutputStream(dbFile).use { output -> zis.copyTo(output) }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                        tempZipFile.delete()
                    } else {
                        val tempFile = JavaFile(context.cacheDir, "temp_backup.db")
                        FileOutputStream(tempFile).use { output ->
                            service.files().get(targetFileId).executeMediaAndDownloadTo(output)
                        }
                        database.close()
                        JavaFile(dbFile.path + "-wal").delete()
                        JavaFile(dbFile.path + "-shm").delete()
                        tempFile.copyTo(dbFile, overwrite = true)
                        tempFile.delete()
                    }

                    if (backupDeSeguranca.exists()) backupDeSeguranca.delete()

                    // Sincroniza o status do backup após a restauração bem-sucedida
                    sincronizarStatusUltimoBackup()

                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .i(
                            "evento=backup_nuvem_download_sucesso provider=GOOGLE_DRIVE arquivo=%s",
                            targetFile.name
                        )
                    Result.success(Unit)
                } catch (e: Exception) {
                    if (backupDeSeguranca.exists()) {
                        backupDeSeguranca.copyTo(dbFile, overwrite = true)
                        backupDeSeguranca.delete()
                    }
                    throw e
                }
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_download_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun sincronizarFotos(): Result<Unit> = withContext(Dispatchers.IO) {
        var enviadas = 0
        var falhas = 0
        try {
            val service = driveService()
                ?: return@withContext Result.failure(Exception("Usuário não autenticado"))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(Exception("Nenhum emprego ativo encontrado"))

            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(Exception("Emprego não encontrado"))

            val hashEmprego = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val folderMeuPontoId = getOrCreateFolder(service, "Meu Ponto", "root")
            val folderEmpregoId = getOrCreateFolder(service, hashEmprego, folderMeuPontoId)
            val folderPhotosId = getOrCreateFolder(service, "photos", folderEmpregoId)

            val fotosNaoSincronizadas =
                database.fotoComprovanteDao().buscarNaoSincronizadasPorEmprego(empregoId)
            if (fotosNaoSincronizadas.isEmpty()) return@withContext Result.success(Unit)

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_inicio provider=GOOGLE_DRIVE pendentes=%d",
                fotosNaoSincronizadas.size
            )

            val fotosAgrupadas = fotosNaoSincronizadas.groupBy {
                val data = it.data
                "${data.year}/${data.monthValue.toString().padStart(2, '0')}"
            }

            fotosAgrupadas.forEach { (diretorio, fotos) ->
                val (ano, mes) = diretorio.split("/")
                val folderAnoId = getOrCreateFolder(service, ano, folderPhotosId)
                val folderMesId = getOrCreateFolder(service, mes, folderAnoId)

                fotos.forEach { fotoEntity ->
                    try {
                        val fotoFile =
                            JavaFile(context.filesDir, "comprovantes/${fotoEntity.fotoPath}")
                        if (!fotoFile.exists()) {
                            falhas++
                            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                                "evento=backup_nuvem_sync_foto_falha provider=GOOGLE_DRIVE motivo=arquivo_local_ausente caminho=%s",
                                fotoFile.path
                            )
                            return@forEach
                        }

                        if (!fileQueryExists(service, fotoFile.name, folderMesId)) {
                            val fileMetadata = File().apply {
                                name = fotoFile.name
                                parents = listOf(folderMesId)
                            }
                            val mediaContent = FileContent("image/jpeg", fotoFile)
                            val uploadedFile =
                                service.files().create(fileMetadata, mediaContent).setFields("id")
                                    .execute()

                            database.fotoComprovanteDao().marcarComoSincronizado(
                                id = fotoEntity.id,
                                sincronizadoEm = java.time.Instant.now(),
                                cloudFileId = uploadedFile.id,
                                atualizadoEm = java.time.Instant.now()
                            )
                            enviadas++
                        } else {
                            val cloudId = service.files().list()
                                .setQ("name = '${fotoFile.name}' and '$folderMesId' in parents")
                                .setFields("files(id)")
                                .execute().files?.firstOrNull()?.id ?: ""

                            database.fotoComprovanteDao().marcarComoSincronizado(
                                id = fotoEntity.id,
                                sincronizadoEm = java.time.Instant.now(),
                                cloudFileId = cloudId,
                                atualizadoEm = java.time.Instant.now()
                            )
                            enviadas++
                        }
                    } catch (e: Exception) {
                        falhas++
                        Timber.tag(LOG_TAG_BACKUP_NUVEM)
                            .e(
                                e,
                                "evento=backup_nuvem_sync_foto_falha provider=GOOGLE_DRIVE motivo=%s",
                                e.message
                            )
                    }
                }
            }
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_concluido provider=GOOGLE_DRIVE enviadas=%d falhas=%d",
                enviadas, falhas
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_sync_fotos_erro_critico provider=GOOGLE_DRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun uploadImagem(relativePath: String, ano: Int?, mes: Int?): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val service = driveService()
                    ?: return@withContext Result.failure(Exception("Usuário não autenticado"))
                val localFile = JavaFile(context.filesDir, "comprovantes/$relativePath")
                if (!localFile.exists()) {
                    return@withContext Result.failure(Exception("Imagem não encontrada: $relativePath"))
                }

                val folderImagensId = getOrCreateFolder(
                    service,
                    "imagens",
                    getOrCreateFolder(service, "Meu Ponto", "root")
                )
                val parentId = getOrCreateFolderPath(
                    service,
                    relativePath.substringBeforeLast('/', ""),
                    folderImagensId
                )
                val existingId = findFileId(service, localFile.name, parentId)
                val mediaContent = FileContent("image/jpeg", localFile)

                val uploaded = if (existingId != null) {
                    service.files().update(existingId, null, mediaContent)
                        .setFields("id")
                        .execute()
                } else {
                    val fileMetadata = File().apply {
                        name = localFile.name
                        parents = listOf(parentId)
                    }
                    service.files().create(fileMetadata, mediaContent)
                        .setFields("id")
                        .execute()
                }
                Result.success(uploaded.id)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                    e,
                    "evento=backup_nuvem_upload_imagem_falha provider=GOOGLE_DRIVE caminho=%s motivo=%s",
                    relativePath,
                    e.message
                )
                Result.failure(e)
            }
        }

    override suspend fun listarBackupsNuvem(): Result<List<CloudFile>> =
        withContext(Dispatchers.IO) {
            try {
                val service = driveService()
                    ?: return@withContext Result.failure(Exception("Usuário não autenticado"))

                val empregoId = preferencesRepository.obterEmpregoAtivoId()
                    ?: return@withContext Result.failure(Exception("Nenhum emprego ativo encontrado"))
                val emprego = database.empregoDao().buscarPorId(empregoId)
                    ?: return@withContext Result.failure(Exception("Emprego não encontrado"))
                val hashEmprego = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

                val folderMeuPontoId = getOrCreateFolder(service, "Meu Ponto", "root")
                val folderEmpregoId = getOrCreateFolder(service, hashEmprego, folderMeuPontoId)
                val folderBackupsId = getOrCreateFolder(service, "backups", folderEmpregoId)

                val query =
                    "'$folderBackupsId' in parents and (name contains 'meuponto_db') and trashed = false"
                val result = service.files().list().setQ(query)
                    .setFields("files(id, name, size, modifiedTime, mimeType)")
                    .setOrderBy("modifiedTime desc").execute()

                val cloudFiles = result.files?.map { file ->
                    CloudFile(
                        id = file.id,
                        name = file.name,
                        size = file.size.toLong() ?: 0L,
                        modifiedTime = file.modifiedTime?.value ?: 0L,
                        mimeType = file.mimeType
                    )
                } ?: emptyList()

                Result.success(cloudFiles)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_listar_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun excluirBackupNuvem(fileId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val service = driveService()
                    ?: return@withContext Result.failure(Exception("Usuário não autenticado"))
                service.files().delete(fileId).execute()
                verificarELimparDataStoreNuvemSeVazio()
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i(
                        "evento=backup_nuvem_excluir_sucesso provider=GOOGLE_DRIVE fileId=%s",
                        fileId
                    )
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_excluir_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun excluirTodosBackupsNuvem(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val service = driveService()
                ?: return@withContext Result.failure(Exception("Usuário não autenticado"))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(Exception("Nenhum emprego ativo encontrado"))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(Exception("Emprego não encontrado"))
            val hashEmprego = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val folderMeuPontoId = getOrCreateFolder(service, "Meu Ponto", "root")
            val folderEmpregoId = getOrCreateFolder(service, hashEmprego, folderMeuPontoId)
            val folderBackupsId = getOrCreateFolder(service, "backups", folderEmpregoId)

            val query =
                "'$folderBackupsId' in parents and (name contains 'meuponto_db') and trashed = false"
            val result = service.files().list().setQ(query).setFields("files(id)").execute()

            val quantidadeExcluida = result.files?.size ?: 0
            result.files?.forEach { file -> service.files().delete(file.id).execute() }

            val prefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                backupNuvemAtivo = prefs.backupNuvemAtivo,
                ultimoBackupNuvem = 0L
            )

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_excluir_todos_sucesso provider=GOOGLE_DRIVE quantidade=%d",
                quantidadeExcluida
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_excluir_todos_falha provider=GOOGLE_DRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    private suspend fun verificarELimparDataStoreNuvemSeVazio() {
        val backups = listarBackupsNuvem().getOrNull()
        if (backups.isNullOrEmpty()) {
            val prefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                backupNuvemAtivo = prefs.backupNuvemAtivo,
                ultimoBackupNuvem = 0L
            )
        }
    }

    override suspend fun desconectarConta(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val prefs = preferencesDataStore.preferenciasGlobais.first()
            runCatching {
                Identity.getAuthorizationClient(context)
                    .revokeAccess(
                        RevokeAccessRequest.builder()
                            .setScopes(googleDriveScopes())
                            .build()
                    )
                    .await()
            }.onFailure {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .w(it, "evento=backup_nuvem_revogar_falha provider=GOOGLE_DRIVE")
            }

            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                backupNuvemAtivo = false,
                ultimoBackupNuvem = 0L,
                contaGoogle = ""
            )

            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_desconectar_sucesso provider=GOOGLE_DRIVE")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_desconectar_falha provider=GOOGLE_DRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    private fun limparBackupsAntigosNuvem(service: Drive, folderBackupsId: String) {
        try {
            val query =
                "'$folderBackupsId' in parents and name contains 'meuponto_db' and trashed = false"
            val result = service.files().list().setQ(query).setOrderBy("modifiedTime desc")
                .setFields("files(id, name)").execute()
            val files = result.files ?: return
            if (files.size > 5) {
                files.drop(5).forEach { file -> service.files().delete(file.id).execute() }
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_limpeza_antigos provider=GOOGLE_DRIVE removidos=%d",
                    files.size - 5
                )
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .w(
                    e,
                    "evento=backup_nuvem_limpeza_antigos_falha provider=GOOGLE_DRIVE motivo=%s",
                    e.message
                )
        }
    }

    private fun getOrCreateFolder(service: Drive, folderName: String, parentId: String): String {
        val query =
            "name = '$folderName' and mimeType = 'application/vnd.google-apps.folder' and '$parentId' in parents and trashed = false"
        val result = service.files().list().setQ(query).execute()

        return result.files?.firstOrNull()?.id
            ?: run {
                val fileMetadata = File().apply {
                    name = folderName
                    mimeType = "application/vnd.google-apps.folder"
                    parents = listOf(parentId)
                }
                service.files().create(fileMetadata).setFields("id").execute().id
            }
    }

    private fun getOrCreateFolderPath(
        service: Drive,
        relativeFolderPath: String,
        rootParentId: String
    ): String {
        if (relativeFolderPath.isBlank()) return rootParentId
        return relativeFolderPath.split('/')
            .filter { it.isNotBlank() }
            .fold(rootParentId) { parentId, folderName ->
                getOrCreateFolder(service, folderName, parentId)
            }
    }

    private fun findFileId(service: Drive, fileName: String, parentId: String): String? {
        val query = "name = '$fileName' and '$parentId' in parents and trashed = false"
        return service.files().list()
            .setQ(query)
            .setFields("files(id)")
            .execute()
            .files
            ?.firstOrNull()
            ?.id
    }

    private fun fileQueryExists(service: Drive, fileName: String, parentId: String): Boolean {
        val query = "name = '$fileName' and '$parentId' in parents and trashed = false"
        val result = service.files().list().setQ(query).setFields("files(id)").execute()
        return !result.files.isNullOrEmpty()
    }
}
