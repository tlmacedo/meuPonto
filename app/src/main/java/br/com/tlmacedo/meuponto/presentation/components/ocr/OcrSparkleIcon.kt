package br.com.tlmacedo.meuponto.presentation.components.ocr

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Ícone visual para sinalizar que determinado campo foi preenchido por OCR.
 */
@Composable
fun OcrSparkleIcon(
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.comp_preenchido_por_ocr)
) {
    Icon(
        imageVector = IconesApp.Sugestao,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.tertiary
    )
}

