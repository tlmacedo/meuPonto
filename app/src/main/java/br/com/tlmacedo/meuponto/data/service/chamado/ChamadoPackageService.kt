package br.com.tlmacedo.meuponto.data.service.chamado

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.content.FileProvider
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.chamado.AndroidRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.AppRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.DispositivoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.ManifestSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RelatoSaida
import br.com.tlmacedo.meuponto.domain.model.chamado.SistemaRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.UsuarioRelato
import br.com.tlmacedo.meuponto.util.security.ChamadoSyncHasher
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.time.LocalDateTime
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoPackageService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncHasher: ChamadoSyncHasher
) {
    private val gson = Gson()

    fun criarPacote(params: ChamadoPackageParams): ChamadoPackageResult {
        val outputDir = File(context.cacheDir, CHAMADOS_DIR).apply { mkdirs() }
        val zipFile = File(outputDir, "${nomeArquivoZip(params.identificador, params.titulo, params.tipo)}.zip")
        val logs = coletarLogs()
        val relato = criarRelato(params)
        val manifest = criarManifest(params)
        val anexos = params.anexos.mapIndexed { index, uri ->
            ChamadoAnexoZipInput(
                name = "anexos/${nomeAnexo(index, uri)}",
                sourceDescription = uri.toString(),
                openStream = { context.contentResolver.openInputStream(uri) }
            )
        }

        ChamadoZipWriter.escrever(zipFile, manifest, relato, logs, anexos, gson)

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            zipFile
        )

        return ChamadoPackageResult(fileName = zipFile.name, uri = uri)
    }

    private fun criarManifest(params: ChamadoPackageParams): ManifestSaida = ManifestSaida(
        tipo = params.tipo,
        identificador = params.identificador,
        sequencia = params.sequencia,
        tokenSync = params.tokenSync,
        usuarioEmailHash = syncHasher.hashEmail(params.usuario.email),
        criadoEm = params.criadoEm.toString(),
        appVersion = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE
    )

    private fun criarRelato(params: ChamadoPackageParams): RelatoSaida {
        val tipoLabel = when (params.tipo) {
            TIPO_CHAMADO_USUARIO -> "Abertura"
            else -> "Resposta do usuário"
        }
        return RelatoSaida(
            chamado = ChamadoRelato(
                identificador = params.identificador,
                tipo = params.tipo,
                tipoLabel = tipoLabel,
                sequencia = params.sequencia,
                criadoEm = params.criadoEm.toString(),
                titulo = params.titulo,
                categoria = params.categoria.name,
                categoriaLabel = params.categoria.label,
                prioridade = params.prioridade.name,
                prioridadeLabel = params.prioridade.label,
                descricao = params.descricao,
                passosParaReproduzir = params.passosParaReproduzir?.takeIf { it.isNotBlank() },
                empregoId = params.empregoId
            ),
            usuario = UsuarioRelato(
                nome = params.usuario.nome,
                email = params.usuario.email
            ),
            app = AppRelato(
                versao = BuildConfig.VERSION_NAME,
                codigoVersao = BuildConfig.VERSION_CODE,
                buildType = BuildConfig.BUILD_TYPE,
                applicationId = BuildConfig.APPLICATION_ID
            ),
            dispositivo = coletarInfoDispositivo(),
            android = coletarInfoAndroid(),
            sistema = coletarInfoSistema()
        )
    }

    private fun coletarInfoDispositivo(): DispositivoRelato = DispositivoRelato(
        fabricante = Build.MANUFACTURER,
        modelo = Build.MODEL,
        produto = Build.PRODUCT,
        marca = Build.BRAND,
        hardware = Build.HARDWARE,
        placa = Build.BOARD,
        fingerprint = Build.FINGERPRINT,
        arquiteturasSuportadas = Build.SUPPORTED_ABIS.toList()
    )

    private fun coletarInfoAndroid(): AndroidRelato = AndroidRelato(
        versao = Build.VERSION.RELEASE,
        nivelApi = Build.VERSION.SDK_INT,
        codinome = Build.VERSION.CODENAME,
        patchSeguranca = Build.VERSION.SECURITY_PATCH
    )

    @Suppress("DEPRECATION")
    private fun coletarInfoSistema(): SistemaRelato {
        val locale = Locale.getDefault()
        val displayMetrics = coletarDisplayMetrics()
        val memInfo = coletarMemoria()
        val armazenamento = coletarArmazenamento()
        val (redeConectada, tipoRede) = coletarInfoRede()
        val (nivelBateria, bateriaCargando) = coletarInfoBateria()

        return SistemaRelato(
            locale = locale.toLanguageTag(),
            idioma = locale.displayLanguage,
            pais = locale.displayCountry,
            fusoHorario = TimeZone.getDefault().id,
            larguraTela = displayMetrics?.widthPixels ?: 0,
            alturaTela = displayMetrics?.heightPixels ?: 0,
            densidadeTela = displayMetrics?.density ?: 0f,
            memoriaDisponivelMb = memInfo?.availMem?.div(1024 * 1024),
            memoriaTotalMb = memInfo?.totalMem?.div(1024 * 1024),
            armazenamentoDisponivelMb = armazenamento,
            redeConectada = redeConectada,
            tipoRede = tipoRede,
            nivelBateria = nivelBateria,
            bateriaCargando = bateriaCargando
        )
    }

    @Suppress("DEPRECATION")
    private fun coletarDisplayMetrics(): DisplayMetrics? = runCatching {
        val metrics = DisplayMetrics()
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.getRealMetrics(metrics)
        } else {
            wm?.defaultDisplay?.getRealMetrics(metrics)
        }
        metrics
    }.getOrNull()

    private fun coletarMemoria(): ActivityManager.MemoryInfo? = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
    }.getOrNull()

    private fun coletarArmazenamento(): Long? = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        stat.availableBytes / 1024 / 1024
    }.getOrNull()

    private fun coletarInfoRede(): Pair<Boolean?, String?> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        if (network == null) return@runCatching Pair(false, null)
        val caps = cm.getNetworkCapabilities(network)
        val tipo = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "wifi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "mobile"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "ethernet"
            caps != null -> "outro"
            else -> null
        }
        Pair(true, tipo)
    }.getOrElse { Pair(null, null) }

    private fun coletarInfoBateria(): Pair<Int?, Boolean?> = runCatching {
        val intent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        val nivelBateria = if (level >= 0 && scale > 0) (level * 100 / scale) else null
        val cargando = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING,
            BatteryManager.BATTERY_STATUS_FULL -> true
            BatteryManager.BATTERY_STATUS_DISCHARGING,
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> false
            else -> null
        }
        Pair(nivelBateria, cargando)
    }.getOrElse { Pair(null, null) }

    private fun coletarLogs(): String =
        runCatching {
            val process = Runtime.getRuntime().exec("logcat -d")
            process.inputStream.bufferedReader().use { it.readText() }.takeLast(MAX_LOG_CHARS)
        }.getOrElse { erro ->
            "Erro ao coletar logs: ${erro.message ?: erro::class.java.simpleName}"
        }

    private fun nomeArquivoZip(identificador: String, titulo: String, tipo: String): String {
        val prefixo = if (tipo == TIPO_CHAMADO_USUARIO) "chamado" else "retorno"
        val tituloSeguro = sanitizarNome(titulo).ifBlank { "sem_titulo" }.take(60)
        return "${prefixo}_${sanitizarNome(identificador)}_$tituloSeguro"
    }

    private fun nomeAnexo(index: Int, uri: Uri): String {
        val displayName = buscarDisplayName(uri)
        val baseName = displayName ?: uri.lastPathSegment ?: "anexo_${index + 1}"
        val nomeSeguro = sanitizarNome(baseName).ifBlank { "anexo_${index + 1}" }
        return "${index + 1}_${nomeSeguro.take(90)}"
    }

    private fun buscarDisplayName(uri: Uri): String? =
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()

    private fun sanitizarNome(value: String): String =
        value
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_', '.', '-')

    companion object {
        private const val CHAMADOS_DIR = "chamados"
        private const val MAX_LOG_CHARS = 50_000
    }
}

