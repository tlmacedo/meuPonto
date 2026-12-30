// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCabecalhoData.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.rotulos.detalhesTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CicloBanner
import br.com.tlmacedo.meuponto.presentation.components.crossfadeRapido
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import java.time.LocalDate
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/**
 * Cabeçalho da Home: banner de ciclo, card de data com navegação entre dias e
 * card de justificativa da pendência. Extraído de [HomeContent] sem alterar comportamento.
 */
@Composable
internal fun HomeCabecalhoData(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
    possuiPontoAutoFilled: Boolean,
    onNavigateToPendencias: () -> Unit,
    // Em dois painéis o ThemedScaffold já deu o respiro lateral: o painel passa 0.dp.
    paddingHorizontal: Dp = adaptive.screenHorizontalPadding,
) {
val animacoesDesligadas = rememberAnimacoesDesligadas()
CicloBanner(
    estadoCiclo = uiState.estadoCiclo,
    onFecharCiclo = { onAction(HomeAction.AbrirDialogFechamentoCiclo) },
    onVerHistorico = { onAction(HomeAction.NavegarParaHistoricoCiclos) },
    onVerGraficos = { onAction(HomeAction.NavegarParaGraficosDoCiclo) }
)

// Data do dia sempre fixa abaixo da TopBar
Column(
    verticalArrangement = Arrangement.spacedBy(2.dp),
    modifier = Modifier
        .fillMaxWidth()
        .padding(
            start = paddingHorizontal,
            top = HomeDateCardSpacing,
            end = paddingHorizontal,
            bottom = HomeDateCardSpacing
        )
) {
    // Sem cartão próprio: o seletor de data já fica logo abaixo do cartão do cabeçalho, e dois cartões
    // empilhados pesavam a tela. A altura mínima de 48dp mantém o alvo de toque.
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 1.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onAction(HomeAction.DiaAnterior) },
                enabled = uiState.podeNavegarAnterior,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    IconesApp.Anterior,
                    contentDescription = stringResource(R.string.home_anterior),
                    modifier = Modifier.size(18.dp),
                    tint = if (uiState.podeNavegarAnterior) {
                        acentoSecundario()
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    }
                )
            }

            TextButton(
                onClick = { onAction(HomeAction.AbrirDatePicker) },
                modifier = Modifier.weight(1f)
            ) {
                // Com fonte muito grande o ícone cede o lugar ao texto; tocar na data abre o calendário.
                if (!adaptive.isVeryLargeFont) {
                    Icon(
                        IconesApp.Calendario,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = acentoSecundario().copy(alpha = 0.88f)
                    )
                    Spacer(Modifier.width(5.dp))
                }

                // Crossfade rápido quando o rótulo muda dentro da mesma página (ex.: "Hoje" na
                // virada do dia); a troca de dia em si é o deslize do pager.
                val rotuloDaData = rotuloData(LocalContext.current.resources, uiState.dataSelecionada, LocalDate.now())
                AnimatedContent(
                    targetState = rotuloDaData,
                    transitionSpec = { crossfadeRapido(animacoesDesligadas) },
                    contentAlignment = Alignment.Center,
                    label = "rotuloData",
                    // O leitor de tela fala a data por extenso, não as abreviações (C-57).
                    // fill = false: o ícone fica junto da data, e o conjunto centralizado.
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clearAndSetSemantics { contentDescription = rotuloDaData.porExtenso }
                ) { rotulo ->
                    // Sem limite de linhas nem reticências: a data aparece inteira em qualquer fonte.
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(rotulo.nome) }
                            append("${rotulo.separador} ${rotulo.complemento}")
                        },
                        modifier = Modifier.padding(vertical = 2.dp),
                        style = MaterialTheme.typography.titleSmall,
                        // Escuro 1: a data fica em Pergaminho; o Lanterna é reservado ao botão principal e ao foco.
                        color = acentoSecundario(),
                        textAlign = TextAlign.Center
                    )
                }

                if (possuiPontoAutoFilled) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = IconesApp.Sugestao,
                        contentDescription = stringResource(R.string.home_extraido_do_comprovante),
                        tint = acentoSecundario(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            IconButton(
                onClick = { onAction(HomeAction.ProximoDia) },
                enabled = uiState.podeNavegarProximo,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    IconesApp.Avancar,
                    contentDescription = stringResource(R.string.home_proximo),
                    modifier = Modifier.size(18.dp),
                    tint = if (uiState.podeNavegarProximo) {
                        acentoSecundario()
                    } else {
                        MaterialTheme.colorScheme.outline.copy(0.3f)
                    }
                )
            }
        }
    }
}

uiState.justificativaInfoHome?.let { (detectada, justificativa) ->
    JustificativaInfoCard(
        tituloPendencia = stringResource(detectada.inconsistencia.rotuloRes()),
        informacoesPendencia = detectada.detalhesTexto(LocalContext.current),
        justificativa = justificativa,
        onClick = onNavigateToPendencias,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = paddingHorizontal,
                top = 8.dp,
                end = paddingHorizontal,
                bottom = 0.dp
            )
    )
}
}
