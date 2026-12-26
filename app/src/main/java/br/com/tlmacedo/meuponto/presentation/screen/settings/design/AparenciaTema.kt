package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.AppTheme
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme

/** Ordem dos temas na lista (a mesma de antes do redesenho). */
private val TEMAS_NA_LISTA = listOf(
    AppTheme.LIGHT,
    AppTheme.DARK,
    AppTheme.LIGHT_PREMIUM,
    AppTheme.DARK_PREMIUM,
    AppTheme.DARKULA,
    AppTheme.AMOLED_DARK,
    AppTheme.SYSTEM,
)

/**
 * Seletor de tema: linhas finas com amostra do próprio tema. Tocar em um tema abre a prévia (não grava);
 * temas premium continuam selecionáveis para prévia, e o selo "Premium" aparece enquanto a assinatura não estiver ativa.
 */
@Composable
internal fun SeletorTema(
    temaSelecionado: String,
    isPremiumAtivo: Boolean,
    onPrevisualizar: (String) -> Unit,
) {
    Column {
        TEMAS_NA_LISTA.forEachIndexed { indice, tema ->
            if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val bloqueado = tema.isPremium && !isPremiumAtivo
            LinhaSelecaoAparencia(
                titulo = stringResource(tema.titulo),
                subtitulo = stringResource(tema.subtitulo),
                selecionado = temaSelecionado == tema.key,
                onClick = { onPrevisualizar(tema.key) },
                selo = if (bloqueado) ({ SeloPremiumNeutro() }) else null,
            ) {
                AmostraTema(tema)
            }
        }
    }
}

/**
 * Miniatura com fundo, texto e acento do tema. As cores vêm do esquema do próprio tema (lido dentro de
 * [MeuPontoTheme] forçado), sem literais de cor. "Sistema" mostra metade clara e metade escura.
 */
@Composable
private fun AmostraTema(tema: AppTheme) {
    val moldura = Modifier
        .size(width = 44.dp, height = 36.dp)
        .clip(MaterialTheme.shapes.small)
    if (tema == AppTheme.SYSTEM) {
        Row(modifier = moldura.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)) {
            MeuPontoTheme(darkTheme = false, temaForcado = "system") {
                Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.background))
            }
            MeuPontoTheme(darkTheme = true, temaForcado = "system") {
                Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.background))
            }
        }
    } else {
        MeuPontoTheme(temaForcado = tema.key) {
            val esquema = MaterialTheme.colorScheme
            Box(
                modifier = moldura
                    .background(esquema.background)
                    .border(1.dp, esquema.outline, MaterialTheme.shapes.small),
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(start = 6.dp, top = 8.dp)) {
                    Box(Modifier.width(24.dp).height(3.dp).background(esquema.onBackground))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(15.dp).height(3.dp).background(esquema.onSurfaceVariant))
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(esquema.primary),
                )
            }
        }
    }
}
