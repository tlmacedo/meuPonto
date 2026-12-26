package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import java.util.Locale
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Idioma atual do app, lido da configuração; as funções puras recebem este [Locale]. */
@Composable
internal fun localeDosCampos(): Locale = LocalConfiguration.current.locales[0]

/**
 * Moldura comum da família de campos padrão (C-87): rótulo SEMPRE acima, fora da caixa; caixa de no mínimo 52dp
 * (cresce com fonte grande), raio do tema, borda neutra fina e borda de 2dp em destaque com foco; ajuda ou erro
 * abaixo.
 *
 * [valorAnterior] (texto já formatado do valor salvo) marca o campo como "não salvo" (padrão de salvar, C-92): borda
 * de 2dp em `onSurface` (neutra, sem verde nem vermelho), ponto antes do rótulo, rótulo em `onSurface` e, abaixo do
 * campo, "antes <valorAnterior>". Erro e foco têm precedência sobre a borda de "não salvo". Nulo = sem marca.
 *
 * Quando [aoClicar] é informado (data, período, hora, duração, seleção), o campo inteiro é clicável, inclusive o
 * rótulo, com `Role.Button` e uma só ação de acessibilidade.
 */
@Composable
internal fun MolduraCampo(
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    focado: Boolean = false,
    habilitado: Boolean = true,
    aoClicar: (() -> Unit)? = null,
    descricaoDaAcao: String? = null,
    valorAnterior: String? = null,
    acessorio: (@Composable () -> Unit)? = null,
    conteudo: @Composable () -> Unit,
) {
    val formaDaCaixa = MaterialTheme.shapes.small
    val corDaBorda = when {
        erro != null -> MaterialTheme.colorScheme.error
        focado -> MaterialTheme.colorScheme.primary
        valorAnterior != null -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.outline
    }
    val larguraDaBorda = if (erro != null || focado || valorAnterior != null) 2.dp else 1.dp
    // Leitor de tela: o estado "alterado, antes X" vai junto do rótulo e do valor.
    val descricaoDoEstado = valorAnterior?.let { stringResource(R.string.comp_alterado_antes, it) }

    val comportamento = if (aoClicar != null) {
        Modifier
            .clip(formaDaCaixa)
            .clickable(enabled = habilitado, role = Role.Button, onClickLabel = descricaoDaAcao, onClick = aoClicar)
            .semantics { descricaoDoEstado?.let { stateDescription = it } }
    } else {
        // Campo editável: um só nó de acessibilidade com rótulo, valor e mensagem.
        Modifier.semantics(mergeDescendants = true) {
            erro?.let { error(it) }
            descricaoDoEstado?.let { stateDescription = it }
        }
    }

    Column(
        modifier = modifier
            .alpha(if (habilitado) 1f else 0.5f)
            .then(comportamento),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        ) {
            if (valorAnterior != null) PontoDeNaoSalvo()
            Text(
                text = rotulo,
                style = MaterialTheme.typography.labelLarge,
                color = if (valorAnterior != null) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .border(BorderStroke(larguraDaBorda, corDaBorda), formaDaCaixa)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { conteudo() }
            acessorio?.invoke()
        }
        val mensagem = erro ?: ajuda
        if (mensagem != null) {
            Text(
                text = mensagem,
                style = MaterialTheme.typography.bodySmall,
                color = if (erro != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
        if (valorAnterior != null) {
            Text(
                text = stringResource(R.string.comp_antes, valorAnterior),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}

/** Ponto neutro (`onSurface`, 7dp) que antecede o rótulo de um item com alteração não salva. */
@Composable
fun PontoDeNaoSalvo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .size(7.dp)
            .background(MaterialTheme.colorScheme.onSurface, CircleShape),
    )
}

/** Ícone do tipo de campo (22dp, catálogo [br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp]). */
@Composable
internal fun IconeDoCampo(icone: ImageVector, descricao: String? = null) {
    Icon(
        imageVector = icone,
        contentDescription = descricao,
        tint = acentoSecundario(),
        modifier = Modifier.size(22.dp),
    )
}
