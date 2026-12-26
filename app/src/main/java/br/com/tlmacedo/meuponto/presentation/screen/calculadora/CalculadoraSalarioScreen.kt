package br.com.tlmacedo.meuponto.presentation.screen.calculadora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val BRL = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

/** Sinal de menos tipográfico, para o banco negativo não depender só da cor. */
private const val MENOS = "\u2212"

@Composable
fun CalculadoraSalarioScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: CalculadoraSalarioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Erro de validação continua em Snackbar, como antes.
    LaunchedEffect(uiState.erro) {
        uiState.erro?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparErro()
        }
    }

    CalculadoraSalarioContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        logo = rememberEmpregoAtivoBarra().logo,
        onNavigateBack = onNavigateBack,
        onSalarioChange = viewModel::onSalarioChange,
        onHorasContratadasChange = viewModel::onHorasContratadasChange,
        onCalcular = viewModel::calcular
    )
}

/** Conteúdo sem ViewModel/Hilt: o que as capturas e a [CalculadoraSalarioScreen] desenham. */
@Composable
internal fun CalculadoraSalarioContent(
    uiState: CalculadoraSalarioUiState,
    snackbarHostState: SnackbarHostState,
    logo: String?,
    onNavigateBack: () -> Unit,
    onSalarioChange: (String) -> Unit,
    onHorasContratadasChange: (String) -> Unit,
    onCalcular: () -> Unit
) {
    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = logo,
                title = stringResource(R.string.calculadora_titulo),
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

            // O ViewModel guarda o salário como texto ("3000,50"); o campo de moeda trabalha em centavos.
            CampoMoeda(
                centavos = textoParaCentavos(uiState.salarioBrutoTexto),
                onCentavosChange = { onSalarioChange(centavosParaTexto(it)) },
                rotulo = stringResource(R.string.calculadora_salario_bruto),
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth()
            )

            // Desvio deliberado da decisão 6: CampoNumero só aceita dígitos e perderia jornadas decimais
            // (ex.: 187,5) que o ViewModel aceita. Usa o CampoTexto da família com teclado decimal.
            CampoTexto(
                valor = uiState.horasContratadasTexto,
                onValorChange = onHorasContratadasChange,
                rotulo = stringResource(R.string.calculadora_carga_mensal),
                dica = "220",
                ajuda = stringResource(R.string.calculadora_clt_padrao),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )

            // Único botão principal (verde) da tela.
            BotaoPrincipal(
                texto = stringResource(R.string.calculadora_calcular),
                onClick = onCalcular,
                icone = IconesApp.Calculadora,
                modifier = Modifier.fillMaxWidth()
            )

            uiState.resultado?.let { resultado -> ResultadoCard(resultado = resultado) }

            Spacer(Modifier.height(64.dp))
        }
    }
}

/** "3000,50" -> 300050 centavos; vazio ou inválido -> nulo (campo vazio). */
private fun textoParaCentavos(texto: String): Long? =
    texto.replace(",", ".").toDoubleOrNull()?.let { (it * 100).roundToLong() }

private fun centavosParaTexto(centavos: Long?): String =
    centavos?.let { "${it / 100},${(it % 100).toString().padStart(2, '0')}" }.orEmpty()

@Composable
private fun BancoHorasInfoCard(minutos: Int) {
    val cor = when {
        minutos > 0 -> MaterialTheme.appColors.positive
        minutos < 0 -> MaterialTheme.appColors.negative
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val h = abs(minutos) / 60
    val m = abs(minutos) % 60
    val sinal = if (minutos < 0) MENOS else "+"
    val valor = "$sinal${h}h ${m.toString().padStart(2, '0')}min"
    val fonteGrande = LocalDensity.current.fontScale > 1.3f

    CartaoNeutro {
        Icon(
            IconesApp.Calculadora, null,
            tint = acentoSecundario(),
            modifier = Modifier.padding(start = 16.dp).size(20.dp)
        )
        if (fonteGrande) {
            // Com fonte 2.0× rótulo e valor empilham.
            Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                Text(
                    stringResource(R.string.calculadora_banco_atual),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cor)
            }
        } else {
            Text(
                stringResource(R.string.calculadora_banco_atual),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(12.dp)
            )
            Text(
                valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}

@Composable
private fun ResultadoCard(resultado: ResultadoCalculo) {
    CartaoNeutro {
        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Text(
                text = stringResource(R.string.calculadora_resultado),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            LinhaResultado(stringResource(R.string.calculadora_hora_normal), BRL.format(resultado.valorHoraNormal))
            LinhaResultado(stringResource(R.string.calculadora_hora_extra), BRL.format(resultado.valorHorasExtrasReais))
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            LinhaResultado(
                label = stringResource(R.string.calculadora_banco_reais),
                valor = (if (resultado.valorBancoReais >= 0) "+" else "") + BRL.format(resultado.valorBancoReais),
                corValor = if (resultado.bancoPosivito) MaterialTheme.appColors.positive
                else MaterialTheme.appColors.negative
            )
            LinhaResultado(stringResource(R.string.calculadora_projecao), BRL.format(resultado.projecaoMesReais), destaque = true)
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
    val estilo = if (destaque) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall
    val corRotulo = if (destaque) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val pesoValor = if (destaque) FontWeight.Bold else FontWeight.Normal
    val fonteGrande = LocalDensity.current.fontScale > 1.3f

    if (fonteGrande) {
        // Rótulo e valor em coluna para o valor nunca quebrar letra a letra.
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(label, style = estilo, color = corRotulo,
                fontWeight = if (destaque) FontWeight.SemiBold else FontWeight.Normal)
            Text(valor, style = estilo, fontWeight = pesoValor, color = corValor)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label, style = estilo, color = corRotulo,
                fontWeight = if (destaque) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(valor, style = estilo, fontWeight = pesoValor, color = corValor,
                maxLines = 1, softWrap = false, textAlign = TextAlign.End)
        }
    }
}
