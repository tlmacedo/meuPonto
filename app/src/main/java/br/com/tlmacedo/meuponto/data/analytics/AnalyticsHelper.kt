package br.com.tlmacedo.meuponto.data.analytics

import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent

object AnalyticsHelper {

    private val analytics: FirebaseAnalytics by lazy { Firebase.analytics }

    fun logPontoRegistrado(numeroPontos: Int) {
        analytics.logEvent("ponto_registrado") {
            param("numero_pontos", numeroPontos.toLong())
        }
    }

    fun logBackupRealizado(tipo: String) {
        analytics.logEvent("backup_realizado") {
            param("tipo", tipo)
        }
    }

    fun logAssinaturaIniciada(productId: String) {
        analytics.logEvent("assinatura_iniciada") {
            param(FirebaseAnalytics.Param.ITEM_ID, productId)
        }
    }

    fun logAssinaturaConcluida(productId: String) {
        analytics.logEvent("assinatura_concluida") {
            param(FirebaseAnalytics.Param.ITEM_ID, productId)
        }
    }

    fun logOcrUtilizado(camposDetectados: Int) {
        analytics.logEvent("ocr_utilizado") {
            param("campos_detectados", camposDetectados.toLong())
        }
    }
}
