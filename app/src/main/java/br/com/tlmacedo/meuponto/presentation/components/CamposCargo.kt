package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
private fun alinhadoADireita() = LocalTextStyle.current.copy(textAlign = TextAlign.End)

/**
 * Campo de moeda pt-BR digitado da direita para a esquerda. O estado é em
 * centavos; nulo = campo vazio. O cursor fica sempre ao final (campo mascarado).
 */
@Composable
fun CampoMoeda(
    centavos: Long?,
    onCentavosChange: (Long?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next
) {
    val texto = centavos?.let(MascaraCampo::formatarMoeda).orEmpty()
    OutlinedTextField(
        value = TextFieldValue(texto, TextRange(texto.length)),
        onValueChange = { novo ->
            val semDigitos = novo.text.none(Char::isDigit)
            val valor = MascaraCampo.centavosDe(novo.text)
            val apagando = novo.text.length < texto.length
            onCentavosChange(if (semDigitos || (apagando && valor == 0L)) null else valor)
        },
        label = { Text(label, maxLines = 1) },
        textStyle = alinhadoADireita(),
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        modifier = modifier
    )
}

/**
 * Campo de percentual com 2 casas, alinhado à direita e com sufixo "%".
 * Exibe o percentual arredondado; ao digitar, emite exatamente o digitado.
 */
@Composable
fun CampoPercentual(
    percentual: Double?,
    onPercentualChange: (Double?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    imeAction: ImeAction = ImeAction.Next
) {
    val texto = percentual
        ?.let { MascaraCampo.formatarPercentual((it * 100).roundToInt()) }
        .orEmpty()
    OutlinedTextField(
        value = TextFieldValue(texto, TextRange(texto.length)),
        onValueChange = { novo ->
            val semDigitos = novo.text.none(Char::isDigit)
            val basisPoints = MascaraCampo.basisPointsDe(novo.text)
            val apagando = novo.text.length < texto.length
            onPercentualChange(
                if (semDigitos || (apagando && basisPoints == 0)) null else basisPoints / 100.0
            )
        },
        label = { Text(label, maxLines = 1) },
        suffix = { Text("%") },
        textStyle = alinhadoADireita(),
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        modifier = modifier
    )
}

/**
 * Campo de data somente leitura, alinhado à direita, cujo campo inteiro abre
 * o calendário (uma camada transparente captura o toque, porque um campo
 * `readOnly` consome o clique e o `clickable` externo só responderia no ícone).
 */
@Composable
fun CampoData(
    data: LocalDate?,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = data?.format(FORMATO_DATA).orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1) },
            textStyle = alinhadoADireita(),
            singleLine = true,
            isError = isError,
            supportingText = supportingText?.let { { Text(it) } },
            trailingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClickLabel = "Selecionar data", onClick = onClick)
        )
    }
}
