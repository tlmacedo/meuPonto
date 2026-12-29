package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.TextoRelatorio
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos dos relatórios (C-88, PR 28): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`; o comentário de
 * cada asserção diz o arquivo e a linha de origem).
 *
 * Conta: 31 literais listados viraram 30 chaves. No CSV, "Período;… a …" aparecia duas vezes (:44 e :89) e é uma
 * chave só; "Relatório;Resumo do Período" (:86) virou a linha "Relatório;…" mais o título. No compartilhamento, o
 * sufixo " (considerado …)" (:61) e "Intervalo: …" (:62) viraram duas frases inteiras. O `\n` do fim de cada
 * linha do CSV continua no código, fora do recurso.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosRelatorioFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosRelatorio))

    private fun frase(chave: TextoRelatorio, vararg args: Any): String = textos.de(chave.texto(*args))

    @Test
    fun `titulos do relatorio`() {
        // GerarRelatorioMensalUseCase.kt:51
        assertEquals("Espelho de Ponto", frase(TextoRelatorio.TITULO_ESPELHO))
        // GerarRelatorioMensalUseCase.kt:94
        assertEquals("Espelho de Ponto - Período RH", frase(TextoRelatorio.TITULO_ESPELHO_PERIODO_RH))
        // GerarRelatorioMensalUseCase.kt:128
        assertEquals("Espelho de Ponto - Ciclo do Banco de Horas", frase(TextoRelatorio.TITULO_ESPELHO_CICLO_BANCO))
        // ExportarRelatorioCsvUseCase.kt:86 "Relatório;Resumo do Período\n" (parte do título)
        assertEquals("Resumo do Período", frase(TextoRelatorio.TITULO_RESUMO_PERIODO))
    }

    @Test
    fun `erros ao gerar o relatorio`() {
        // GerarRelatorioMensalUseCase.kt:103
        assertEquals(
            "Não existe jornada vigente para gerar relatório por ciclo.",
            frase(TextoRelatorio.ERRO_SEM_JORNADA_VIGENTE)
        )
        // GerarRelatorioMensalUseCase.kt:106
        assertEquals(
            "Banco de horas não está habilitado para o emprego atual.",
            frase(TextoRelatorio.ERRO_BANCO_NAO_HABILITADO)
        )
        // GerarRelatorioMensalUseCase.kt:110
        assertEquals(
            "Data de início do ciclo do banco de horas não configurada.",
            frase(TextoRelatorio.ERRO_INICIO_CICLO_NAO_CONFIGURADO)
        )
        // GerarRelatorioMensalUseCase.kt:113
        assertEquals(
            "Período do ciclo do banco de horas não configurado.",
            frase(TextoRelatorio.ERRO_PERIODO_CICLO_NAO_CONFIGURADO)
        )
        // GerarRelatorioMensalUseCase.kt:119
        assertEquals(
            "A data de referência está antes do início do ciclo atual.",
            frase(TextoRelatorio.ERRO_REFERENCIA_ANTES_DO_CICLO)
        )
        // ObterResumoPeriodoCompletoUseCase.kt:50
        assertEquals("Data final não pode ser anterior à data inicial.", frase(TextoRelatorio.ERRO_DATA_FINAL_ANTERIOR))
    }

    @Test
    fun `ocorrencias fixas`() {
        // ExportarRelatorioCsvUseCase.kt:228 (constante lida pelo CSV e pelo PDF do espelho)
        assertEquals("Sem registro", frase(TextoRelatorio.SEM_REGISTRO))
        // ListarDiasComHoraExtraUseCase.kt:28
        assertEquals("Sem justificativa", frase(TextoRelatorio.SEM_JUSTIFICATIVA))
    }

    @Test
    fun `linhas do CSV`() {
        // ExportarRelatorioCsvUseCase.kt:41 "Relatório;${escapar(relatorio.tituloRelatorio)}\n"
        assertEquals(
            "Relatório;Espelho de Ponto - Período RH",
            frase(TextoRelatorio.CSV_LINHA_RELATORIO, "Espelho de Ponto - Período RH")
        )
        // ExportarRelatorioCsvUseCase.kt:86 "Relatório;Resumo do Período\n" (linha inteira, com o título resolvido)
        assertEquals(
            "Relatório;Resumo do Período",
            frase(TextoRelatorio.CSV_LINHA_RELATORIO, frase(TextoRelatorio.TITULO_RESUMO_PERIODO))
        )
        // ExportarRelatorioCsvUseCase.kt:42 "Tipo;${relatorio.tipoRelatorio.name}\n"
        assertEquals("Tipo;PERIODO_RH", frase(TextoRelatorio.CSV_LINHA_TIPO, "PERIODO_RH"))
        // ExportarRelatorioCsvUseCase.kt:44 e :89 "Período;${inicio} a ${fim}\n"
        assertEquals(
            "Período;01/08/2026 a 31/08/2026",
            frase(TextoRelatorio.CSV_LINHA_PERIODO, "01/08/2026", "31/08/2026")
        )
        // ExportarRelatorioCsvUseCase.kt:125 "Gerado em;${agora}\n"
        assertEquals("Gerado em;29/12/2026 10:15", frase(TextoRelatorio.CSV_LINHA_GERADO_EM, "29/12/2026 10:15"))
        // ExportarRelatorioCsvUseCase.kt:126
        assertEquals("Codificação;UTF-8", frase(TextoRelatorio.CSV_LINHA_CODIFICACAO))
        // ExportarRelatorioCsvUseCase.kt:127
        assertEquals("Separador;Ponto e vírgula (;)", frase(TextoRelatorio.CSV_LINHA_SEPARADOR))
        // ExportarRelatorioCsvUseCase.kt:131
        assertEquals(
            "Data;Dia da semana;Pontos reais;Pontos considerados;Jornada;Trabalhado real;Abonado;" +
                "Considerado total;Saldo do dia;Saldo banco;Ocorrência",
            frase(TextoRelatorio.CSV_CABECALHO)
        )
    }

    @Test
    fun `compartilhar o dia`() {
        // GerarTextoCompartilhamentoDiaUseCase.kt:26
        assertEquals("Sem registros", frase(TextoRelatorio.COMPARTILHAR_SEM_REGISTROS))
        // :30 "Dia: $it"
        assertEquals("Dia: Férias", frase(TextoRelatorio.COMPARTILHAR_DIA, "Férias"))
        // :32 "Horários: " + turnos
        assertEquals(
            "Horários: 08:18 - 12:29 | 13:40 - 18:05",
            frase(TextoRelatorio.COMPARTILHAR_HORARIOS, "08:18 - 12:29 | 13:40 - 18:05")
        )
        // :38 "Abonado: ${formatarDuracao(…)}"
        assertEquals("Abonado: 02h 00min", frase(TextoRelatorio.COMPARTILHAR_ABONADO, "02h 00min"))
        // :40 "Trabalhado: ${formatarDuracao(…)}"
        assertEquals("Trabalhado: 08h 12min", frase(TextoRelatorio.COMPARTILHAR_TRABALHADO, "08h 12min"))
        // :41 "Saldo do dia: ${formatarSaldoComSinal(…)}"
        assertEquals("Saldo do dia: -03h 40min", frase(TextoRelatorio.COMPARTILHAR_SALDO_DIA, "-03h 40min"))
        // :42 "Banco de horas: ${formatarSaldoComSinal(…)}"
        assertEquals("Banco de horas: +06h 17min", frase(TextoRelatorio.COMPARTILHAR_BANCO_HORAS, "+06h 17min"))
        // :53 "Ponto de $data ($diaSemana)"
        assertEquals("Ponto de 10/11/2026 (terça)", frase(TextoRelatorio.COMPARTILHAR_CABECALHO, "10/11/2026", "terça"))
        // :62 "Intervalo: ${formatarDuracao(real)}$sufixo", sem sufixo
        assertEquals("Intervalo: 01h 11min", frase(TextoRelatorio.COMPARTILHAR_INTERVALO, "01h 11min"))
        // :61 e :62, com o sufixo " (considerado ${formatarDuracao(considerada)})"
        assertEquals(
            "Intervalo: 01h 11min (considerado 01h 00min)",
            frase(TextoRelatorio.COMPARTILHAR_INTERVALO_CONSIDERADO, "01h 11min", "01h 00min")
        )
        // :69
        assertEquals("em andamento", frase(TextoRelatorio.COMPARTILHAR_EM_ANDAMENTO))
    }

    @Test
    fun `argumento com porcentagem ou ponto e virgula sai como foi digitado`() {
        // Texto digitado pela pessoa entra como argumento, nunca como formato.
        assertEquals("Dia: 100% remoto", frase(TextoRelatorio.COMPARTILHAR_DIA, "100% remoto"))
        assertEquals("Relatório;\"a;b\"", frase(TextoRelatorio.CSV_LINHA_RELATORIO, "\"a;b\""))
    }

    @Test
    fun `toda chave tem frase propria`() {
        val frases = TextoRelatorio.entries.map { context.getString(TabelaTextosRelatorio.recurso(it)) }
        assertEquals(TextoRelatorio.entries.size, frases.toSet().size)
    }
}
