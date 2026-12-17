// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.ui.graphics.vector.ImageVector
import java.text.Normalizer

internal data class SettingsSearchResult(
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val id: String = "$group/$title",
    val screen: String = title,
    val section: String? = null,
    val keywords: List<String> = emptyList(),
    /** Valor atual preenchido pelo usuário para este item (ex: "20 min", "João"), se houver. */
    val value: String? = null,
    val onClick: () -> Unit
) {
    val breadcrumb: String
        get() = listOfNotNull(group, screen, section)
            .distinct()
            .joinToString(" › ")
}

internal fun rankSettingsSearchResults(
    results: List<SettingsSearchResult>,
    query: String,
): List<SettingsSearchResult> = results
    .mapNotNull { result ->
        val score = result.relevanceScore(query)
        if (score > 0) result to score else null
    }
    .sortedWith(
        compareByDescending<Pair<SettingsSearchResult, Int>> { it.second }
            .thenBy { it.first.group }
            .thenBy { it.first.title }
    )
    .distinctBy { it.first.id }
    .map { it.first }

internal fun SettingsSearchResult.relevanceScore(query: String): Int {
    val normalizedQuery = query.normalizarBuscaConfiguracoes()
    if (normalizedQuery.isBlank()) return 0

    val normalizedTitle = title.normalizarBuscaConfiguracoes()
    val normalizedScreen = screen.normalizarBuscaConfiguracoes()
    val normalizedSection = section.orEmpty().normalizarBuscaConfiguracoes()
    val normalizedSubtitle = subtitle.normalizarBuscaConfiguracoes()
    val normalizedValue = value.orEmpty().normalizarBuscaConfiguracoes()
    val normalizedKeywords = keywords
        .joinToString(" ")
        .normalizarBuscaConfiguracoes()

    return when {
        normalizedTitle == normalizedQuery -> 1_000
        normalizedTitle.startsWith(normalizedQuery) -> 900
        normalizedTitle.contains(normalizedQuery) -> 800
        normalizedValue.isNotBlank() && normalizedValue.contains(normalizedQuery) -> 750
        normalizedSection.contains(normalizedQuery) -> 700
        normalizedScreen.contains(normalizedQuery) -> 600
        normalizedKeywords.contains(normalizedQuery) -> 500
        normalizedSubtitle.contains(normalizedQuery) -> 400
        else -> 0
    }
}


internal fun String.normalizarBuscaConfiguracoes(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

    return normalized.lowercase().trim()
}
