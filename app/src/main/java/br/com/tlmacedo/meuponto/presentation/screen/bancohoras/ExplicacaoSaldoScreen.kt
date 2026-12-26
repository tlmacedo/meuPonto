package br.com.tlmacedo.meuponto.presentation.screen.bancohoras

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FMT_DATA = DateTimeFormatter.ofPattern("dd/MM")

/** Menos tipográfico: o saldo negativo precisa de sinal além da cor (decisão 5 do G4). */
private const val MENOS = "\u2212"

@Composable
fun ExplicacaoSaldoScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: ExplicacaoSaldoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExplicacaoSaldoContent(
        uiState = uiState,
        logo = rememberEmpregoAtivoBarra().logo,
        onNavigateBack = onNavigateBack,
        onTentarNovamente = viewModel::carregarDados
    )
}

/** Conteúdo da tela sem ViewModel/Hilt: o que as capturas e a [ExplicacaoSaldoScreen] desenham. */
@Composable
internal fun ExplicacaoSaldoContent(
    uiState: ExplicacaoSaldoUiState,
    logo: String?,
    onNavigateBack: () -> Unit,
    onTentarNovamente: () -> Unit,
    hoje: LocalDate = LocalDate.now()
) {
    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = logo,
                title = stringResource(R.string.explicacaosaldo_titulo),
                subtitle = uiState.nomeEmprego.takeIf { it.isNotBlank() },
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        // Erro sem texto (e.message nulo no ViewModel) deixava a lista vazia: cai na mensagem padrão.
        val semResultado = !uiState.carregando && uiState.erro == null && uiState.dias.isEmpty()
        when {
            uiState.carregando -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = acentoSecundario()) }

            uiState.erro != null || semResultado -> EstadoErro(
                // Sem texto de erro, usa a mensagem padrão (decisão 10 do G4).
                mensagem = uiState.erro ?: stringResource(R.string.explicacaosaldo_erro_calculo),
                onTentarNovamente = onTentarNovamente,
                modifier = Modifier.padding(padding)
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SaldoTotalHeader(saldoTotalMinutos = uiState.saldoTotalMinutos)
                ListaDias(dias = uiState.dias, hoje = hoje)
                Spacer(Modifier.height(64.dp))
            }
        }
    }
}

@Composable
private fun EstadoErro(mensagem: String, onTentarNovamente: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            IconesApp.Erro, null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(12.dp))
        Text(mensagem, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(16.dp))
        BotaoSecundario(texto = stringResource(R.string.explicacaosaldo_tentar_novamente), onClick = onTentarNovamente, icone = IconesApp.Reiniciar)
    }
}

@Composable
private fun SaldoTotalHeader(saldoTotalMinutos: Int) {
    // O valor leva a cor do sinal (significado preservado); o cartão em si é neutro.
    val cor = corDoSaldo(saldoTotalMinutos)
    CartaoNeutro {
        Column(
            modifier = Modifier.weight(1f).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.explicacaosaldo_saldo_acumulado),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = sinalDe(saldoTotalMinutos, comMais = true) + horasMinutosCompleto(saldoTotalMinutos),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Todas as linhas num único cartão neutro, separadas por filetes finos. */
@Composable
private fun ListaDias(dias: List<ExplicacaoDiaUI>, hoje: LocalDate) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            dias.forEachIndexed { indice, dia ->
                if (indice > 0) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                ExplicacaoDiaRow(dia = dia, ehHoje = dia.data == hoje)
            }
        }
    }
}

@Composable
private fun ExplicacaoDiaRow(dia: ExplicacaoDiaUI, ehHoje: Boolean) {
    // Hoje ganha um degrau de superfície em vez de cor de destaque.
    val fundo = if (ehHoje) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
    val corSaldo = if (dia.isFuturo) MaterialTheme.colorScheme.onSurfaceVariant else corDoSaldo(dia.saldoDiaMinutos)
    val textoSaldo = if (dia.isFuturo) "\u2014"
    else sinalDe(dia.saldoDiaMinutos, comMais = true) + formatarMinutos(dia.saldoDiaMinutos)
    val mostrarHoras = !dia.isFuturo && dia.minutosPrevistos > 0
    val fonteGrande = LocalDensity.current.fontScale > 1.3f

    Surface(color = fundo, modifier = Modifier.fillMaxWidth()) {
        if (fonteGrande) {
            // Com fonte 2.0× a 360dp as colunas não cabem lado a lado: empilha data, horas e saldo.
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                IconeDoDia(dia.tipoAusencia)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    DataEMotivo(dia, ehHoje, quebra = true)
                    if (mostrarHoras) {
                        Text(
                            text = stringResource(R.string.explicacaosaldo_trabalhado_de_previsto, formatarMinutos(dia.minutosTrabalhados), formatarMinutos(dia.minutosPrevistos)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = textoSaldo,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = corSaldo
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconeDoDia(dia.tipoAusencia)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) { DataEMotivo(dia, ehHoje, quebra = false) }
                Spacer(Modifier.width(8.dp))
                if (mostrarHoras) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatarMinutos(dia.minutosTrabalhados),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = stringResource(R.string.explicacaosaldo_de_previsto, formatarMinutos(dia.minutosPrevistos)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = textoSaldo,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = corSaldo,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 72.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun DataEMotivo(dia: ExplicacaoDiaUI, ehHoje: Boolean, quebra: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = dia.data.format(FMT_DATA),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (ehHoje) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
        if (ehHoje) {
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.explicacaosaldo_hoje),
                style = MaterialTheme.typography.labelSmall,
                color = acentoSecundario(),
                maxLines = 1
            )
        }
    }
    Text(
        text = dia.motivo ?: dia.data.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (quebra) 3 else 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Ícone neutro por tipo de dia: o tipo vem do desenho, não da cor. */
@Composable
private fun IconeDoDia(tipo: TipoAusencia?) {
    Icon(
        imageVector = iconePorTipo(tipo),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

private fun iconePorTipo(tipo: TipoAusencia?): ImageVector = when (tipo) {
    is TipoAusencia.Ferias -> IconesApp.Ferias
    is TipoAusencia.Atestado,
    is TipoAusencia.Declaracao,
    is TipoAusencia.Abono -> IconesApp.Saude
    null -> IconesApp.UsarItem
    else -> IconesApp.Calendario
}

/** Cor do saldo pelo sinal (positivo/negativo mantêm o significado); zero fica neutro. */
@Composable
private fun corDoSaldo(minutos: Int): Color = when {
    minutos > 0 -> MaterialTheme.appColors.positive
    minutos < 0 -> MaterialTheme.appColors.negative
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun sinalDe(minutos: Int, comMais: Boolean): String = when {
    minutos < 0 -> MENOS
    comMais -> "+"
    else -> ""
}

private fun horasMinutosCompleto(minutos: Int): String {
    val abs = kotlin.math.abs(minutos)
    return "${abs / 60}h ${(abs % 60).toString().padStart(2, '0')}min"
}

private fun formatarMinutos(minutos: Int): String {
    val abs = kotlin.math.abs(minutos)
    val h = abs / 60
    val m = abs % 60
    return if (h > 0) "${h}h${m.toString().padStart(2, '0')}min" else "${m}min"
}
