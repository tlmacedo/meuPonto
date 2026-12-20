package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import java.time.LocalTime
import org.junit.Test
import org.junit.Assert.assertEquals

class EdicaoPontoAlteracoesTest {

    private val hora = LocalTime.of(8, 0)

    private fun contar(
        horaAtual: LocalTime = hora,
        nsrOriginal: String? = null,
        nsr: String = "",
        obsOriginal: String? = null,
        obs: String = "",
        motivo: MotivoEdicao = MotivoEdicao.NENHUM,
        detalhes: String = "",
        foto: Boolean = false,
    ) = contarAlteracoesEdicaoPonto(hora, horaAtual, nsrOriginal, nsr, obsOriginal, obs, motivo, detalhes, foto)

    @Test
    fun `sem mudanca nao ha alteracoes`() {
        assertEquals(0, contar())
        assertEquals(0, contar(nsrOriginal = "55", nsr = " 55 ", obsOriginal = null, obs = "  "))
    }

    @Test
    fun `cada campo mudado conta uma alteracao`() {
        assertEquals(1, contar(horaAtual = LocalTime.of(8, 5)))
        assertEquals(1, contar(nsrOriginal = "1", nsr = "2"))
        assertEquals(1, contar(obs = "chegou atrasado"))
        assertEquals(1, contar(foto = true))
        assertEquals(1, contar(motivo = MotivoEdicao.ERRO_HORARIO))
    }

    @Test
    fun `motivo e detalhes contam uma so alteracao e detalhes sozinhos tambem contam`() {
        assertEquals(1, contar(motivo = MotivoEdicao.OUTRO, detalhes = "detalhe do motivo"))
        assertEquals(1, contar(detalhes = "texto solto"))
    }

    @Test
    fun `varias mudancas somam`() {
        assertEquals(
            4,
            contar(horaAtual = LocalTime.of(9, 0), nsr = "9", obs = "x", motivo = MotivoEdicao.ERRO_HORARIO),
        )
    }
}
