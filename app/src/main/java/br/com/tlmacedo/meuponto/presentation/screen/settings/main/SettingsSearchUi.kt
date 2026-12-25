// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsSearchUi.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

@Composable
private fun SettingsSearchStartState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = IconesApp.Buscar,
            contentDescription = null,
            tint = acentoSecundario(),
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = stringResource(R.string.config_digite_para_buscar_uma_configuracao),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.config_voce_pode_procurar_por_uma_tela),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun SettingsSearchSuggestionsSection(
    results: List<SettingsSearchResult>,
    modifier: Modifier = Modifier
) {
    val sugestoes = listOf(
        stringResource(R.string.config_gerenciar_dados),
        stringResource(R.string.config_configuracao_de_jornada),
        stringResource(R.string.config_notificacoes),
        stringResource(R.string.config_espelho_de_ponto),
        stringResource(R.string.config_chamados_e_suporte)
    ).mapNotNull { title ->
        results.firstOrNull { it.title == title }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSearchHeader(
            title = stringResource(R.string.config_sugestoes_rapidas),
            subtitle = stringResource(R.string.config_toque_em_uma_configuracao_comum_ou)
        )

        // Um só cartão neutro com as sugestões separadas por linha fina.
        CartaoBusca {
            sugestoes.forEachIndexed { i, result ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSearchResultRow(result = result)
            }
        }
    }
}

@Composable
internal fun SettingsSearchResultsSection(
    query: String,
    results: List<SettingsSearchResult>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rankedResults = rankSettingsSearchResults(results, query)
    val groupedResults = rankedResults.groupBy { it.group }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSearchHeader(
            title = if (rankedResults.isEmpty()) stringResource(R.string.config_nenhum_resultado) else stringResource(R.string.config_resultados),
            subtitle = if (rankedResults.isEmpty()) {
                stringResource(R.string.config_nao_encontrei_configuracoes_para, query.trim())
            } else {
                stringResource(
                    R.string.config_resultados_para,
                    pluralStringResource(
                        R.plurals.config_resultado,
                        formaPlural(rankedResults.size),
                        rankedResults.size,
                    ),
                    query.trim(),
                )
            }
        )

        if (rankedResults.isEmpty()) {
            SettingsSearchEmptyState(query = query, onClear = onClear)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                groupedResults.forEach { (group, groupResults) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = group.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        // Um cartão por grupo, com linhas finas entre os resultados.
                        CartaoBusca {
                            groupResults.forEachIndexed { i, result ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsSearchResultRow(result = result)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Cartão neutro padrão da busca (mesmo modelo do CartaoDoAno): superfície alta, borda fina, sem cor de marca. */
@Composable
private fun CartaoBusca(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) { Column { conteudo() } }
}

@Composable
private fun SettingsSearchHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSearchResultRow(
    result: SettingsSearchResult,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { result.onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Ícone em círculo neutro, com o acento secundário do tema.
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = result.icon,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                // Fonte grande: o título quebra em vez de ser cortado.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = result.breadcrumb,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = result.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = IconesApp.Seguir,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSearchEmptyState(
    query: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    CartaoBusca(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconesApp.Buscar,
                        contentDescription = null,
                        tint = acentoSecundario(),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.config_nada_encontrado),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.config_tente_buscar_por_uma_palavra_mais),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            BotaoSecundario(texto = stringResource(R.string.config_limpar_busca), onClick = onClear)
        }
    }
}
