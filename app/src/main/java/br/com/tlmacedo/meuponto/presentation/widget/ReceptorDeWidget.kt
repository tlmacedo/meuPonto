package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida

/**
 * Base dos receptores de widget. Com a restauração parada, ignora qualquer aviso do sistema e o widget fica com o último
 * desenho (C-122, spec §8.3).
 *
 * Em [onReceive], e não em `onUpdate`: remover o widget e mudar o tamanho também gravam em `files/datastore`.
 */
abstract class ReceptorDeWidget : GlanceAppWidgetReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (PortaoDaPartida.aberto) super.onReceive(context, intent)
    }
}
