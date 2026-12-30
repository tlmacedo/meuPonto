// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/repository/DropboxBackupRepositoryImpl.kt
package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.paraLogSeguro
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupNuvem
import br.com.tlmacedo.meuponto.util.oauth.DropboxInvalidGrantException
import br.com.tlmacedo.meuponto.util.oauth.DropboxOAuthHelper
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
class DropboxBackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val checkpointManager: DatabaseCheckpointManager,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val preferencesRepository: PreferenciasRepository,
    private val okHttpClient: OkHttpClient,
    private val oAuthHelper: DropboxOAuthHelper
) : DropboxBackupRepository {

    companion object {
        private const val API_URL = "https://api.dropboxapi.com/2"
        private const val CONTENT_URL = "https://content.dropboxapi.com/2"

        /**
         * O app Dropbox está cadastrado com acesso "App folder" (ver secrets.properties.example),
         * ou seja, a raiz "" já É a pasta exclusiva e isolada do MeuPonto dentro do Dropbox do
         * usuário (Dropbox cria e nomeia essa pasta automaticamente, ex: "Apps/Meu Ponto").
         * Criar aqui uma subpasta extra "/Meu Ponto" resultava em aninhamento duplicado
         * ("Apps/Meu Ponto/Meu Ponto/..."). Por isso a raiz usada pelo app é a raiz do token.
         */
        private const val ROOT_FOLDER = ""

        // Estruturas antigas geradas pelo bug de aninhamento duplo — mantidas só para leitura,
        // para não "perder" backups que já foram enviados para lá antes da correção.
        private val LEGACY_ROOT_FOLDER_NESTED = textoTecnico("/Meu Ponto")
        private const val LEGACY_ROOT_FOLDER_OLD = "/MeuPonto"
        private const val MAX_BACKUPS = 5

        private const val PROVIDER_ID = "DROPBOX"
        private const val ENTITY_FOTO_COMPROVANTE = "FOTO_COMPROVANTE"
        private const val REFRESH_MIN_INTERVAL_MS = 5 * 60_000L
    }

    @Volatile
    private var ultimoRefreshEm: Long = 0L

    private suspend fun getAccessToken(): String? {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        return prefs.dropboxAccessToken
    }

    private suspend fun autenticatedRequest(builder: Request.Builder): Request {
        val token = getAccessToken() ?: error(textoTecnico("Token Dropbox não encontrado"))
        return builder.header("Authorization", "Bearer $token").build()
    }

    override suspend fun isUsuarioAutenticado(): Boolean = withContext(Dispatchers.IO) {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        /*
         * O vínculo da nuvem deve sobreviver ao fechamento do app. O accessToken
         * é temporário; o refreshToken é a autorização persistente usada para
         * renovar a sessão antes de backups automáticos ou sync de imagens.
         */
        !prefs.dropboxAccessToken.isNullOrBlank() || !prefs.dropboxRefreshToken.isNullOrBlank()
    }

    override suspend fun getContaConectada(): String? = withContext(Dispatchers.IO) {
        preferencesDataStore.preferenciasGlobais.first().contaDropboxConectada
    }

    override suspend fun testarConexao(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))
            val body = "null".toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("$API_URL/users/get_current_account")
                .post(body)
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_teste_conexao_sucesso provider=DROPBOX")
                Result.success(Unit)
            } else {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_teste_conexao_falha provider=DROPBOX httpStatus=%d",
                    resp.code
                )
                Result.failure(FalhaDominio(TextoBackupNuvem.DROPBOX_TESTE_CONEXAO_FALHOU.texto(resp.code)))
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_teste_conexao_falha provider=DROPBOX motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i("evento=backup_nuvem_login_inicio provider=DROPBOX")
            try {
                val tokens = oAuthHelper.exchangeCodeForToken(code, codeVerifier)
                // Busca email da conta
                val emailReq = Request.Builder()
                    .url("$API_URL/users/get_current_account")
                    .post("null".toRequestBody("application/json".toMediaType()))
                    .header("Authorization", "Bearer ${tokens.accessToken}")
                    .build()
                val emailResp = okHttpClient.newCall(emailReq).execute()
                val email = if (emailResp.isSuccessful) {
                    val body = emailResp.body?.string().orEmpty()
                    JSONObject(body).optString("email").ifBlank { tokens.accountId }
                } else null

                preferencesDataStore.salvarDropbox(
                    accessToken = tokens.accessToken,
                    refreshToken = tokens.refreshToken,
                    conta = email
                )
                // Conta nova/reconectada: o backup anterior pode não existir nela; o próximo automático deve rodar.
                preferencesDataStore.limparReferenciasBackup(TipoBackupDestino.DROPBOX)
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_login_sucesso provider=DROPBOX conta=%s",
                    email.paraLogSeguro()
                )
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(e, "evento=backup_nuvem_login_falha provider=DROPBOX motivo=%s", e.message)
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
            val accessTokenAusente = prefsAntes.dropboxAccessToken.isNullOrBlank()
            if (!accessTokenAusente && agora - ultimoRefreshEm < REFRESH_MIN_INTERVAL_MS) {
                return@withContext Result.success(Unit)
            }

            val refreshToken = prefsAntes.dropboxRefreshToken
                ?: return@withContext Result.success(Unit)
            refreshTokenUsado = refreshToken

            val novo = oAuthHelper.refreshAccessToken(refreshToken)
            ultimoRefreshEm = agora

            /*
             * Proteção contra corrida com o botão "Sair":
             * uma listagem/upload pode ter iniciado refresh antes do logout.
             * Se o usuário desconectou a conta enquanto a chamada estava em andamento,
             * o refresh token atual no storage fica vazio ou diferente. Neste caso,
             * não podemos salvar o novo access token, senão a sessão é ressuscitada.
             */
            val prefsDepois = preferencesDataStore.preferenciasGlobais.first()
            if (prefsDepois.dropboxRefreshToken != refreshToken) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                    "evento=backup_nuvem_refresh_ignorado provider=DROPBOX motivo=sessao_desconectada"
                )
                return@withContext Result.success(Unit)
            }

            preferencesDataStore.salvarDropbox(
                accessToken = novo.accessToken,
                refreshToken = novo.refreshToken ?: refreshToken
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_refresh_token_falha provider=DROPBOX motivo=%s",
                    e.message
                )
            if (e is DropboxInvalidGrantException) {
                // Refresh token revogado/expirado: não adianta tentar de novo. Limpa as
                // credenciais salvas (mesma chamada usada em desconectarConta()) para que
                // isDropboxAutenticado caia e a UI volte a pedir reconexão, mas só se nenhum
                // login novo tiver ocorrido nesse meio-tempo (evita apagar um token válido
                // por uma corrida — CHM-20260811-99D8F123).
                val prefsAtuais = preferencesDataStore.preferenciasGlobais.first()
                if (prefsAtuais.dropboxRefreshToken == refreshTokenUsado) {
                    preferencesDataStore.salvarDropbox(
                        accessToken = "",
                        refreshToken = "",
                        conta = "",
                        backupAtivo = false,
                        ultimoBackup = 0L
                    )
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_credenciais_limpas provider=DROPBOX motivo=invalid_grant"
                    )
                }
            }
            Result.failure(e)
        }
    }

    override suspend fun uploadBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM).i("evento=backup_nuvem_upload_inicio provider=DROPBOX")
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO_NO_DROPBOX.texto()))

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

                val dropboxPath = "$ROOT_FOLDER/$hash/backups/$zipName"
                val arg = JSONObject()
                    .put("path", dropboxPath)
                    .put("mode", "overwrite")
                    .put("autorename", false)
                    .toString()

                val zipBytes = tempZip.readBytes()
                tamanhoZipBytes = zipBytes.size.toLong()
                val body = zipBytes.toRequestBody("application/octet-stream".toMediaType())
                val req = Request.Builder()
                    .url("$CONTENT_URL/files/upload")
                    .post(body)
                    .header("Authorization", "Bearer $token")
                    .header("Dropbox-API-Arg", arg)
                    .header("Content-Type", "application/octet-stream")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (!resp.isSuccessful) {
                    val errorBody = resp.body?.string().orEmpty()
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                        "evento=backup_nuvem_upload_falha provider=DROPBOX httpStatus=%d body=%s arg=%s",
                        resp.code, errorBody, arg
                    )
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.DROPBOX_UPLOAD_FALHOU.texto(resp.code)))
                }
            } finally {
                if (tempZip.exists()) tempZip.delete()
            }

            limparBackupsAntigos(token, hash)
            sincronizarFotos()
            preferencesDataStore.registrarBackupRealizado(isDropbox = true)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_upload_sucesso provider=DROPBOX arquivo=%s tamanhoBytes=%d",
                zipName, tamanhoZipBytes
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_upload_falha provider=DROPBOX motivo=%s", e.message)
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
            garantirEstruturaBackup(token, hash)
            detectarFotosApagadasRemotamente(token, hash)

            val idsSincronizados = database.fotoCloudSyncDao()
                .listarEntityIdsSincronizados(ENTITY_FOTO_COMPROVANTE, PROVIDER_ID)
                .toSet()
            val fotosNaoSync = database.fotoComprovanteDao().buscarTodasPorEmprego(empregoId)
                .filterNot { it.id in idsSincronizados }
            if (fotosNaoSync.isEmpty()) return@withContext Result.success(Unit)

            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_inicio provider=DROPBOX pendentes=%d",
                fotosNaoSync.size
            )

            fotosNaoSync.forEach { foto ->
                try {
                    val fotoFile = File(context.filesDir, "comprovantes/${foto.fotoPath}")
                    if (!fotoFile.exists()) {
                        falhas++
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                            "evento=backup_nuvem_sync_foto_falha provider=DROPBOX motivo=arquivo_local_ausente caminho=%s",
                            fotoFile.path
                        )
                        return@forEach
                    }

                    val data = foto.data
                    val ano = data.year.toString()
                    val mes = data.monthValue.toString().padStart(2, '0')
                    garantirPastaDropbox(token, "$ROOT_FOLDER/$hash/photos/$ano/$mes")
                    val dropboxPath = "$ROOT_FOLDER/$hash/photos/$ano/$mes/${fotoFile.name}"

                    val body =
                        fotoFile.readBytes().toRequestBody("application/octet-stream".toMediaType())
                    val arg = JSONObject()
                        .put("path", dropboxPath)
                        .put("mode", "add")
                        .put("autorename", false)
                        .toString()

                    val req = Request.Builder()
                        .url("$CONTENT_URL/files/upload")
                        .post(body)
                        .header("Authorization", "Bearer $token")
                        .header("Dropbox-API-Arg", arg)
                        .build()

                    val resp = okHttpClient.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val fileId = JSONObject(resp.body!!.string()).optString("id", "")
                        database.fotoCloudSyncDao().marcarSincronizado(
                            br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity(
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
                        val errorBody = resp.body?.string().orEmpty()
                        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                            "evento=backup_nuvem_sync_foto_falha provider=DROPBOX httpStatus=%d body=%s",
                            resp.code, errorBody
                        )
                    }
                } catch (e: Exception) {
                    falhas++
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .e(
                            e,
                            "evento=backup_nuvem_sync_foto_falha provider=DROPBOX motivo=%s",
                            e.message
                        )
                }
            }
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_sync_fotos_concluido provider=DROPBOX enviadas=%d falhas=%d",
                enviadas, falhas
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_sync_fotos_erro_critico provider=DROPBOX motivo=%s",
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

                val dropboxPath = if (ano != null && mes != null) {
                    val mesFmt = mes.toString().padStart(2, '0')
                    "$ROOT_FOLDER/$hash/photos/$ano/$mesFmt/${localFile.name}"
                } else {
                    "$ROOT_FOLDER/$hash/photos/${localFile.name}"
                }
                garantirPastaDropbox(token, dropboxPath.substringBeforeLast('/', ROOT_FOLDER))
                val arg = JSONObject()
                    .put("path", dropboxPath)
                    .put("mode", "overwrite")
                    .put("autorename", false)
                    .toString()
                val body =
                    localFile.readBytes().toRequestBody("application/octet-stream".toMediaType())
                val req = Request.Builder()
                    .url("$CONTENT_URL/files/upload")
                    .post(body)
                    .header("Authorization", "Bearer $token")
                    .header("Dropbox-API-Arg", arg)
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                val responseBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.DROPBOX_UPLOAD_IMAGEM_FALHOU.texto(resp.code)))
                }
                Result.success(JSONObject(responseBody).optString("id", dropboxPath))
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                    e,
                    "evento=backup_nuvem_upload_imagem_falha provider=DROPBOX caminho=%s motivo=%s",
                    relativePath,
                    e.message
                )
                Result.failure(e)
            }
        }

    override suspend fun listarBackupsNuvem(): Result<List<CloudFile>> = withContext(Dispatchers.IO) {
        try {
            refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
            val token = getAccessToken()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

            val empregoId = preferencesRepository.obterEmpregoAtivoId()
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_EMPREGO_ATIVO.texto()))
            val emprego = database.empregoDao().buscarPorId(empregoId)
                ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.EMPREGO_NAO_ENCONTRADO.texto()))
            val hash = (emprego.apelido ?: emprego.nome).hashCode().toString(16).take(10)

            val files = listarBackupsDropbox(token, "$ROOT_FOLDER/$hash/backups") +
                    listarBackupsDropbox(token, "$LEGACY_ROOT_FOLDER_NESTED/$hash/backups") +
                    listarBackupsDropbox(token, "$LEGACY_ROOT_FOLDER_OLD/$hash/backups")
            Result.success(files.distinctBy { it.id }.sortedByDescending { it.modifiedTime })
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_listar_falha provider=DROPBOX motivo=%s", e.message)
            Result.failure(e)
        }
    }

    override suspend fun downloadERestaurarBackup(fileId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_download_inicio provider=DROPBOX")
            try {
                refreshTokenSeNecessario().onFailure { return@withContext Result.failure(it) }
                val token = getAccessToken()
                    ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NAO_AUTENTICADO.texto()))

                val targetId = fileId ?: run {
                    listarBackupsNuvem().getOrNull()?.firstOrNull()?.id
                } ?: return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.NENHUM_BACKUP_ENCONTRADO.texto()))

                val arg = JSONObject().put("path", targetId).toString()
                val req = Request.Builder()
                    .url("$CONTENT_URL/files/download")
                    .post("".toRequestBody())
                    .header("Authorization", "Bearer $token")
                    .header("Dropbox-API-Arg", arg)
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(FalhaDominio(TextoBackupNuvem.DROPBOX_DOWNLOAD_FALHOU.texto(resp.code)))
                }

                val tempZip = File(context.cacheDir, "dropbox_restore.zip")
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
                    .i("evento=backup_nuvem_download_sucesso provider=DROPBOX")
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(
                        e,
                        "evento=backup_nuvem_download_falha provider=DROPBOX motivo=%s",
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
            val photosPath = "$ROOT_FOLDER/$hash/photos"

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
                    val dropboxPath = "$photosPath/$ano/$mes/${localFile.name}"

                    val arg = JSONObject().put("path", dropboxPath).toString()
                    val req = Request.Builder()
                        .url("$CONTENT_URL/files/download")
                        .post("".toRequestBody())
                        .header("Authorization", "Bearer $token")
                        .header("Dropbox-API-Arg", arg)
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
                        "evento=backup_nuvem_restaurar_foto_falha provider=DROPBOX caminho=%s motivo=%s",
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
                    "evento=backup_nuvem_restaurar_fotos_falha provider=DROPBOX motivo=%s",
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

                val body = JSONObject().put("path", fileId).toString()
                    .toRequestBody("application/json".toMediaType())
                val req = Request.Builder()
                    .url("$API_URL/files/delete_v2")
                    .post(body)
                    .header("Authorization", "Bearer $token")
                    .build()

                val resp = okHttpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .i("evento=backup_nuvem_excluir_sucesso provider=DROPBOX fileId=%s", fileId)
                    Result.success(Unit)
                } else {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                        "evento=backup_nuvem_excluir_falha provider=DROPBOX httpStatus=%d",
                        resp.code
                    )
                    Result.failure(FalhaDominio(TextoBackupNuvem.DROPBOX_EXCLUSAO_FALHOU.texto(resp.code)))
                }
            } catch (e: Exception) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .e(e, "evento=backup_nuvem_excluir_falha provider=DROPBOX motivo=%s", e.message)
                Result.failure(e)
            }
        }

    override suspend fun excluirTodosBackupsNuvem(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val backups = listarBackupsNuvem().getOrNull() ?: emptyList()
            backups.forEach { excluirBackupNuvem(it.id) }
            preferencesDataStore.salvarDropbox(ultimoBackup = 0L)
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_excluir_todos_sucesso provider=DROPBOX quantidade=%d",
                backups.size
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(
                    e,
                    "evento=backup_nuvem_excluir_todos_falha provider=DROPBOX motivo=%s",
                    e.message
                )
            Result.failure(e)
        }
    }

    override suspend fun desconectarConta(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            preferencesDataStore.salvarDropbox(
                accessToken = "",
                refreshToken = "",
                conta = "",
                backupAtivo = false,
                ultimoBackup = 0L
            )
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .i("evento=backup_nuvem_desconectar_sucesso provider=DROPBOX")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .e(e, "evento=backup_nuvem_desconectar_falha provider=DROPBOX motivo=%s", e.message)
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
                    "evento=backup_nuvem_limpeza_antigos provider=DROPBOX removidos=%d",
                    antigos.size
                )
            }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .w(
                    e,
                    "evento=backup_nuvem_limpeza_antigos_falha provider=DROPBOX motivo=%s",
                    e.message
                )
        }
    }

    private fun garantirEstruturaBackup(token: String, hash: String) {
        // Não cria pasta para ROOT_FOLDER: com acesso "App folder" a raiz já é exclusiva do app.
        garantirPastaDropbox(token, "$ROOT_FOLDER/$hash")
        garantirPastaDropbox(token, "$ROOT_FOLDER/$hash/backups")
        garantirPastaDropbox(token, "$ROOT_FOLDER/$hash/photos")
        garantirPastaDropbox(token, "$ROOT_FOLDER/imagens")
    }

    /**
     * Verifica, pasta de mês por pasta de mês, se as fotos que o app acha que já estão
     * sincronizadas ainda existem de fato no Dropbox. Cobre tanto apagar a pasta
     * inteira quanto apagar só algumas subpastas de mês — em vez de resetar tudo de
     * uma vez, remove apenas o marcador das fotos cujo arquivo remoto sumiu, então só
     * essas voltam a ser enviadas no sync desta chamada.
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
                                "evento=backup_nuvem_foto_removida_remotamente provider=DROPBOX caminho=%s",
                                foto.fotoPath
                            )
                        }
                    }
                }
        } catch (e: Exception) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                e,
                "evento=backup_nuvem_detectar_fotos_apagadas_falha provider=DROPBOX motivo=%s",
                e.message
            )
        }
    }

    private fun listarNomesArquivos(token: String, path: String): Set<String> {
        val reqBody = JSONObject().put("path", path).toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("$API_URL/files/list_folder")
            .post(reqBody)
            .header("Authorization", "Bearer $token")
            .build()
        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) {
            resp.close()
            return emptySet()
        }
        val json = JSONObject(resp.body!!.string())
        val entries = json.getJSONArray("entries")
        val nomes = mutableSetOf<String>()
        for (i in 0 until entries.length()) {
            nomes.add(entries.getJSONObject(i).optString("name"))
        }
        return nomes
    }

    private fun garantirPastaDropbox(token: String, path: String) {
        val partes = path.split('/').filter { it.isNotBlank() }
        var atual = ""
        partes.forEach { parte ->
            atual += "/$parte"
            val body = JSONObject()
                .put("path", atual)
                .put("autorename", false)
                .toString()
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("$API_URL/files/create_folder_v2")
                .post(body)
                .header("Authorization", "Bearer $token")
                .build()
            val resp = okHttpClient.newCall(req).execute()
            if (!resp.isSuccessful && resp.code != 409) {
                val errorBody = resp.body?.string().orEmpty()
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_criar_pasta_falha provider=DROPBOX path=%s httpStatus=%d body=%s",
                    atual, resp.code, errorBody
                )
            }
            resp.close()
        }
    }

    private fun listarBackupsDropbox(token: String, path: String): List<CloudFile> {
        val reqBody = JSONObject().put("path", path).toString()
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url("$API_URL/files/list_folder")
            .post(reqBody)
            .header("Authorization", "Bearer $token")
            .build()

        val resp = okHttpClient.newCall(req).execute()
        if (!resp.isSuccessful) {
            val errorBody = resp.body?.string().orEmpty()
            if (resp.code == 409 || errorBody.contains("not_found")) return emptyList()
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                "evento=backup_nuvem_listar_falha_detalhe provider=DROPBOX path=%s httpStatus=%d body=%s",
                path, resp.code, errorBody
            )
            throw FalhaDominio(TextoBackupNuvem.DROPBOX_LISTAGEM_FALHOU.texto(resp.code))
        }

        val json = JSONObject(resp.body!!.string())
        val entries = json.getJSONArray("entries")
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
                    modifiedTime = parseDropboxDate(entry.optString("server_modified")),
                    mimeType = "application/zip"
                )
            )
        }
        return files
    }

    private fun parseDropboxDate(dateStr: String): Long {
        return try {
            java.time.Instant.parse(dateStr).toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}
