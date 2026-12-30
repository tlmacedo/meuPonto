// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/GoogleDriveBackupRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.paraLogSeguro
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupNuvem
import br.com.tlmacedo.meuponto.util.oauth.GoogleDriveInvalidGrantException
import br.com.tlmacedo.meuponto.util.oauth.GoogleDriveOAuthHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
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
class GoogleDriveBackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val checkpointManager: DatabaseCheckpointManager,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val preferencesRepository: PreferenciasRepository,
    private val okHttpClient: OkHttpClient,
    private val oAuthHelper: GoogleDriveOAuthHelper
) : GoogleDriveBackupRepository {

    companion object {
        private const val API_URL = "https://www.googleapis.com/drive/v3"
        private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private val ROOT_FOLDER_NAME = textoTecnico("Meu Ponto")
        private const val MAX_BACKUPS = 5
        private const val PROVIDER_ID = "GOOGLE_DRIVE"
        private const val ENTITY_FOTO_COMPROVANTE = "FOTO_COMPROVANTE"
        private const val REFRESH_MIN_INTERVAL_MS = 5 * 60_000L
    }

    @Volatile
    private var ultimoRefreshEm: Long = 0L

    private suspend fun getAccessToken(): String? {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        return prefs.googleDriveAccessToken
    }

    override suspend fun isUsuarioAutenticado(): Boolean = withContext(Dispatchers.IO) {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        /*
         * O vínculo da nuvem deve sobreviver ao fechamento do app. O accessToken
         * é temporário; o refreshToken é a autorização persistente usada para
         * renovar a sessão antes de backups automáticos ou sync de imagens.
         */
        !prefs.googleDriveAccessToken.isNullOrBlank() || !prefs.googleDriveRefreshToken.isNullOrBlank()
    }

    override suspend fun getContaConectada(): String? = withContext(Dispatchers.IO) {
        preferencesDataStore.preferenciasGlobais.first().contaGoogleConectada
    }

    override suspend fun testarConexao(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))
            val req = Request.Builder()
                .url("$API_URL/about?fields=user")
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_teste_conexao_sucesso provider=GOOGLE_DRIVE")
                Result.success(Unit)
            } else {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_teste_conexao_falha provider=GOOGLE_DRIVE httpStatus=%d",
                    resp.code
                )
                Result.failure(FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_TESTE_CONEXAO_FALHOU.texto(resp.code)))
            }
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

    override suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_login_inicio provider=GOOGLE_DRIVE")
            try {
                val tokens = oAuthHelper.exchangeCodeForToken(code, codeVerifier)
                val emailReq = Request.Builder()
                    .url("$API_URL/about?fields=user")
                    .header("Authorization", "Bearer ${tokens.accessToken}")
                    .build()
                val emailResp = okHttpClient.newCall(emailReq).execute()
                val email = if (emailResp.isSuccessful) {
                    val body = emailResp.body?.string().orEmpty()
                    JSONObject(body).optJSONObject("user")?.optString("emailAddress")
                } else null

                preferencesDataStore.salvarGoogleDrive(
                    accessToken = tokens.accessToken,
                    refreshToken = tokens.refreshToken,
                    conta = email
                )
                // Conta nova/reconectada: o backup anterior pode não existir nela; o próximo automático deve rodar.
                preferencesDataStore.limparReferenciasBackup(TipoBackupDestino.GOOGLE_DRIVE)
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_login_sucesso provider=GOOGLE_DRIVE conta=%s",
                    email.paraLogSeguro()
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_login_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                Result.failure(e)
            }
        }

    override suspend fun refreshTokenSeNecessario(): Result<Unit> = withContext(Dispatchers.IO) {
        var refreshTokenUsado: String? = null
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
            val accessTokenAusente = prefsAntes.googleDriveAccessToken.isNullOrBlank()
            if (!accessTokenAusente && agora - ultimoRefreshEm < REFRESH_MIN_INTERVAL_MS) {
                return@withContext Result.success(Unit)
            }

            val refreshToken = prefsAntes.googleDriveRefreshToken
                ?: return@withContext Result.success(Unit)
            refreshTokenUsado = refreshToken

            val novo = oAuthHelper.refreshAccessToken(refreshToken)
            ultimoRefreshEm = agora

            val prefsDepois = preferencesDataStore.preferenciasGlobais.first()
            if (prefsDepois.googleDriveRefreshToken != refreshToken) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_refresh_ignorado provider=GOOGLE_DRIVE motivo=sessao_desconectada"
                )
                return@withContext Result.success(Unit)
            }

            preferencesDataStore.salvarGoogleDrive(
                accessToken = novo.accessToken,
                refreshToken = novo.refreshToken ?: refreshToken
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                e,
                "evento=backup_nuvem_refresh_token_falha provider=GOOGLE_DRIVE motivo=%s",
                e.message
            )
            if (e is GoogleDriveInvalidGrantException) {
                // Refresh token revogado/expirado: não adianta tentar de novo. Limpa as
                // credenciais salvas (mesma chamada usada em desconectarConta()) para que
                // isGoogleAutenticado caia e a UI volte a pedir reconexão, mas só se nenhum
                // login novo tiver ocorrido nesse meio-tempo (evita apagar um token válido
                // por uma corrida — CHM-20260811-99D8F123).
                val prefsAtuais = preferencesDataStore.preferenciasGlobais.first()
                if (prefsAtuais.googleDriveRefreshToken == refreshTokenUsado) {
                    preferencesDataStore.salvarGoogleDrive(
                        accessToken = "",
                        refreshToken = "",
                        conta = "",
                        backupAtivo = false,
                        ultimoBackup = 0L
                    )
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_credenciais_limpas provider=GOOGLE_DRIVE motivo=invalid_grant"
                    )
                }
            }
            Result.failure(e)
        }
    }

    override suspend fun uploadBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM)
            .i("evento=backup_nuvem_upload_inicio provider=GOOGLE_DRIVE")
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO_NO_GOOGLE_DRIVE.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val raizId = resolverOuCriarPasta(token, ROOT_FOLDER_NAME, "root")
            val hashId = resolverOuCriarPasta(token, hash, raizId)
            val backupsId = resolverOuCriarPasta(token, "backups", hashId)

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
                val zipBytes = tempZip.readBytes()
                tamanhoZipBytes = zipBytes.size.toLong()
                criarOuAtualizarArquivo(token, backupsId, zipName, zipBytes, "application/zip")
            } finally {
                if (tempZip.exists()) tempZip.delete()
            }

            limparBackupsAntigos(token, hash)
            sincronizarFotos()
            preferencesDataStore.registrarBackupRealizado(isNuvem = true)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_upload_sucesso provider=GOOGLE_DRIVE arquivo=%s tamanhoBytes=%d",
                zipName,
                tamanhoZipBytes
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_upload_falha provider=GOOGLE_DRIVE motivo=%s", e.message)
            Result.failure(e)
        }
    }

    override suspend fun sincronizarFotos(): Result<Unit> = withContext(Dispatchers.IO) {
        var enviadas = 0
        var falhas = 0
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val raizId = resolverOuCriarPasta(token, ROOT_FOLDER_NAME, "root")
            val hashId = resolverOuCriarPasta(token, hash, raizId)
            detectarPastaRecriada(hashId)
            val photosId = resolverOuCriarPasta(token, "photos", hashId)
            val pastaCache = mutableMapOf<String, String>()
            detectarFotosApagadasRemotamente(token, empregoId, photosId, pastaCache)

            val idsSincronizados = database.fotoCloudSyncDao()
                .listarEntityIdsSincronizados(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
                .toSet()
            val fotosNaoSync = database.fotoComprovanteDao().buscarTodasPorEmprego(empregoId)
                .filterNot { it.id in idsSincronizados }
            if (fotosNaoSync.isEmpty()) return@withContext Result.success(Unit)

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_inicio provider=GOOGLE_DRIVE pendentes=%d",
                fotosNaoSync.size
            )

            fotosNaoSync.forEach { foto ->
                try {
                    val fotoFile = File(context.filesDir, "comprovantes/${foto.fotoPath}")
                    if (!fotoFile.exists()) {
                        falhas++
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                            "evento=backup_nuvem_sync_foto_falha provider=GOOGLE_DRIVE motivo=arquivo_local_ausente caminho=%s",
                            fotoFile.path
                        )
                        return@forEach
                    }

                    val data = foto.data
                    val ano = data.year.toString()
                    val mes = data.monthValue.toString().padStart(2, '0')
                    val anoId =
                        pastaCache.getOrPut(ano) { resolverOuCriarPasta(token, ano, photosId) }
                    val mesId =
                        pastaCache.getOrPut("$ano/$mes") { resolverOuCriarPasta(token, mes, anoId) }

                    val fileId = criarOuAtualizarArquivo(
                        token,
                        mesId,
                        fotoFile.name,
                        fotoFile.readBytes(),
                        "application/octet-stream"
                    )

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
                } catch (e: Exception) {
                    falhas++
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                        e,
                        "evento=backup_nuvem_sync_foto_falha provider=GOOGLE_DRIVE motivo=%s",
                        e.message
                    )
                }
            }
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_concluido provider=GOOGLE_DRIVE enviadas=%d falhas=%d",
                enviadas, falhas
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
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
                refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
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

                val raizId = resolverOuCriarPasta(token, ROOT_FOLDER_NAME, "root")
                val hashId = resolverOuCriarPasta(token, hash, raizId)
                val photosId = resolverOuCriarPasta(token, "photos", hashId)
                val pastaDestinoId = if (ano != null && mes != null) {
                    val mesFmt = mes.toString().padStart(2, '0')
                    val anoId = resolverOuCriarPasta(token, ano.toString(), photosId)
                    resolverOuCriarPasta(token, mesFmt, anoId)
                } else {
                    photosId
                }

                val fileId = criarOuAtualizarArquivo(
                    token,
                    pastaDestinoId,
                    localFile.name,
                    localFile.readBytes(),
                    "application/octet-stream"
                )
                Result.success(fileId)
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
                refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val empregoId = preferencesRepository.obterEmpregoAtivoId()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
                val emprego = database.empregoDao().buscarPorId(empregoId)
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
                val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

                val raizId = resolverOuCriarPasta(token, ROOT_FOLDER_NAME, "root")
                val hashId = resolverOuCriarPasta(token, hash, raizId)
                val backupsId = resolverOuCriarPasta(token, "backups", hashId)

                val files = listarArquivos(token, backupsId)
                Result.success(files.sortedByDescending { it.modifiedTime })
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

    override suspend fun downloadERestaurarBackup(fileId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_download_inicio provider=GOOGLE_DRIVE")
            try {
                refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val targetId = fileId ?: run {
                    listarBackupsNuvem().getOrNull()?.firstOrNull()?.id
                } ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto()))

                val req = Request.Builder()
                    .url("$API_URL/files/$targetId?alt=media")
                    .header("Authorization", "Bearer $token")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_DOWNLOAD_FALHOU.texto(resp.code)))
                }

                val tempZip = File(context.cacheDir, "googledrive_restore.zip")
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
                    .i("evento=backup_nuvem_download_sucesso provider=GOOGLE_DRIVE")
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                    e,
                    "evento=backup_nuvem_download_falha provider=GOOGLE_DRIVE motivo=%s",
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

            val raizId = resolverOuCriarPasta(token, ROOT_FOLDER_NAME, "root")
            val hashId = resolverOuCriarPasta(token, hash, raizId)
            val photosId = resolverOuCriarPasta(token, "photos", hashId)
            val pastaCache = mutableMapOf<String, String>()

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
                    val anoId =
                        pastaCache.getOrPut(ano) { resolverOuCriarPasta(token, ano, photosId) }
                    val mesId =
                        pastaCache.getOrPut("$ano/$mes") { resolverOuCriarPasta(token, mes, anoId) }
                    val fileId = buscarArquivo(token, mesId, localFile.name) ?: return@forEach

                    val req = Request.Builder()
                        .url("$API_URL/files/$fileId?alt=media")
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
                        "evento=backup_nuvem_restaurar_foto_falha provider=GOOGLE_DRIVE caminho=%s motivo=%s",
                        foto.fotoPath,
                        e.message
                    )
                }
            }
        } catch (e: CancellationException) {
            // Cancelamento não é falha: sobe para a restauração não ser dada como concluída.
            throw e
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                e,
                "evento=backup_nuvem_restaurar_fotos_falha provider=GOOGLE_DRIVE motivo=%s",
                e.message
            )
        }
    }

    override suspend fun excluirBackupNuvem(fileId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val req = Request.Builder()
                    .url("$API_URL/files/$fileId")
                    .delete()
                    .header("Authorization", "Bearer $token")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (resp.isSuccessful || resp.code == 404) {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .i(
                            "evento=backup_nuvem_excluir_sucesso provider=GOOGLE_DRIVE fileId=%s",
                            fileId
                        )
                    Result.success(Unit)
                } else {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                        "evento=backup_nuvem_excluir_falha provider=GOOGLE_DRIVE httpStatus=%d",
                        resp.code
                    )
                    Result.failure(FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_EXCLUSAO_FALHOU.texto(resp.code)))
                }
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
            val backups = listarBackupsNuvem().getOrNull() ?: emptyList()
            backups.forEach { excluirBackupNuvem(it.id) }
            preferencesDataStore.salvarGoogleDrive(ultimoBackup = 0L)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_excluir_todos_sucesso provider=GOOGLE_DRIVE quantidade=%d",
                backups.size
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                e,
                "evento=backup_nuvem_excluir_todos_falha provider=GOOGLE_DRIVE motivo=%s",
                e.message
            )
            Result.failure(e)
        }
    }

    override suspend fun desconectarConta(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            preferencesDataStore.salvarGoogleDrive(
                accessToken = "",
                refreshToken = "",
                conta = "",
                backupAtivo = false,
                ultimoBackup = 0L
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

    private suspend fun limparBackupsAntigos(token: String, hash: String) {
        try {
            val backups = listarBackupsNuvem().getOrNull() ?: return
            if (backups.size > MAX_BACKUPS) {
                val antigos = backups.drop(MAX_BACKUPS)
                antigos.forEach { excluirBackupNuvem(it.id) }
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_limpeza_antigos provider=GOOGLE_DRIVE removidos=%d",
                    antigos.size
                )
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                e,
                "evento=backup_nuvem_limpeza_antigos_falha provider=GOOGLE_DRIVE motivo=%s",
                e.message
            )
        }
    }

    /**
     * Se o id da pasta "{hash}" do emprego mudou desde a última sincronização, é porque
     * o usuário apagou a pasta do app no Google Drive e ela acabou de ser recriada
     * (vazia) por [resolverOuCriarPasta]. Os marcadores locais de "já sincronizado"
     * ficam órfãos nesse caso — apontam para arquivos que não existem mais — então são
     * limpos aqui para que sincronizarFotos() trate tudo como pendente de novo.
     */
    private suspend fun detectarPastaRecriada(hashIdAtual: String) {
        val hashIdAnterior =
            preferencesDataStore.preferenciasGlobais.first().googleDriveHashFolderId
        if (hashIdAnterior != null && hashIdAnterior != hashIdAtual) {
            database.fotoCloudSyncDao().limparProvider(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                "evento=backup_nuvem_pasta_recriada provider=GOOGLE_DRIVE pastaAnterior=%s pastaAtual=%s",
                hashIdAnterior, hashIdAtual
            )
        }
        if (hashIdAnterior != hashIdAtual) {
            preferencesDataStore.salvarGoogleDriveHashFolderId(hashIdAtual)
        }
    }

    /**
     * Verifica, pasta de mês por pasta de mês, se as fotos que o app acha que já estão
     * sincronizadas ainda existem de fato no Google Drive. Cobre apagar só algumas
     * subpastas de mês (a pasta "{hash}" continua com o mesmo id, então
     * [detectarPastaRecriada] não pegaria esse caso) — remove apenas o marcador das
     * fotos cujo arquivo remoto sumiu, então só essas voltam a ser enviadas.
     */
    private suspend fun detectarFotosApagadasRemotamente(
        token: String,
        empregoId: Long,
        photosId: String,
        pastaCache: MutableMap<String, String>
    ) {
        try {
            val idsSincronizados = database.fotoCloudSyncDao()
                .listarEntityIdsSincronizados(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
                .toSet()
            if (idsSincronizados.isEmpty()) return

            val fotosSincronizadas = database.fotoComprovanteDao().buscarTodasPorEmprego(empregoId)
                .filter { it.id in idsSincronizados }
            if (fotosSincronizadas.isEmpty()) return

            fotosSincronizadas.groupBy { it.data.year to it.data.monthValue }
                .forEach { (anoMes, fotos) ->
                    val (ano, mes) = anoMes
                    val mesFmt = mes.toString().padStart(2, '0')
                    val anoId = pastaCache.getOrPut(ano.toString()) {
                        resolverOuCriarPasta(token, ano.toString(), photosId)
                    }
                    val mesId = pastaCache.getOrPut("$ano/$mesFmt") {
                        resolverOuCriarPasta(token, mesFmt, anoId)
                    }
                    val nomesRemotos = listarNomesArquivos(token, mesId)
                    fotos.forEach { foto ->
                        val nomeEsperado = File(foto.fotoPath).name
                        if (nomeEsperado !in nomesRemotos) {
                            database.fotoCloudSyncDao()
                                .removerMarcador(ENTITY_FOTO_COMPROVANTE, foto.id, PROVIDER_ID)
                            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                                "evento=backup_nuvem_foto_removida_remotamente provider=GOOGLE_DRIVE caminho=%s",
                                foto.fotoPath
                            )
                        }
                    }
                }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                e,
                "evento=backup_nuvem_detectar_fotos_apagadas_falha provider=GOOGLE_DRIVE motivo=%s",
                e.message
            )
        }
    }

    private fun listarNomesArquivos(token: String, parentId: String): Set<String> {
        val query = textoTecnico("'$parentId' in parents and trashed=false")
        val url = "$API_URL/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(name)")
            .addQueryParameter("spaces", "drive")
            .build()
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) return emptySet()
        val json = JSONObject(resp.body!!.string())
        val entries = json.getJSONArray("files")
        val nomes = mutableSetOf<String>()
        for (i in 0 until entries.length()) {
            nomes.add(entries.getJSONObject(i).optString("name"))
        }
        return nomes
    }

    /** Busca uma pasta pelo nome dentro de [parentId]; cria se não existir. Retorna o id da pasta. */
    private fun resolverOuCriarPasta(token: String, nome: String, parentId: String): String {
        val query =
            textoTecnico(
                "name='${escaparQuery(nome)}' and mimeType='application/vnd.google-apps.folder' " +
                        "and '$parentId' in parents and trashed=false"
            )
        val url = "$API_URL/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("spaces", "drive")
            .build()
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        val resp = okHttpClient.newCall(req).execute()
        if (resp.isSuccessful) {
            val json = JSONObject(resp.body!!.string())
            val files = json.getJSONArray("files")
            if (files.length() > 0) return files.getJSONObject(0).getString("id")
        }

        val metadata = JSONObject()
            .put("name", nome)
            .put("mimeType", "application/vnd.google-apps.folder")
            .put("parents", JSONArray().put(parentId))
            .toString()
            .toRequestBody("application/json".toMediaType())
        val createReq = Request.Builder()
            .url("$API_URL/files")
            .post(metadata)
            .header("Authorization", "Bearer $token")
            .build()
        val createResp = okHttpClient.newCall(createReq).execute()
        val body = createResp.body?.string().orEmpty()
        if (!createResp.isSuccessful) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                "evento=backup_nuvem_criar_pasta_falha provider=GOOGLE_DRIVE nome=%s httpStatus=%d body=%s",
                nome, createResp.code, body
            )
            throw FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_CRIAR_PASTA_FALHOU.texto(createResp.code))
        }
        return JSONObject(body).getString("id")
    }

    /** Busca um arquivo pelo nome dentro de [parentId]. Retorna null se não existir. */
    private fun buscarArquivo(token: String, parentId: String, nome: String): String? {
        val query = textoTecnico("name='${escaparQuery(nome)}' and '$parentId' in parents and trashed=false")
        val url = "$API_URL/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("spaces", "drive")
            .build()
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) return null
        val json = JSONObject(resp.body!!.string())
        val files = json.getJSONArray("files")
        return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
    }

    /**
     * Cria o arquivo (upload multipart, metadata+conteúdo numa chamada) ou atualiza o
     * conteúdo se um arquivo com o mesmo nome já existir na pasta — Drive não tem
     * "sobrescrever por caminho" como Dropbox/OneDrive, é preciso resolver o id primeiro.
     */
    private fun criarOuAtualizarArquivo(
        token: String,
        parentId: String,
        nome: String,
        bytes: ByteArray,
        mimeType: String
    ): String {
        val existenteId = buscarArquivo(token, parentId, nome)
        if (existenteId != null) {
            val req = Request.Builder()
                .url("$UPLOAD_URL/$existenteId?uploadType=media")
                .patch(bytes.toRequestBody(mimeType.toMediaType()))
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (!resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                throw FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(resp.code, body))
            }
            return existenteId
        }

        val metadata = JSONObject()
            .put("name", nome)
            .put("parents", JSONArray().put(parentId))
            .toString()
        val body = MultipartBody.Builder("meuponto_boundary")
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toRequestBody("application/json".toMediaType()))
            .addPart(bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        val req = Request.Builder()
            .url("$UPLOAD_URL?uploadType=multipart")
            .post(body)
            .header("Authorization", "Bearer $token")
            .build()
        val resp = okHttpClient.newCall(req).execute()
        val respBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
            throw FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_UPLOAD_FALHOU.texto(resp.code, respBody))
        }
        return JSONObject(respBody).getString("id")
    }

    private fun listarArquivos(token: String, parentId: String): List<CloudFile> {
        val query = textoTecnico("'$parentId' in parents and trashed=false")
        val url = "$API_URL/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,size,modifiedTime,mimeType)")
            .addQueryParameter("spaces", "drive")
            .build()
        val req = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) {
            val body = resp.body?.string().orEmpty()
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                "evento=backup_nuvem_listar_falha_detalhe provider=GOOGLE_DRIVE httpStatus=%d body=%s",
                resp.code, body
            )
            throw FalhaDominio(TextoBackupNuvem.GOOGLE_DRIVE_LISTAGEM_FALHOU.texto(resp.code))
        }

        val json = JSONObject(resp.body!!.string())
        val entries = json.getJSONArray("files")
        val files = mutableListOf<CloudFile>()
        for (i in 0 until entries.length()) {
            val entry = entries.getJSONObject(i)
            val name = entry.optString("name")
            if (!name.contains("meuponto_db")) continue
            files.add(
                CloudFile(
                    id = entry.optString("id"),
                    name = name,
                    size = entry.optLong("size", 0L),
                    modifiedTime = parseGoogleDate(entry.optString("modifiedTime")),
                    mimeType = entry.optString("mimeType", "application/zip")
                )
            )
        }
        return files
    }

    private fun parseGoogleDate(dateStr: String): Long = try {
        java.time.Instant.parse(dateStr).toEpochMilli()
    } catch (_: Exception) {
        System.currentTimeMillis()
    }

    private fun escaparQuery(valor: String): String =
        valor.replace("\\", "\\\\").replace("'", "\\'")
}
