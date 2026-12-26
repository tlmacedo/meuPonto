// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/LoteBottomSheet.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ModoLote
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes

/** Ponto único de entrada na tela: mostra o sheet de lote quando há um lote em edição. */
@Composable
internal fun PendenciasLoteHost(state: PendenciasUiState, onEvent: (PendenciasEvent) -> Unit) {
    val lote = state.lote ?: return
    LoteBottomSheet(lote = lote, isAplicando = state.isAplicandoLote, onEvent = onEvent)
}

/** Confirmar exige período e motivo preenchidos. */
internal fun loteConfirmavel(lote: LoteState): Boolean =
    lote.inicio != null && lote.fim != null && lote.motivo.isNotBlank()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoteBottomSheet(
    lote: LoteState,
    isAplicando: Boolean,
    onEvent: (PendenciasEvent) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ThemedModalBottomSheet(
        onDismissRequest = { onEvent(PendenciasEvent.FecharLote) },
        sheetState = sheetState,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        LoteConteudo(lote = lote, isAplicando = isAplicando, onEvent = onEvent)
    }
}

/** Conteúdo da folha (separado do ModalBottomSheet para as capturas de tela). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LoteConteudo(
    lote: LoteState,
    isAplicando: Boolean,
    onEvent: (PendenciasEvent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.pend_resolver_em_lote),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.pend_lote_explicacao),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        CampoPeriodo(
            inicio = lote.inicio,
            fim = lote.fim,
            onPeriodoChange = { ini, fim -> onEvent(PendenciasEvent.AlterarPeriodoLote(ini, fim)) },
            rotulo = stringResource(R.string.pend_periodo),
            habilitado = !isAplicando,
            modifier = Modifier.fillMaxWidth()
        )

        val rotulosModo = ModoLote.entries.associateWith { stringResource(rotuloModoLote(it)) }
        SeletorNeutro(
            opcoes = ModoLote.entries,
            selecionada = lote.modo,
            rotuloDaOpcao = rotulosModo::getValue,
            onSelecionar = { onEvent(PendenciasEvent.AlterarModoLote(it)) }
        )

        CampoTexto(
            valor = lote.motivo,
            onValorChange = { onEvent(PendenciasEvent.AlterarMotivoLote(it)) },
            rotulo = stringResource(R.string.pend_motivo),
            dica = stringResource(R.string.pend_motivo_dica),
            modifier = Modifier.fillMaxWidth(),
            maxLinhas = 4
        )

        // FlowRow: o botão desce de linha em vez de quebrar o rótulo no meio da palavra.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = { onEvent(PendenciasEvent.FecharLote) }, enabled = !isAplicando)
            BotaoPrincipal(
                texto = if (isAplicando) stringResource(R.string.pend_resolvendo) else stringResource(R.string.pend_resolver_dias),
                onClick = { onEvent(PendenciasEvent.ConfirmarLote) },
                enabled = loteConfirmavel(lote) && !isAplicando
            )
        }
    }
}

/** Rótulo curto de cada modo no seletor. */
@StringRes
internal fun rotuloModoLote(modo: ModoLote): Int = when (modo) {
    ModoLote.JUSTIFICATIVA -> R.string.pend_modo_justificar
    ModoLote.AUSENCIA -> R.string.pend_modo_falta
}
