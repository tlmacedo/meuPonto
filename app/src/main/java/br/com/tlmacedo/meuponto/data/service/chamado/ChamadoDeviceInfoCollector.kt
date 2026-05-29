package br.com.tlmacedo.meuponto.data.service.chamado

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.chamado.AndroidRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.AppRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.DispositivoRelato
import br.com.tlmacedo.meuponto.domain.model.chamado.SistemaRelato
import br.com.tlmacedo.meuponto.util.device.DeviceSerialProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChamadoDeviceInfoCollector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deviceSerialProvider: DeviceSerialProvider
) {

    fun app(): AppRelato {
        val packageInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        return AppRelato(
            versao = BuildConfig.VERSION_NAME,
            codigoVersao = BuildConfig.VERSION_CODE,
            buildType = BuildConfig.BUILD_TYPE,
            applicationId = BuildConfig.APPLICATION_ID,
            instaladoEm = packageInfo?.firstInstallTime?.toIsoInstant(),
            atualizadoEm = packageInfo?.lastUpdateTime?.toIsoInstant()
        )
    }

    fun dispositivo(): DispositivoRelato =
        DispositivoRelato(
            fabricante = Build.MANUFACTURER,
            modelo = Build.MODEL,
            produto = Build.PRODUCT,
            marca = Build.BRAND,
            hardware = Build.HARDWARE,
            placa = Build.BOARD,
            fingerprint = Build.FINGERPRINT,
            arquiteturasSuportadas = Build.SUPPORTED_ABIS.toList(),
            device = Build.DEVICE,
            bootloader = Build.BOOTLOADER,
            display = Build.DISPLAY,
            serial = deviceSerialProvider.currentSerial().ifBlank { null },
            propriedadesSistema = coletarPropriedadesSistema()
        )

    private fun coletarPropriedadesSistema(): Map<String, String> {
        val chavesInteressantes = listOf(
            "ro.serialno",
            "ro.boot.serialno",
            "ro.build.version.release",
            "ro.build.version.sdk",
            "ro.product.model",
            "ro.product.brand",
            "ro.product.name",
            "ro.product.device",
            "ro.product.board",
            "ro.product.cpu.abi",
            "ro.board.platform",
            "ro.hardware",
            "ro.build.display.id",
            "ro.build.fingerprint",
            "ro.build.characteristics",
            "ro.soc.model",
            "ro.soc.manufacturer",
            "ro.kernel.version"
        )

        return chavesInteressantes.associateWith { key ->
            readSystemProperty(key)
        }.filterValues { it.isNotBlank() }
    }

    private fun readSystemProperty(propertyName: String): String =
        runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("getprop", propertyName))
            process.inputStream.bufferedReader().use { it.readText().trim() }
        }.getOrDefault("")

    fun android(): AndroidRelato =
        AndroidRelato(
            versao = Build.VERSION.RELEASE,
            nivelApi = Build.VERSION.SDK_INT,
            codinome = Build.VERSION.CODENAME,
            patchSeguranca = Build.VERSION.SECURITY_PATCH,
            buildId = Build.ID,
            incremental = Build.VERSION.INCREMENTAL
        )

    @Suppress("DEPRECATION")
    fun sistema(): SistemaRelato {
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
            bateriaCargando = bateriaCargando,
            modoEconomiaEnergia = coletarModoEconomiaEnergia(),
            notificacoesHabilitadas = runCatching {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }.getOrNull(),
            alarmeExatoDisponivel = coletarAlarmeExatoDisponivel(),
            permissoes = coletarPermissoesRelevantes()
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
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        val nivelBateria = if (level >= 0 && scale > 0) (level * 100 / scale) else null
        val carregando = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING,
            BatteryManager.BATTERY_STATUS_FULL -> true

            BatteryManager.BATTERY_STATUS_DISCHARGING,
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> false

            else -> null
        }
        Pair(nivelBateria, carregando)
    }.getOrElse { Pair(null, null) }

    private fun coletarModoEconomiaEnergia(): Boolean? = runCatching {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        powerManager?.isPowerSaveMode
    }.getOrNull()

    private fun coletarAlarmeExatoDisponivel(): Boolean? = runCatching {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms()
        } else {
            true
        }
    }.getOrNull()

    private fun coletarPermissoesRelevantes(): Map<String, Boolean> {
        val permissions = mutableListOf(
            "ACCESS_FINE_LOCATION" to Manifest.permission.ACCESS_FINE_LOCATION,
            "ACCESS_COARSE_LOCATION" to Manifest.permission.ACCESS_COARSE_LOCATION,
            "CAMERA" to Manifest.permission.CAMERA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += "POST_NOTIFICATIONS" to Manifest.permission.POST_NOTIFICATIONS
        }
        return permissions.associate { (label, permission) ->
            label to (ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED)
        }
    }

    private fun Long.toIsoInstant(): String =
        Instant.ofEpochMilli(this).toString()
}
