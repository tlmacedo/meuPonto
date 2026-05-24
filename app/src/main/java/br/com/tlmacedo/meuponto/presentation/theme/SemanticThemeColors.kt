package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun saldoColor(minutos: Int): Color = when {
    minutos > 0 -> MaterialTheme.colorScheme.secondary
    minutos < 0 -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun saldoContainerColor(minutos: Int): Color = when {
    minutos > 0 -> MaterialTheme.colorScheme.secondaryContainer
    minutos < 0 -> MaterialTheme.colorScheme.errorContainer
    else -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
fun warningColor(): Color = MaterialTheme.colorScheme.tertiary

@Composable
fun warningContainerColor(): Color = MaterialTheme.colorScheme.tertiaryContainer

@Composable
fun infoColor(): Color = MaterialTheme.colorScheme.primary

@Composable
fun infoContainerColor(): Color = MaterialTheme.colorScheme.primaryContainer

