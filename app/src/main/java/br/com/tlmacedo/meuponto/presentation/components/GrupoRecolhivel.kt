package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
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

/** Moldura do [CartaoDeGrupos]: a dos grupos de Configurações ou a dos cartões neutros das telas de lista. */
@Composable
private fun MolduraDoCartao(modifier: Modifier, neutra: Boolean, conteudo: @Composable () -> Unit) {
    if (neutra) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier,
            content = conteudo,
        )
    } else {
        ThemedOutlinedSurface(modifier = modifier) { conteudo() }
    }
}

/**
 * Um só cartão para vários [GrupoRecolhivel], com a divisória fina entre eles posta automaticamente. Filho que
 * não desenha nada (grupo condicional ausente) não gera divisória.
 *
 * [entreCartoesNeutros]: em telas de lista, onde o grupo fica ao lado de cartões neutros ([CartaoNeutro]), o cartão
 * usa o mesmo fundo e a mesma borda deles, para a tela não ter dois estilos de cartão.
 */
@Composable
internal fun CartaoDeGrupos(
    modifier: Modifier = Modifier,
    entreCartoesNeutros: Boolean = false,
    conteudo: @Composable () -> Unit,
) {
    val cor = corDoDivisor()
    // Posições das divisórias: escritas no posicionamento e lidas no desenho.
    var cortes by remember { mutableStateOf(emptyList<Int>()) }
    MolduraDoCartao(modifier.fillMaxWidth(), entreCartoesNeutros) {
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
            // Dentro de rolagem horizontal a largura vem sem limite: usa a do filho mais largo em vez de falhar.
            val largura = if (restricoes.hasBoundedWidth) restricoes.maxWidth else grupos.maxOfOrNull { it.width } ?: 0
            layout(largura, altura) {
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
 * Cabeçalho: ícone em `acentoSecundario()`, título, [resumo] (só fechado, salvo com
 * [resumoQuandoAberto]), "• N alterações" quando
 * [alteracoesPendentes] > 0 (aberto ou fechado; o salvar é um só por tela) e seta. Com fonte de 1,6× ou mais o
 * ícone some para o texto respirar; o [resumo] continua, porque em formulários e em Backup ele traz o estado do
 * grupo (quem só lista os itens, como o menu de Configurações, passa `null` nessa fonte). [linhasDoResumo] limita
 * o resumo quando ele é só uma lista. [resumoQuandoAberto] mantém o resumo também com o grupo aberto, para quando
 * ele é a identificação do grupo (data da versão, contagem de diferenças) e não uma prévia do conteúdo.
 * [indicador] desenha, antes da seta, um aviso que precisa aparecer com o grupo fechado (ex.: divergência).
 *
 * Leitor de tela: o cabeçalho é um botão só, com o estado (expandido ou recolhido) e a ação no rótulo do toque; a
 * seta não tem descrição própria, para o título não ser lido duas vezes.
 *
 * O conteúdo aberto usa [SubitensComLinhaGuia] e cada filho aplica os próprios 16dp horizontais, para o texto
 * alinhar ao título com fonte normal: [ItemDeGrupo] já os aplica, campos e textos soltos vão em [CamposDoGrupo].
 * Entre 1,3× e 1,6× o recuo já está reduzido e o ícone do cabeçalho ainda aparece, então o conteúdo começa antes
 * do título.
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
    linhasDoResumo: Int = Int.MAX_VALUE,
    resumoQuandoAberto: Boolean = false,
    indicador: (@Composable () -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val acao = stringResource(if (expandido) R.string.config_recolher else R.string.config_expandir, titulo)
    val muitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    val estado = stringResource(if (expandido) R.string.config_expandido else R.string.config_recolhido)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClickLabel = acao, onClick = onAlternar)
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
                if ((!expandido || resumoQuandoAberto) && !resumo.isNullOrBlank()) {
                    Text(
                        text = resumo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = linhasDoResumo,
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
            if (indicador != null) {
                indicador()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = null,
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

/** Margem interna do [ItemDeGrupo]; dentro de [CamposDoGrupo] a horizontal já vem do corpo e não se repete. */
private val LocalMargemDoItem = staticCompositionLocalOf { PaddingValues(horizontal = 16.dp, vertical = 12.dp) }

/** Corpo de um grupo de formulário: campos, chaves e textos com a margem do cabeçalho e respiro em cima e embaixo. */
@Composable
internal fun CamposDoGrupo(conteudo: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalMargemDoItem provides PaddingValues(vertical = 8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = conteudo,
        )
    }
}

/**
 * Linha de item de um grupo, a única do app: [icone] opcional (some com fonte de 1,3× ou mais), título,
 * [descricao] e, em [fim], o que vai à direita (seta, contador, chave, rádio).
 *
 * Quando a linha inteira é o alvo sem ser um botão (chave ou escolha), o `toggleable`/`selectable` vai em
 * [modifier], que envolve a linha toda; a chave usa [ItemDeChave]. [recuo] é o degrau extra do item dependente
 * (dentro do alvo de toque de [onClick]). [valorAnterior] marca a alteração não salva (C-92) com o ponto antes do
 * título e "antes ..." abaixo. Com [enabled] falso, ícone, título, descrição e [valor] ficam apagados junto com o
 * controle, para a linha não parecer ativa. [abaixo] recebe controles que descem para baixo do texto.
 *
 * [valor] é o valor em texto da linha ("Autorizado", "Abrir"): use-o em vez de um [Text] em [fim], porque a posição
 * é decidida aqui (C-108). Em linha com [icone] ele fica sempre abaixo da descrição, para não espremer o título;
 * com fonte de 1,3× ou mais (ícone escondido) também; sem ícone e com fonte normal, à direita, antes de [fim].
 */
@Composable
internal fun ItemDeGrupo(
    titulo: String,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    icone: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    recuo: Dp = 0.dp,
    enabled: Boolean = true,
    valorAnterior: String? = null,
    valor: String? = null,
    abaixo: (@Composable () -> Unit)? = null,
    fim: @Composable (RowScope.() -> Unit)? = null,
) {
    val fonteGrande = LocalAdaptiveInfo.current.isLargeFont
    val valorEmbaixo = icone != null || fonteGrande
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(LocalMargemDoItem.current)
            .padding(start = recuo),
    ) {
        // O ícone do item some já a 1,3×, junto com a redução do recuo: entre 1,3× e 1,6× ele tirava largura do
        // título e as palavras quebravam no meio.
        if (icone != null && !fonteGrande) {
            IconeDeGrupo(icone, enabled)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (valorAnterior != null) PontoDeNaoSalvo()
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alfaDoItem(enabled)),
                )
            }
            if (descricao != null) {
                Text(
                    text = descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alfaDoItem(enabled)),
                )
            }
            if (valorAnterior != null) {
                Text(
                    text = stringResource(R.string.comp_antes, valorAnterior),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (valor != null && valorEmbaixo) ValorDoItem(valor, enabled)
            abaixo?.invoke()
        }
        if (valor != null && !valorEmbaixo) {
            Spacer(modifier = Modifier.width(8.dp))
            ValorDoItem(valor, enabled)
        }
        if (fim != null) {
            Spacer(modifier = Modifier.width(8.dp))
            fim()
        }
    }
}

/** Valor em texto neutro do [ItemDeGrupo], o mesmo estilo embaixo ou à direita. */
@Composable
private fun ValorDoItem(valor: String, enabled: Boolean) {
    Text(
        text = valor,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alfaDoItem(enabled)),
    )
}

/** Ícone de 22dp seguido de 12dp: o título começa no mesmo ponto do recuo de [SubitensComLinhaGuia]. */
@Composable
private fun IconeDeGrupo(icone: ImageVector, enabled: Boolean = true) {
    Icon(
        imageVector = icone,
        contentDescription = null,
        tint = acentoSecundario().copy(alpha = alfaDoItem(enabled)),
        modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
}

/** Opacidade do conteúdo de uma linha desabilitada (a mesma do Material 3 para conteúdo desabilitado). */
private fun alfaDoItem(enabled: Boolean): Float = if (enabled) 1f else 0.38f
