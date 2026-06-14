package br.com.tlmacedo.meuponto.presentation.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import br.com.tlmacedo.meuponto.BuildConfig

/**
 * Abre a página configurada do Meu Ponto na Play Store.
 *
 * A URL pode apontar para teste interno, teste fechado, teste aberto ou
 * página pública. O valor vem de BuildConfig.PLAY_STORE_URL.
 */
fun abrirPlayStore(context: Context) {
    val configuredUrl = BuildConfig.PLAY_STORE_URL.trim()

    val fallbackUrl =
        "https://play.google.com/store/apps/details" +
                "?id=${context.packageName.removeSuffix(".debug")}"

    val targetUrl = configuredUrl.ifBlank {
        fallbackUrl
    }

    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(targetUrl)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    runCatching {
        context.startActivity(intent)
    }.recoverCatching {
        /*
         * Em caso de URL configurada inválida ou indisponível, tenta a
         * página pública convencional do package de produção.
         */
        context.startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse(fallbackUrl)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.getOrThrow()
}
