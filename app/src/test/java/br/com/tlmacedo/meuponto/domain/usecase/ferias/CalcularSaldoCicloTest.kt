package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class CalcularSaldoCicloTest {

    private val ciclo = CicloFerias(
        id = 1, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2024, 3, 15), fimAquisitivo = LocalDate.of(2025, 3, 14),
        fimConcessivo = LocalDate.of(2026, 3, 14)
    )
    private val hoje = LocalDate.of(2025, 6, 1)

    private fun ferias(inicio: LocalDate, dias: Int, ativo: Boolean = true) = Ausencia(
        empregoId = 1, tipo = TipoAusencia.Ferias, dataInicio = inicio, dataFim = inicio.plusDays(dias - 1L), ativo = ativo
    )

    private fun falta(dia: LocalDate, tipo: TipoAusencia = TipoAusencia.Falta.Injustificada) =
        Ausencia(empregoId = 1, tipo = tipo, dataInicio = dia, dataFim = dia)

    @Test fun `sem nada marcado o saldo e o direito inteiro`() {
        val s = CalcularSaldoCiclo.saldo(ciclo, emptyList(), emptyList(), hoje)
        assertThat(s.diasDeDireito).isEqualTo(30)
        assertThat(s.restante).isEqualTo(30)
        assertThat(s.limiteAbono).isEqualTo(10)
    }

    @Test fun `gozados passados e marcados futuros sao separados pela data de hoje`() {
        val passado = ferias(LocalDate.of(2025, 5, 20), 14) // 20/05..02/06  => ate 01/06: 13 dias passados, 1 futuro
        val s = CalcularSaldoCiclo.saldo(ciclo, listOf(passado), emptyList(), hoje)
        assertThat(s.gozados).isEqualTo(13)
        assertThat(s.marcados).isEqualTo(1)
        assertThat(s.restante).isEqualTo(16)
    }

    @Test fun `ausencia inativa nao conta`() {
        val s = CalcularSaldoCiclo.saldo(ciclo, listOf(ferias(LocalDate.of(2025, 4, 1), 10, ativo = false)), emptyList(), hoje)
        assertThat(s.gozados + s.marcados).isEqualTo(0)
    }

    @Test fun `vender 10 e gozar 20 fecha o ciclo`() {
        val c = ciclo.copy(diasVendidos = 10)
        val s = CalcularSaldoCiclo.saldo(c, listOf(ferias(LocalDate.of(2025, 4, 1), 20)), emptyList(), hoje.plusYears(1))
        assertThat(s.restante).isEqualTo(0)
        assertThat(CalcularSaldoCiclo.estado(c, s, hoje.plusYears(1))).isEqualTo(EstadoCiclo.QUITADO)
    }

    @Test fun `faltas injustificadas no aquisitivo reduzem o direito e justificadas nao contam`() {
        val faltas = (1..6).map { falta(LocalDate.of(2024, 4, 1).plusDays(it.toLong())) } +
            falta(LocalDate.of(2024, 5, 1), TipoAusencia.Falta.Justificada)
        val s = CalcularSaldoCiclo.saldo(ciclo, emptyList(), faltas, hoje)
        assertThat(s.faltasConsideradas).isEqualTo(6)
        assertThat(s.diasDeDireito).isEqualTo(24)
        assertThat(s.limiteAbono).isEqualTo(8)
    }

    @Test fun `falta fora do periodo aquisitivo nao conta`() {
        val s = CalcularSaldoCiclo.saldo(ciclo, emptyList(), listOf(falta(LocalDate.of(2025, 4, 1))), hoje)
        assertThat(s.faltasConsideradas).isEqualTo(0)
    }

    @Test fun `ajuste manual de faltas substitui a contagem automatica`() {
        val c = ciclo.copy(faltasAjuste = 20)
        val s = CalcularSaldoCiclo.saldo(c, emptyList(), emptyList(), hoje)
        assertThat(s.faltasConsideradas).isEqualTo(20)
        assertThat(s.diasDeDireito).isEqualTo(18)
    }

    @Test fun `mais de 32 faltas zera o direito`() {
        val c = ciclo.copy(faltasAjuste = 33)
        val s = CalcularSaldoCiclo.saldo(c, emptyList(), emptyList(), hoje)
        assertThat(s.diasDeDireito).isEqualTo(0)
        assertThat(CalcularSaldoCiclo.estado(c, s, hoje)).isEqualTo(EstadoCiclo.SEM_DIREITO)
    }

    @Test fun `estados do ciclo`() {
        val vazio = CalcularSaldoCiclo.saldo(ciclo, emptyList(), emptyList(), hoje)
        assertThat(CalcularSaldoCiclo.estado(ciclo, vazio, LocalDate.of(2025, 1, 1))).isEqualTo(EstadoCiclo.EM_AQUISICAO)
        assertThat(CalcularSaldoCiclo.estado(ciclo, vazio, LocalDate.of(2025, 4, 1))).isEqualTo(EstadoCiclo.DISPONIVEL)
        val parcial = CalcularSaldoCiclo.saldo(ciclo, listOf(ferias(LocalDate.of(2025, 4, 1), 10)), emptyList(), LocalDate.of(2025, 5, 1))
        assertThat(CalcularSaldoCiclo.estado(ciclo, parcial, LocalDate.of(2025, 5, 1))).isEqualTo(EstadoCiclo.PARCIAL)
        assertThat(CalcularSaldoCiclo.estado(ciclo, vazio, LocalDate.of(2026, 3, 15))).isEqualTo(EstadoCiclo.VENCIDO)
        assertThat(CalcularSaldoCiclo.estado(ciclo.copy(ignorado = true), vazio, LocalDate.of(2025, 4, 1))).isEqualTo(EstadoCiclo.IGNORADO)
        assertThat(CalcularSaldoCiclo.estado(ciclo.copy(ignoradoPorCorte = true), vazio, LocalDate.of(2025, 4, 1))).isEqualTo(EstadoCiclo.IGNORADO)
    }

    @Test fun `direito reduzido abaixo do ja consumido nao quebra - restante zero`() {
        val c = ciclo.copy(faltasAjuste = 30) // 12 dias de direito
        val s = CalcularSaldoCiclo.saldo(c, listOf(ferias(LocalDate.of(2025, 4, 1), 20)), emptyList(), LocalDate.of(2025, 6, 1))
        assertThat(s.restante).isEqualTo(0)
        assertThat(s.consumidos).isEqualTo(20)
    }

    @Test fun `ferias que comecam no futuro sao todas marcados e nenhum gozado`() {
        val futuras = ferias(LocalDate.of(2025, 4, 1), 10)
        val s = CalcularSaldoCiclo.saldo(ciclo, listOf(futuras), emptyList(), LocalDate.of(2025, 3, 1))
        assertThat(s.gozados).isEqualTo(0)
        assertThat(s.marcados).isEqualTo(10)
        assertThat(s.restante).isEqualTo(20)
    }

    @Test fun `ferias totalmente no passado sao todas gozados e nenhum marcado`() {
        val passadas = ferias(LocalDate.of(2024, 4, 1), 10)
        val s = CalcularSaldoCiclo.saldo(ciclo, listOf(passadas), emptyList(), hoje)
        assertThat(s.gozados).isEqualTo(10)
        assertThat(s.marcados).isEqualTo(0)
        assertThat(s.restante).isEqualTo(20)
    }

    @Test fun `falta que atravessa o fim do periodo aquisitivo conta so os dias dentro dele`() {
        // Período aquisitivo termina em 14/03/2025; a falta vai de 13/03 a 17/03 (5 dias, 2 dentro).
        val atravessa = Ausencia(
            empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2025, 3, 13), dataFim = LocalDate.of(2025, 3, 17)
        )
        assertThat(CalcularSaldoCiclo.contarFaltas(ciclo, listOf(atravessa))).isEqualTo(2)
    }

    @Test fun `falta que atravessa o inicio do periodo aquisitivo conta so os dias dentro dele`() {
        // Período aquisitivo começa em 15/03/2024; a falta vai de 10/03 a 16/03 (7 dias, 2 dentro).
        val atravessa = Ausencia(
            empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2024, 3, 10), dataFim = LocalDate.of(2024, 3, 16)
        )
        assertThat(CalcularSaldoCiclo.contarFaltas(ciclo, listOf(atravessa))).isEqualTo(2)
    }

    @Test fun `falta inativa nao conta na contagem nem no saldo`() {
        val inativa = Ausencia(
            empregoId = 1, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = LocalDate.of(2024, 4, 1), dataFim = LocalDate.of(2024, 4, 5), ativo = false
        )
        assertThat(CalcularSaldoCiclo.contarFaltas(ciclo, listOf(inativa))).isEqualTo(0)
        val s = CalcularSaldoCiclo.saldo(ciclo, emptyList(), listOf(inativa), hoje)
        assertThat(s.faltasConsideradas).isEqualTo(0)
        assertThat(s.diasDeDireito).isEqualTo(30)
    }

    @Test fun `limite do abono no modelo e igual ao do use case para todo direito possivel`() {
        (0..40).forEach { d ->
            assertThat(SaldoCiclo(d, 0, 0, 0, 0).limiteAbono).isEqualTo(RegrasFerias.limiteAbono(d))
        }
    }
}
