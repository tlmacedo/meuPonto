// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/AppTheme.kt
package br.com.tlmacedo.meuponto.presentation.theme
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R

enum class AppTheme(
    val key: String,
    @StringRes val titulo: Int,
    @StringRes val subtitulo: Int,
    val isPremium: Boolean = false
) {
    LIGHT(
        key = "light",
        titulo = R.string.tema_claro,
        subtitulo = R.string.tema_claro_desc
    ),

    DARK(
        key = "dark",
        titulo = R.string.tema_escuro,
        subtitulo = R.string.tema_escuro_desc
    ),

    LIGHT_PREMIUM(
        key = "light_premium",
        titulo = R.string.tema_claro_premium,
        subtitulo = R.string.tema_claro_premium_desc,
        isPremium = true
    ),

    DARK_PREMIUM(
        key = "dark_premium",
        titulo = R.string.tema_escuro_premium,
        subtitulo = R.string.tema_escuro_premium_desc,
        isPremium = true
    ),

    DARKULA(
        key = "darkula",
        titulo = R.string.tema_darkula,
        subtitulo = R.string.tema_darkula_desc
    ),

    AMOLED_DARK(
        key = "amoled_dark",
        titulo = R.string.tema_amoled,
        subtitulo = R.string.tema_amoled_desc,
        isPremium = true
    ),

    SYSTEM(
        key = "system",
        titulo = R.string.tema_sistema,
        subtitulo = R.string.tema_sistema_desc
    );

    companion object {
        val todos get() = entries

        fun fromKey(key: String?): AppTheme {
            return when (key) {

                // 🔁 Compatibilidade com versões antigas
                "sidia" -> LIGHT
                "sidia_dark" -> DARK
                "sidia_premium_dark" -> DARK_PREMIUM

                // ✅ Novos temas
                else -> entries.firstOrNull { it.key == key } ?: SYSTEM
            }
        }
    }
}