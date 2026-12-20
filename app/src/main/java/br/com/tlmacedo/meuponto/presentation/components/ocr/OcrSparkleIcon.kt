package br.com.tlmacedo.meuponto.presentation.components.ocr

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Ícone visual para sinalizar que determinado campo foi preenchido por OCR.
 */
@Composable
fun OcrSparkleIcon(
    modifier: Modifier = Modifier,
    contentDescription: String = "Preenchido por OCR"
) {
    Icon(
        imageVector = IconesApp.Sugestao,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.tertiary
    )
}

