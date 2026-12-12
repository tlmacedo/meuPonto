package br.com.tlmacedo.meuponto.domain.usecase.saldo

import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import br.com.tlmacedo.meuponto.domain.model.HorasDiaClassificadas
import java.time.LocalDateTime

class ClassificarHorasDiaUseCaseTest {

    private val useCase = ClassificarHorasDiaUseCase()

    private fun t(d1: Int, h1: String, d2: Int, h2: String) = TrechoTrabalhado(
        LocalDateTime.parse("2026-10-${"%02d".format(d1)}T$h1:00"),
        LocalDateTime.parse("2026-10-${"%02d".format(d2)}T$h2:00")
    )

    /** Executa e confere invariantes: nada negativo, normais+banco == saldo e banco+retido == extra. */
    private fun exec(trechos: List<TrechoTrabalhado>, params: ParametrosClassificacao): HorasDiaClassificadas {
        val r = useCase(trechos, params)
        listOf(
            r.normaisMin, r.extraDiurnaMin, r.extraNoturnaConvertidaMin, r.bancoDiurnoMin,
            r.bancoNoturnoMin, r.retidoDiurnoMin, r.retidoNoturnoMin
        ).forEach { assertTrue("valor negativo em $r", it >= 0) }
        assertEquals(r.normaisMin + r.bancoDiurnoMin + r.bancoNoturnoMin, r.trabalhadoParaSaldoMin)
        assertEquals(r.extraDiurnaMin, r.bancoDiurnoMin + r.retidoDiurnoMin)
        assertEquals(r.extraNoturnaConvertidaMin, r.bancoNoturnoMin + r.retidoNoturnoMin)
        return r
    }

    private fun p(modo: ModoLimiteExcedente) = ParametrosClassificacao(492, 600, modo)

