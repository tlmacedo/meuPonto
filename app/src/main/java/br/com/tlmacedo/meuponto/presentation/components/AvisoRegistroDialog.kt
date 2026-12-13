package br.com.tlmacedo.meuponto.presentation.components

import java.time.LocalDate
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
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

                    is AvisoRegistro.DataDivergente ->
                        ConteudoDataDivergente(aviso, onPrincipal, onCancelar)

                    is AvisoRegistro.DiaSeguinte ->
                        ConteudoDiaSeguinte(aviso, onPrincipal, onSecundario, onCancelar)

                    is AvisoRegistro.DatasNoLote ->
                        ConteudoDatasNoLote(aviso, onPrincipal, onCancelar)

                    is AvisoRegistro.DataFutura -> ConteudoDataFutura(aviso, onCancelar)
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
private fun ConteudoDataDivergente(
    aviso: AvisoRegistro.DataDivergente,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    Cabecalho("Data diferente no comprovante", MaterialTheme.appColors.warning)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CaixaData("Tela", aviso.dataTela, aviso.dataTela, destaque = false, modifier = Modifier.weight(1f))
        CaixaData("Comprovante", aviso.dataComprovante, aviso.dataTela, destaque = true, modifier = Modifier.weight(1f))
    }
    val hora = aviso.hora?.let { "Hora lida: ${it.format(DateFormatters.HORA)}. " }.orEmpty()
    Texto(hora + "Confira a foto antes de confirmar.", secundario = true)
    Button(onClick = onConfirmar, modifier = Modifier.fillMaxWidth()) {
        Text("Registrar em ${diaMes(aviso.dataComprovante, aviso.dataTela)}", textAlign = TextAlign.Center)
    }
    TextButton(onClick = onCancelar) { Text("Cancelar") }
}

@Composable
private fun ConteudoDiaSeguinte(
    aviso: AvisoRegistro.DiaSeguinte,
    onSaida: () -> Unit,
    onPontoDoDia: () -> Unit,
    onCancelar: () -> Unit
) {
    Cabecalho("Comprovante do dia seguinte", MaterialTheme.appColors.warning)
    val hora = aviso.hora?.let { ", ${it.format(DateFormatters.HORA)}" }.orEmpty()
    Texto(
        "O comprovante é de ${aviso.dataComprovante.format(DIA).replace(".", "")}$hora e a tela " +
                "está em ${aviso.dataTela.format(DIA).replace(".", "")}."
    )
    Button(onClick = onSaida, modifier = Modifier.fillMaxWidth()) {
        Text("Saída da jornada de ${diaMes(aviso.dataTela, aviso.dataComprovante)}", textAlign = TextAlign.Center)
    }
    OutlinedButton(onClick = onPontoDoDia, modifier = Modifier.fillMaxWidth()) {
        Text("Ponto do dia ${diaMes(aviso.dataComprovante, aviso.dataTela)}", textAlign = TextAlign.Center)
    }
    TextButton(onClick = onCancelar) { Text("Cancelar") }
}

@Composable
private fun ConteudoDatasNoLote(
    aviso: AvisoRegistro.DatasNoLote,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    Cabecalho("Datas diferentes nos comprovantes", MaterialTheme.appColors.warning)
    Texto("Estas datas não são a do dia aberto na tela:")
    Texto(aviso.datas.joinToString("\n") { diaCompleto(it, LocalDate.now()) })
    Texto("Cada ponto entra na data lida no seu comprovante.", secundario = true)
    Button(onClick = onConfirmar, modifier = Modifier.fillMaxWidth()) {
        Text("Registrar nas datas lidas", textAlign = TextAlign.Center)
    }
    TextButton(onClick = onCancelar) { Text("Cancelar") }
}

@Composable
private fun ConteudoDataFutura(aviso: AvisoRegistro.DataFutura, onEntendi: () -> Unit) {
    Cabecalho("Data no futuro", MaterialTheme.appColors.warning)
    Texto(
        "O comprovante informa ${aviso.dataComprovante.format(DateFormatters.DATA)}, que ainda não " +
                "chegou. A leitura da data parece errada."
    )
    Button(onClick = onEntendi, modifier = Modifier.fillMaxWidth()) { Text("Entendi") }
}

/** "sáb, 13/12", com o ano quando ele não é o de [referencia]. */
private fun diaCompleto(data: LocalDate, referencia: LocalDate): String =
    data.format(DIA).replace(".", "") + if (data.year == referencia.year) "" else "/${data.year}"

@Composable
private fun CaixaData(rotulo: String, data: LocalDate, referencia: LocalDate, destaque: Boolean, modifier: Modifier) {
    val borda = if (destaque) MaterialTheme.appColors.warning else MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, borda)
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Texto(rotulo, secundario = true)
            Text(
                diaCompleto(data, referencia),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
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
