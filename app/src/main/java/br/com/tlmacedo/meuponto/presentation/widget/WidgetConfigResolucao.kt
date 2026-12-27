// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetConfigResolucao.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import br.com.tlmacedo.meuponto.R

/** Descobre, pelo receiver do sistema, qual widget (e título) a tela de configuração está ajustando. */
internal fun Context.resolverWidget(appWidgetId: Int): Pair<GlanceAppWidget, String>? {
    val provider = AppWidgetManager.getInstance(this)
        .getAppWidgetInfo(appWidgetId)
        ?.provider
        ?: return null

    return when (provider.className) {
        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetReceiver" ->
            MeuPontoWidget() to getString(R.string.widget_resumo_do_dia)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistrosReceiver" ->
            MeuPontoWidgetRegistros() to getString(R.string.widget_ultimos_registros)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetDetalhadoReceiver" ->
            MeuPontoWidgetDetalhado() to getString(R.string.widget_resumo_detalhado)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoTotalReceiver" ->
            MeuPontoWidgetSaldoTotal() to getString(R.string.widget_banco_de_horas)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoDiaReceiver" ->
            MeuPontoWidgetSaldoDia() to getString(R.string.widget_saldo_do_dia)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetTrabDiaReceiver" ->
            MeuPontoWidgetTrabDia() to getString(R.string.widget_trabalhado_no_dia)

        "br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetFeriasCountdownReceiver" ->
            MeuPontoWidgetFeriasCountdown() to getString(R.string.widget_contador_de_ferias)

        else -> null
    }
}
