package br.com.tlmacedo.meuponto.presentation.components.ads

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.util.findActivity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import timber.log.Timber

/**
 * Controla carregamento e exibição de interstitial em pontos não intrusivos.
 *
 * Regras:
 * - nunca bloqueia o fluxo principal;
 * - nunca exibe para Premium, pois depende de [AdsViewModel];
 * - no máximo 1 exibição a cada 30 minutos por instância/sessão de composição;
 * - se não carregou, apenas agenda novo carregamento e segue a vida.
 */
class AdsInterstitialManager(
    private val activity: Activity,
    private val adUnitId: String = BuildConfig.ADMOB_INTERSTITIAL_ID,
    private val intervaloMinimoMillis: Long = 30 * 60 * 1000L
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading: Boolean = false
    private var ultimoShowEmMillis: Long = 0L

    fun preload() {
        if (adUnitId.isBlank()) {
            Timber.d("AdsInterstitialManager: interstitial desativado para este build.")
            return
        }

        if (isLoading || interstitialAd != null) return

        isLoading = true
        Timber.d("AdsInterstitialManager: carregando interstitial adUnitId=%s", adUnitId)

        InterstitialAd.load(
            activity,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Timber.d("AdsInterstitialManager: onAdLoaded")
                    isLoading = false
                    interstitialAd = ad
                    configurarCallbacks(ad)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Timber.w(
                        "AdsInterstitialManager: onAdFailedToLoad code=%d domain=%s message=%s",
                        error.code,
                        error.domain,
                        error.message
                    )
                    isLoading = false
                    interstitialAd = null
                }
            }
        )
    }

    fun tentarExibir(
        motivo: String,
        podeExibirAnuncios: Boolean
    ) {
        if (adUnitId.isBlank()) {
            Timber.d("AdsInterstitialManager: interstitial desativado para este build. motivo=%s", motivo)
            return
        }

        if (!podeExibirAnuncios) {
            Timber.d("AdsInterstitialManager: bloqueado por Premium/regra. motivo=%s", motivo)
            return
        }

        val agora = System.currentTimeMillis()
        val intervalo = agora - ultimoShowEmMillis

        if (ultimoShowEmMillis > 0 && intervalo < intervaloMinimoMillis) {
            Timber.d(
                "AdsInterstitialManager: bloqueado por intervalo. motivo=%s intervalo=%dms",
                motivo,
                intervalo
            )
            preload()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            Timber.d("AdsInterstitialManager: ainda não carregado. motivo=%s", motivo)
            preload()
            return
        }

        Timber.d("AdsInterstitialManager: exibindo interstitial. motivo=%s", motivo)
        ultimoShowEmMillis = agora
        interstitialAd = null
        ad.show(activity)
    }

    private fun configurarCallbacks(ad: InterstitialAd) {
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                Timber.d("AdsInterstitialManager: onAdShowedFullScreenContent")
            }

            override fun onAdDismissedFullScreenContent() {
                Timber.d("AdsInterstitialManager: onAdDismissedFullScreenContent")
                interstitialAd = null
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Timber.w(
                    "AdsInterstitialManager: onAdFailedToShowFullScreenContent code=%d domain=%s message=%s",
                    error.code,
                    error.domain,
                    error.message
                )
                interstitialAd = null
                preload()
            }

            override fun onAdImpression() {
                Timber.d("AdsInterstitialManager: onAdImpression")
            }

            override fun onAdClicked() {
                Timber.d("AdsInterstitialManager: onAdClicked")
            }
        }
    }
}

/**
 * Retém um [AdsInterstitialManager] por tela e respeita a regra Free/Premium.
 */
@Composable
fun rememberAdsInterstitialManager(
    viewModel: AdsViewModel = hiltViewModel()
): Pair<AdsInterstitialManager?, Boolean> {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val podeExibirAnuncios by viewModel.podeExibirAnuncios.collectAsStateWithLifecycle()

    val manager = remember(activity) {
        activity?.let { AdsInterstitialManager(it) }
    }

    LaunchedEffect(manager, podeExibirAnuncios) {
        Timber.d(
            "rememberAdsInterstitialManager: manager=%s podeExibirAnuncios=%s",
            manager != null,
            podeExibirAnuncios
        )

        if (podeExibirAnuncios) {
            manager?.preload()
        }
    }

    return manager to podeExibirAnuncios
}
