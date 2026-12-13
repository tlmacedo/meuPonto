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


/** O tema escuro padrão usa a paleta "Escuro 1" (o primário é o Verde Lanterna). */
@Composable
fun temaEscuro1(): Boolean = MaterialTheme.colorScheme.primary == Escuro1Destaque

/**
 * Cor de acento para texto, ícones e chips que NÃO são a ação principal.
 *
 * Na paleta Escuro 1 o Verde Lanterna é reservado ao botão principal e ao foco (cerca de 10% da tela);
 * o resto usa Pergaminho. Nos demais temas continua sendo o primário.
 */
@Composable
fun acentoSecundario(): Color =
    if (temaEscuro1()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary

/**
 * Cor do conteúdo do botão de registro. Na paleta Escuro 1 só a Entrada habilitada (fundo Lanterna) usa texto escuro;
 * a Saída (vermelho) segue branca e o desabilitado usa a cor de conteúdo da superfície, para continuar legível.
 */
@Composable
fun conteudoBotaoRegistro(habilitado: Boolean, isEntrada: Boolean): Color = when {
    !temaEscuro1() -> Color.White
    !habilitado -> MaterialTheme.colorScheme.onSurfaceVariant
    isEntrada -> MaterialTheme.colorScheme.onPrimary
    else -> Color.White
}

/** Entrada, Saída e "concluído": no Escuro 1 usam os tons do tema escuro; nos demais temas não mudam. */
@Composable
fun corEntrada(): Color = if (temaEscuro1()) DarkEntradaColor else EntradaColor

@Composable
fun corSaida(): Color = if (temaEscuro1()) DarkSaidaColor else SaidaColor

@Composable
fun corConcluido(): Color = if (temaEscuro1()) Escuro1Concluido else EntradaColor
