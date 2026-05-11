package br.com.tlmacedo.meuponto.presentation.components.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlin.math.roundToInt

object AdMobTestIds {
    /**
     * ID oficial de banner de teste do Google AdMob.
     *
     * Substituir por ID real via BuildConfig/flavor antes da publicação.
     */
    const val BANNER = "ca-app-pub-3940256099942544/6300978111"
}

/**
 * Banner adaptativo do AdMob para Compose.
 *
 * Este componente não decide se pode ou não exibir anúncio.
 * Essa decisão fica no [AdBannerHost], baseado no estado Premium.
 */
@Composable
fun AdBannerComposable(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobTestIds.BANNER
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val density = context.resources.displayMetrics.density
            val adWidth = remember(maxWidth) {
                val widthDp = if (maxWidth == 0.dp) {
                    context.resources.configuration.screenWidthDp
                } else {
                    (maxWidth.value).roundToInt()
                }

                widthDp.coerceAtLeast(320)
            }

            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(
                            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                                ctx,
                                adWidth
                            )
                        )
                        this.adUnitId = adUnitId
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        loadAd(AdRequest.Builder().build())
                    }
                },
                update = { adView ->
                    if (adView.adUnitId != adUnitId) {
                        adView.adUnitId = adUnitId
                        adView.loadAd(AdRequest.Builder().build())
                    }
                }
            )
        }
    }
}
