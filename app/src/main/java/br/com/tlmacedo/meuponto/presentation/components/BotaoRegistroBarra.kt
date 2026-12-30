// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/BotaoRegistroBarra.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.theme.*
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Botão de ponto da barra fixa: "Registrar entrada/saída" e, ao lado, [valor] (relógio, dia do registro
 * manual ou "Indisponível"). Com fonte grande os dois empilham; em tela estreita o valor desce inteiro,
 * sem se partir.
 *
 * @param valor lido aqui dentro, para o relógio recompor só o botão a cada segundo.
 */
@Composable
fun BotaoRegistroBarra(
    proximo: ProximoPonto,
    valor: () -> String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val desligado = rememberAnimacoesDesligadas()
    val empilhado = LocalAdaptiveInfo.current.isLargeFont
    val semIcone = LocalAdaptiveInfo.current.isVeryLargeFont
    // Ação principal em cor sólida: verde (primário no Escuro 1) para entrada, vermelho para saída.
    val fundo by animateColorAsState(
        targetValue = when {
            !habilitado -> MaterialTheme.colorScheme.surfaceVariant
            proximo.isEntrada ->
                if (temaEscuro1()) MaterialTheme.colorScheme.primary else BotaoEntradaFundo
            else -> BotaoSaidaFundo
        },
        animationSpec = MotionSpecs.respeitando(desligado, MotionSpecs.rapido()),
        label = "fundoBotaoBarra"
    )
    val conteudo = conteudoBotaoRegistro(habilitado, proximo.isEntrada)
    val icone = if (proximo.isEntrada) IconesApp.Entrada
    else IconesApp.Saida

    Surface(
        onClick = onClick,
        enabled = habilitado,
        color = fundo,
        contentColor = conteudo,
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        val rotulo: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Com fonte muito grande o ícone sai, para o rótulo caber.
                if (!semIcone) {
                    Icon(icone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = stringResource(R.string.comp_registrar, stringResource(proximo.tipo.rotuloRes()).lowercase()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        val relogio: @Composable () -> Unit = {
            val texto = valor()
            // O relógio é o destaque; "no dia…" e "Indisponível" são frases e ficam um degrau abaixo.
            val estilo = if (texto.first().isDigit()) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.titleSmall
            Text(
                text = texto,
                style = estilo.tabular(),
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                softWrap = empilhado
            )
        }
        val margem = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        if (empilhado) {
            Column(
                modifier = margem,
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rotulo()
                relogio()
            }
        } else {
            FlowRow(
                modifier = margem,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                rotulo()
                relogio()
            }
        }
    }
}
