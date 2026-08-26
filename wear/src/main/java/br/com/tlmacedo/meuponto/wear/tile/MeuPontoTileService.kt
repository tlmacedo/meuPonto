package br.com.tlmacedo.meuponto.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.Colors
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import br.com.tlmacedo.meuponto.wear.MainActivity
import br.com.tlmacedo.meuponto.wear.data.WearSyncConstants
import com.google.android.gms.wearable.Wearable
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.tasks.await

class MeuPontoTileService : TileService() {
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        serviceScope.future {
            val dataClient = Wearable.getDataClient(this@MeuPontoTileService)
            val dataItems = dataClient.dataItems.await()

            var saldo = "00:00"
            var emExpediente = false

            dataItems.forEach { item ->
                if (item.uri.path == WearSyncConstants.PATH_PONTO_STATUS) {
                    val dataMap =
                        com.google.android.gms.wearable.DataMapItem.fromDataItem(item).dataMap
                    saldo = dataMap.getString(WearSyncConstants.KEY_SALDO_ATUAL, "00:00")
                    emExpediente = dataMap.getBoolean(WearSyncConstants.KEY_EM_EXPEDIENTE, false)
                }
            }

            TileBuilders.Tile.Builder()
                .setResourcesVersion("1")
                .setTileTimeline(
                    TimelineBuilders.Timeline.Builder()
                        .addTimelineEntry(
                            TimelineBuilders.TimelineEntry.Builder()
                                .setLayout(
                                    LayoutElementBuilders.Layout.Builder()
                                        .setRoot(
                                            layout(
                                                saldo,
                                                emExpediente,
                                                requestParams.deviceConfiguration
                                            )
                                        )
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build()
        }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> =
        serviceScope.future {
            ResourceBuilders.Resources.Builder()
                .setVersion("1")
                .build()
        }

    private fun layout(saldo: String, emExpediente: Boolean, deviceParameters: DeviceParameters) =
        PrimaryLayout.Builder(deviceParameters)
            .setResponsiveContentInsetEnabled(true)
            .setPrimaryLabelTextContent(
                Text.Builder(this, "MeuPonto")
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(0xFFBBBBBB.toInt()))
                    .build()
            )
            .setContent(
                LayoutElementBuilders.Column.Builder()
                    .addContent(
                        Text.Builder(this, "Saldo: $saldo")
                            .setTypography(Typography.TYPOGRAPHY_TITLE2)
                            .setColor(argb(if (saldo.startsWith("-")) 0xFFEF5350.toInt() else 0xFF66BB6A.toInt()))
                            .build()
                    )
                    .addContent(
                        Text.Builder(this, if (emExpediente) "TRABALHANDO" else "FORA")
                            .setTypography(Typography.TYPOGRAPHY_BODY2)
                            .build()
                    )
                    .build()
            )
            .setPrimaryChipContent(
                androidx.wear.protolayout.material.Chip.Builder(
                    this, ModifiersBuilders.Clickable.Builder()
                        .setOnClick(
                            ActionBuilders.launchAction(
                                android.content.ComponentName(
                                    this,
                                    MainActivity::class.java
                                )
                            )
                        )
                        .build(), deviceParameters
                )
                    .setPrimaryLabelContent(if (emExpediente) "SAÍDA" else "ENTRADA")
                    .setChipColors(
                        androidx.wear.protolayout.material.ChipColors.primaryChipColors(
                            Colors(
                                0xFF2196F3.toInt(),
                                0xFFFFFFFF.toInt(),
                                0xFF000000.toInt(),
                                0xFF000000.toInt()
                            )
                        )
                    )
                    .build()
            )
            .build()

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
