package br.com.tlmacedo.meuponto.domain.usecase.ocr

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** C-60: o que fazer com a data lida no comprovante em relação ao dia da tela. */
class DecidirDataComprovanteTest {

    private val tela = LocalDate.of(2026, 10, 11)
    private val hoje = LocalDate.of(2026, 10, 14)

    private fun conferir(
        esperado: DecisaoDataComprovante,
        lida: LocalDate?,
        competencia: LocalDate = tela
    ) = assertEquals(esperado, decidirDataComprovante(lida, competencia, hoje))

    @Test
    fun `data ausente segue`() = conferir(DecisaoDataComprovante.SEGUE, null)

    @Test
    fun `mesma data segue`() = conferir(DecisaoDataComprovante.SEGUE, tela)

    @Test
    fun `data anterior diverge`() = conferir(DecisaoDataComprovante.DIVERGENTE, tela.minusDays(1))

    @Test
    fun `data alem do dia seguinte diverge`() = conferir(DecisaoDataComprovante.DIVERGENTE, tela.plusDays(2))

    @Test
    fun `dia seguinte ao da tela e reconhecido`() =
        conferir(DecisaoDataComprovante.DIA_SEGUINTE, tela.plusDays(1))

    @Test
    fun `data depois de hoje e futura`() = conferir(DecisaoDataComprovante.FUTURA, hoje.plusDays(1))

    @Test
    fun `dia seguinte que ainda nao chegou e futura`() =
        conferir(DecisaoDataComprovante.FUTURA, hoje.plusDays(1), competencia = hoje)
}
