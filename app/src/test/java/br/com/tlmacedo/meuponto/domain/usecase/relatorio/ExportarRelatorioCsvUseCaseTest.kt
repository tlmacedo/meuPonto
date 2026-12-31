package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.dia.DescricaoDiaEspecial
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

class ExportarRelatorioCsvUseCaseTest {

    // Resolvedor real sobre os textos pt-BR do app: o arquivo continua conferido em português (C-88).
    private val useCase = ExportarRelatorioCsvUseCase(resolvedorDeTeste())

    /** Linhas do arquivo sem o BOM e sem a data de geração (única parte que depende do relógio). */
    private fun linhasFixas(csv: String): List<String> =
        csv.removePrefix("\uFEFF").lines().map { if (it.startsWith("Gerado em;")) "Gerado em;<agora>" else it }

    @Test
    fun `resumo do periodo sai inteiro com os textos de antes`() {
        val csv = useCase(criarResumo(listOf(criarDia("Normal"))))

        val linhas = linhasFixas(csv)
        assertThat(linhas).hasSize(12)
        assertThat(linhas.take(8)).containsExactly(
            "Relatório;Resumo do Período",
            "Tipo;PERIODO",
            "Período;01/08/2026 a 01/08/2026",
            "Gerado em;<agora>",
            "Codificação;UTF-8",
            "Separador;Ponto e vírgula (;)",
            "",
            "Data;Dia da semana;Pontos reais;Pontos considerados;Jornada;Trabalhado real;Abonado;Considerado total;Saldo do dia;Saldo banco;Ocorrência"
        ).inOrder()
        // Linha do dia e totais: os valores vêm do cálculo; aqui só os textos e a posição das colunas.
        assertThat(linhas[8]).startsWith("01/08/2026;Sábado;;;")
        assertThat(linhas[8]).endsWith(";Normal")
        assertThat(linhas[8].split(";")).hasSize(11)
        assertThat(linhas[9]).isEmpty()
        assertThat(linhas[10]).startsWith("TOTAL;;;;08h 00min;08h 00min;00h 00min;08h 00min;+00h 00min;")
        assertThat(linhas[10]).endsWith(";")
        assertThat(linhas[11]).isEmpty()
    }

    private fun criarRelatorioMensal() = GerarRelatorioMensalUseCase.RelatorioMensal(
        empregoId = 1L,
        mesRef = YearMonth.of(2026, 8),
        dataInicio = LocalDate.of(2026, 8, 1),
        dataFim = LocalDate.of(2026, 8, 31),
        dias = emptyList(),
        totalTrabalhadoMinutos = 0,
        totalEsperadoMinutos = 0,
        totalAbonadoMinutos = 0,
        saldoMinutos = 0,
        diasTrabalhados = 0,
        diasUteis = 0
    )

    @Test
    fun `relatorio mensal abre com o titulo, o tipo tecnico e o periodo de antes`() {
        val padrao = useCase(criarRelatorioMensal())
        val ciclo = useCase(
            criarRelatorioMensal().copy(
                tipoRelatorio = GerarRelatorioMensalUseCase.TipoRelatorio.CICLO_BANCO_HORAS,
                titulo = TextoRelatorio.TITULO_ESPELHO_CICLO_BANCO.texto()
            )
        )

        assertThat(linhasFixas(padrao).take(6)).containsExactly(
            "Relatório;Espelho de Ponto",
            "Tipo;PERIODO_RH",
            "Período;01/08/2026 a 31/08/2026",
            "Gerado em;<agora>",
            "Codificação;UTF-8",
            "Separador;Ponto e vírgula (;)"
        ).inOrder()
        assertThat(linhasFixas(ciclo).take(2)).containsExactly(
            "Relatório;Espelho de Ponto - Ciclo do Banco de Horas",
            "Tipo;CICLO_BANCO_HORAS"
        ).inOrder()
    }

