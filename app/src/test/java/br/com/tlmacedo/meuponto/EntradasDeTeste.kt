package br.com.tlmacedo.meuponto

import br.com.tlmacedo.meuponto.data.service.wear.WearSyncConstants
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetDetalhadoReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetFeriasCountdownReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistroPontoReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistrosReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoDiaReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoTotalReceiver
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetTrabDiaReceiver
import com.google.android.gms.wearable.MessageEvent
import io.mockk.every
import io.mockk.mockk

/** Os receptores de widget do manifesto. */
internal val WIDGETS = listOf(
    MeuPontoWidgetReceiver::class.java, MeuPontoWidgetRegistroPontoReceiver::class.java,
    MeuPontoWidgetSaldoTotalReceiver::class.java, MeuPontoWidgetSaldoDiaReceiver::class.java,
    MeuPontoWidgetTrabDiaReceiver::class.java, MeuPontoWidgetFeriasCountdownReceiver::class.java,
    MeuPontoWidgetRegistrosReceiver::class.java, MeuPontoWidgetDetalhadoReceiver::class.java
)

/** Mensagem do relógio com o [texto] do comando. */
internal fun comando(texto: String): MessageEvent = mockk {
    every { path } returns WearSyncConstants.PATH_PONTO_COMMAND
    every { data } returns texto.toByteArray()
}
