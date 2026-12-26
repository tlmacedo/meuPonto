// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasSaude.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarBackupSaudavelUseCase.StatusBackup
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase.SaudeEmprego
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.corConcluido
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/**
 * Cartão neutro "Saúde do seu ponto": anel de progresso (cor pela faixa de saúde), título, mensagem e,
 * quando o backup preocupa, uma etiqueta em pílula com contorno e ponto colorido.
 */
@Composable
internal fun PendenciasSaudeCard(saude: SaudeEmprego, modifier: Modifier = Modifier) {
    val corSaude = when {
        saude.percentualSaude >= 90 -> corConcluido()
        saude.percentualSaude >= 70 -> warningColor()
        else -> MaterialTheme.colorScheme.error
    }
    // Com fonte enorme o percentual precisa de mais espaço dentro do anel.
    val enorme = LocalAdaptiveInfo.current.isHugeFont
    val tamanhoAnel = if (enorme) 96.dp else 64.dp

    CartaoNeutro(modifier = modifier) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(tamanhoAnel)) {
                CircularProgressIndicator(
                    progress = { saude.percentualSaude / 100f },
                    modifier = Modifier.fillMaxSize(),
                    color = corSaude,
                    strokeWidth = 6.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Text(
                    text = "${saude.percentualSaude}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.pend_saude_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = mensagemSaudePonto(saude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (val backup = saude.backupStatus) {
                    is StatusBackup.Atrasado ->
                        EtiquetaBackup(stringResource(R.string.pend_backup_atrasado, backup.diasDesdeUltimo), warningColor(), enorme)

                    is StatusBackup.NuncaRealizado ->
                        EtiquetaBackup(stringResource(R.string.pend_backup_nunca), MaterialTheme.colorScheme.error, enorme)

                    else -> {}
                }
            }
        }
    }
}

/** Pílula com contorno fino e um ponto colorido à esquerda (padrão da etiqueta "Em uso"). */
@Composable
private fun EtiquetaBackup(texto: String, corPonto: Color, textoLongo: Boolean) {
    Surface(
        // Com fonte enorme o texto quebra em linhas: os cantos de pílula viram elipse, então usa raio de tema.
        shape = if (textoLongo) MaterialTheme.shapes.large else CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(corPonto))
            Spacer(Modifier.width(6.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun mensagemSaudePonto(saude: SaudeEmprego): String {
    val abertas = saude.totalPendenciasAbertas
    val justificadas = saude.totalPendenciasJustificadas

    /*
     * A mensagem diferencia pendências abertas das já justificadas para não
     * passar a impressão de que um item tratado continua prejudicando a saúde.
     */
    val resumoPendencias = when {
        abertas > 0 && justificadas > 0 ->
            "${pluralStringResource(R.plurals.pend_abertas, formaPlural(abertas), abertas)} · ${pluralStringResource(R.plurals.pend_justificadas, formaPlural(justificadas), justificadas)}"

        abertas > 0 ->
            pluralStringResource(R.plurals.pend_abertas, formaPlural(abertas), abertas)

        justificadas > 0 ->
            pluralStringResource(R.plurals.pend_pendencias_justificadas, formaPlural(justificadas), justificadas)

        else -> null
    }

    return when {
        abertas > 0 && saude.percentualSaude < 70 ->
            stringResource(R.string.pend_saude_critico, "$resumoPendencias")

        abertas > 0 ->
            stringResource(R.string.pend_saude_atencao, "$resumoPendencias")

        justificadas > 0 && saude.percentualSaude >= 90 ->
            stringResource(R.string.pend_saude_tudo_certo, "$resumoPendencias")

        saude.percentualSaude >= 90 ->
            stringResource(R.string.pend_saude_excelente)

        else ->
            stringResource(R.string.pend_saude_sincronize)
    }
}
