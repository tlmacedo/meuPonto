// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RegistrarComprovanteCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.ocr.VarreduraOcr
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Cartão "Comprovante" do modal de registro. Sem foto: texto de apoio e o botão "Adicionar comprovante" (abre a
 * folha de origem da foto). Com foto: miniatura (com a varredura enquanto o OCR lê), aviso de falha de leitura e as
 * ações trocar, reler e remover (esta em cor de erro). Só neutros do tema: o verde fica no botão de confirmar.
 *
 * [accentColor] é só a cor da linha de varredura do OCR (entrada/saída, decisão de domínio do modal).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RegistrarPhotoPickerCard(
    fotoUri: Uri?,
    isProcessingOcr: Boolean,
    ocrFalhou: Boolean,
    ocrHabilitado: Boolean,
    nsrHabilitado: Boolean,
    accentColor: Color,
    onCapturarFoto: () -> Unit,
    onReprocessarOcr: () -> Unit,
    onRemoverFoto: () -> Unit
) {
    CartaoNeutro {
        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Text(
                text = stringResource(R.string.comp_comprovante),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (fotoUri == null) {
                Text(
                    text = if (ocrHabilitado) {
                        stringResource(
                            R.string.comp_lemos_o_horario_da_foto_para, if (nsrHabilitado) stringResource(R.string.comp_e_o_nsr) else ""
                        )
                    } else {
                        stringResource(R.string.comp_toque_para_adicionar)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                BotaoSecundario(
                    texto = stringResource(R.string.comp_adicionar_comprovante),
                    icone = IconesApp.AdicionarFoto,
                    onClick = onCapturarFoto,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(fotoUri)
                            .allowHardware(true)
                            .build(),
                        contentDescription = stringResource(R.string.comp_comprovante),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )

                    if (isProcessingOcr) {
                        VarreduraOcr(accentColor = accentColor, modifier = Modifier.fillMaxSize())
                    }
                }

                AnimatedVisibility(
                    visible = ocrFalhou && !isProcessingOcr,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    AvisoLeituraFalhou()
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quebra de linha com fonte grande: os botões crescem, nunca cortam.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BotaoSecundario(
                        texto = stringResource(R.string.comp_trocar_foto),
                        icone = IconesApp.AdicionarFoto,
                        enabled = !isProcessingOcr,
                        onClick = onCapturarFoto
                    )
                    BotaoSecundario(
                        texto = stringResource(R.string.comp_ler_de_novo),
                        icone = IconesApp.Reiniciar,
                        enabled = !isProcessingOcr,
                        onClick = onReprocessarOcr
                    )
                    BotaoPerigo(
                        texto = stringResource(R.string.comp_remover),
                        icone = IconesApp.Lixeira,
                        enabled = !isProcessingOcr,
                        onClick = onRemoverFoto
                    )
                }
            }
        }
    }
}

/** Aviso (cor de warning do tema) para quando o OCR não conseguiu ler a foto. */
@Composable
private fun AvisoLeituraFalhou() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.appColors.warningContainer,
        modifier = Modifier.padding(top = 10.dp).fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                IconesApp.Informacao,
                contentDescription = null,
                tint = MaterialTheme.appColors.onWarningContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.comp_nao_deu_para_ler_a_foto),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.appColors.onWarningContainer
            )
        }
    }
}
