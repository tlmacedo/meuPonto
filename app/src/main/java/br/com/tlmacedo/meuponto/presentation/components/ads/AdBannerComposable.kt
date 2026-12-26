package br.com.tlmacedo.meuponto.presentation.components.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.tlmacedo.meuponto.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlin.math.roundToInt
import timber.log.Timber
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

object AdMobIds {
    /**
     * Debug usa ID oficial de teste.
     * Release usa o bloco real configurado no build.gradle.kts.
     */
    val BANNER: String
        get() = BuildConfig.ADMOB_BANNER_ID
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
    adUnitId: String = AdMobIds.BANNER
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                shape = RoundedCornerShape(0.dp)
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.comp_publicidade),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
            ) {
            val density = context.resources.displayMetrics.density
            val adWidth = remember(maxWidth) {
                val widthDp = if (maxWidth == 0.dp) {
                    configuration.screenWidthDp
                } else {
                    (maxWidth.value).roundToInt()
                }

                widthDp.coerceAtLeast(320)
            }

            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    Timber.d("AdBannerComposable: criando AdView adUnitId=%s adWidth=%d", adUnitId, adWidth)

                    AdView(ctx).apply {
                        setAdSize(
                            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                                ctx,
                                adWidth
                            )
                        )
                        this.adUnitId = adUnitId
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                Timber.d("AdBannerComposable: onAdLoaded")
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                Timber.w(
                                    "AdBannerComposable: onAdFailedToLoad code=%d domain=%s message=%s",
                                    error.code,
                                    error.domain,
                                    error.message
                                )
                            }

                            override fun onAdImpression() {
                                Timber.d("AdBannerComposable: onAdImpression")
                            }
                        }
                        loadAd(AdRequest.Builder().build())
                    }
                },
                update = { adView ->
                    Timber.d("AdBannerComposable: update adUnitId=%s", adUnitId)
                    if (adView.adUnitId != adUnitId) {
                        adView.adUnitId = adUnitId
                        adView.loadAd(AdRequest.Builder().build())
                    }
                }
            )
            }
        }
    }
}
