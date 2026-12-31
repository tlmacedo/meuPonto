package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.motivoDiaEspelho
import br.com.tlmacedo.meuponto.presentation.screen.bancohoras.ExplicacaoSaldoViewModel
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/**
 * Fidelidade da descrição do dia especial (C-88, PR 31b), pelo caminho inteiro: o caso de uso monta o dia e os
 * leitores (CSV, PDF e explicação do saldo) escrevem. Em português a frase é igual, caractere a caractere, à de
 * antes, quando saía da descrição GRAVADA do tipo de ausência. Os valores esperados são literais; o teste foi
 * escrito e rodado no código anterior à mudança.
 */
class DescricaoDiaEspecialFidelidadeTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // Segunda-feira passada e fixa.
    private val data = LocalDate.of(2026, 8, 3)
    private val textos = resolvedorDeTeste()
    private val obterResumo = ObterResumoDiaCompletoUseCase(
        pontoRepository = mockk(),
        ausenciaRepository = mockk(),
        feriadoRepository = mockk(),
        calcularMetadataFeriasUseCase = mockk(),
        obterContextoJornadaDiaUseCase = mockk()
    )

    private fun dia(ausencia: Ausencia? = null, feriado: Feriado? = null) = obterResumo.invokeComDados(
        data = data,
        pontos = emptyList(),
        ausencias = listOfNotNull(ausencia),
        feriado = feriado,
        horarioDia = HorarioDiaSemana(empregoId = 1L, diaSemana = DiaSemana.SEGUNDA, cargaHorariaMinutos = 480)
    )

    private fun ausencia(tipo: TipoAusencia, folga: TipoFolga? = null, observacao: String? = null) =
        Ausencia(empregoId = 1L, tipo = tipo, tipoFolga = folga, dataInicio = data, observacao = observacao)

    /** Última coluna ("Ocorrência") da linha do dia no CSV. */
    private fun ocorrenciaNoCsv(dia: ResumoDiaCompleto): String {
        val csv = ExportarRelatorioCsvUseCase(textos)(
            GerarResumoPeriodoUseCase.ResumoPeriodo(
                dataInicio = data, dataFim = data, resumos = listOf(dia),
                totalTrabalhadoMinutos = 0, totalEsperadoMinutos = 0, totalAbonadoMinutos = 0,
                saldoPeriodoMinutos = 0, totalDiasCorridos = 1, diasUteis = 1, diasTrabalhados = 0
            )
        )
        return csv.lines().single { it.startsWith("03/08/2026;") }.substringAfterLast(";")
    }

    /** O motivo que a tela "Explicação do saldo" recebe para o dia. */
    private fun motivoNaExplicacao(dia: ResumoDiaCompleto): String? {
        val emprego = mockk<ObterEmpregoAtivoUseCase>()
        every { emprego.observar() } returns flowOf(Emprego(id = 1L, nome = "Empresa"))
        val banco = mockk<CalcularBancoHorasUseCase>()
        coEvery { banco.calcular(any(), any()) } returns CalcularBancoHorasUseCase.ResultadoBancoHoras(
            saldoTotal = Duration.ZERO, dataInicio = data, dataFim = data, diasTrabalhados = 0,
            totalAjustesMinutos = 0, ultimoFechamento = null
        )
        val resumo = mockk<ObterResumoDiaCompletoUseCase>()
        coEvery { resumo.invoke(any(), any()) } returns dia
        return ExplicacaoSaldoViewModel(mockk(), textos, emprego, banco, resumo).uiState.value.dias.single().motivo
    }

    private fun assertDescricao(esperada: String, dia: ResumoDiaCompleto) {
        assertEquals(esperada, ocorrenciaNoCsv(dia))
        assertEquals(esperada, motivoNaExplicacao(dia))
    }

    @Test
    fun `cada tipo principal do dia sai com a frase de antes, com e sem observacao`() {
        val antes = mapOf(
            TipoAusencia.Folga to "Folga semanal",
            TipoAusencia.Ferias to "Férias",
            TipoAusencia.Feriado.Oficial to "Feriado",
            TipoAusencia.Feriado.DiaPonte to "Dia ponte",
            TipoAusencia.Feriado.Facultativo to "Facultativo",
            TipoAusencia.Atestado to "Atestado",
            TipoAusencia.DayOff to "Day off",
            TipoAusencia.Treinamento to "Treinamento",
            TipoAusencia.CompensacaoBanco to "Diminuir banco de horas",
            TipoAusencia.Falta.Justificada to "Falta justificada",
            TipoAusencia.Falta.Injustificada to "Falta injustificada",
        )
        // Declaração e abono não são o tipo principal do dia: não geram descrição.
        assertEquals(TipoAusencia.todos.toSet() - TipoAusencia.Declaracao - TipoAusencia.Abono, antes.keys)
        antes.forEach { (tipo, frase) ->
            assertDescricao(frase, dia(ausencia(tipo)))
            assertDescricao(frase, dia(ausencia(tipo, observacao = "  ")))
            assertDescricao("$frase - Combinado com o RH", dia(ausencia(tipo, observacao = "Combinado com o RH")))
        }
    }

    @Test
    fun `folga com subtipo mantem o subtipo entre parenteses`() {
        assertDescricao("Folga (Day-off)", dia(ausencia(TipoAusencia.Folga, TipoFolga.DAY_OFF)))
        assertDescricao("Folga (Compensação)", dia(ausencia(TipoAusencia.Folga, TipoFolga.COMPENSACAO)))
        assertDescricao(
            "Folga (Compensação) - Emenda",
            dia(ausencia(TipoAusencia.Folga, TipoFolga.COMPENSACAO, observacao = "Emenda"))
        )
        // O subtipo só entra na Folga.
        assertDescricao("Day off", dia(ausencia(TipoAusencia.DayOff, TipoFolga.DAY_OFF)))
    }

    @Test
    fun `feriado sai com o nome digitado, e dia comum sem descricao`() {
        assertDescricao("Dia de Teste", dia(feriado = Feriado(nome = "Dia de Teste", tipo = TipoFeriado.NACIONAL)))
        assertEquals(null, motivoNaExplicacao(dia()))
    }

    @Test
    fun `declaracao e abono nao geram descricao`() {
        listOf(TipoAusencia.Declaracao, TipoAusencia.Abono).forEach {
            assertEquals(null, motivoNaExplicacao(dia(ausencia(it))))
        }
    }

    @Test
    fun `selo do PDF sem frase propria usa a descricao do dia`() {
        assertEquals(
            "Treinamento - Curso de NR-10",
            motivoDiaEspelho(dia(ausencia(TipoAusencia.Treinamento, observacao = "Curso de NR-10")), textos)
        )
    }
}
