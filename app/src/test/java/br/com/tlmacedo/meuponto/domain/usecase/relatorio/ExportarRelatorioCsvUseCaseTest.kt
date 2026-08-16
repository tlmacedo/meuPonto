package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class ExportarRelatorioCsvUseCaseTest {

    private val useCase = ExportarRelatorioCsvUseCase()

    private fun criarDia(descricaoDiaEspecial: String?) = ResumoDiaCompleto(
        data = LocalDate.of(2026, 8, 1),
        resumoDia = ResumoDia(data = LocalDate.of(2026, 8, 1), jornadaPrevistaMinutos = 480),
        descricaoDiaEspecial = descricaoDiaEspecial
    )

    private fun criarResumo(dias: List<ResumoDiaCompleto>) = GerarResumoPeriodoUseCase.ResumoPeriodo(
        dataInicio = LocalDate.of(2026, 8, 1),
        dataFim = LocalDate.of(2026, 8, 1),
        resumos = dias,
        totalTrabalhadoMinutos = 480,
        totalEsperadoMinutos = 480,
        totalAbonadoMinutos = 0,
        saldoPeriodoMinutos = 0,
        totalDiasCorridos = 1,
        diasUteis = 1,
        diasTrabalhados = 1
    )

    @Test
    fun `invoke deve escapar campo com ponto-e-virgula, aspas e quebra de linha`() {
        val ocorrencia = "Ajuste manual; \"revisado\" pelo RH\ncom pendência"
        val csv = useCase(criarResumo(listOf(criarDia(ocorrencia))))

        // Campo escapado deve vir entre aspas, com aspas internas duplicadas.
        val esperado = "\"" + ocorrencia.replace("\"", "\"\"") + "\""
        assertThat(csv).contains(esperado)
    }

    @Test
    fun `invoke nao deve escapar campo simples sem caracteres especiais`() {
        val csv = useCase(criarResumo(listOf(criarDia("Normal"))))

        assertThat(csv).contains(";Normal\n")
        assertThat(csv).doesNotContain("\"Normal\"")
    }

    @Test
    fun `invoke deve incluir BOM UTF-8 e cabecalho fixo`() {
        val csv = useCase(criarResumo(listOf(criarDia(null))))

        assertThat(csv.first().code).isEqualTo(0xFEFF)
        assertThat(csv).contains("Data;Dia da semana;Pontos reais;Pontos considerados;Jornada;Trabalhado real;Abonado;Considerado total;Saldo do dia;Saldo banco;Ocorrência")
    }
}
