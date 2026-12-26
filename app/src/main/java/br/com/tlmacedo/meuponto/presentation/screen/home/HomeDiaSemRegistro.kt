// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeDiaSemRegistro.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import android.content.res.Resources

/** Frases do dia sem registro: título e, só hoje com registro liberado, a orientação do próximo passo. */
internal data class TextosDiaSemRegistro(val titulo: String, val orientacao: String?)

/**
 * Hoje: "Nenhum registro hoje." + "Toque em Registrar entrada para começar." (só quando dá para
 * registrar). Outros dias, ou sem permissão de registrar: apenas "Nenhum registro neste dia.".
 */
internal fun textosDiaSemRegistro(res: Resources, isHoje: Boolean, podeRegistrarPonto: Boolean): TextosDiaSemRegistro =
    if (isHoje) {
        TextosDiaSemRegistro(
            titulo = res.getString(R.string.home_nenhum_registro_hoje),
            orientacao = if (podeRegistrarPonto) res.getString(R.string.home_toque_em_registrar_entrada_para_comecar) else null
        )
    } else {
        TextosDiaSemRegistro(titulo = res.getString(R.string.home_nenhum_registro_neste_dia), orientacao = null)
    }

/**
 * Atalho "Registrar ausência": só em dia em que se pode registrar (hoje ou passado útil, com emprego
 * ativo) e que não é folga, descanso nem folga semanal (jornada prevista zero, como o domingo). Quem esqueceu de bater o ponto não precisa abrir o menu "+".
 */
internal fun mostrarAtalhoAusencia(
    podeRegistrarPonto: Boolean,
    isFolga: Boolean,
    isDescanso: Boolean,
    semJornadaPrevista: Boolean
): Boolean = podeRegistrarPonto && !isFolga && !isDescanso && !semJornadaPrevista

/**
 * Estado vazio do dia (PR 7 do redesenho): sem ícone grande nem cartão, só a frase e, quando cabe,
 * o atalho para registrar ausência. O resumo (jornada e banco) já aparece acima.
 */
@Composable
internal fun HomeDiaSemRegistro(
    textos: TextosDiaSemRegistro,
    comAtalhoAusencia: Boolean,
    onRegistrarAusencia: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 40.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = textos.titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        textos.orientacao?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (comAtalhoAusencia) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRegistrarAusencia,
                shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(IconesApp.Ausencia, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.home_registrar_ausencia), fontWeight = FontWeight.Bold)
            }
        }
    }
}
