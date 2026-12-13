package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.com.tlmacedo.meuponto.presentation.screen.home.AvisoRegistro
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DIA = DateTimeFormatter.ofPattern("EEE, dd/MM", Locale.forLanguageTag("pt-BR"))

/**
 * Diálogo dos avisos que interrompem o registro de ponto.
 *
 * @param onPrincipal ação do botão cheio (corrigir ou confirmar).
 * @param onSecundario segunda escolha, quando o aviso oferece uma.
 * @param onCancelar desiste do registro.
 */
@Composable
fun AvisoRegistroDialog(
    aviso: AvisoRegistro,
    onPrincipal: () -> Unit,
    onSecundario: () -> Unit,
    onCancelar: () -> Unit
) {
    Dialog(onDismissRequest = onCancelar) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (aviso) {
                    is AvisoRegistro.IntervaloMinimo ->
                        ConteudoIntervaloMinimo(aviso, onPrincipal, onCancelar)
                }
            }
        }
    }
}

@Composable
private fun ConteudoIntervaloMinimo(
    aviso: AvisoRegistro.IntervaloMinimo,
    onMudar: () -> Unit,
    onCancelar: () -> Unit
) {
    val existente = aviso.conflito.ponto.dataHora
    val distancia = if (aviso.conflito.minutos == 0L) {
        "no mesmo minuto dele"
    } else {
        "a ${aviso.conflito.minutos} min dele"
    }
    Cabecalho("Ponto não registrado", MaterialTheme.colorScheme.error)
    Texto(
        "Já existe ${aviso.conflito.descricao} às ${existente.format(DateFormatters.HORA)} em " +
                "${existente.format(DIA).replace(".", "")}. O novo horário, " +
                "${aviso.tentativa.format(DateFormatters.HORA)}, fica $distancia."
    )
    Texto("São necessários pelo menos 5 minutos entre dois pontos.", secundario = true)
    Button(onClick = onMudar, modifier = Modifier.fillMaxWidth()) { Text("Mudar o horário") }
    TextButton(onClick = onCancelar) { Text("Cancelar") }
}

@Composable
private fun Cabecalho(titulo: String, cor: androidx.compose.ui.graphics.Color) {
    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = cor, modifier = Modifier.size(32.dp))
    Text(
        titulo,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Texto(texto: String, secundario: Boolean = false) {
    Text(
        texto,
        style = if (secundario) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = if (secundario) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
    )
}
