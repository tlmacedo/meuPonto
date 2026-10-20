package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class DiasSemTrabalhoProviderTest {
    private val feriados = mockk<FeriadoRepository>()
    private val versoes = mockk<VersaoJornadaRepository>()
    private val horarios = mockk<HorarioDiaSemanaRepository>()
    private val provider = DiasSemTrabalhoProvider(feriados, versoes, horarios)

    private fun d(a: Int, m: Int, dia: Int) = LocalDate.of(a, m, dia)
    private val de = d(2025, 1, 1)
    private val ate = d(2027, 12, 31)

    private fun semana(versaoId: Long, semExpediente: Set<DiaSemana> = setOf(DiaSemana.SABADO, DiaSemana.DOMINGO)) =
        DiaSemana.entries.map {
            HorarioDiaSemana(
                empregoId = 1, versaoJornadaId = versaoId, diaSemana = it,
                ativo = it !in semExpediente, cargaHorariaMinutos = if (it in semExpediente) 0 else 492
            )
        }

    private fun preparar(
        feriadosAtivos: List<Feriado> = emptyList(),
        versoesJornada: List<VersaoJornada> = listOf(VersaoJornada(id = 5, empregoId = 1, dataInicio = d(2020, 1, 1))),
        horariosPorVersao: Map<Long, List<HorarioDiaSemana>> = mapOf(5L to semana(5))
    ) {
        coEvery { feriados.buscarTodosAtivos() } returns feriadosAtivos
        coEvery { versoes.listarPorEmprego(1L) } returns versoesJornada
        horariosPorVersao.forEach { (id, lista) -> coEvery { horarios.buscarPorVersaoJornada(id) } returns lista }
    }

    private fun feriado(nome: String, mes: Int, dia: Int, tipo: TipoFeriado = TipoFeriado.NACIONAL, ativo: Boolean = true,
                        abrangencia: AbrangenciaFeriado = AbrangenciaFeriado.GLOBAL, empregoId: Long? = null) =
        Feriado(nome = nome, tipo = tipo, diaMes = java.time.MonthDay.of(mes, dia), ativo = ativo, abrangencia = abrangencia, empregoId = empregoId)

    private fun pontual(nome: String, data: LocalDate, tipo: TipoFeriado) = Feriado(
        nome = nome, tipo = tipo, recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year
    )

    private fun aus(
        tipo: TipoAusencia, ini: LocalDate, fim: LocalDate = ini, ativo: Boolean = true,
        tipoFolga: TipoFolga? = null
    ) = Ausencia(id = 1, empregoId = 1, tipo = tipo, tipoFolga = tipoFolga, dataInicio = ini, dataFim = fim, ativo = ativo)

    @Test fun `fim de semana e sem expediente e dia util e de trabalho`() = runTest {
        preparar()
        val f = provider.para(1L, emptyList(), de, ate)
        assertThat(f(d(2026, 7, 4))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA)
        assertThat(f(d(2026, 7, 5))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA)
        assertThat(f(d(2026, 7, 6))).isNull()
    }

    @Test fun `dia da semana inativo na jornada vira sem expediente`() = runTest {
        preparar(horariosPorVersao = mapOf(5L to semana(5, setOf(DiaSemana.SEXTA, DiaSemana.SABADO, DiaSemana.DOMINGO))))
        assertThat(provider.para(1L, emptyList(), de, ate)(d(2026, 7, 3))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA)
    }

    @Test fun `jornada muda ao longo do tempo - vale a versao da propria data`() = runTest {
        val v1 = VersaoJornada(id = 5, empregoId = 1, dataInicio = d(2020, 1, 1), dataFim = d(2026, 6, 30))
        val v2 = VersaoJornada(id = 6, empregoId = 1, dataInicio = d(2026, 7, 1))
        preparar(
            versoesJornada = listOf(v2, v1),
            horariosPorVersao = mapOf(5L to semana(5), 6L to semana(6, setOf(DiaSemana.SEXTA, DiaSemana.SABADO, DiaSemana.DOMINGO)))
        )
        val f = provider.para(1L, emptyList(), de, ate)
        assertThat(f(d(2026, 6, 26))).isNull() // sexta na versão antiga: trabalho
        assertThat(f(d(2026, 7, 3))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA) // sexta na versão nova: sem expediente
    }

    @Test fun `sem versao na data ou sem horarios assume sabado e domingo`() = runTest {
        preparar(versoesJornada = emptyList(), horariosPorVersao = emptyMap())
        val f = provider.para(1L, emptyList(), de, ate)
        assertThat(f(d(2026, 7, 4))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA)
        assertThat(f(d(2026, 7, 3))).isNull()
        preparar(horariosPorVersao = mapOf(5L to emptyList()))
        assertThat(provider.para(1L, emptyList(), de, ate)(d(2026, 7, 4))).isEqualTo(TipoDiaDescanso.FIM_DE_SEMANA)
    }

    @Test fun `feriado ativo vira feriado e pontes e facultativos tambem`() = runTest {
        preparar(
            listOf(
                feriado("Tiradentes", 4, 21), feriado("Facultativo", 10, 28, TipoFeriado.FACULTATIVO),
                pontual("Ponte", d(2026, 2, 16), TipoFeriado.PONTE)
            )
        )
        val f = provider.para(1L, emptyList(), de, ate)
        assertThat(f(d(2027, 4, 21))).isEqualTo(TipoDiaDescanso.FERIADO) // recorrente, outro ano
        assertThat(f(d(2026, 10, 28))).isEqualTo(TipoDiaDescanso.FERIADO)
        assertThat(f(d(2026, 2, 16))).isEqualTo(TipoDiaDescanso.FERIADO)
        assertThat(f(d(2026, 2, 17))).isNull()
    }

    @Test fun `feriado inativo ou de outro emprego nao conta`() = runTest {
        preparar(
            listOf(
                feriado("Inativo", 4, 21, ativo = false),
                feriado("De outro", 5, 1, abrangencia = AbrangenciaFeriado.EMPREGO_ESPECIFICO, empregoId = 99),
                feriado("Do emprego", 6, 1, abrangencia = AbrangenciaFeriado.EMPREGO_ESPECIFICO, empregoId = 1)
            )
        )
        val f = provider.para(1L, emptyList(), de, ate)
        assertThat(f(d(2026, 4, 21))).isNull()
        assertThat(f(d(2026, 5, 1))).isNull() // 1º de maio de 2026 é sexta
        assertThat(f(d(2026, 6, 1))).isEqualTo(TipoDiaDescanso.FERIADO)
    }

    @Test fun `estadual e municipal sem UF e municipio do emprego nao contam`() = runTest {
        preparar(listOf(feriado("Estadual", 3, 4, TipoFeriado.ESTADUAL).copy(uf = "AM")))
        assertThat(provider.para(1L, emptyList(), de, ate)(d(2026, 3, 4))).isNull()
    }

    @Test fun `ausencias que contam como dia sem trabalho`() = runTest {
        preparar()
        val dia = d(2026, 3, 4)
        val casos = listOf(
            TipoAusencia.Folga to TipoDiaDescanso.FOLGA,
            TipoAusencia.DayOff to TipoDiaDescanso.FOLGA,
            TipoAusencia.Ferias to TipoDiaDescanso.FERIAS,
            TipoAusencia.CompensacaoBanco to TipoDiaDescanso.BANCO_DE_HORAS,
            TipoAusencia.Falta.Justificada to TipoDiaDescanso.FALTA_JUSTIFICADA,
            TipoAusencia.Atestado to TipoDiaDescanso.FALTA_JUSTIFICADA
        )
        casos.forEach { (tipo, esperado) ->
            val f = provider.para(1L, listOf(aus(tipo, dia)), de, ate)
            assertThat(f(dia)).isEqualTo(esperado)
        }
    }

    @Test fun `folga de compensacao conta como banco de horas e day off como folga`() = runTest {
        preparar()
        val dia = d(2026, 3, 4)
        val compensacao = aus(TipoAusencia.Folga, dia, tipoFolga = TipoFolga.COMPENSACAO)
        val dayOff = aus(TipoAusencia.Folga, dia, tipoFolga = TipoFolga.DAY_OFF)
        assertThat(provider.para(1L, listOf(compensacao), de, ate)(dia)).isEqualTo(TipoDiaDescanso.BANCO_DE_HORAS)
        assertThat(provider.para(1L, listOf(dayOff), de, ate)(dia)).isEqualTo(TipoDiaDescanso.FOLGA)
        assertThat(provider.para(1L, listOf(aus(TipoAusencia.Folga, dia)), de, ate)(dia)).isEqualTo(TipoDiaDescanso.FOLGA)
    }

    @Test fun `ausencias que nao contam deixam o dia como trabalho`() = runTest {
        preparar()
        val dia = d(2026, 3, 4)
        listOf(TipoAusencia.Falta.Injustificada, TipoAusencia.Declaracao, TipoAusencia.Abono, TipoAusencia.Treinamento).forEach {
            assertThat(provider.para(1L, listOf(aus(it, dia)), de, ate)(dia)).isNull()
        }
    }

    @Test fun `ausencia inativa nao conta e periodo cobre todos os dias`() = runTest {
        preparar()
        val f = provider.para(
            1L,
            listOf(aus(TipoAusencia.CompensacaoBanco, d(2026, 7, 6), d(2026, 7, 7)), aus(TipoAusencia.Folga, d(2026, 7, 8), ativo = false)),
            de, ate
        )
        assertThat(f(d(2026, 7, 6))).isEqualTo(TipoDiaDescanso.BANCO_DE_HORAS)
        assertThat(f(d(2026, 7, 7))).isEqualTo(TipoDiaDescanso.BANCO_DE_HORAS)
        assertThat(f(d(2026, 7, 8))).isNull()
    }

    @Test fun `ausencia num fim de semana ou feriado prevalece sobre eles`() = runTest {
        preparar(listOf(feriado("Natal", 12, 25)))
        val f = provider.para(1L, listOf(aus(TipoAusencia.Ferias, d(2026, 12, 25), d(2026, 12, 25))), de, ate)
        assertThat(f(d(2026, 12, 25))).isEqualTo(TipoDiaDescanso.FERIAS)
    }

    @Test fun `consulta cada fonte uma unica vez, nao uma por dia`() = runTest {
        preparar()
        val f = provider.para(1L, emptyList(), de, ate)
        (0..300).forEach { f(d(2026, 1, 1).plusDays(it.toLong())) }
        coVerify(exactly = 1) { feriados.buscarTodosAtivos() }
        coVerify(exactly = 1) { versoes.listarPorEmprego(1L) }
        coVerify(exactly = 1) { horarios.buscarPorVersaoJornada(5L) }
    }
}
