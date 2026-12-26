package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Regras puras da célula do dia: categoria, sigla do feriado e linha do banco de horas. */
class HistoryCelulaCategoriaTest {

    private val data = LocalDate.of(2026, 10, 20)

    private fun ausencia(tipo: TipoAusencia) = Ausencia(empregoId = 1L, tipo = tipo, dataInicio = data)

    private fun feriado(tipo: TipoFeriado = TipoFeriado.NACIONAL) = Feriado(nome = "Feriado", tipo = tipo)

    private fun dia(
        ausencias: List<Ausencia> = emptyList(),
        feriado: Feriado? = null,
        comPontos: Boolean = false
    ): InfoDiaHistorico {
        val pontos = if (comPontos) {
            listOf(Ponto(empregoId = 1L, dataHora = LocalDateTime.of(data, LocalTime.of(8, 0)), horaConsiderada = LocalTime.of(8, 0)))
        } else emptyList()
        return InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = ResumoDia(data = data),
                pontos = pontos,
                ausencias = ausencias,
                feriado = feriado
            )
        )
    }

    // --- categoriaDoDia ---

    @Test
    fun `sem info nao tem categoria`() = assertNull(categoriaDoDia(null))

    @Test
    fun `feriado com ferias prevalece feriado`() =
        assertEquals(CategoriaDia.FERIADO, categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Ferias)), feriado())))

    @Test
    fun `ausencia do tipo feriado conta como feriado`() =
        assertEquals(CategoriaDia.FERIADO, categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Feriado.Oficial)))))

    @Test
    fun `ferias com falta prevalece ferias`() = assertEquals(
        CategoriaDia.FERIAS,
        categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Falta.Injustificada), ausencia(TipoAusencia.Ferias))))
    )

    @Test
    fun `falta injustificada e falta`() =
        assertEquals(CategoriaDia.FALTA, categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Falta.Injustificada)))))

    @Test
    fun `falta justificada e falta`() =
        assertEquals(CategoriaDia.FALTA, categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Falta.Justificada)))))

    @Test
    fun `atestado nao tem categoria`() =
        assertNull(categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Atestado)))))

    // --- siglaDoFeriado ---

    @Test
    fun `siglas dos tipos de feriado`() {
        assertEquals("Nac.", siglaDoFeriado(recursosHistorico, TipoFeriado.NACIONAL))
        assertEquals("Est.", siglaDoFeriado(recursosHistorico, TipoFeriado.ESTADUAL))
        assertEquals("Mun.", siglaDoFeriado(recursosHistorico, TipoFeriado.MUNICIPAL))
        assertEquals("Facult.", siglaDoFeriado(recursosHistorico, TipoFeriado.FACULTATIVO))
        assertEquals("Ponte", siglaDoFeriado(recursosHistorico, TipoFeriado.PONTE))
        assertEquals("Feriado", siglaDoFeriado(recursosHistorico, null))
    }

    // --- linhaBancoDoDia ---

    @Test
    fun `sem pontos a linha do banco fica oculta`() =
        assertEquals(LinhaBanco.Oculta, linhaBancoDoDia(dia(), true, 90, 1f))

    @Test
    fun `sem info a linha do banco fica oculta`() =
        assertEquals(LinhaBanco.Oculta, linhaBancoDoDia(null, true, 90, 1f))

    @Test
    fun `banco desabilitado oculta a linha`() =
        assertEquals(LinhaBanco.Oculta, linhaBancoDoDia(dia(comPontos = true), false, 90, 1f))

    @Test
    fun `fonte no limite ainda mostra o banco`() =
        assertEquals(LinhaBanco.Valor(90), linhaBancoDoDia(dia(comPontos = true), true, 90, 1.3f))

    @Test
    fun `fonte acima do limite oculta o banco`() =
        assertEquals(LinhaBanco.Oculta, linhaBancoDoDia(dia(comPontos = true), true, 90, 1.31f))

    @Test
    fun `acumulado nulo com pontos fica indisponivel`() =
        assertEquals(LinhaBanco.Indisponivel, linhaBancoDoDia(dia(comPontos = true), true, null, 1f))

    @Test
    fun `acumulado zero e valor zero`() =
        assertEquals(LinhaBanco.Valor(0), linhaBancoDoDia(dia(comPontos = true), true, 0, 1f))

    @Test
    fun `ausencia do tipo feriado com ferias prevalece feriado`() = assertEquals(
        CategoriaDia.FERIADO,
        categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Ferias), ausencia(TipoAusencia.Feriado.Oficial))))
    )

    @Test
    fun `ferias entre varias ausencias e achada mesmo sem ser a principal`() {
        val info = dia(listOf(ausencia(TipoAusencia.Falta.Justificada), ausencia(TipoAusencia.Ferias), ausencia(TipoAusencia.Atestado)))
        assertEquals(CategoriaDia.FERIAS, categoriaDoDia(info))
    }

    @Test
    fun `atestado com falta e falta`() =
        assertEquals(CategoriaDia.FALTA, categoriaDoDia(dia(listOf(ausencia(TipoAusencia.Atestado), ausencia(TipoAusencia.Falta.Injustificada)))))
}
