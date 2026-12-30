package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.paraLogSeguro
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupNuvem
import br.com.tlmacedo.meuponto.util.oauth.OneDriveOAuthHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OneDriveBackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val checkpointManager: DatabaseCheckpointManager,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val preferencesRepository: PreferenciasRepository,
    private val okHttpClient: OkHttpClient,
    private val oAuthHelper: OneDriveOAuthHelper
) : OneDriveBackupRepository {

    companion object {
        private const val GRAPH_URL = "https://graph.microsoft.com/v1.0"
        private val ROOT_FOLDER = textoTecnico("Meu Ponto")
        private const val LEGACY_ROOT_FOLDER = "MeuPonto"
        private const val MAX_BACKUPS = 5
        // Limite para usar upload simples vs upload em sessão (4 MB)
        private const val UPLOAD_SESSION_THRESHOLD = 4 * 1024 * 1024L
        private const val REFRESH_MIN_INTERVAL_MS = 5 * 60_000L
        private const val PROVIDER_ID = "ONEDRIVE"
        private const val ENTITY_FOTO_COMPROVANTE = "FOTO_COMPROVANTE"
    }

    @Volatile
    private var ultimoRefreshEm: Long = 0L

    private suspend fun getAccessToken(): String? {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        return prefs.oneDriveAccessToken
    }

    override suspend fun isUsuarioAutenticado(): Boolean = withContext(Dispatchers.IO) {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        /*
         * O vínculo da nuvem deve sobreviver ao fechamento do app. O accessToken
         * é temporário; o refreshToken é a autorização persistente usada para
         * renovar a sessão antes de backups automáticos ou sync de imagens.
         */
        !prefs.oneDriveAccessToken.isNullOrBlank() || !prefs.oneDriveRefreshToken.isNullOrBlank()
    }

    override suspend fun getContaConectada(): String? = withContext(Dispatchers.IO) {
        preferencesDataStore.preferenciasGlobais.first().contaOneDriveConectada
    }

    override suspend fun testarConexao(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            refreshTokenSeNecessario()
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO_NO_ONEDRIVE.texto()))
            val req = Request.Builder()
                .url("$GRAPH_URL/me/drive")
                .get()
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_teste_conexao_sucesso provider=ONEDRIVE")
                Result.success(Unit)
            } else {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_teste_conexao_falha provider=ONEDRIVE httpStatus=%d",
                    resp.code
                )
                Result.failure(FalhaDominio(TextoBackupNuvem.ONEDRIVE_TESTE_CONEXAO_FALHOU.texto(resp.code)))
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_teste_conexao_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i("evento=backup_nuvem_login_inicio provider=ONEDRIVE")
            try {
                val tokens = oAuthHelper.exchangeCodeForToken(code, codeVerifier)

                // Busca email do usuário
                val req = Request.Builder()
                    .url("$GRAPH_URL/me")
                    .get()
                    .header("Authorization", "Bearer ${tokens.accessToken}")
                    .build()
                val resp = okHttpClient.newCall(req).execute()
                val email = if (resp.isSuccessful) {
                    JSONObject(resp.body!!.string()).optString("userPrincipalName")
                } else null

                preferencesDataStore.salvarOneDrive(
                    accessToken = tokens.accessToken,
                    refreshToken = tokens.refreshToken,
                    conta = email
                )
                // Conta nova/reconectada: o backup anterior pode não existir nela; o próximo automático deve rodar.
                preferencesDataStore.limparReferenciasBackup(TipoBackupDestino.ONE_DRIVE)
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_login_sucesso provider=ONEDRIVE conta=%s",
                    email.paraLogSeguro()
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(e, "evento=backup_nuvem_login_falha provider=ONEDRIVE motivo=%s", e.message)
                Result.failure(e)
            }
        }

    override suspend fun refreshTokenSeNecessario(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            /*
             * Renovar sem necessidade grava um token novo a cada chamada, o que reemite
             * preferenciasGlobais (via SecureTokenStorage.updates) e cancela em cascata
             * qualquer collectLatest em andamento (ex: observarPreferencias do
             * BackupViewModel) — que por sua vez chama listarBackupsNuvem() de novo,
             * renovando de novo, num loop que nunca se estabiliza. Por isso só renova
             * de fato quando o último refresh já passou de um intervalo mínimo.
             */
            val agora = System.currentTimeMillis()
            val prefsAntes = preferencesDataStore.preferenciasGlobais.first()
            val accessTokenAusente = prefsAntes.oneDriveAccessToken.isNullOrBlank()
            if (!accessTokenAusente && agora - ultimoRefreshEm < REFRESH_MIN_INTERVAL_MS) {
                return@withContext Result.success(Unit)
            }

            val refreshToken = prefsAntes.oneDriveRefreshToken
                ?: return@withContext Result.success(Unit)

            val novo = oAuthHelper.refreshAccessToken(refreshToken)
            ultimoRefreshEm = agora

            /*
             * Proteção contra corrida com o botão "Sair":
             * uma operação anterior pode concluir o refresh depois do logout.
             * Se a sessão já foi limpa, ignoramos o token novo para não reconectar
             * o OneDrive automaticamente.
             */
            val prefsDepois = preferencesDataStore.preferenciasGlobais.first()
            if (prefsDepois.oneDriveRefreshToken != refreshToken) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_refresh_ignorado provider=ONEDRIVE motivo=sessao_desconectada"
                )
                return@withContext Result.success(Unit)
            }

            preferencesDataStore.salvarOneDrive(
                accessToken = novo.accessToken,
                refreshToken = novo.refreshToken ?: refreshToken
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_refresh_token_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun uploadBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM).i("evento=backup_nuvem_upload_inicio provider=ONEDRIVE")
        try {
            refreshTokenSeNecessario()
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO_NO_ONEDRIVE.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)
            garantirEstruturaBackup(token, hash)

            checkpointManager.prepareForBackup()
            val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
            if (!dbFile.exists()) return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.BANCO_NAO_ENCONTRADO.texto()))

            val timestamp = System.currentTimeMillis()
            val zipName = "meuponto_db_$timestamp.zip"
            val tempZip = File(context.cacheDir, zipName)
            var tamanhoZipBytes = 0L

            try {
                ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
                    zos.putNextEntry(ZipEntry(MeuPontoDatabase.DATABASE_NAME))
                    FileInputStream(dbFile).use { it.copyTo(zos) }
                    zos.closeEntry()
                }

                val oneDrivePath = "$ROOT_FOLDER/$hash/backups/$zipName"
                val uploadUrl = "$GRAPH_URL/me/drive/root:/$oneDrivePath:/content"

                val zipBytes = tempZip.readBytes()
                tamanhoZipBytes = zipBytes.size.toLong()
                if (tempZip.length() > UPLOAD_SESSION_THRESHOLD) {
                    uploadComSessao(token, oneDrivePath, zipBytes)
                } else {
                    val body = zipBytes.toRequestBody("application/zip".toMediaType())
                    val req = Request.Builder()
                        .url(uploadUrl)
                        .put(body)
                        .header("Authorization", "Bearer $token")
                        .build()
                    val resp = okHttpClient.newCall(req).execute()
                    if (!resp.isSuccessful) {
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                            "evento=backup_nuvem_upload_falha provider=ONEDRIVE httpStatus=%d",
                            resp.code
                        )
                        return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.ONEDRIVE_UPLOAD_FALHOU.texto(resp.code)))
                    }
                }
            } finally {
                if (tempZip.exists()) tempZip.delete()
            }

            limparBackupsAntigos(token, hash)
            sincronizarFotos()
            preferencesDataStore.registrarBackupRealizado(isOneDrive = true)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_upload_sucesso provider=ONEDRIVE arquivo=%s tamanhoBytes=%d",
                zipName, tamanhoZipBytes
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_upload_falha provider=ONEDRIVE motivo=%s", e.message)
            Result.failure(e)
        }
    }

    private fun uploadComSessao(token: String, oneDrivePath: String, data: ByteArray) {
        val sessionUrl = "$GRAPH_URL/me/drive/root:/$oneDrivePath:/createUploadSession"
        val sessionBody = JSONObject()
            .put("item", JSONObject().put("@microsoft.graph.conflictBehavior", "replace"))
            .toString().toRequestBody("application/json".toMediaType())

        val sessionReq = Request.Builder()
            .url(sessionUrl)
            .post(sessionBody)
            .header("Authorization", "Bearer $token")
            .build()

        val sessionResp = okHttpClient.newCall(sessionReq).execute()
        val uploadUrlSession = JSONObject(sessionResp.body!!.string()).getString("uploadUrl")

        val chunkSize = 3 * 1024 * 1024 // 3 MB por chunk
        var start = 0
        while (start < data.size) {
            val end = minOf(start + chunkSize, data.size)
            val chunk = data.copyOfRange(start, end)
            val body = chunk.toRequestBody("application/octet-stream".toMediaType())
            val req = Request.Builder()
                .url(uploadUrlSession)
                .put(body)
                .header("Content-Range", "bytes $start-${end - 1}/${data.size}")
                .build()
            okHttpClient.newCall(req).execute()
            start = end
        }
    }

    override suspend fun sincronizarFotos(): Result<Unit> = withContext(Dispatchers.IO) {
        var enviadas = 0
        var falhas = 0
        try {
            refreshTokenSeNecessario()
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)
            garantirEstruturaBackup(token, hash)
            detectarFotosApagadasRemotamente(token, hash)

            val idsSincronizados = database.fotoCloudSyncDao()
                .listarEntityIdsSincronizados(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
                .toSet()
            val fotosNaoSync = database.fotoComprovanteDao().buscarTodasPorEmprego(empregoId)
                .filterNot { it.id in idsSincronizados }
            if (fotosNaoSync.isEmpty()) return@withContext Result.success(Unit)

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_inicio provider=ONEDRIVE pendentes=%d",
                fotosNaoSync.size
            )

            fotosNaoSync.forEach { foto ->
                try {
                    val fotoFile = File(context.filesDir, "comprovantes/${foto.fotoPath}")
                    if (!fotoFile.exists()) {
                        falhas++
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                            "evento=backup_nuvem_sync_foto_falha provider=ONEDRIVE motivo=arquivo_local_ausente caminho=%s",
                            fotoFile.path
                        )
                        return@forEach
                    }

                    val data = foto.data
                    val ano = data.year.toString()
                    val mes = data.monthValue.toString().padStart(2, '0')
                    garantirPastaOneDrive(token, "$ROOT_FOLDER/$hash/photos/$ano/$mes")
                    val oneDrivePath = "$ROOT_FOLDER/$hash/photos/$ano/$mes/${fotoFile.name}"
                    val uploadUrl = "$GRAPH_URL/me/drive/root:/$oneDrivePath:/content"

                    val body = fotoFile.readBytes().toRequestBody("image/jpeg".toMediaType())
                    val req = Request.Builder()
                        .url(uploadUrl)
                        .put(body)
                        .header("Authorization", "Bearer $token")
                        .build()

                    val resp = okHttpClient.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val fileId = JSONObject(resp.body!!.string()).optString("id", "")
                        database.fotoCloudSyncDao().marcarSincronizado(
                            FotoCloudSyncEntity(
                                entityType = ENTITY_FOTO_COMPROVANTE,
                                entityId = foto.id,
                                provider = PROVIDER_ID,
                                cloudFileId = fileId
                            )
                        )
                        database.fotoComprovanteDao().marcarComoSincronizado(
                            id = foto.id,
                            sincronizadoEm = java.time.Instant.now(),
                            cloudFileId = fileId,
                            atualizadoEm = java.time.Instant.now()
                        )
                        enviadas++
                    } else {
                        falhas++
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                            "evento=backup_nuvem_sync_foto_falha provider=ONEDRIVE httpStatus=%d",
                            resp.code
                        )
                    }
                } catch (e: Exception) {
                    falhas++
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .e(
                            e,
                            "evento=backup_nuvem_sync_foto_falha provider=ONEDRIVE motivo=%s",
                            e.message
                        )
                }
            }
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_concluido provider=ONEDRIVE enviadas=%d falhas=%d",
                enviadas, falhas
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_sync_fotos_erro_critico provider=ONEDRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun uploadImagem(relativePath: String, ano: Int?, mes: Int?): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                refreshTokenSeNecessario()
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))
                val localFile = File(context.filesDir, "comprovantes/$relativePath")
                if (!localFile.exists()) {
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.IMAGEM_NAO_ENCONTRADA.texto(relativePath)))
                }

                val empregoId = preferencesRepository.obterEmpregoAtivoId()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
                val emprego = database.empregoDao().buscarPorId(empregoId)
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
                val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

                val oneDrivePath = if (ano != null && mes != null) {
                    val mesFmt = mes.toString().padStart(2, '0')
                    "$ROOT_FOLDER/$hash/photos/$ano/$mesFmt/${localFile.name}"
                } else {
                    "$ROOT_FOLDER/$hash/photos/${localFile.name}"
                }
                garantirPastaOneDrive(token, oneDrivePath.substringBeforeLast('/', ROOT_FOLDER))
                val uploadUrl = "$GRAPH_URL/me/drive/root:/$oneDrivePath:/content"
                val bytes = localFile.readBytes()
                if (localFile.length() > UPLOAD_SESSION_THRESHOLD) {
                    uploadComSessao(token, oneDrivePath, bytes)
                    Result.success(oneDrivePath)
                } else {
                    val req = Request.Builder()
                        .url(uploadUrl)
                        .put(bytes.toRequestBody("image/jpeg".toMediaType()))
                        .header("Authorization", "Bearer $token")
                        .build()
                    val resp = okHttpClient.newCall(req).execute()
                    val responseBody = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.ONEDRIVE_UPLOAD_IMAGEM_FALHOU.texto(resp.code)))
                    }
                    Result.success(JSONObject(responseBody).optString("id", oneDrivePath))
                }
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                    e,
                    "evento=backup_nuvem_upload_imagem_falha provider=ONEDRIVE caminho=%s motivo=%s",
                    relativePath,
                    e.message
                )
                Result.failure(e)
            }
        }

    override suspend fun listarBackupsNuvem(): Result<List<CloudFile>> = withContext(Dispatchers.IO) {
        try {
            refreshTokenSeNecessario()
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val files = listarBackupsOneDrive(token, "$ROOT_FOLDER/$hash/backups") +
                    listarBackupsOneDrive(token, "$LEGACY_ROOT_FOLDER/$hash/backups")
            Result.success(files.distinctBy { it.id }.sortedByDescending { it.modifiedTime })
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_listar_falha provider=ONEDRIVE motivo=%s", e.message)
            Result.failure(e)
        }
    }

    override suspend fun downloadERestaurarBackup(fileId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_download_inicio provider=ONEDRIVE")
            try {
                refreshTokenSeNecessario()
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val targetId = fileId ?: run {
                    listarBackupsNuvem().getOrNull()?.firstOrNull()?.id
                } ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto()))

                val downloadUrl = "$GRAPH_URL/me/drive/items/$targetId/content"
                val req = Request.Builder()
                    .url(downloadUrl)
                    .get()
                    .header("Authorization", "Bearer $token")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.ONEDRIVE_DOWNLOAD_FALHOU.texto(resp.code)))
                }

                val tempZip = File(context.cacheDir, "onedrive_restore.zip")
                try {
                    FileOutputStream(tempZip).use { out -> resp.body!!.byteStream().copyTo(out) }
                    restaurarBancoDoZip(
                        context = context,
                        zip = tempZip,
                        dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME),
                        checkpoint = {
                            checkpointManager.checkpointWithStats(
                                DatabaseCheckpointManager.CheckpointMode.TRUNCATE
                            )
                        },
                        fecharBanco = { database.close() }
                    )
                } finally {
                    tempZip.delete()
                }
                restaurarFotos(token)
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_download_sucesso provider=ONEDRIVE")
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_download_falha provider=ONEDRIVE motivo=%s",
                        e.message
                    )
                Result.failure(falhaDeRestauracaoNuvem(context, e))
            }
        }

    private suspend fun restaurarFotos(token: String) {
        try {
            val empregoId = preferencesRepository.obterEmpregoAtivoId() ?: return
            // O Room está fechado depois da troca do banco: lê direto do arquivo restaurado.
            val restaurado = lerFotosDoBancoRestaurado(
                context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME), empregoId
            ) ?: return
            val hash = restaurado.nomeEmprego.hashCode().toString(16).take(10)

            val todasFotos = restaurado.fotos
            todasFotos.forEach { foto ->
                try {
                    // O caminho vem do banco restaurado: recusa o que sairia da pasta de comprovantes.
                    val localFile = destinoSeguroDaFoto(
                        File(context.filesDir, "comprovantes"), foto.fotoPath
                    ) ?: return@forEach
                    if (localFile.exists()) return@forEach

                    val data = foto.data
                    val ano = data.year.toString()
                    val mes = data.monthValue.toString().padStart(2, '0')
                    val oneDrivePath = "$ROOT_FOLDER/$hash/photos/$ano/$mes/${localFile.name}"
                    val downloadUrl = "$GRAPH_URL/me/drive/root:/$oneDrivePath:/content"

                    val req = Request.Builder()
                        .url(downloadUrl)
                        .get()
                        .header("Authorization", "Bearer $token")
                        .build()

                    val resp = okHttpClient.newCall(req).execute()
                    if (resp.isSuccessful) {
                        gravarFotoBaixada(localFile, resp.body!!.byteStream())
                    }
                } catch (e: CancellationException) {
                    // Cancelamento não é falha: sobe para a restauração não ser dada como concluída.
                    throw e
                } catch (e: Exception) {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                        e,
                        "evento=backup_nuvem_restaurar_foto_falha provider=ONEDRIVE caminho=%s motivo=%s",
                        foto.fotoPath,
                        e.message
                    )
                }
            }
        } catch (e: CancellationException) {
            // Cancelamento não é falha: sobe para a restauração não ser dada como concluída.
            throw e
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_restaurar_fotos_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
        }
    }

    override suspend fun excluirBackupNuvem(fileId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                refreshTokenSeNecessario()
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val req = Request.Builder()
                    .url("$GRAPH_URL/me/drive/items/$fileId")
                    .delete()
                    .header("Authorization", "Bearer $token")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (resp.isSuccessful || resp.code == 404) {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .i(
                            "evento=backup_nuvem_excluir_sucesso provider=ONEDRIVE fileId=%s",
                            fileId
                        )
                    Result.success(Unit)
                } else {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                        "evento=backup_nuvem_excluir_falha provider=ONEDRIVE httpStatus=%d",
                        resp.code
                    )
                    Result.failure(FalhaDominio(TextoBackupNuvem.ONEDRIVE_EXCLUSAO_FALHOU.texto(resp.code)))
                }
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_excluir_falha provider=ONEDRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun excluirTodosBackupsNuvem(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val backups = listarBackupsNuvem().getOrNull() ?: emptyList()
            backups.forEach { excluirBackupNuvem(it.id) }
            preferencesDataStore.salvarOneDrive(ultimoBackup = 0L)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_excluir_todos_sucesso provider=ONEDRIVE quantidade=%d",
                backups.size
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_excluir_todos_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun desconectarConta(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            preferencesDataStore.salvarOneDrive(
                accessToken = "",
                refreshToken = "",
                conta = "",
                backupAtivo = false,
                ultimoBackup = 0L
            )
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_desconectar_sucesso provider=ONEDRIVE")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_desconectar_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    private suspend fun limparBackupsAntigos(token: String, hash: String) {
        try {
            val backups = listarBackupsNuvem().getOrNull() ?: return
            if (backups.size > MAX_BACKUPS) {
                val antigos = backups.drop(MAX_BACKUPS)
                antigos.forEach { excluirBackupNuvem(it.id) }
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_limpeza_antigos provider=ONEDRIVE removidos=%d",
                    antigos.size
                )
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .w(
                    e,
                    "evento=backup_nuvem_limpeza_antigos_falha provider=ONEDRIVE motivo=%s",
                    e.message
                )
        }
    }

    /**
     * Verifica, pasta de mês por pasta de mês, se as fotos que o app acha que já estão
     * sincronizadas ainda existem de fato no OneDrive. Cobre tanto apagar a pasta
     * inteira quanto apagar só algumas subpastas de mês — remove apenas o marcador das
     * fotos cujo arquivo remoto sumiu, então só essas voltam a ser enviadas.
     */
    private suspend fun detectarFotosApagadasRemotamente(token: String, hash: String) {
        try {
            val idsSincronizados = database.fotoCloudSyncDao()
                .listarEntityIdsSincronizados(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
                .toSet()
            if (idsSincronizados.isEmpty()) return

            val empregoId = preferencesRepository.obterEmpregoAtivoId() ?: return
            val fotosSincronizadas = database.fotoComprovanteDao().buscarTodasPorEmprego(empregoId)
                .filter { it.id in idsSincronizados }
            if (fotosSincronizadas.isEmpty()) return

            fotosSincronizadas.groupBy { it.data.year to it.data.monthValue }
                .forEach { (anoMes, fotos) ->
                    val (ano, mes) = anoMes
                    val mesFmt = mes.toString().padStart(2, '0')
                    val nomesRemotos =
                        listarNomesArquivos(token, "$ROOT_FOLDER/$hash/photos/$ano/$mesFmt")
                    fotos.forEach { foto ->
                        val nomeEsperado = File(foto.fotoPath).name
                        if (nomeEsperado !in nomesRemotos) {
                            database.fotoCloudSyncDao()
                                .removerMarcador(ENTITY_FOTO_COMPROVANTE, foto.id, PROVIDER_ID)
                            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                                "evento=backup_nuvem_foto_removida_remotamente provider=ONEDRIVE caminho=%s",
                                foto.fotoPath
                            )
                        }
                    }
                }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                e,
                "evento=backup_nuvem_detectar_fotos_apagadas_falha provider=ONEDRIVE motivo=%s",
                e.message
            )
        }
    }

    private fun listarNomesArquivos(token: String, path: String): Set<String> {
        val listUrl = "$GRAPH_URL/me/drive/root:/$path:/children"
        val req = Request.Builder()
            .url(listUrl)
            .get()
            .header("Authorization", "Bearer $token")
            .build()
        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) {
            resp.close()
            return emptySet()
        }
        val json = JSONObject(resp.body!!.string())
        val items = json.getJSONArray("value")
        val nomes = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            nomes.add(items.getJSONObject(i).optString("name"))
        }
        return nomes
    }

    private fun garantirEstruturaBackup(token: String, hash: String) {
        garantirPastaOneDrive(token, ROOT_FOLDER)
        garantirPastaOneDrive(token, "$ROOT_FOLDER/$hash")
        garantirPastaOneDrive(token, "$ROOT_FOLDER/$hash/backups")
        garantirPastaOneDrive(token, "$ROOT_FOLDER/$hash/photos")
    }

    private fun garantirPastaOneDrive(token: String, path: String) {
        val partes = path.split('/').filter { it.isNotBlank() }
        var parentPath = ""
        partes.forEach { nome ->
            val url = if (parentPath.isBlank()) {
                "$GRAPH_URL/me/drive/root/children"
            } else {
                "$GRAPH_URL/me/drive/root:/$parentPath:/children"
            }
            val body = JSONObject()
                .put("name", nome)
                .put("folder", JSONObject())
                .put("@microsoft.graph.conflictBehavior", "fail")
                .toString()
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url(url)
                .post(body)
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (!resp.isSuccessful && resp.code != 409) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_criar_pasta_falha provider=ONEDRIVE path=%s httpStatus=%d",
                    if (parentPath.isBlank()) nome else "$parentPath/$nome", resp.code
                )
            }
            resp.close()
            parentPath = if (parentPath.isBlank()) nome else "$parentPath/$nome"
        }
    }

    private fun listarBackupsOneDrive(token: String, path: String): List<CloudFile> {
        val listUrl = "$GRAPH_URL/me/drive/root:/$path:/children"
        val req = Request.Builder()
            .url(listUrl)
            .get()
            .header("Authorization", "Bearer $token")
            .build()

        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) {
            if (resp.code == 404) return emptyList()
            throw FalhaDominio(TextoBackupNuvem.ONEDRIVE_LISTAGEM_FALHOU.texto(resp.code))
        }

        val json = JSONObject(resp.body!!.string())
        val items = json.getJSONArray("value")
        val files = mutableListOf<CloudFile>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val name = item.optString("name")
            if (!name.contains("meuponto_db")) continue
            val modifiedStr = item.optString("lastModifiedDateTime")
            files.add(
                CloudFile(
                    id = item.optString("id"),
                    name = name,
                    size = item.optLong("size", 0L),
                    modifiedTime = parseIsoDate(modifiedStr),
                    mimeType = "application/zip"
                )
            )
        }
        return files
    }

    private fun parseIsoDate(dateStr: String): Long {
        return try {
            java.time.Instant.parse(dateStr).toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}
