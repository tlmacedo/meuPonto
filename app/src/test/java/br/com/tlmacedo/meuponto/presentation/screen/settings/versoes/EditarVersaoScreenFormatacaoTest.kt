package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class EditarVersaoScreenFormatacaoTest {

    @Test
    fun `resumo de jornada deve exibir carga formatada em horas e minutos`() {
        assertEquals(
            "Carga: 08:00 | Int: 01:00",
            montarResumoJornadaCargaHoraria(
                resources = RuntimeEnvironment.getApplication().resources,
                cargaHorariaDiariaFormatada = "08:00",
                acrescimoMinutosDiasPontes = 0,
                acrescimoMinutosDiasPontesFormatado = "0min",
                intervaloAlmocoFormatado = "01:00"
            )
        )
    }

    @Test
    fun `resumo de jornada deve exibir carga mais acrescimos quando houver dias ponte`() {
        assertEquals(
            "Carga: 08:00 + 12min | Int: 01:00",
            montarResumoJornadaCargaHoraria(
                resources = RuntimeEnvironment.getApplication().resources,
                cargaHorariaDiariaFormatada = "08:00",
                acrescimoMinutosDiasPontes = 12,
                acrescimoMinutosDiasPontesFormatado = "12min",
                intervaloAlmocoFormatado = "01:00"
            )
        )
    }

}
