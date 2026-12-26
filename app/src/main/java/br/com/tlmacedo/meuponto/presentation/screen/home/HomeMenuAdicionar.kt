// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeMenuAdicionar.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.MotionSpecs
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.*
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource

private class OpcaoAdicionar(@StringRes val rotulo: Int, val icone: ImageVector, val acao: HomeAction)

private val opcoes = listOf(
    OpcaoAdicionar(R.string.home_registrar_ausencia, IconesApp.Ausencia, HomeAction.AdicionarAusencia),
    OpcaoAdicionar(R.string.home_registrar_feriado, IconesApp.Calendario, HomeAction.AdicionarFeriado),
    OpcaoAdicionar(R.string.home_menu_ajuste_de_saldo, IconesApp.Inverter, HomeAction.AbrirNovoAjusteSaldo),
)

/**
 * O que flutua sobre a Home. Com a barra fixa é só o menu do "+" (à esquerda, acima dela); com o telefone
 * deitado continuam o "+" e, depois de rolar, o mini botão de registro.
 */
@Composable
internal fun HomeBotoesFlutuantes(
    uiState: HomeUiState,
    barraFixa: Boolean,
    menuAberto: Boolean,
    onMenuChange: (Boolean) -> Unit,
    exibirRegistroCompacto: Boolean,
    onAction: (HomeAction) -> Unit,
) {
    val desligado = rememberAnimacoesDesligadas()
    val escolher: (HomeAction) -> Unit = {
        onMenuChange(false)
        onAction(it)
    }
    if (menuAberto) BackHandler { onMenuChange(false) }
    // Speed dial: sem movimento com "Remover animações".
    val entrada = if (desligado) EnterTransition.None else
        fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 }
    val saida = if (desligado) ExitTransition.None else
        fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 }

    if (barraFixa) {
        val adaptive = LocalAdaptiveInfo.current
        // O Scaffold já recua 16dp; o resto alinha o menu com o "+" da barra.
        val recuo = (adaptive.screenHorizontalPadding - 16.dp).coerceAtLeast(0.dp)
        AnimatedVisibility(visible = menuAberto, enter = entrada, exit = saida) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = recuo)
            ) {
                opcoes.forEach { ItemDoMenu(stringResource(it.rotulo), it.icone) { escolher(it.acao) } }
            }
        }
        return
    }

    val rotacao by animateFloatAsState(
        targetValue = if (menuAberto) 45f else 0f,
        animationSpec = MotionSpecs.respeitando(desligado, tween(durationMillis = 300)),
        label = "fab_rotation"
    )
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AnimatedVisibility(
            visible = exibirRegistroCompacto && uiState.podeRegistrarPonto && !menuAberto,
            enter = if (desligado) EnterTransition.None else
                fadeIn(MotionSpecs.rapido()) + scaleIn(MotionSpecs.rapido(), initialScale = 0.8f),
            exit = if (desligado) ExitTransition.None else
                fadeOut(MotionSpecs.rapido()) + scaleOut(MotionSpecs.rapido(), targetScale = 0.8f)
        ) {
            SmallFloatingActionButton(
                onClick = { onAction(HomeAction.RegistrarPontoAgora) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = FloatingActionButtonDefaults.smallShape,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(IconesApp.Ponto, contentDescription = stringResource(R.string.home_registrar_ponto))
            }
        }

        AnimatedVisibility(visible = menuAberto, enter = entrada, exit = saida) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                opcoes.forEach { SpeedDialItem(stringResource(it.rotulo), it.icone) { escolher(it.acao) } }
            }
        }

        FloatingActionButton(
            onClick = { onMenuChange(!menuAberto) },
            // Tonal: ação secundária; o destaque fica no registrar ponto.
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = FloatingActionButtonDefaults.shape,
            elevation = FloatingActionButtonDefaults.elevation()
        ) {
            Icon(
                imageVector = IconesApp.Adicionar,
                contentDescription = if (menuAberto) stringResource(R.string.home_fechar_menu) else stringResource(R.string.home_adicionar),
                modifier = Modifier.graphicsLayer { rotationZ = rotacao }
            )
        }
    }
}

/** Item do menu acima da barra: fundo sólido, porque fica sobre a lista. */
@Composable
private fun ItemDoMenu(rotulo: String, icone: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.heightIn(min = 52.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(rotulo, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemedOutlinedSurface(shape = RoundedCornerShape(MeuPontoTokens.Raio.Medio)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = FloatingActionButtonDefaults.smallShape,
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}
