// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.components.DivisorDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.GrupoRecolhivel
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Um item navegável de uma seção de Configurações (linha fina, sem cartão próprio). */
internal data class ConfigItem(
    val titulo: String,
    val subtitulo: String,
    val icone: ImageVector,
    val onClick: () -> Unit,
    /** Contador opcional (ex.: quantidade de cargos), mostrado numa pílula neutra antes da seta. */
    val contador: String? = null,
)

/** Uma seção recolhível; [chave] é a mesma gravada em `secoesExpandidas`. */
internal data class ConfigSecao(
    val chave: String,
    val titulo: String,
    val icone: ImageVector,
    val itens: List<ConfigItem>,
)

/**
 * Seções de menu num só [CartaoDeGrupos] (Configurações e detalhe do Emprego). A seção fechada mostra o nome
 * dos itens que tem dentro.
 */
@Composable
internal fun SecoesDeMenu(
    secoes: List<ConfigSecao>,
    expandidas: Set<String>,
    onAlternar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    CartaoDeGrupos(modifier) {
        secoes.forEach { secao ->
            GrupoRecolhivel(
                titulo = secao.titulo,
                icone = secao.icone,
                expandido = secao.chave in expandidas,
                onAlternar = { onAlternar(secao.chave) },
                // Aqui o resumo só lista os itens: some com fonte muito grande e tem no máximo 3 linhas.
                resumo = if (muitoGrande) null else secao.itens.joinToString(" · ") { it.titulo },
                linhasDoResumo = 3,
            ) {
                secao.itens.forEachIndexed { indice, item ->
                    if (indice > 0) DivisorDeGrupo()
                    ConfigItemLinha(item)
                }
            }
        }
    }
}

@Composable
private fun ConfigItemLinha(item: ConfigItem) {
    ItemDeGrupo(
        titulo = item.titulo,
        descricao = item.subtitulo,
        icone = item.icone,
        onClick = item.onClick,
    ) {
        item.contador?.let {
            ContadorNeutro(it)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = IconesApp.Avancar,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(TAMANHO_SETA),
        )
    }
}

/** Contador neutro (borda `outlineVariant`, texto `onSurfaceVariant`): nunca verde, é só informação. */
@Composable
private fun ContadorNeutro(texto: String) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Setas (abrir, expandir, recolher) um pouco menores que os ícones de conceito (padrão C-86). */
internal val TAMANHO_SETA = 20.dp
