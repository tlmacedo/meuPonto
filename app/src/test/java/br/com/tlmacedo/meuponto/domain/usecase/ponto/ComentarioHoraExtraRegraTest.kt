package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * CHM-20261118-0DBE60C2: a regra de "comentário obrigatório em hora extra" existia duplicada
 * (domínio e modal da Home) e as cópias divergiam. Estes testes fixam a regra única.
 */
class ComentarioHoraExtraRegraTest {

    private val data = LocalDate.of(2026, 11, 18)

    // Jornada efetiva do dia: 8h de carga + 12 min de acréscimo = 492 min (caso do chamado).
    private val jornada = 492
    private val limite = 20

    private fun ponto(hora: String) = LocalTime.parse(hora).let {
        Ponto(
            id = 0,
            empregoId = 1,
            dataHora = LocalDateTime.of(data, it),
            horaConsiderada = it
        )
    }

    private fun exigido(
        existentes: List<String>,
        novo: String,
        observacao: String? = null,
        obrigatoria: Boolean = true,
        limiteMin: Int = limite
    ): Boolean {
        val novoHora = LocalTime.parse(novo)
        return ComentarioHoraExtraRegra.exigido(
            configuracaoObrigatoria = obrigatoria,
            limiteHoraExtraSemComentario = limiteMin,
            jornadaPrevistaMinutos = jornada,
            pontosNoDia = existentes.map(::ponto),
            dataHoraNovoPonto = LocalDateTime.of(data, novoHora),
            horaConsideradaNovoPonto = novoHora,
            observacao = observacao
        )
    }

    // Turnos 08:00-12:00 (4h) e 13:00-17:xx; o novo ponto é a saída final.
    private val tresPontos = listOf("08:00", "12:00", "13:00")

    @Test
    fun `hora extra dentro do limite nao exige comentario`() {
        // 4h + 4h25 = 8h25 = 505 min; extra = 13 min <= 20
        assertFalse(exigido(tresPontos, "17:25"))
    }

    @Test
    fun `hora extra exatamente no limite nao exige comentario`() {
        // 8h32 = 512 min; extra = 20 min
        assertFalse(exigido(tresPontos, "17:32"))
    }

    @Test
    fun `hora extra acima do limite exige comentario`() {
        // 8h33 = 513 min; extra = 21 min > 20
        assertTrue(exigido(tresPontos, "17:33"))
    }

    @Test
    fun `observacao preenchida dispensa a exigencia`() {
        assertFalse(exigido(tresPontos, "18:30", observacao = "reunião"))
    }

    @Test
    fun `configuracao desligada nunca exige`() {
        assertFalse(exigido(tresPontos, "18:30", obrigatoria = false))
    }

    @Test
    fun `ponto de entrada nao exige mesmo com o dia ja acima do limite`() {
        // Dia com 4 pontos e 1h de extra acumulada; o 5o ponto é uma entrada (turno em andamento).
        val quatro = listOf("08:00", "12:00", "13:00", "18:00")
        assertFalse(exigido(quatro, "18:30"))
    }

    @Test
    fun `saida de almoco nao exige`() {
        assertFalse(exigido(listOf("08:00"), "12:00"))
    }
}
