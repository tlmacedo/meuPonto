package br.com.tlmacedo.meuponto.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val recursos: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DestaqueResumoTest {
    private val agora = LocalDateTime.of(2026, 10, 12, 11, 26, 11)

    private fun entrada(
        turnoDesde: LocalDateTime? = null,
        intervaloDesde: LocalDateTime? = null,
        ausencia: String? = null,
        classificacao: String? = "Dia Útil",
        temPontos: Boolean = true,
        isHoje: Boolean = true,
        computados: Int = 370,
        jornada: Int = 480,
        saldo: Int = -110,
        temAbono: Boolean = false,
        calculando: Boolean = false,
        fechados: Int = 0,
    ) = destaqueResumo(recursos, 
        EntradaDestaque(
            turnoDesde, intervaloDesde, ausencia, classificacao, temPontos, isHoje,
            computados, jornada, saldo, temAbono, calculando, fechados
        ),
        agora
    )

    @Test
    fun `turno aberto conta desde a entrada, sem texto ao lado`() {
        val d = entrada(turnoDesde = agora.toLocalDate().atTime(8, 2))
        assertEquals(DestaqueResumo("Trabalhado hoje", "03:24:11"), d)
    }

    @Test
    fun `turno aberto soma os turnos ja fechados do dia`() {
        val d = entrada(turnoDesde = agora.toLocalDate().atTime(10, 26, 11), fechados = 243)
        assertEquals("05:03:00", d.valor)
    }

    @Test
    fun `intervalo aberto conta desde a saida`() {
        val d = entrada(intervaloDesde = agora.toLocalDate().atTime(10, 45, 4))
        assertEquals(DestaqueResumo("Em intervalo há", "00:41:07", "saiu às 10:45"), d)
    }

    @Test
    fun `contador nao fica negativo se o relogio do aparelho estiver atras da batida`() {
        assertEquals("00:00:00", entrada(turnoDesde = agora.plusMinutes(3)).valor)
    }

    @Test
    fun `dia com batidas mostra o que falta ou jornada completa pelo saldo`() {
        assertEquals(DestaqueResumo("Trabalhado", "06h 10min", "faltam 01h 50min"), entrada())
        assertEquals("jornada completa", entrada(computados = 510, saldo = 30).complemento)
        assertEquals("jornada completa", entrada(computados = 480, saldo = 0).complemento)
    }

    @Test
    fun `sem jornada ou com abono nao ha texto ao lado`() {
        assertNull(entrada(jornada = 0, saldo = 370).complemento)
        assertNull(entrada(temAbono = true, computados = 480, saldo = 0).complemento)
        // O número inclui o abono: o rótulo não pode dizer "Trabalhado".
        assertEquals("Total computado", entrada(temAbono = true, computados = 480).rotulo)
    }

    @Test
    fun `sem batidas mostra a jornada de hoje ou do dia`() {
        assertEquals(
            DestaqueResumo("Jornada de hoje", "08h 00min"),
            entrada(temPontos = false, computados = 0, saldo = 0)
        )
        assertEquals("Jornada do dia", entrada(temPontos = false, isHoje = false, computados = 0).rotulo)
    }

    @Test
    fun `tipo do dia so aparece quando nao e dia util`() {
        assertEquals(
            "Trabalhado · Folga Semanal",
            entrada(classificacao = "Folga Semanal", jornada = 0).rotulo
        )
        assertEquals(
            "Trabalhado hoje · Feriado (Aparecida)",
            entrada(classificacao = "Feriado (Aparecida)", turnoDesde = agora.minusHours(1)).rotulo
        )
        assertEquals("Trabalhado", entrada().rotulo)
    }

    @Test
    fun `ausencia usa o titulo do status e travessao`() {
        val d = entrada(ausencia = "Férias", temPontos = false, computados = 0, jornada = 0)
        assertEquals(DestaqueResumo("Férias · sem jornada obrigatória", "—"), d)
    }

    @Test
    fun `enquanto calcula nao mostra numero provisorio`() {
        assertEquals("--h --min", entrada(calculando = true).valor)
        assertNull(entrada(calculando = true).complemento)
    }
}
