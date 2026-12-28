package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Etiqueta de teste da miniatura do logotipo, que não tem texto nem descrição para o leitor de tela. */
internal const val TAG_MINIATURA_LOGOTIPO = "miniatura_logotipo"

/**
 * Linha do logotipo em "Dados da empresa" (C-113): a miniatura ocupa o lugar do ícone e o texto é um [ItemDeGrupo],
 * para ter o mesmo estilo das outras linhas. A miniatura é conteúdo, não decoração: ao contrário do ícone das
 * linhas, continua visível com fonte grande.
 *
 * [valorAnterior] marca a alteração não salva (C-92) abaixo da descrição e antes das ações.
 * A descrição fala só das telas: o logotipo vai para a barra superior, os cartões de emprego e o widget, não para
 * PDF nem relatório.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinhaDoLogotipo(
    logo: String?,
    valorAnterior: String?,
    onEscolher: () -> Unit,
    onRemover: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        // O respiro de cima é o mesmo do ItemDeGrupo dentro do grupo, para a miniatura alinhar ao título.
        MiniaturaDoLogotipo(logo = logo, onClick = onEscolher, modifier = Modifier.padding(top = 8.dp))
        Spacer(modifier = Modifier.width(12.dp))
        ItemDeGrupo(
            titulo = stringResource(R.string.config_logotipo_da_empresa),
            descricao = stringResource(R.string.config_aparece_no_topo_das_telas),
            modifier = Modifier.weight(1f),
            // Marca de alteração não salva (C-92) do próprio ItemDeGrupo: ponto no título e "antes ..." abaixo da
            // descrição, antes das ações, igual às outras linhas.
            valorAnterior = valorAnterior,
            abaixo = {
                // FlowRow: com fonte grande as ações descem de linha em vez de cortar o texto.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    AcaoDoLogotipo(
                        texto = stringResource(if (logo == null) R.string.config_logo_escolher else R.string.config_logo_trocar),
                        cor = MaterialTheme.colorScheme.onSurface,
                        onClick = onEscolher,
                    )
                    if (logo != null) {
                        AcaoDoLogotipo(
                            texto = stringResource(R.string.config_logo_remover),
                            cor = MaterialTheme.colorScheme.error,
                            onClick = onRemover,
                        )
                    }
                }
            },
        )
    }
}

/**
 * Quadrado de 44dp com o logotipo ou, sem ele, o ícone de empresa. Tocar abre o seletor de imagem.
 *
 * Fica fora da leitura do leitor de tela: a ação em texto ao lado ("Escolher" ou "Trocar") faz o mesmo, e anunciar
 * as duas seria repetir. O toque continua valendo para quem enxerga a miniatura.
 */
@Composable
private fun MiniaturaDoLogotipo(logo: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            // Só a etiqueta de teste sobra na árvore de acessibilidade (ver KDoc).
            .clearAndSetSemantics { testTag = TAG_MINIATURA_LOGOTIPO },
    ) {
        if (logo != null) {
            LocalImage(
                imagePath = logo,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                imageVector = IconesApp.Empresa,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Ação em texto, sem margem lateral (alinha ao título) e com 48dp de altura de toque. */
@Composable
private fun AcaoDoLogotipo(texto: String, cor: Color, onClick: () -> Unit) {
    // O alvo de toque (48dp) é a caixa; o texto fica com a própria altura, para crescer com a fonte sem cortar.
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            color = cor,
            textDecoration = TextDecoration.Underline,
        )
    }
}
