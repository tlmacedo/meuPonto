// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaDescricao.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.descricaoDiasDeFerias
import br.com.tlmacedo.meuponto.presentation.screen.history.nomeCurtoDoFeriado
import java.time.LocalDate
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.R

/** Tamanho do rótulo do tipo ("Feriado", "Férias", "Falta") na célula. */
internal val TAMANHO_ROTULO_TIPO = 10.sp

/** Tamanhos tentados para a descrição (do maior ao piso de 8sp). */
internal val TAMANHOS_DESCRICAO = listOf(10.sp, 9.sp, 8.sp)

/** Texto do tipo da categoria na célula. */
internal fun rotuloDoTipoDaCategoria(res: Resources, categoria: CategoriaDia): String = when (categoria) {
    CategoriaDia.FERIADO -> res.getString(R.string.comp_feriado)
    CategoriaDia.FERIAS -> res.getString(R.string.comp_ferias)
    CategoriaDia.FALTA -> res.getString(R.string.comp_falta)
}

/**
 * Descrição curta da categoria (2ª linha da célula): nome curto do feriado, "3/20 dias" nas férias e "just." na
 * falta justificada; `null` quando não há o que dizer (falta injustificada, feriado sem nome).
 */
internal fun descricaoDaCategoria(res: Resources, data: LocalDate, infoDia: InfoDiaHistorico, categoria: CategoriaDia): String? =
    when (categoria) {
        CategoriaDia.FERIADO -> infoDia.feriado?.nome?.let { nomeCurtoDoFeriado(res, it) }
        CategoriaDia.FERIAS -> ausenciaDaCategoria(infoDia, categoria)?.let { descricaoDiasDeFerias(res, data, it.dataInicio, it.dataFim) }
        CategoriaDia.FALTA ->
            if (ausenciaDaCategoria(infoDia, categoria)?.tipo == TipoAusencia.Falta.Justificada) res.getString(R.string.comp_just) else null
    }

/** Ausência da categoria (férias ou falta) que cobre o dia, ou a primeira encontrada. */
internal fun ausenciaDaCategoria(infoDia: InfoDiaHistorico, categoria: CategoriaDia) =
    (listOfNotNull(infoDia.ausenciaPrincipal) + infoDia.ausencias).firstOrNull {
        when (categoria) {
            CategoriaDia.FERIAS -> it.tipo is TipoAusencia.Ferias
            CategoriaDia.FALTA -> it.tipo is TipoAusencia.Falta
            CategoriaDia.FERIADO -> false
        }
    }

/** Linha do tipo seguida da descrição (se houver), na cor de contraste da categoria. */
@Composable
internal fun TipoEDescricaoDaCategoria(
    data: LocalDate,
    infoDia: InfoDiaHistorico,
    categoria: CategoriaDia,
    sobreFundoDaCategoria: Boolean,
    comDescricao: Boolean = true
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RotuloTipoCategoria(categoria, sobreFundoDaCategoria)
        val recursos = LocalContext.current.resources
        if (comDescricao) descricaoDaCategoria(recursos, data, infoDia, categoria)?.let { DescricaoCategoria(it, categoria, sobreFundoDaCategoria) }
    }
}

/**
 * Rótulo do tipo: 10sp SemiBold, contraste >= 7:1. Escala de fonte travada em 1.0 (a célula é densa);
 * nunca quebra a palavra e, se não couber, termina em reticências.
 */
@Composable
internal fun RotuloTipoCategoria(categoria: CategoriaDia, sobreFundoDaCategoria: Boolean) {
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, 1f)) {
        Text(
            text = rotuloDoTipoDaCategoria(LocalContext.current.resources, categoria),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontSize = TAMANHO_ROTULO_TIPO),
            fontWeight = FontWeight.Bold,
            color = corTextoDaCategoria(categoria, sobreFundoDaCategoria),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Descrição da categoria em até 2 linhas, quebrando só nos espaços. O tamanho desce de 10sp até o piso de 8sp
 * até que nenhuma palavra seja partida e o texto caiba em 2 linhas; só então usa uma linha com reticências.
 */
@Composable
internal fun DescricaoCategoria(texto: String, categoria: CategoriaDia, sobreFundoDaCategoria: Boolean) {
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, 1f)) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val medidor = rememberTextMeasurer()
            val base = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
            val larguraPx = constraints.maxWidth
            val tamanho: TextUnit? = remember(texto, larguraPx, base) {
                TAMANHOS_DESCRICAO.firstOrNull { sz ->
                    val estilo: TextStyle = base.copy(fontSize = sz, lineHeight = sz * 1.2f)
                    val palavrasCabem = texto.split(' ').all {
                        medidor.measure(it, estilo, softWrap = false, maxLines = 1).size.width <= larguraPx
                    }
                    palavrasCabem && !medidor.measure(
                        texto, estilo, maxLines = 2, constraints = Constraints(maxWidth = larguraPx)
                    ).hasVisualOverflow
                }
            }
            Text(
                text = texto,
                style = (tamanho ?: TAMANHOS_DESCRICAO.last()).let { base.copy(fontSize = it, lineHeight = it * 1.2f) },
                color = corTextoDaCategoria(categoria, sobreFundoDaCategoria),
                textAlign = TextAlign.Center,
                maxLines = if (tamanho != null) 2 else 1,
                softWrap = tamanho != null,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
