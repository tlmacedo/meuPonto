package br.com.tlmacedo.meuponto.presentation.restauracao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Com a fonte a partir daqui o ícone sai, para o aviso de não desinstalar caber sem rolar. */
private const val FONTE_SEM_ICONE = 1.5f

/**
 * "A restauração não terminou" (C-122, spec §14), no molde da tela de bloqueio. O texto é o mesmo em todos os motivos
 * (P24); o motivo vai só no diagnóstico.
 *
 * @param tentouAgora a pessoa tocou em "Tentar de novo" e esta é a partida que veio do toque (P26)
 */
@Composable
internal fun RestauracaoParadaConteudo(
    tentouAgora: Boolean,
    onTentarDeNovo: () -> Unit,
    onEnviarDiagnostico: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.safeDrawingPadding(),
        ) {
            // O miolo fica centralizado e rola quando a fonte grande não cabe; os botões não saem da base.
            BoxWithConstraints(modifier = Modifier.weight(1f).widthIn(max = 480.dp).fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    if (LocalDensity.current.fontScale < FONTE_SEM_ICONE) Icone()
                    Abertura(tentouAgora)
                    Spacer(Modifier.height(24.dp))
                    Orientacoes()
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 24.dp),
            ) {
                val botao = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                BotaoPrincipal(stringResource(R.string.backup_parada_tentar_de_novo), onTentarDeNovo, botao)
                BotaoSecundario(stringResource(R.string.backup_parada_enviar_diagnostico), onEnviarDiagnostico, botao)
            }
        }
    }
}

@Composable
private fun Icone() {
    ThemedOutlinedSurface(modifier = Modifier.size(72.dp)) {
        Icon(
            imageVector = IconesApp.Restaurar,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Center).size(34.dp),
        )
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun Abertura(tentouAgora: Boolean) {
    Text(
        text = stringResource(R.string.backup_parada_titulo),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.backup_parada_abertura),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (tentouAgora) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.backup_parada_tentou_agora),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun Orientacoes() {
    CartaoNeutro {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.backup_parada_nao_desinstale),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
            listOf(R.string.backup_parada_suspenso, R.string.backup_parada_suporte).forEach { texto ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(texto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
