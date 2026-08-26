package br.com.tlmacedo.meuponto.wear.service

import androidx.wear.tiles.TileService
import br.com.tlmacedo.meuponto.wear.data.WearSyncConstants
import br.com.tlmacedo.meuponto.wear.tile.MeuPontoTileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

/**
 * CHM-20260822-D8EEE0D0: sem isso, a Tile só atualizava quando o próprio
 * Wear OS decidia re-consultar `onTileRequest` — nunca em reação a um novo
 * status vindo do celular. `onMessageReceived` fica vazio de propósito: o
 * único comando hoje ("register_point") é enviado pelo relógio, não
 * recebido por ele.
 */
class DataLayerListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)

        val statusMudou = dataEvents.any { event ->
            event.type == DataEvent.TYPE_CHANGED &&
                    event.dataItem.uri.path == WearSyncConstants.PATH_PONTO_STATUS
        }
        if (statusMudou) {
            TileService.getUpdater(this).requestUpdate(MeuPontoTileService::class.java)
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
    }
}
