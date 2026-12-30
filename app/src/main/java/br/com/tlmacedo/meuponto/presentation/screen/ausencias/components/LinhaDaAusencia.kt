package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Linha de uma ausência na lista, dentro do cartão do ano (padrão de lista em seções, C-80).
 *
 * Neutra, na regra 60/30/10: o tipo se reconhece pelo ícone (`toIcon`, catálogo Phosphor) em Pergaminho num círculo
 * neutro e pelo nome, nunca por cor. A duração vai numa etiqueta neutra; o clipe indica comprovante anexado. O corpo
 * todo é o alvo de toque e o ⋮ fica à direita com alvo de 48dp.
 *
 * @updated 1.2.20 - Ações agrupadas em menu de três pontos
 * @updated C-80 - Sem cor por tipo nem emoji; vira linha do cartão do ano
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinhaDaAusencia(
    ausencia: Ausencia,
    onEditar: () -> Unit,
    // null oculta o item "Excluir ausência" do menu
    onExcluir: (() -> Unit)? = null,
    onVisualizarImagem: (() -> Unit)? = null,
    onAdicionarImagem: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val descAcessibilidade = stringResource(
        R.string.ausencia_acessibilidade_card,
        stringResource(ausencia.tipo.rotuloRes()),
        formatarDataComDiaSemana(ausencia)
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().alpha(if (ausencia.ativo) 1f else 0.55f)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = descAcessibilidade
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ícone do tipo: círculo neutro, ícone em Pergaminho (acentoSecundario).
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ausencia.tipo.toIcon(),
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // FlowRow: com fonte grande a etiqueta e o clipe descem em vez de cortar o nome do tipo.
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tituloDoTipo(ausencia),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    EtiquetaNeutra(etiquetaDeDuracao(ausencia))
                    if (!ausencia.imagemUri.isNullOrBlank()) {
                        Icon(
                            imageVector = IconesApp.Anexo,
                            contentDescription = stringResource(R.string.ausencia_com_comprovante),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = formatarDataComDiaSemana(ausencia),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                detalhesDoTipo(ausencia).forEach { linha ->
                    Text(
                        text = linha,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Só um acionador compacto; as operações ficam no menu ⋮.
        BotaoMaisAcoes(
            nome = stringResource(R.string.ausencia_nome_item),
            aberto = showMenu,
            onAbrir = { showMenu = true },
            onFechar = { showMenu = false }
        ) {
            if (ausencia.imagemUri.isNullOrBlank()) {
                if (onAdicionarImagem != null) {
                    ItemMenuAcao(stringResource(R.string.ausencia_adicionar_imagem), IconesApp.Camera) {
                        showMenu = false
                        onAdicionarImagem()
                    }
                }
            } else if (onVisualizarImagem != null) {
                ItemMenuAcao(stringResource(R.string.ausencia_ver_imagem), IconesApp.VerImagem) {
                    showMenu = false
                    onVisualizarImagem()
                }
            }
            ItemMenuAcao(stringResource(R.string.ausencia_menu_editar), IconesApp.Editar) {
                showMenu = false
                onEditar()
            }
            if (onExcluir != null) {
                ItemMenuAcao(stringResource(R.string.ausencia_menu_excluir), IconesApp.Lixeira, erro = true) {
                    showMenu = false
                    onExcluir()
                }
            }
        }
    }
}

/** Etiqueta neutra (contorno fino, texto `onSurfaceVariant`), para a duração da ausência. */
@Composable
private fun EtiquetaNeutra(texto: String) {
    Surface(
        shape = CircleShape,
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Nome do tipo como a lista o mostra (o Abono tem texto próprio). */
@Composable
private fun tituloDoTipo(ausencia: Ausencia): String =
    if (ausencia.tipo == TipoAusencia.Abono) {
        stringResource(R.string.ausencia_abono)
    } else {
        stringResource(
            when (ausencia.tipo) {
                TipoAusencia.Ferias -> R.string.tipo_ausencia_ferias
                TipoAusencia.Atestado -> R.string.tipo_ausencia_atestado
                TipoAusencia.Declaracao -> R.string.tipo_ausencia_declaracao
                TipoAusencia.Falta.Justificada -> R.string.tipo_ausencia_falta_justificada
                TipoAusencia.DayOff -> R.string.tipo_ausencia_folga
                TipoAusencia.Falta.Injustificada -> R.string.tipo_ausencia_falta_injustificada
                else -> R.string.tipo_ausencia_declaracao // Fallback
            }
        )
    }

/** Etiqueta de duração: horas declaradas (declaração e abono) ou quantidade de dias (os demais tipos). */
@Composable
private fun etiquetaDeDuracao(ausencia: Ausencia): String =
    if (ausencia.tipo == TipoAusencia.Declaracao || ausencia.tipo == TipoAusencia.Abono) {
        formatarMinutosString(ausencia.duracaoDeclaracaoMinutos ?: 0)
    } else if (ausencia.quantidadeDias == 1) {
        stringResource(R.string.ausencia_periodo_dias_singular, 1)
    } else {
        stringResource(R.string.ausencia_periodo_dias_plural, ausencia.quantidadeDias)
    }

/** Linhas de detalhe sob a data: período aquisitivo (férias), hora e abono (declaração), descrição e observação. */
@Composable
private fun detalhesDoTipo(ausencia: Ausencia): List<String> = buildList {
    val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val rotuloPa = stringResource(R.string.ausencia_periodo_aquisitivo)
    when (ausencia.tipo) {
        TipoAusencia.Ferias -> {
            if (ausencia.dataInicioPeriodoAquisitivo != null && ausencia.dataFimPeriodoAquisitivo != null) {
                add("$rotuloPa: ${ausencia.dataInicioPeriodoAquisitivo.format(formato)} - " +
                    ausencia.dataFimPeriodoAquisitivo.format(formato))
            } else if (!ausencia.periodoAquisitivo.isNullOrBlank()) {
                add("$rotuloPa: ${ausencia.periodoAquisitivo}")
            }
        }
        TipoAusencia.Declaracao, TipoAusencia.Abono -> {
            ausencia.horaInicio?.let { add("${it.toString().substring(0, 5)} • ${formatarMinutosString(ausencia.duracaoDeclaracaoMinutos ?: 0)}") }
            ausencia.duracaoAbonoMinutos?.let { add(stringResource(R.string.ausencia_abono_valor, formatarMinutosString(it))) }
        }
        else -> Unit
    }
    // A descrição só entra se não repetir o título; a observação pode ocupar até duas linhas.
    ausencia.descricao
        ?.takeIf { d ->
            d.isNotBlank() &&
                !d.equals(ausencia.tipoDescricao, ignoreCase = true) &&
                !d.equals(ausencia.tipo.descricao, ignoreCase = true)
        }
        ?.let { add(it) }
    ausencia.observacao?.takeIf { it.isNotBlank() }?.let { add(it) }
}

/** Formata a data da ausência incluindo o dia da semana. */
private fun formatarDataComDiaSemana(ausencia: Ausencia): String {
    val locale = Locale.forLanguageTag("pt-BR")
    val dataInicio = ausencia.dataInicio
    val dataFim = ausencia.dataFim

    val diaSemanaInicio = dataInicio.dayOfWeek
        .getDisplayName(TextStyle.SHORT, locale)
        .replaceFirstChar { it.uppercase() }
        .removeSuffix(".")

    val diaInicio = dataInicio.dayOfMonth.toString().padStart(2, '0')
    val mesInicio = dataInicio.monthValue.toString().padStart(2, '0')
    val anoInicio = dataInicio.year

    return if (ausencia.isDiaUnico) {
        "$diaInicio/$mesInicio/$anoInicio ($diaSemanaInicio)"
    } else {
        val diaFim = dataFim.dayOfMonth.toString().padStart(2, '0')
        val mesFim = dataFim.monthValue.toString().padStart(2, '0')
        val anoFim = dataFim.year

        if (anoInicio == anoFim) {
            "$diaInicio/$mesInicio - $diaFim/$mesFim/$anoInicio"
        } else {
            "$diaInicio/$mesInicio/$anoInicio - $diaFim/$mesFim/$anoFim"
        }
    }
}

@Composable
private fun formatarMinutosString(minutos: Int): String {
    val horas = minutos / 60
    val mins = minutos % 60
    return when {
        horas > 0 && mins > 0 -> stringResource(R.string.ausencia_minutos_completo, horas, mins)
        horas > 0 -> stringResource(R.string.ausencia_minutos_apenas_horas, horas)
        else -> stringResource(R.string.ausencia_minutos_apenas_minutos, mins)
    }
}
