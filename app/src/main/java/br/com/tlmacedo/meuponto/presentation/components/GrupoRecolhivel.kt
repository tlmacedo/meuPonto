package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/** Degrau extra de recuo para a opção que depende de outra (ex.: formato do NSR sob "Habilitar NSR"). */
val RECUO_OPCAO_DEPENDENTE = 12.dp

/**
 * Tempo para um grupo terminar de abrir antes de rolar até ele (busca de Configurações): rolar no meio da
 * animação mostraria só o cabeçalho.
 */
const val ESPERA_DA_EXPANSAO_MS = 400L

private val ESPESSURA_DO_DIVISOR = 0.5.dp

@Composable
private fun corDoDivisor(): Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

/** Linha fina dos grupos: sob o cabeçalho aberto e entre itens. */
@Composable
internal fun DivisorDeGrupo(modifier: Modifier = Modifier) {
    HorizontalDivider(thickness = ESPESSURA_DO_DIVISOR, color = corDoDivisor(), modifier = modifier.fillMaxWidth())
}

/**
 * Um só cartão para vários [GrupoRecolhivel], com a divisória fina entre eles posta automaticamente. Filho que
 * não desenha nada (grupo condicional ausente) não gera divisória.
 */
@Composable
internal fun CartaoDeGrupos(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    val cor = corDoDivisor()
    // Posições das divisórias: escritas no posicionamento e lidas no desenho.
    var cortes by remember { mutableStateOf(emptyList<Int>()) }
    ThemedOutlinedSurface(modifier = modifier.fillMaxWidth()) {
        Layout(
            content = conteudo,
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    cortes.forEach { y ->
                        drawRect(cor, Offset(0f, y.toFloat()), Size(size.width, ESPESSURA_DO_DIVISOR.toPx()))
                    }
                },
        ) { medidas, restricoes ->
            val espessura = ESPESSURA_DO_DIVISOR.roundToPx().coerceAtLeast(1)
            val grupos = medidas.map { it.measure(restricoes.copy(minHeight = 0)) }.filter { it.height > 0 }
            val altura = grupos.sumOf { it.height } + espessura * (grupos.size - 1).coerceAtLeast(0)
            layout(restricoes.maxWidth, altura) {
                var y = 0
                val posicoes = mutableListOf<Int>()
                grupos.forEachIndexed { indice, grupo ->
                    if (indice > 0) {
                        posicoes += y
                        y += espessura
                    }
                    grupo.placeRelative(0, y)
                    y += grupo.height
                }
                cortes = posicoes
            }
        }
    }
}

/**
 * Grupo recolhível, o padrão único do app, usado dentro de um [CartaoDeGrupos].
 *
 * Cabeçalho: ícone em `acentoSecundario()`, título, [resumo] (só fechado), "• N alterações" quando
 * [alteracoesPendentes] > 0 (aberto ou fechado; o salvar é um só por tela) e seta. Com fonte de 1,6× ou mais o
 * ícone e o resumo somem para o texto respirar.
 *
 * O conteúdo aberto usa [SubitensComLinhaGuia] e cada filho aplica os próprios 16dp horizontais, para o texto
 * alinhar ao título: [ItemDeGrupo] já os aplica, campos e textos soltos vão em [CamposDoGrupo].
 */
@Composable
internal fun GrupoRecolhivel(
    titulo: String,
    icone: ImageVector,
    expandido: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
    resumo: String? = null,
    alteracoesPendentes: Int = 0,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    val estado = stringResource(if (expandido) R.string.config_expandido else R.string.config_recolhido)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .semantics { stateDescription = estado }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!muitoGrande) {
                IconeDeGrupo(icone)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!expandido && !muitoGrande && !resumo.isNullOrBlank()) {
                    Text(
                        text = resumo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (alteracoesPendentes > 0) {
                    // Sob o título (não ao lado) para não espremer o nome do grupo com fonte grande (C-92).
                    Text(
                        text = pluralStringResource(
                            R.plurals.comp_secao_alteracoes, formaPlural(alteracoesPendentes), alteracoesPendentes,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = stringResource(
                    if (expandido) R.string.config_recolher else R.string.config_expandir,
                    titulo,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        AnimatedVisibility(
            visible = expandido,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                DivisorDeGrupo()
                SubitensComLinhaGuia(
                    modifier = Modifier.fillMaxWidth(),
                    margemDoCabecalho = 16.dp,
                    folga = 6.dp,
                    conteudo = conteudo,
                )
            }
        }
    }
}

/** Corpo de um grupo de formulário: campos, chaves e textos com a margem do cabeçalho e respiro em cima e embaixo. */
@Composable
internal fun CamposDoGrupo(conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        content = conteudo,
    )
}

/**
 * Linha de item de um grupo: [icone] opcional (some com fonte de 1,6× ou mais), título, [descricao] e, em [fim],
 * o que vai à direita (seta, contador, chave).
 */
@Composable
internal fun ItemDeGrupo(
    titulo: String,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    icone: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    fim: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (icone != null && !LocalAdaptiveInfo.current.isVeryLargeFont) {
            IconeDeGrupo(icone)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (descricao != null) {
                Text(
                    text = descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (fim != null) {
            Spacer(modifier = Modifier.width(8.dp))
            fim()
        }
    }
}

/** Ícone de 22dp seguido de 12dp: o título começa no mesmo ponto do recuo de [SubitensComLinhaGuia]. */
@Composable
private fun IconeDeGrupo(icone: ImageVector) {
    Icon(imageVector = icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.width(12.dp))
}