internal object ChamadoZipWriter {
    fun escrever(
        zipFile: File,
        manifest: ManifestSaida,
        relato: RelatoSaida,
        logs: String,
        anexos: List<ChamadoAnexoZipInput>,
        gson: Gson
    ) {
        val falhasAnexos = mutableListOf<String>()

        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            // manifest.json — lido pelo app ao importar resposta
            zip.putTextEntry("manifest.json", gson.toJson(manifest))
            // relato.json — substitui relato.txt, estruturado em JSON para fácil triagem
            zip.putTextEntry("relato.json", gson.toJson(relato))
            zip.putTextEntry("logs.txt", logs)

            anexos.forEachIndexed { index, anexo ->
                runCatching {
                    anexo.openStream().use { input ->
                        requireNotNull(input) { "Não foi possível abrir o anexo." }
                        zip.putNextEntry(ZipEntry(anexo.name))
                        input.copyTo(zip)
                        zip.closeEntry()
                    }
                }.onFailure { erro ->
                    Timber.w(erro, "Falha ao empacotar anexo de chamado")
                    falhasAnexos += "Anexo ${index + 1} (${anexo.sourceDescription}): ${erro.message ?: erro::class.java.simpleName}"
                }
            }

            if (falhasAnexos.isNotEmpty()) {
                zip.putTextEntry("anexos/falhas.txt", falhasAnexos.joinToString(separator = "\n"))
            }
        }
    }
}

internal data class ChamadoAnexoZipInput(
    val name: String,
    val sourceDescription: String,
    val openStream: () -> InputStream?
)

data class ChamadoPackageParams(
    val identificador: String,
    val titulo: String,
    val descricao: String,
    val passosParaReproduzir: String?,
    val categoria: CategoriaChamado,
    val prioridade: PrioridadeChamado,
    val usuario: Usuario,
    val anexos: List<Uri>,
    val criadoEm: LocalDateTime,
    /** ID do vínculo empregatício associado ao chamado, se houver. */
    val empregoId: Long? = null,
    /** Token HMAC-SHA256 gerado na criação do chamado. Incluído no manifest.json. */
    val tokenSync: String = "",
    /** Número de sequência deste ZIP (1 = abertura, 3+ = respostas do usuário). */
    val sequencia: Int = 1,
    /** Tipo do ZIP: CHAMADO_USUARIO para abertura, CHAMADO_RESPOSTA_USUARIO para respostas. */
    val tipo: String = TIPO_CHAMADO_USUARIO
)

data class ChamadoPackageResult(
    val fileName: String,
    val uri: Uri
)

private fun ZipOutputStream.putTextEntry(name: String, content: String) {
    putNextEntry(ZipEntry(name))
    write(content.toByteArray(Charsets.UTF_8))
    closeEntry()
}
