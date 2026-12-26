package br.com.tlmacedo.meuponto.presentation.components.botoes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/** Acima desta escala de fonte o texto e os botões deixam de caber lado a lado em 360dp: a barra empilha. */
internal const val LIMITE_FONTE_BARRA = 1.3f

/**
 * Texto da contagem de alterações: "1 alteração não salva" ou "N alterações não salvas".
 * Função pura, usada pela barra e pelos testes.
 */
fun textoAlteracoesNaoSalvas(res: Resources, quantidade: Int): String =
    res.getQuantityString(R.plurals.comp_alteracoes_nao_salvas, formaPlural(quantidade), quantidade)

/**
 * Barra fixa de salvar no rodapé de uma tela de edição (padrão de salvar do app, C-92). Use no `bottomBar` do
 * Scaffold. Aparece SÓ quando [quantidade] > 0 (desliza de baixo) e some depois de salvar, quando o estado volta a
 * ter zero alterações.
 *
 * Esquerda: "**N alterações** não salvas"; direita: [BotaoTexto] "Descartar" e [BotaoPrincipal] "Salvar".
 * [podeSalvar] falso (algum campo inválido) desabilita só o Salvar; o erro aparece no próprio campo. Com fonte
 * grande (escala > 1.3) o texto fica numa linha e os botões na de baixo, alinhados à direita.
 *
 * Insets: o fundo se estende sob a barra de navegação e acompanha o teclado (`imePadding`). Dentro do
 * `ThemedScaffold` o padding da navegação já é aplicado por ele e consumido, então não duplica.
 */
@Composable
fun BarraSalvar(
    quantidade: Int,
    salvando: Boolean,
    podeSalvar: Boolean,
    onDescartar: () -> Unit,
    onSalvar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = quantidade > 0,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier,
    ) {
        BarraDeAcoes {
            ConteudoDaBarra(
                texto = { TextoDaContagem(quantidade) },
                acoes = {
                    BotaoTexto(texto = stringResource(R.string.comp_descartar), onClick = onDescartar, enabled = !salvando)
                    BotaoSalvarComProgresso(salvando = salvando, habilitado = podeSalvar, onClick = onSalvar)
                },
            )
        }
    }
}

/**
 * Variante de criação: sempre visível, só com o botão principal largo (ex.: "Criar versão", "Criar emprego").
 * [habilitado] falso enquanto o formulário não for válido.
 */
@Composable
fun BarraCriar(
    texto: String,
    habilitado: Boolean,
    salvando: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BarraDeAcoes(modifier = modifier) {
        BotaoPrincipal(
            texto = if (salvando) stringResource(R.string.comp_salvando) else texto,
            onClick = onClick,
            enabled = habilitado && !salvando,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Fundo `surfaceContainerHighest`, divisor superior sutil e insets de navegação e teclado. */
@Composable
private fun BarraDeAcoes(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { conteudo() }
    }
}

/** Texto e ações lado a lado; com fonte grande, o texto em cima e as ações embaixo, à direita. */
@Composable
private fun ConteudoDaBarra(texto: @Composable () -> Unit, acoes: @Composable () -> Unit) {
    if (LocalDensity.current.fontScale > LIMITE_FONTE_BARRA) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            texto()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) { acoes() }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f)) { texto() }
            acoes()
        }
    }
}

/** "**N alterações** não salvas": a contagem em destaque e o resto em texto apagado, como região viva. */
@Composable
private fun TextoDaContagem(quantidade: Int) {
    val completo = textoAlteracoesNaoSalvas(LocalContext.current.resources, quantidade)
    // A contagem ("1 alteração" / "N alterações") é o trecho em negrito; "não salva(s)" completa a frase.
    val negrito = completo.substringBefore(" não ")
    val resto = completo.removePrefix(negrito)
    Text(
        text = buildAnnotatedString {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            append(negrito)
            pop()
            append(resto)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Botão Salvar com indicador de progresso no lugar do texto enquanto grava. */
@Composable
private fun BotaoSalvarComProgresso(salvando: Boolean, habilitado: Boolean, onClick: () -> Unit) {
    if (salvando) {
        BotaoPrincipal(texto = stringResource(R.string.comp_salvando), onClick = {}, enabled = false)
    } else {
        BotaoPrincipal(texto = stringResource(R.string.comp_salvar), onClick = onClick, enabled = habilitado)
    }
}
