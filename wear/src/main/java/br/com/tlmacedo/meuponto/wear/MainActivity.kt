package br.com.tlmacedo.meuponto.wear

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import br.com.tlmacedo.meuponto.wear.data.WearSyncConstants
import br.com.tlmacedo.meuponto.wear.theme.MeuPontoWearTheme
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity(), DataClient.OnDataChangedListener {

    private var dia by mutableStateOf("--/--")
    private var trabalhado by mutableStateOf("00h 00min")
    private var saldoDia by mutableStateOf("+00h 00min")
    private var banco by mutableStateOf("+00h 00min")
    private var emExpediente by mutableStateOf(false)
    private var ultimoPonto by mutableStateOf("--:--")
    private var ultimoTipo by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WearApp(
                dia = dia,
                trabalhado = trabalhado,
                saldoDia = saldoDia,
                banco = banco,
                emExpediente = emExpediente,
                ultimoPonto = ultimoPonto,
                ultimoTipo = ultimoTipo,
                onRegisterPoint = { registerPoint() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        Wearable.getDataClient(this).addListener(this)
        // CHM-20260822-D8EEE0D0: o listener só recebe mudanças FUTURAS; sem
        // isso, reabrir o app sem nenhuma mudança nova nesse meio tempo
        // mostrava os placeholders em vez do último status já conhecido
        // (o DataItem já persistido no Data Layer).
        carregarUltimoStatusConhecido()
    }

    override fun onPause() {
        super.onPause()
        Wearable.getDataClient(this).removeListener(this)
    }

    private fun carregarUltimoStatusConhecido() {
        lifecycleScope.launch {
            try {
                val dataItems = Wearable.getDataClient(this@MainActivity).dataItems.await()
                dataItems.forEach { item ->
                    if (item.uri.path == WearSyncConstants.PATH_PONTO_STATUS) {
                        aplicarStatus(DataMapItem.fromDataItem(item).dataMap)
                    }
                }
                dataItems.release()
            } catch (_: Exception) {
                // Sem estado anterior disponível: mantém os placeholders.
            }
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncConstants.PATH_PONTO_STATUS
            ) {
                aplicarStatus(DataMapItem.fromDataItem(event.dataItem).dataMap)
            }
        }
    }

    private fun aplicarStatus(dataMap: DataMap) {
        dia = dataMap.getString(WearSyncConstants.KEY_DATA, "--/--")
        trabalhado = dataMap.getString(WearSyncConstants.KEY_TRABALHADO, "00h 00min")
        saldoDia = dataMap.getString(WearSyncConstants.KEY_SALDO_DIA, "+00h 00min")
        banco = dataMap.getString(WearSyncConstants.KEY_SALDO_ATUAL, "+00h 00min")
        emExpediente = dataMap.getBoolean(WearSyncConstants.KEY_EM_EXPEDIENTE, false)
        ultimoPonto = dataMap.getString(WearSyncConstants.KEY_ULTIMO_PONTO, "--:--")
        ultimoTipo = dataMap.getString(WearSyncConstants.KEY_ULTIMO_TIPO, "")

        if (dataMap.getBoolean(WearSyncConstants.KEY_PRECISA_ABRIR_APP, false)) {
            val motivo = dataMap.getString(WearSyncConstants.KEY_MOTIVO_BLOQUEIO, "")
            Toast.makeText(
                this,
                motivo.ifBlank { getString(R.string.complete_registro_no_celular) },
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun registerPoint() {
        // Enviar mensagem para o celular via DataLayer/MessageClient
        val messageClient = Wearable.getMessageClient(this)
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            nodes.forEach { node ->
                messageClient.sendMessage(
                    node.id, WearSyncConstants.PATH_PONTO_COMMAND,
                    WearSyncConstants.KEY_COMMAND_REGISTER.toByteArray()
                )
            }
        }
    }
}

@Composable
fun WearApp(
    dia: String,
    trabalhado: String,
    saldoDia: String,
    banco: String,
    emExpediente: Boolean,
    ultimoPonto: String,
    ultimoTipo: String,
    onRegisterPoint: () -> Unit
) {
    MeuPontoWearTheme {
        Scaffold(
            timeText = { TimeText() }
        ) {
            // CHM-20260823: o conteúdo cabe inteiro na tela sem precisar
            // rolar — uma Column centralizada é mais direta e previsível
            // aqui do que ScalingLazyColumn (que reserva espaço extra acima
            // do primeiro item para ele poder chegar ao centro ao rolar,
            // o que empurrava tudo pra baixo mesmo sem nada pra rolar).
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = dia,
                        fontSize = 13.sp,
                        color = Color(0xFFAAAAAA)
                    )
                    ValorComRotulo(
                        rotulo = "Trabalhado",
                        valor = trabalhado,
                        valorColor = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ValorComRotulo(
                            rotulo = "Saldo",
                            valor = saldoDia,
                            valorColor = if (saldoDia.startsWith("-")) Color(0xFFEF5350) else Color(
                                0xFF66BB6A
                            )
                        )
                        ValorComRotulo(
                            rotulo = "Banco",
                            valor = banco,
                            valorColor = if (banco.startsWith("-")) Color(0xFFEF5350) else Color(
                                0xFF66BB6A
                            )
                        )
                    }
                    Text(
                        text = if (ultimoTipo.isNotBlank()) "$ultimoTipo: $ultimoPonto" else "Último: $ultimoPonto",
                        fontSize = 12.sp,
                        color = Color(0xFFCCCCCC)
                    )
                    Text(
                        text = if (emExpediente) "TRABALHANDO" else "FORA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (emExpediente) Color(0xFF66BB6A) else Color(0xFFAAAAAA)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Botão aumentado (padrão do Wear Compose é pequeno
                    // demais para caber "ENTRADA" numa linha só).
                    Button(
                        onClick = onRegisterPoint,
                        modifier = Modifier
                            .size(78.dp)
                            .align(Alignment.CenterHorizontally),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = if (emExpediente) Color(0xFFE91E63) else Color(
                                0xFF4CAF50
                            )
                        )
                    ) {
                        Text(
                            text = if (emExpediente) "SAÍDA" else "ENTRADA",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValorComRotulo(rotulo: String, valor: String, valorColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = rotulo, fontSize = 10.sp, color = Color(0xFF999999))
        Text(
            text = valor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = valorColor
        )
    }
}

@Composable
fun DefaultPreview() {
    WearApp(
        dia = "23/08",
        trabalhado = "07h 30min",
        saldoDia = "+00h 15min",
        banco = "+03h 57min",
        emExpediente = true,
        ultimoPonto = "08:00",
        ultimoTipo = "Entrada",
        onRegisterPoint = {}
    )
}
