// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/ChamadoRelato.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

/**
 * Representa o conteúdo do arquivo relato.json embutido nos ZIPs de saída
 * (usuário → equipe de suporte). Substitui o antigo relato.txt com estrutura
 * JSON rica, facilitando triagem automática e resolução de chamados.
 */
data class RelatoSaida(
    /** Dados do chamado e conteúdo digitado pelo usuário. */
    val chamado: ChamadoRelato,
    /** Informações do usuário. */
    val usuario: UsuarioRelato,
    /** Versão e build do aplicativo. */
    val app: AppRelato,
    /** Hardware do dispositivo — coletado automaticamente. */
    val dispositivo: DispositivoRelato,
    /** Versão do Android — coletada automaticamente. */
    val android: AndroidRelato,
    /** Informações de sistema e ambiente — coletadas automaticamente. */
    val sistema: SistemaRelato
)

/** Dados do chamado: identificação + conteúdo digitado pelo usuário. */
data class ChamadoRelato(
    val identificador: String,
    val tipo: String,               // e.g. CHAMADO_USUARIO
    val tipoLabel: String,          // e.g. "Abertura" / "Resposta do usuário"
    val sequencia: Int,
    val criadoEm: String,           // ISO-8601
    val titulo: String,
    val categoria: String,          // enum name, e.g. "BUG"
    val categoriaLabel: String,     // e.g. "Erro / Bug"
    val prioridade: String,         // enum name, e.g. "ALTA"
    val prioridadeLabel: String,    // e.g. "Alta"
    val descricao: String,
    val passosParaReproduzir: String?,
    val empregoId: Long?
)

/** Dados do usuário que abriu o chamado. */
data class UsuarioRelato(
    val nome: String,
    val email: String
)

/** Informações do aplicativo (build). */
data class AppRelato(
    val versao: String,             // BuildConfig.VERSION_NAME
    val codigoVersao: Int,          // BuildConfig.VERSION_CODE
    val buildType: String,          // BuildConfig.BUILD_TYPE
    val applicationId: String,      // BuildConfig.APPLICATION_ID
    val instaladoEm: String? = null,
    val atualizadoEm: String? = null
)

/** Informações do hardware do dispositivo — coletadas via `Build`. */
data class DispositivoRelato(
    val fabricante: String,                     // Build.MANUFACTURER
    val modelo: String,                          // Build.MODEL
    val produto: String,                         // Build.PRODUCT
    val marca: String,                           // Build.BRAND
    val hardware: String,                        // Build.HARDWARE
    val placa: String,                           // Build.BOARD
    val fingerprint: String,                     // Build.FINGERPRINT
    val arquiteturasSuportadas: List<String>,    // Build.SUPPORTED_ABIS.toList()
    val device: String? = null,
    val bootloader: String? = null,
    val display: String? = null,
    val serial: String? = null,
    val propriedadesSistema: Map<String, String>? = null // Novas propriedades coletadas via getprop
)

/** Informações da versão do Android — coletadas via `Build.VERSION`. */
data class AndroidRelato(
    val versao: String,             // Build.VERSION.RELEASE
    val nivelApi: Int,              // Build.VERSION.SDK_INT
    val codinome: String,           // Build.VERSION.CODENAME
    val patchSeguranca: String?,    // Build.VERSION.SECURITY_PATCH (API 23+)
    val buildId: String? = null,
    val incremental: String? = null
)

/**
 * Informações do ambiente de sistema — coletadas automaticamente via APIs do Android.
 * Campos nullable indicam que a coleta pode falhar (permissões, hardware ausente, etc.).
 */
data class SistemaRelato(
    val locale: String,                     // Locale.getDefault().toLanguageTag()
    val idioma: String,                     // Locale.getDefault().displayLanguage
    val pais: String,                       // Locale.getDefault().displayCountry
    val fusoHorario: String,               // TimeZone.getDefault().id
    val larguraTela: Int,                   // DisplayMetrics.widthPixels
    val alturaTela: Int,                    // DisplayMetrics.heightPixels
    val densidadeTela: Float,              // DisplayMetrics.density
    val memoriaDisponivelMb: Long?,        // ActivityManager.MemoryInfo.availMem / 1024 / 1024
    val memoriaTotalMb: Long?,             // ActivityManager.MemoryInfo.totalMem / 1024 / 1024
    val armazenamentoDisponivelMb: Long?,  // StatFs(dataDir).availableBytes / 1024 / 1024
    val redeConectada: Boolean?,           // ConnectivityManager.activeNetwork != null
    val tipoRede: String?,                 // "wifi" | "mobile" | "ethernet" | "outro" | null
    val nivelBateria: Int?,                // 0–100 via BatteryManager ou ACTION_BATTERY_CHANGED
    val bateriaCargando: Boolean?,         // true se carregando/cheio
    val modoEconomiaEnergia: Boolean? = null,
    val notificacoesHabilitadas: Boolean? = null,
    val alarmeExatoDisponivel: Boolean? = null,
    val permissoes: Map<String, Boolean>? = null
)
