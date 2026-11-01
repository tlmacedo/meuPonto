package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Testes de [acoesDoDia]: botões do painel do dia, em ordem fixa. */
class HistoryAcoesDoDiaTest {

    private val dia = LocalDate.of(2026, 10, 5)
    private val agora = LocalDateTime.of(2026, 10, 5, 8, 0)

    private fun ponto() = Ponto(
        id = 1L, empregoId = 1L, dataHora = dia.atTime(8, 0), horaConsiderada = LocalTime.of(8, 0),
        criadoEm = agora, atualizadoEm = agora, updatedAt = 0L,
    )

    private fun feriado(id: Long, ativo: Boolean = true) = Feriado(
        id = id, nome = "Feriado $id", tipo = TipoFeriado.NACIONAL, recorrencia = RecorrenciaFeriado.UNICO,
        dataEspecifica = dia, anoReferencia = dia.year, ativo = ativo, criadoEm = agora, atualizadoEm = agora,
    )

    private fun ausencia(id: Long) = Ausencia(
        id = id, empregoId = 1L, tipo = TipoAusencia.Falta.Justificada, dataInicio = dia, dataFim = dia,
        criadoEm = agora, atualizadoEm = agora,
    )

    private fun info(
        comPontos: Boolean = true,
        feriado: Feriado? = null,
        ausencias: List<Ausencia> = emptyList(),
    ) = InfoDiaHistorico(
        resumoCompleto = ResumoDiaCompleto(
            data = dia,
            resumoDia = ResumoDia(data = dia),
            pontos = if (comPontos) listOf(ponto()) else emptyList(),
            ausencias = ausencias,
            feriado = feriado,
        ),
    )

    @Test
    fun `dia com pontos e sem itens oferece so corrigir ponto`() {
        val i = info()
        assertEquals(listOf(AcaoDoDia.CorrigirPonto(dia)), acoesDoDia(i, i.feriado, i.ausencias))
    }

    @Test
    fun `dia vazio oferece registrar`() {
        val i = info(comPontos = false)
        assertEquals(listOf(AcaoDoDia.Registrar(dia)), acoesDoDia(i, i.feriado, i.ausencias))
    }

    @Test
    fun `dia fora da janela carregada oferece registrar com a data informada`() {
        assertEquals(listOf(AcaoDoDia.Registrar(dia)), acoesDoDia(null, null, emptyList(), dia))
    }

    @Test
    fun `feriado e ausencias entram depois de corrigir ponto em ordem fixa`() {
        val f = feriado(7L)
        val i = info(feriado = f, ausencias = listOf(ausencia(11L), ausencia(12L)))
        assertEquals(
            listOf(
                AcaoDoDia.CorrigirPonto(dia),
                AcaoDoDia.EditarFeriado(7L),
                AcaoDoDia.EditarAusencia(11L),
                AcaoDoDia.EditarAusencia(12L),
            ),
            acoesDoDia(i, f, i.ausencias),
        )
    }

    @Test
    fun `feriado inativo nao gera editar feriado`() {
        val f = feriado(7L, ativo = false)
        val i = info(feriado = f)
        assertEquals(listOf(AcaoDoDia.CorrigirPonto(dia)), acoesDoDia(i, f, i.ausencias))
    }

    @Test
    fun `dia sem pontos com feriado ativo oferece editar feriado e registrar por ultimo`() {
        val f = feriado(7L)
        val i = info(comPontos = false, feriado = f)
        assertEquals(listOf(AcaoDoDia.EditarFeriado(7L), AcaoDoDia.Registrar(dia)), acoesDoDia(i, f, i.ausencias))
    }

    @Test
    fun `dia sem pontos com feriado e ausencias oferece registrar depois de todas as edicoes`() {
        val f = feriado(7L)
        val i = info(comPontos = false, feriado = f, ausencias = listOf(ausencia(11L), ausencia(12L)))
        assertEquals(
            listOf(
                AcaoDoDia.EditarFeriado(7L),
                AcaoDoDia.EditarAusencia(11L),
                AcaoDoDia.EditarAusencia(12L),
                AcaoDoDia.Registrar(dia),
            ),
            acoesDoDia(i, f, i.ausencias),
        )
    }

    @Test
    fun `dia sem pontos com feriado inativo oferece so registrar`() {
        val f = feriado(7L, ativo = false)
        val i = info(comPontos = false, feriado = f)
        assertEquals(listOf(AcaoDoDia.Registrar(dia)), acoesDoDia(i, f, i.ausencias))
    }

    @Test
    fun `dia com pontos e ausencia nao oferece registrar`() {
        val i = info(ausencias = listOf(ausencia(11L)))
        assertEquals(
            listOf(AcaoDoDia.CorrigirPonto(dia), AcaoDoDia.EditarAusencia(11L)),
            acoesDoDia(i, i.feriado, i.ausencias),
        )
    }
}
