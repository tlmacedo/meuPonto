// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainSecoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.linhaGuiaDosSubitens
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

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
 * Todas as seções num só cartão (raio 20dp, borda neutra fina), com linhas finas entre elas.
 * A seção fechada mostra o nome dos itens que tem dentro; com fonte muito grande (≥ 1,6×) os
 * ícones e o resumo somem para o texto respirar (Proposta A, aprovada em 2026-12-16).
 */
@Composable
internal fun ConfigSecoesCard(
    secoes: List<ConfigSecao>,
    expandidas: Set<String>,
    onAlternar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            secoes.forEachIndexed { indice, secao ->
                if (indice > 0) DivisorFino()
                ConfigSecaoBloco(
                    secao = secao,
                    expandida = expandidas.contains(secao.chave),
                    onAlternar = { onAlternar(secao.chave) },
                )
            }
        }
    }
}

@Composable
private fun ConfigSecaoBloco(
    secao: ConfigSecao,
    expandida: Boolean,
    onAlternar: () -> Unit,
) {
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!muitoGrande) {
                Icon(
                    imageVector = secao.icone,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = secao.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                // Resumo só com a seção fechada: diz o que tem dentro sem precisar abrir.
                if (!expandida && !muitoGrande) {
                    Text(
                        text = secao.itens.joinToString(" · ") { it.titulo },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (expandida) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = stringResource(
                    if (expandida) R.string.config_recolher else R.string.config_expandir,
                    secao.titulo,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TAMANHO_SETA),
            )
        }

        AnimatedVisibility(
            visible = expandida,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            // Subitens recuados para mostrar a que seção pertencem (pedido do dono, 2026-12-19):
            // com ícone, o ícone do subitem fica alinhado ao texto do título da seção.
            val recuo = if (muitoGrande) RECUO_SUBITEM_SEM_ICONE else RECUO_SUBITEM
            // Linha guia do padrão único de agrupamento: liga os subitens ao ícone da seção.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .linhaGuiaDosSubitens(margemDoCabecalho = 16.dp, folga = 6.dp),
            ) {
                secao.itens.forEach { item ->
                    DivisorFino(Modifier.padding(start = 16.dp + recuo))
                    ConfigItemLinha(item = item, comIcone = !muitoGrande, recuo = recuo)
                }
            }
        }
    }
}

@Composable
private fun ConfigItemLinha(item: ConfigItem, comIcone: Boolean, recuo: Dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = item.onClick)
            .padding(start = 16.dp + recuo, end = 16.dp, top = 12.dp, bottom = 12.dp),
    ) {
        if (comIcone) {
            Icon(
                imageVector = item.icone,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = item.subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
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

@Composable
private fun DivisorFino(modifier: Modifier = Modifier) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Ícone da seção (22dp) + espaço (14dp): o subitem começa onde começa o texto do título. */
private val RECUO_SUBITEM = 36.dp
private val RECUO_SUBITEM_SEM_ICONE = 16.dp

/** Setas (abrir, expandir, recolher) um pouco menores que os ícones de conceito (padrão C-86). */
internal val TAMANHO_SETA = 20.dp
