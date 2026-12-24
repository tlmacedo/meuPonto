package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.MensagemErroAnunciada
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningContainerColor
import java.time.LocalDate

private const val TEXTO_VENDA =
    "Você pode vender até 1/3 das férias (art. 143). " +
        "O pedido deve ser feito até 15 dias antes do fim do período aquisitivo."

// ───────────────────────── Venda de dias ─────────────────────────

@Composable
internal fun SecaoVenda(
    ciclo: CicloComSaldo,
    avisoVenda: String?,
    mensagem: String?,
    salvandoVenda: Boolean,
    onAtualizarVenda: (Int, LocalDate?) -> Unit
) {
    val c = ciclo.ciclo
    val limite = ciclo.saldo.limiteAbono
    val vendidos = c.diasVendidos
    // Bloqueia durante o envio (evita reenviar valor/data antigos) e em ciclo ignorado.
    val editavel = !c.estaIgnorado && !salvandoVenda
    // Acima do limite, a data é reenviada já ajustada ao limite, senão a recusa travaria a edição.
    val vendidosParaData = minOf(vendidos, limite)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Venda de dias (abono pecuniário)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        MensagemErroAnunciada(mensagem)

        if (ciclo.vendaInconsistente) {
            CartaoVendaInconsistente(
                ciclo = ciclo,
                habilitado = editavel,
                onAjustar = { onAtualizarVenda(ciclo.saldo.alvoVendaAjustada, c.vendaSolicitadaEm) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { onAtualizarVenda(diasVendidosAoDiminuir(vendidos, ciclo.saldo.alvoVendaAjustada), c.vendaSolicitadaEm) },
                enabled = editavel && vendidos > 0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Icon(IconesApp.Remover, contentDescription = "Vender um dia a menos") }
            Text(
                text = "Dias vendidos: $vendidos (máximo $limite)",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            IconButton(
                onClick = { onAtualizarVenda(vendidos + 1, c.vendaSolicitadaEm) },
                // Sem dias restantes (ex.: Quitado), vender mais só geraria recusa.
                enabled = editavel && vendidos < limite && ciclo.saldo.restante > 0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Icon(IconesApp.Adicionar, contentDescription = "Vender um dia a mais") }
        }

        CampoData(
            data = c.vendaSolicitadaEm,
            onDataChange = { onAtualizarVenda(vendidosParaData, it) },
            rotulo = "Pedido feito em (opcional)",
            habilitado = editavel,
            modifier = Modifier.fillMaxWidth()
        )
        if (c.vendaSolicitadaEm != null) {
            BotaoTexto(
                texto = "Limpar data do pedido",
                onClick = { onAtualizarVenda(vendidosParaData, null) },
                enabled = editavel
            )
        }

        Text(
            text = TEXTO_VENDA,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (avisoVenda != null) {
            // Aviso não bloqueante: cor de warning (nunca verde), forma padrão do tema.
            Surface(
                shape = MaterialTheme.shapes.large,
                color = warningContainerColor(),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = avisoVenda,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

internal fun CicloFeriasUiState.mensagemPara(origem: OrigemMensagem): String? =
    mensagemValidacao.takeIf { origemMensagem == origem }

/** Explica o estado inconsistente (direito reduzido depois da venda) e oferece reduzir a venda ao alvo. */
@Composable
private fun CartaoVendaInconsistente(ciclo: CicloComSaldo, habilitado: Boolean, onAjustar: () -> Unit) {
    val saldo = ciclo.saldo
    val alvo = saldo.alvoVendaAjustada
    Surface(
        shape = MaterialTheme.shapes.large,
        // Cor de aviso: verde/vermelho são reservados a entrada/saída.
        color = warningContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Os dias de direito mudaram (agora ${saldo.diasDeDireito}, com até ${saldo.limiteAbono} " +
                    "vendidos), mas o ciclo tem ${saldo.vendidos} vendidos, ${saldo.gozados} gozados e " +
                    "${saldo.marcados} marcados. Revise a venda ou os períodos (informativo).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            if (saldo.vendidos > alvo) {
                BotaoTexto(texto = "Ajustar para $alvo", onClick = onAjustar, enabled = habilitado)
            }
        }
    }
}