    @Test
    fun dia_14_10_sem_excedente_vai_todo_ao_banco() {
        val r = exec(listOf(t(14, "08:02", 14, "13:19"), t(14, "14:19", 14, "17:24")), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(10, r.extraDiurnaMin)
        assertEquals(10, r.bancoDiurnoMin)
        assertEquals(0, r.retidoMin)
        assertEquals(502, r.trabalhadoParaSaldoMin)
    }

    @Test
    fun dia_15_10_por_categoria_sem_tolerancia() {
        val r = exec(listOf(t(15, "08:23", 15, "12:27"), t(15, "13:38", 16, "00:33")), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(899, r.trabalhadoFisicoMin)
        assertEquals(153, r.noturnoFisicoMin)
        assertEquals(175, r.noturnoConvertidoMin)
        assertEquals(254, r.extraDiurnaMin)
        assertEquals(175, r.extraNoturnaConvertidaMin)
        assertEquals(108, r.bancoDiurnoMin)
        assertEquals(108, r.bancoNoturnoMin)
        assertEquals(146, r.retidoDiurnoMin)
        assertEquals(67, r.retidoNoturnoMin)
        assertEquals(213, r.retidoMin)
    }

    @Test
    fun dia_15_10_por_categoria_com_tolerancia_do_almoco() {
        val r = exec(listOf(t(15, "08:23", 15, "12:27"), t(15, "13:27", 16, "00:33")), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(265, r.extraDiurnaMin)
        assertEquals(157, r.retidoDiurnoMin)
        assertEquals(224, r.retidoMin)
    }

    @Test
    fun dia_15_10_global_equivale_ao_teto_de_hoje() {
        val r = exec(listOf(t(15, "08:23", 15, "12:27"), t(15, "13:27", 16, "00:33")), p(ModoLimiteExcedente.GLOBAL))
        assertEquals(600, r.trabalhadoParaSaldoMin)
        assertEquals(310, r.retidoMin)
    }

    @Test
    fun dia_16_10_abaixo_da_carga_nao_retem() {
        val r = exec(listOf(t(16, "11:55", 16, "14:04"), t(16, "15:04", 16, "19:48")), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(413, r.trabalhadoFisicoMin)
        assertEquals(0, r.retidoMin)
        assertEquals(413, r.trabalhadoParaSaldoMin)
    }

    @Test
    fun jornada_so_noturna_nao_quebra() {
        val r = exec(listOf(t(15, "22:00", 16, "02:00")), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(240, r.noturnoFisicoMin)
        assertEquals(274, r.noturnoConvertidoMin)
        assertEquals(274, r.normaisMin)
        assertEquals(0, r.retidoMin)
        listOf(
            r.normaisMin, r.extraDiurnaMin, r.extraNoturnaConvertidaMin, r.bancoDiurnoMin,
            r.bancoNoturnoMin, r.retidoDiurnoMin, r.retidoNoturnoMin
        ).forEach { assertTrue(it >= 0) }
    }

    @Test
    fun trechos_vazios() {
        val r = exec(emptyList(), p(ModoLimiteExcedente.GLOBAL))
        assertEquals(0, r.trabalhadoFisicoMin)
        assertEquals(0, r.trabalhadoParaSaldoMin)
        assertEquals(0, r.retidoMin)
        assertEquals(0, r.normaisMin)
    }

    @Test
    fun global_ignora_conversao_noturna() {
        // Mesmo fisico (720 min): com 240 min noturnos e sem nenhum.
        val comNoite = exec(listOf(t(15, "06:00", 15, "14:00"), t(15, "22:00", 16, "02:00")), p(ModoLimiteExcedente.GLOBAL))
        val semNoite = exec(listOf(t(15, "06:00", 15, "14:00"), t(15, "15:00", 15, "19:00")), p(ModoLimiteExcedente.GLOBAL))
        assertEquals(240, comNoite.noturnoFisicoMin)
        assertEquals(0, semNoite.noturnoFisicoMin)
        assertEquals(600, comNoite.trabalhadoParaSaldoMin)
        assertEquals(semNoite.trabalhadoParaSaldoMin, comNoite.trabalhadoParaSaldoMin)
        assertEquals(120, comNoite.retidoMin)
        assertEquals(semNoite.retidoMin, comNoite.retidoMin)
    }

    @Test
    fun global_15_10_por_categoria_de_retencao() {
        val r = exec(listOf(t(15, "08:23", 15, "12:27"), t(15, "13:27", 16, "00:33")), p(ModoLimiteExcedente.GLOBAL))
        assertEquals(265, r.retidoDiurnoMin)
        assertEquals(45, r.retidoNoturnoMin)
        assertEquals(0, r.bancoDiurnoMin)
        assertEquals(108, r.bancoNoturnoMin)
    }

    @Test
    fun teto_menor_que_carga_nao_gera_negativo_nos_dois_modos() {
        val params = { m: ModoLimiteExcedente -> ParametrosClassificacao(492, 480, m) }
        // 500 min diurnos fisicos
        for (m in ModoLimiteExcedente.values()) {
            val r = exec(listOf(t(15, "08:00", 15, "16:20")), params(m))
            assertEquals(8, r.extraDiurnaMin)
            assertEquals(8, r.retidoDiurnoMin)
            assertEquals(0, r.bancoNoturnoMin)
            assertEquals(0, r.retidoNoturnoMin)
            assertEquals(492, r.trabalhadoParaSaldoMin)
        }
        // 400 diurnos + 100 noturnos (22:00-23:40): GLOBAL retem 8 do noturno
        val g = exec(listOf(t(15, "15:20", 15, "22:00"), t(15, "22:00", 15, "23:40")), params(ModoLimiteExcedente.GLOBAL))
        assertEquals(500, g.trabalhadoFisicoMin)
        assertEquals(8, g.retidoNoturnoMin)
        assertEquals(0, g.bancoNoturnoMin)
        exec(listOf(t(15, "15:20", 15, "22:00"), t(15, "22:00", 15, "23:40")), params(ModoLimiteExcedente.POR_CATEGORIA))
    }

    @Test
    fun parametros_invalidos_lancam_excecao() {
        val ok = ParametrosClassificacao(492, 600, ModoLimiteExcedente.GLOBAL)
        assertThrows(IllegalArgumentException::class.java) { ok.copy(horaNoturnaSegundos = 0) }
        assertThrows(IllegalArgumentException::class.java) { ok.copy(limiteDiarioMin = -1) }
        assertThrows(IllegalArgumentException::class.java) { ok.copy(cargaMin = -1) }
        assertThrows(IllegalArgumentException::class.java) { ok.copy(noturnoInicioMin = 1440) }
        assertThrows(IllegalArgumentException::class.java) { ok.copy(noturnoFimMin = -1) }
    }

    @Test
    fun trecho_com_segundos_e_truncado_a_minutos() {
        val trecho = TrechoTrabalhado(
            LocalDateTime.parse("2026-10-15T21:59:45"),
            LocalDateTime.parse("2026-10-15T22:00:30")
        )
        val r = exec(listOf(trecho), p(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(1, r.trabalhadoFisicoMin)
        assertEquals(0, r.noturnoFisicoMin)
    }

    @Test
    fun janela_noturna_sem_wrap() {
        val params = ParametrosClassificacao(492, 600, ModoLimiteExcedente.POR_CATEGORIA, noturnoInicioMin = 60, noturnoFimMin = 300)
        val r = exec(listOf(t(15, "00:30", 15, "06:00")), params)
        assertEquals(330, r.trabalhadoFisicoMin)
        assertEquals(240, r.noturnoFisicoMin)
    }
}
