// Arquivo: app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryVisaoInicialTest.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryVisaoInicialTest {

    @Test fun `fonte logo abaixo do limite e largura minima nao forca lista`() =
        assertEquals(false, deveForcarLista(1.59f, 360))

    @Test fun `fonte no limite forca lista`() = assertEquals(true, deveForcarLista(1.6f, 411))

    @Test fun `largura abaixo de 360 forca lista`() = assertEquals(true, deveForcarLista(1.0f, 359))

    @Test fun `fonte dupla forca lista`() = assertEquals(true, deveForcarLista(2.0f, 360))

    @Test fun `largura exatamente 360 com fonte normal nao forca lista`() =
        assertEquals(false, deveForcarLista(1.0f, 360))

    @Test fun `fonte 1_3 em tela comum nao forca lista`() = assertEquals(false, deveForcarLista(1.3f, 411))
}
