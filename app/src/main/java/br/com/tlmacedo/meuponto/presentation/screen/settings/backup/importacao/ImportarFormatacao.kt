package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoBancoHorasResolvidoPontoFacil
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val PT_BR_LOCALE: Locale = Locale.forLanguageTag("pt-BR")

internal fun formatarPontoExistente(
    ponto: Ponto,
    resources: Resources,
): String = buildString {
    append("• ")
    append(ponto.horaFormatada)

    if (ponto.temAjusteTolerancia) {
        append(resources.getString(R.string.importar_considerado))
        append(ponto.horaConsideradaFormatada)
    }

    ponto.nsr
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append(resources.getString(R.string.importar_nsr))
            append(it)
        }

    if (ponto.isEditadoManualmente) {
        append(resources.getString(R.string.importar_editado_manualmente))
    }

    ponto.observacao
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append(resources.getString(R.string.importar_observacao))
            append(it)
        }

    ponto.endereco
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append(resources.getString(R.string.importar_local))
            append(it)
        }
}

internal fun formatarPeriodoAusencia(
    ausencia: Ausencia,
    resources: Resources,
): List<String> {
    val dataFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)

    val linhas = mutableListOf<String>()

    val periodo = if (
        ausencia.dataInicio == ausencia.dataFim
    ) {
        ausencia.dataInicio.format(dataFormatter)
    } else {
        resources.getString(R.string.importar_a, ausencia.dataInicio.format(dataFormatter)) +
                ausencia.dataFim.format(dataFormatter)
    }

    linhas += resources.getString(R.string.importar_periodo, periodo)

    ausencia.horaInicio?.let { inicio ->
        val duracao = ausencia.duracaoDeclaracaoMinutos

        if (duracao != null && duracao > 0) {
            val fim = inicio.plusMinutes(duracao.toLong())

            linhas += buildString {
                append(resources.getString(R.string.importar_horario))
                append(inicio)
                append(resources.getString(R.string.importar_as))
                append(fim)
                append(" • ")
                append(formatarMinutosAusencia(duracao, resources))
            }
        } else {
            linhas += resources.getString(R.string.importar_inicio, inicio)
        }
    }

    ausencia.duracaoAbonoMinutos
        ?.takeIf { it > 0 }
        ?.let {
            linhas += resources.getString(R.string.importar_abono, formatarMinutosAusencia(it, resources))
        }

    ausencia.descricao
        ?.takeIf {
            it.isNotBlank() &&
                    !it.equals(
                        ausencia.tipo.descricao,
                        ignoreCase = true
                    )
        }
        ?.let {
            linhas += resources.getString(R.string.importar_descricao, it)
        }

    ausencia.observacao
        ?.takeIf { it.isNotBlank() }
        ?.let {
            linhas += resources.getString(R.string.importar_observacao_2, it)
        }

    val periodoAquisitivo = when {
        ausencia.dataInicioPeriodoAquisitivo != null &&
                ausencia.dataFimPeriodoAquisitivo != null -> {
            ausencia.dataInicioPeriodoAquisitivo.format(
                dataFormatter
            ) + resources.getString(R.string.importar_a_2) +
                    ausencia.dataFimPeriodoAquisitivo.format(
                        dataFormatter
                    )
        }

        !ausencia.periodoAquisitivo.isNullOrBlank() -> {
            ausencia.periodoAquisitivo
        }

        else -> null
    }

    periodoAquisitivo?.let {
        linhas += resources.getString(R.string.importar_periodo_aquisitivo, it)
    }

    if (!ausencia.imagemUri.isNullOrBlank()) {
        linhas += resources.getString(R.string.importar_anexo_imagem_disponivel)
    }

    if (!ausencia.ativo) {
        linhas += resources.getString(R.string.importar_situacao_desativada)
    }

    return linhas
}

internal fun formatarMinutosAusencia(
    totalMinutos: Int,
    resources: Resources,
): String {
    val horas = totalMinutos / 60
    val minutos = totalMinutos % 60

    return when {
        horas > 0 && minutos > 0 ->
            resources.getString(R.string.importar_h_min, horas, minutos.toString().padStart(2, '0'))

        horas > 0 ->
            "${horas}h"

        else ->
            "${minutos}min"
    }
}

@Composable
internal fun InfoRow(label: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

internal fun formatarDuracaoHumana(totalMinutos: Long?): String? {
    totalMinutos ?: return null
    val horas = totalMinutos / 60L
    val minutos = totalMinutos % 60L
    return buildString {
        if (horas > 0) append("%02dh".format(PT_BR_LOCALE, horas))
        if (minutos > 0) {
            if (isNotEmpty()) append(' ')
            append("%02dmin".format(PT_BR_LOCALE, minutos))
        }
        if (isEmpty()) append("00min")
    }
}

internal fun formatarPreviaAusencia(
    ausencia: br.com.tlmacedo.meuponto.domain.model.importacao.AusenciaResolvidaPontoFacil,
    resources: Resources,
): String {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
    val periodo = when {
        ausencia.dataInicio != ausencia.dataFim -> {
            val dias = java.time.temporal.ChronoUnit.DAYS.between(
                ausencia.dataInicio,
                ausencia.dataFim
            ) + 1
            resources.getString(
                R.string.importar_a_3,
                ausencia.dataInicio.format(fmt),
                ausencia.dataFim.format(fmt),
                resources.getQuantityString(R.plurals.importar_dias, formaPlural(dias.toInt()), dias),
            )
        }

        else -> ausencia.dataInicio.format(fmt)
    }
    val duracao = formatarDuracaoHumana(ausencia.duracaoMinutos)
    return buildString {
        append(ausencia.tipoAusencia.descricao)
        append(" • ")
        append(periodo)
        duracao?.let {
            append(" • ")
            append(it)
        }
        ausencia.horaInicio?.let {
            append(resources.getString(R.string.importar_inicio_2))
            append(it)
        }
    }
}

internal fun formatarPreviaEventoBanco(evento: EventoBancoHorasResolvidoPontoFacil): String {
    val sinal = if (evento.deltaMinutos > 0) "+" else ""
    val duracao = formatarDuracaoHumana(kotlin.math.abs(evento.deltaMinutos.toLong())) ?: "00min"
    return "${evento.tipoEvento.name.replace("_", " ")} • $sinal$duracao"
}

internal fun parseHoraOrNull(valor: String): LocalTime? =
    runCatching { LocalTime.parse(valor) }.getOrNull()
