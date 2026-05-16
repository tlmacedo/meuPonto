package br.com.tlmacedo.meuponto.presentation.screen.calculadora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val BRL = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

@Composable
fun CalculadoraSalarioScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: CalculadoraSalarioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.erro) {
        uiState.erro?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparErro()
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Calculadora de Salário",
                subtitle = uiState.nomeEmprego.takeIf { it.isNotBlank() },
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Banco de horas atual (pré-carregado)
            if (!uiState.carregandoBanco) {
                BancoHorasInfoCard(minutos = uiState.bancoDeSaldoMinutos)
            }

            // Entradas do usuário
            OutlinedTextField(
                value = uiState.salarioBrutoTexto,
                onValueChange = viewModel::onSalarioChange,
                label = { Text("Salário bruto mensal (R$)") },
                placeholder = { Text("Ex: 3000,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.horasContratadasTexto,
                onValueChange = viewModel::onHorasContratadasChange,
                label = { Text("Carga horária mensal contratada (h)") },
                placeholder = { Text("220") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("CLT padrão: 220h/mês (8h/dia × 5 dias × 5,5 semanas)") }
            )

            Button(
                onClick = viewModel::calcular,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Calculate, null)
                Text("  Calcular", style = MaterialTheme.typography.labelLarge)
            }

            uiState.resultado?.let { resultado ->
                ResultadoCard(resultado = resultado)
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
private fun BancoHorasInfoCard(minutos: Int) {
    val positivo = minutos >= 0
    val cor = if (positivo) Color(0xFF2E7D32) else Color(0xFFC62828)
    val h = abs(minutos) / 60
    val m = abs(minutos) % 60
    val sinal = if (positivo) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cor.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Seu banco de horas atual",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$sinal${h}h ${m.toString().padStart(2, '0')}min",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cor
            )
        }
    }
}

@Composable
private fun ResultadoCard(resultado: ResultadoCalculo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resultado do cálculo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            LinhaResultado(
                label = "Valor da hora normal",
                valor = BRL.format(resultado.valorHoraNormal)
            )
            LinhaResultado(
                label = "Valor da hora extra (50%)",
                valor = BRL.format(resultado.valorHorasExtrasReais)
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            LinhaResultado(
                label = "Banco de horas em R$",
                valor = (if (resultado.valorBancoReais >= 0) "+" else "") +
                        BRL.format(resultado.valorBancoReais),
                corValor = if (resultado.bancoPosivito) Color(0xFF2E7D32) else Color(0xFFC62828)
            )
            LinhaResultado(
                label = "Projeção do mês atual",
                valor = BRL.format(resultado.projecaoMesReais),
                destaque = true
            )
        }
    }
}

@Composable
private fun LinhaResultado(
    label: String,
    valor: String,
    corValor: Color = MaterialTheme.colorScheme.onSurface,
    destaque: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (destaque) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (destaque) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = if (destaque) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (destaque) FontWeight.Bold else FontWeight.Normal,
            color = if (destaque) MaterialTheme.colorScheme.primary else corValor
        )
    }
}
