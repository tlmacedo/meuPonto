package br.com.tlmacedo.meuponto.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.MainActivity
import kotlin.math.abs

object ResumoDiaRemoteViewsRenderer {

    const val ACTION_REFRESH_RESUMO_DIA =
        "br.com.tlmacedo.meuponto.ACTION_REFRESH_RESUMO_DIA_WIDGET"

    data class Dados(
        val emprego: String,
        val horasHoje: String,
        val saldoDia: String,
        val saldoTotal: String,
        val metaDia: String,
        val progresso: Int,
        val previsao: String,
        val atualizacao: String
    )

    private data class TempoVisual(
        val texto: String,
        val label: String,
        val minutos: Int
    ) {
        val isNegativo: Boolean get() = minutos < 0
        val isPositivo: Boolean get() = minutos > 0
        val isNeutro: Boolean get() = minutos == 0
    }

    fun update(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        dados: Dados
    ) {
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, buildViews(context, dados, appWidgetId))
        }
    }

    fun updatePlaceholder(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        update(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            dados = Dados(
                emprego = "Meu Ponto",
                horasHoje = "00h 00min",
                saldoDia = "00h 00min",
                saldoTotal = "00h 00min",
                metaDia = "08h 00min",
                progresso = 0,
                previsao = "--:--",
                atualizacao = "--/--/---- --:--"
            )
        )
    }

    private fun buildViews(context: Context, dados: Dados, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_resumo_dia_remote)

        val trabalhado = tempoVisual(dados.horasHoje, exibirSinalPositivo = false)
        val saldoDia = tempoVisual(dados.saldoDia, exibirSinalPositivo = true)
        val banco = tempoVisual(dados.saldoTotal, exibirSinalPositivo = true)
        val meta = tempoVisual(dados.metaDia, exibirSinalPositivo = false)

        views.setTextViewText(R.id.resumo_dia_emprego, dados.emprego.uppercase())
        views.setTextViewText(R.id.resumo_dia_status, "Atualizado agora")

        views.setTextViewText(R.id.resumo_dia_trab_valor, trabalhado.texto)
        views.setTextViewText(R.id.resumo_dia_trab_meta, "Meta: ${meta.texto}")

        views.setTextViewText(R.id.resumo_dia_saldo_valor, saldoDia.texto)
        views.setTextViewText(R.id.resumo_dia_saldo_label, "● ${saldoDia.label}")
        views.setTextColor(R.id.resumo_dia_saldo_valor, corTempo(saldoDia))
        views.setTextColor(R.id.resumo_dia_saldo_label, corTempo(saldoDia))

        views.setTextViewText(R.id.resumo_dia_banco_valor, banco.texto)
        views.setTextColor(R.id.resumo_dia_banco_valor, corBanco(banco))

        views.setProgressBar(
            R.id.resumo_dia_progress,
            100,
            dados.progresso.coerceIn(0, 100),
            false
        )
        views.setTextViewText(R.id.resumo_dia_progress_inicio, "0h")
        views.setTextViewText(
            R.id.resumo_dia_progress_meta,
            "${dados.progresso.coerceIn(0, 100)}% · ${meta.texto}"
        )

        views.setTextViewText(R.id.resumo_dia_previsao_hora, dados.previsao.ifBlank { "--:--" })
        views.setTextViewText(
            R.id.resumo_dia_atualizacao,
            dados.atualizacao.ifBlank { "--/--/---- --:--" })

        views.setViewVisibility(
            R.id.resumo_dia_saldo_icon,
            if (saldoDia.isNeutro) View.INVISIBLE else View.VISIBLE
        )
        views.setTextViewText(
            R.id.resumo_dia_saldo_icon,
            when {
                saldoDia.isNegativo -> "↘"
                saldoDia.isPositivo -> "↗"
                else -> "•"
            }
        )

        val openIntent = Intent(context, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshIntent = Intent(context, MeuPontoWidgetReceiver::class.java).apply {
            action = ACTION_REFRESH_RESUMO_DIA
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            10000 + appWidgetId,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        views.setOnClickPendingIntent(R.id.resumo_dia_root, openPendingIntent)
        views.setOnClickPendingIntent(R.id.resumo_dia_refresh, refreshPendingIntent)

        return views
    }

    private fun corTempo(visual: TempoVisual): Int {
        return when {
            visual.isNeutro -> Color.WHITE
            visual.isNegativo -> Color.rgb(255, 90, 95)
            else -> Color.rgb(69, 224, 122)
        }
    }

    private fun corBanco(visual: TempoVisual): Int {
        return when {
            visual.isNeutro -> Color.WHITE
            visual.isNegativo -> Color.rgb(255, 90, 95)
            else -> Color.rgb(63, 140, 255)
        }
    }

    private fun tempoVisual(valor: String, exibirSinalPositivo: Boolean): TempoVisual {
        val minutos = minutosDoTexto(valor)
        val absMin = abs(minutos)
        val horas = absMin / 60
        val mins = absMin % 60
        val base = "${horas.toString().padStart(2, '0')}h ${mins.toString().padStart(2, '0')}min"

        val texto = when {
            minutos > 0 && exibirSinalPositivo -> "+$base"
            minutos < 0 -> "-$base"
            else -> base
        }

        val label = when {
            minutos > 0 -> "Positivo"
            minutos < 0 -> "Negativo"
            else -> "Neutro"
        }

        return TempoVisual(texto = texto, label = label, minutos = minutos)
    }

    private fun minutosDoTexto(valor: String): Int {
        val texto = valor.trim().lowercase().replace(" ", "")
        val sinal = if (texto.startsWith("-")) -1 else 1
        val semSinal = texto.removePrefix("+").removePrefix("-")

        val horas = Regex("""(\d+)h""")
            .find(semSinal)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?: 0

        val minutos = Regex("""h(\d+)min""")
            .find(semSinal)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?: Regex("""(\d+)min""")
                .find(semSinal)
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
            ?: 0

        return sinal * ((horas * 60) + minutos)
    }
}
