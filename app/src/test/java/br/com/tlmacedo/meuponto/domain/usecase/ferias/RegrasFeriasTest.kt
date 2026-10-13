package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias.*
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RegrasFeriasTest {

    private fun iv(dia: Int, dias: Int, mes: Int = 1, ano: Int = 2026) =
        IntervaloFerias(LocalDate.of(ano, mes, dia), LocalDate.of(ano, mes, dia).plusDays(dias - 1L))

    // ---------- art. 130: dias de direito ----------
    @Test fun `dias de direito pelas faltas - bordas da tabela do art 130`() {
        val esperado = mapOf(
            0 to 30, 5 to 30, 6 to 24, 14 to 24, 15 to 18, 23 to 18, 24 to 12, 32 to 12, 33 to 0, 90 to 0
        )
        esperado.forEach { (faltas, dias) ->
            assertThat(RegrasFerias.diasDeDireito(faltas)).isEqualTo(dias)
        }
    }

    @Test fun `limite do abono e um terco arredondado para baixo`() {
        assertThat(RegrasFerias.limiteAbono(30)).isEqualTo(10)
        assertThat(RegrasFerias.limiteAbono(24)).isEqualTo(8)
        assertThat(RegrasFerias.limiteAbono(18)).isEqualTo(6)
        assertThat(RegrasFerias.limiteAbono(12)).isEqualTo(4)
        assertThat(RegrasFerias.limiteAbono(0)).isEqualTo(0)
    }

    // ---------- art. 134: fracionamento ----------
    @Test fun `periodo unico de 30 dias e valido`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 30)), 30, 0).codigo).isEqualTo(OK)

    @Test fun `14 mais 16 e valido`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 14), iv(1, 16, mes = 3)), 30, 0).codigo).isEqualTo(OK)

    @Test fun `13 mais 17 e valido - um periodo com 14 ou mais e outro com 5 ou mais`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 13), iv(1, 17, mes = 3)), 30, 0).codigo).isEqualTo(OK)

    @Test fun `14 mais 5 mais 5 parcial e valido - restam 6 dias`() =
        assertThat(
            RegrasFerias.validarFracionamento(listOf(iv(1, 14), iv(1, 5, mes = 3), iv(1, 5, mes = 5)), 30, 0).codigo
        ).isEqualTo(OK)

    @Test fun `5 dias primeiro e valido - ainda cabe um periodo de 14 ou mais`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 5)), 30, 0).codigo).isEqualTo(OK)

    @Test fun `10 mais 10 mais 10 invalido - nenhum periodo com 14`() =
        assertThat(
            RegrasFerias.validarFracionamento(listOf(iv(1, 10), iv(1, 10, mes = 3), iv(1, 10, mes = 5)), 30, 0).codigo
        ).isEqualTo(FALTA_PERIODO_LONGO)

    @Test fun `4 mais 26 invalido - periodo menor que 5`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 4), iv(1, 26, mes = 3)), 30, 0).codigo)
            .isEqualTo(PERIODO_CURTO)

    @Test fun `quatro periodos invalido`() =
        assertThat(
            RegrasFerias.validarFracionamento(
                listOf(iv(1, 14), iv(1, 5, mes = 3), iv(1, 5, mes = 5), iv(1, 5, mes = 7)), 30, 0
            ).codigo
        ).isEqualTo(MAXIMO_PERIODOS)

    @Test fun `5 mais 5 mais 5 invalido - nao cabe mais periodo e nenhum tem 14`() =
        assertThat(
            RegrasFerias.validarFracionamento(listOf(iv(1, 5), iv(1, 5, mes = 3), iv(1, 5, mes = 5)), 30, 0).codigo
        ).isEqualTo(FALTA_PERIODO_LONGO)

    @Test fun `periodos sobrepostos invalidos`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 10), iv(5, 10)), 30, 0).codigo)
            .isEqualTo(SOBREPOSICAO)

    @Test fun `gozados mais vendidos acima do direito invalido`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 25)), 30, 10).codigo).isEqualTo(EXCEDE_DIREITO)

    @Test fun `20 dias gozados e 10 vendidos fecha o direito - periodo unico valido`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 20)), 30, 10).codigo).isEqualTo(OK)

    @Test fun `com 10 vendidos 10 mais 10 invalido - total 20 sem periodo de 14`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 10), iv(1, 10, mes = 3)), 30, 10).codigo)
            .isEqualTo(FALTA_PERIODO_LONGO)

    @Test fun `direito 24 com 8 vendidos - 16 dias em periodo unico valido e 14 mais 2 invalido`() {
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 16)), 24, 8).codigo).isEqualTo(OK)
        assertThat(RegrasFerias.validarFracionamento(listOf(iv(1, 14), iv(1, 2, mes = 3)), 24, 8).codigo)
            .isEqualTo(PERIODO_CURTO)
    }

    @Test fun `intervalo com fim antes do inicio invalido`() =
        assertThat(RegrasFerias.validarFracionamento(listOf(IntervaloFerias(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 5))), 30, 0).codigo)
            .isEqualTo(INTERVALO_INVALIDO)

    @Test fun `sem periodos e valido`() =
        assertThat(RegrasFerias.validarFracionamento(emptyList(), 30, 0).codigo).isEqualTo(OK)

    // ---------- art. 134 par. 3: inicio ----------
    private val domingoEhDescanso: (LocalDate) -> Boolean = { it.dayOfWeek == DayOfWeek.SUNDAY }

    @Test fun `inicio na segunda e valido quando o descanso e domingo`() =
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 10, 12), domingoEhDescanso).codigo).isEqualTo(OK) // segunda

    @Test fun `inicio na sexta e invalido - domingo e dois dias depois`() =
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 10, 9), domingoEhDescanso).codigo)
            .isEqualTo(INICIO_PROXIMO_DESCANSO)

    @Test fun `inicio no sabado e invalido - domingo e no dia seguinte`() =
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 10, 10), domingoEhDescanso).codigo)
            .isEqualTo(INICIO_PROXIMO_DESCANSO)

    @Test fun `inicio no sabado antes de feriado de segunda e invalido e na sexta e valido`() {
        val feriado = LocalDate.of(2026, 11, 2) // segunda-feira
        val ehDescanso: (LocalDate) -> Boolean = { it == feriado }
        // 31/10 (sabado): o feriado esta a 2 dias; 01/11 (domingo): a 1 dia
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 10, 31), ehDescanso).codigo).isEqualTo(INICIO_PROXIMO_DESCANSO)
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 11, 1), ehDescanso).codigo).isEqualTo(INICIO_PROXIMO_DESCANSO)
        // 30/10 (sexta): o feriado esta a 3 dias
        assertThat(RegrasFerias.validarInicio(LocalDate.of(2026, 10, 30), ehDescanso).codigo).isEqualTo(OK)
    }

    // ---------- art. 143: venda ----------
    @Test fun `venda de 10 de 30 e valida e 11 e invalida`() {
        val fim = LocalDate.of(2026, 12, 31)
        assertThat(RegrasFerias.validarVenda(10, 30, null, fim).codigo).isEqualTo(OK)
        assertThat(RegrasFerias.validarVenda(11, 30, null, fim).codigo).isEqualTo(VENDA_EXCEDE_LIMITE)
    }

    @Test fun `venda de 8 de 24 e valida e 9 e invalida`() {
        val fim = LocalDate.of(2026, 12, 31)
        assertThat(RegrasFerias.validarVenda(8, 24, null, fim).codigo).isEqualTo(OK)
        assertThat(RegrasFerias.validarVenda(9, 24, null, fim).codigo).isEqualTo(VENDA_EXCEDE_LIMITE)
    }

    @Test fun `venda negativa e invalida`() =
        assertThat(RegrasFerias.validarVenda(-1, 30, null, LocalDate.of(2026, 12, 31)).codigo).isEqualTo(VENDA_EXCEDE_LIMITE)

    @Test fun `pedido ate 15 dias antes do fim do aquisitivo e valido e depois e so aviso`() {
        val fim = LocalDate.of(2026, 12, 31)
        assertThat(RegrasFerias.validarVenda(10, 30, fim.minusDays(15), fim).codigo).isEqualTo(OK)
        val tarde = RegrasFerias.validarVenda(10, 30, fim.minusDays(14), fim)
        assertThat(tarde.codigo).isEqualTo(VENDA_FORA_DO_PRAZO)
        assertThat(tarde.bloqueia).isFalse()
    }
}