    private fun criarDia(descricaoDiaEspecial: String?) = ResumoDiaCompleto(
        data = LocalDate.of(2026, 8, 1),
        resumoDia = ResumoDia(data = LocalDate.of(2026, 8, 1), jornadaPrevistaMinutos = 480),
        descricaoDiaEspecial = descricaoDiaEspecial?.let { DescricaoDiaEspecial(digitado = it) }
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

    // Segunda-feira passada e fixa, com jornada prevista (dia útil).
    private val segundaUtil = LocalDate.of(2026, 8, 3)

    private fun criarDiaUtil(pontos: List<Ponto> = emptyList()) = ResumoDiaCompleto(
        data = segundaUtil,
        resumoDia = ResumoDia(data = segundaUtil, jornadaPrevistaMinutos = 480),
        pontos = pontos,
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.SEGUNDA,
            cargaHorariaMinutos = 480
        )
    )

    @Test
    fun `dia util passado sem registro sai como Sem registro com saldo zero`() {
        val csv = useCase(criarResumo(listOf(criarDiaUtil())))

        val linha = csv.lines().first { it.startsWith("03/08/2026") }
        assertThat(linha).endsWith(";Sem registro")
        // Saldo do dia e saldo banco neutros (formato do arquivo: "+00h 00min").
        assertThat(linha).contains(";+00h 00min;+00h 00min;Sem registro")
    }

    @Test
    fun `dia util com ponto nao recebe Sem registro`() {
        val ponto = Ponto(
            empregoId = 1L,
            dataHora = LocalDateTime.of(2026, 8, 3, 8, 0),
            horaConsiderada = LocalTime.of(8, 0)
        )
        val csv = useCase(criarResumo(listOf(criarDiaUtil(listOf(ponto)))))

        assertThat(csv).doesNotContain("Sem registro")
    }

    private fun criarDiaUtilNaData(data: LocalDate) = ResumoDiaCompleto(
        data = data,
        resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
        horarioDiaSemana = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            cargaHorariaMinutos = 480
        )
    )

    @Test
    fun `dia util futuro sem registro nao sai como Sem registro`() {
        val dia = criarDiaUtilNaData(LocalDate.now().plusDays(3))

        val csv = useCase(criarResumo(listOf(dia)))

        assertThat(csv).doesNotContain("Sem registro")
    }

    @Test
    fun `hoje util sem ponto nao sai como Sem registro`() {
        val dia = criarDiaUtilNaData(LocalDate.now())

        val csv = useCase(criarResumo(listOf(dia)))

        assertThat(csv).doesNotContain("Sem registro")
    }

    private fun criarDiaUtilComAusencia(tipo: TipoAusencia) = criarDiaUtil().copy(
        ausencias = listOf(Ausencia(empregoId = 1L, tipo = tipo, dataInicio = segundaUtil)),
        tipoAusencia = tipo,
        descricaoDiaEspecial = DescricaoDiaEspecial(rotulo = tipo.texto())
    )

    @Test
    fun `declaracao sem ponto nao sai como Sem registro`() {
        val csv = useCase(criarResumo(listOf(criarDiaUtilComAusencia(TipoAusencia.Declaracao))))

        assertThat(csv).doesNotContain("Sem registro")
    }

    @Test
    fun `falta injustificada mantem a ocorrencia propria`() {
        val csv = useCase(criarResumo(listOf(criarDiaUtilComAusencia(TipoAusencia.Falta.Injustificada))))

        val linha = csv.lines().first { it.startsWith("03/08/2026") }
        assertThat(linha).doesNotContain("Sem registro")
        assertThat(linha).endsWith(";" + TipoAusencia.Falta.Injustificada.descricao)
    }

    @Test
    fun `dia sem registro tem saldo do dia neutro`() {
        val colunas = useCase(criarResumo(listOf(criarDiaUtil()))).lines()
            .first { it.startsWith("03/08/2026") }.split(";")

        // Colunas: ... Saldo do dia (8), Saldo banco (9), Ocorrência (10).
        assertThat(colunas[8]).isEqualTo("+00h 00min")
    }

    @Test
    fun `dia sem registro tem saldo de banco neutro`() {
        val colunas = useCase(criarResumo(listOf(criarDiaUtil()))).lines()
            .first { it.startsWith("03/08/2026") }.split(";")

        assertThat(colunas[9]).isEqualTo("+00h 00min")
    }
}
