package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import java.util.Locale
import kotlin.math.roundToInt
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Estilo do valor digitado: cor do tema e alinhamento do tipo de campo. */
@Composable
private fun estiloDoValor(alinhamento: TextAlign): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = alinhamento)

/**
 * Decoração do campo de digitação: mostra a [dica] quando vazio e alinha o valor conforme o tipo. [noTopo] põe a dica
 * na primeira linha, onde o texto começa, quando o campo vazio já tem mais de uma linha.
 */
@Composable
private fun DecoracaoDoValor(
    vazio: Boolean,
    dica: String?,
    alinhamento: TextAlign,
    campo: @Composable () -> Unit,
    noTopo: Boolean = false,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = when {
            noTopo -> Alignment.TopStart
            alinhamento == TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        },
    ) {
        if (vazio && dica != null) {
            Text(
                text = dica,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = alinhamento,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        campo()
    }
}

/**
 * Campo de texto livre. Mostra o botão de limpar quando há conteúdo. Valor à esquerda.
 * [maxLinhas] > 1 deixa o texto quebrar linha (justificativas, nomes longos com fonte grande) em vez de cortar.
 * [linhasMinimas] > 1 reserva essa altura já com o campo vazio, com o texto começando no topo, para convidar a uma
 * resposta mais longa; acompanha a fonte do aparelho e, se passar de [maxLinhas], vale também como máximo. Com 1
 * (padrão) o campo vazio tem a altura de uma linha; zero ou negativo vale como 1.
 */
@Composable
fun CampoTexto(
    valor: String,
    onValorChange: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    dica: String? = null,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    maxLinhas: Int = 1,
    linhasMinimas: Int = 1,
) {
    // O BasicTextField lança exceção com mínimo menor que 1.
    val minimo = linhasMinimas.coerceAtLeast(1)
    var focado by remember { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        focado = focado,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        acessorio = if (valor.isNotEmpty() && habilitado) {
            {
                Box(
                    modifier = Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.comp_limpar)) { onValorChange("") },
                ) { IconeDoCampo(IconesApp.Limpar, descricao = stringResource(R.string.comp_limpar)) }
            }
        } else null,
    ) {
        BasicTextField(
            value = valor,
            onValueChange = onValorChange,
            enabled = habilitado,
            singleLine = maxLinhas == 1 && minimo == 1,
            minLines = minimo,
            // O BasicTextField lança exceção se o mínimo passar do máximo.
            maxLines = maxOf(maxLinhas, minimo),
            textStyle = estiloDoValor(TextAlign.Start),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = keyboardOptions,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused },
            decorationBox = { campo -> DecoracaoDoValor(valor.isEmpty(), dica, TextAlign.Start, campo, noTopo = minimo > 1) },
        )
    }
}

/**
 * Campo numérico: teclado numérico e só aceita dígitos (letras são descartadas), por isso não há mensagem de erro
 * de "só números"; use [ajuda] para um aviso opcional. O valor é o texto de dígitos (preserva zeros à esquerda,
 * como em NSR). [maxDigitos] limita o tamanho. Valor à direita.
 */
@Composable
fun CampoNumero(
    valor: String,
    onValorChange: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    maxDigitos: Int? = null,
    dica: String? = null,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    var focado by remember { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        focado = focado,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
    ) {
        BasicTextField(
            value = valor,
            onValueChange = { novo ->
                val digitos = novo.filter(Char::isDigit).let { if (maxDigitos != null) it.take(maxDigitos) else it }
                if (digitos != valor) onValorChange(digitos)
            },
            enabled = habilitado,
            singleLine = true,
            textStyle = estiloDoValor(TextAlign.End),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused },
            decorationBox = { campo -> DecoracaoDoValor(valor.isEmpty(), dica, TextAlign.End, campo) },
        )
    }
}

/**
 * Campo de moeda: o usuário digita só os números e o valor se forma da direita para a esquerda, com milhar e duas
 * casas conforme o idioma (pt-BR `R$ 4.250,00`, en-US `$4,250.00`). O estado é em centavos; nulo = vazio.
 * Valor à direita.
 */
@Composable
fun CampoMoeda(
    centavos: Long?,
    onCentavosChange: (Long?) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    locale: Locale = localeDosCampos(),
) {
    val texto = centavos?.let { MascaraCampo.formatarMoeda(it, locale) }.orEmpty()
    var focado by remember { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        focado = focado,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
    ) {
        BasicTextField(
            // O cursor fica sempre ao final: campo mascarado.
            value = TextFieldValue(texto, TextRange(texto.length)),
            onValueChange = { novo ->
                // Só mover o cursor (toque) não altera o texto: não emite nada.
                if (novo.text != texto) onCentavosChange(MascaraCampo.valorMoedaDigitado(texto, novo.text))
            },
            enabled = habilitado,
            singleLine = true,
            textStyle = estiloDoValor(TextAlign.End),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused },
            decorationBox = { campo ->
                DecoracaoDoValor(texto.isEmpty(), MascaraCampo.formatarMoeda(0, locale), TextAlign.End, campo)
            },
        )
    }
}

/**
 * Campo de percentual com 2 casas, digitado da direita para a esquerda como a moeda, com sufixo "%".
 * Extensão da família para o reajuste salarial (a tela de Cargo precisa). Valor à direita.
 */
@Composable
fun CampoPercentual(
    percentual: Double?,
    onPercentualChange: (Double?) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    ajuda: String? = null,
    erro: String? = null,
    habilitado: Boolean = true,
    valorAnterior: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    locale: Locale = localeDosCampos(),
) {
    val texto = percentual?.let { MascaraCampo.formatarPercentual((it * 100).roundToInt(), locale) }.orEmpty()
    var focado by remember { mutableStateOf(false) }
    MolduraCampo(
        rotulo = rotulo,
        modifier = modifier,
        ajuda = ajuda,
        erro = erro,
        focado = focado,
        habilitado = habilitado,
        valorAnterior = valorAnterior,
        acessorio = {
            Text("%", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
    ) {
        BasicTextField(
            value = TextFieldValue(texto, TextRange(texto.length)),
            onValueChange = { novo ->
                if (novo.text != texto) {
                    onPercentualChange(MascaraCampo.basisPointsDigitado(texto, novo.text)?.let { it / 100.0 })
                }
            },
            enabled = habilitado,
            singleLine = true,
            textStyle = estiloDoValor(TextAlign.End),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused },
            decorationBox = { campo -> DecoracaoDoValor(texto.isEmpty(), MascaraCampo.formatarPercentual(0, locale), TextAlign.End, campo) },
        )
    }
}
