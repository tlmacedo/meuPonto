// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryEstados.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.YearMonth

/** Sem emprego ativo: não há dias a mostrar; orienta onde cadastrar ou ativar um emprego. */
@Composable
internal fun HistoryEstadoSemEmprego(modifier: Modifier = Modifier) {
    EstadoDaTela(
        icone = IconesApp.Emprego,
        corIcone = MaterialTheme.colorScheme.onSurfaceVariant,
        titulo = stringResource(R.string.historico_nenhum_emprego_ativo),
        mensagem = stringResource(R.string.historico_nenhum_emprego_mensagem),
        modifier = modifier
    )
}

/** Falha ao carregar os dias, sem nada na tela: explica e oferece "Tentar de novo". */
@Composable
internal fun HistoryEstadoErro(
    mensagem: String,
    onTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier
) {
    EstadoDaTela(
        icone = IconesApp.NuvemDesligada,
        corIcone = MaterialTheme.colorScheme.error,
        titulo = stringResource(R.string.historico_falha_ao_carregar),
        mensagem = mensagem,
        modifier = modifier
    ) {
        Button(onClick = onTentarDeNovo) {
            Text(stringResource(R.string.historico_tentar_de_novo))
        }
    }
}

/**
 * Falha ao carregar mais meses com dias já na tela: faixa fixa acima da rolagem, com a mensagem e
 * "Tentar de novo" (a rolagem não repete o pedido sozinha enquanto o erro estiver ali).
 */
@Composable
internal fun HistoryErroCargaParcial(
    mensagem: String,
    onTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // Mensagem em cima e ação embaixo: com fonte 2x a ação ao lado espremia o texto numa coluna fina.
        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = IconesApp.NuvemDesligada,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = 8.dp)
                )
            }
            TextButton(onClick = onTentarDeNovo, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.historico_tentar_de_novo))
            }
        }
    }
}

/** Aviso no bloco de um mês do calendário já começado sem nenhum ponto (a grade continua tocável). */
@Composable
internal fun HistoryAvisoMesSemPontos(mes: YearMonth, modifier: Modifier = Modifier) {
    AlertaInlineCard(
        tipo = TipoAlertaInline.INFO,
        titulo = stringResource(
            R.string.historico_nenhum_ponto_em,
            mes.atDay(1).format(DateFormatters.MES_ANO).replaceFirstChar { it.lowercase() }
        ),
        mensagem = stringResource(R.string.historico_toque_num_dia),
        modifier = modifier.padding(bottom = 8.dp)
    )
}

/**
 * Rodapé da Lista filtrada quando a rolagem desistiu de buscar meses sem dia novo no filtro
 * ([MAX_CARGAS_SEM_NOVIDADE] cargas seguidas); diz até que mês já se procurou e o "Carregar mais"
 * reinicia o limite.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoryRodapeFiltroEsgotado(
    mesMaisAntigo: YearMonth,
    onCarregarMais: () -> Unit,
    modifier: Modifier = Modifier,
    /** Filtro sem nenhum dia na janela carregada (lista vazia): o texto não cita um mês-limite. */
    semNenhumDia: Boolean = false
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (semNenhumDia) {
                stringResource(R.string.historico_nenhum_dia_nos_meses)
            } else {
                stringResource(
                    R.string.historico_nenhum_dia_anterior,
                    mesMaisAntigo.atDay(1).format(DateFormatters.MES_ANO).replaceFirstChar { it.lowercase() }
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onCarregarMais) { Text(stringResource(R.string.historico_carregar_mais)) }
    }
}

/**
 * Aviso discreto de que a rolagem chegou ao começo do histórico (limite da admissão); no calendário
 * fica acima do mês mais antigo e na lista, depois do dia mais antigo.
 */
@Composable
internal fun HistoryInicioDoHistorico(admissao: LocalDate?, modifier: Modifier = Modifier) {
    Text(
        text = rotuloInicioHistorico(LocalContext.current.resources, admissao),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

/** Molde dos estados de tela inteira: ícone, título, mensagem e ação opcional, centralizados. */
@Composable
private fun EstadoDaTela(
    icone: ImageVector,
    corIcone: Color,
    titulo: String,
    mensagem: String,
    modifier: Modifier = Modifier,
    acao: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (acao != null) {
            Spacer(Modifier.height(24.dp))
            acao()
        }
    }
}
