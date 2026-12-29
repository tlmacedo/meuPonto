package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.plural
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.TextoPdfEspelho
import br.com.tlmacedo.meuponto.util.pluralizar
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos do espelho de ponto em PDF (C-88): cada frase resolvida é igual, caractere a caractere,
 * ao literal que estava em `GerarEspelhoPontoPdfUseCase.kt` antes da migração (copiado de
 * `tools/check_textos.sh --listar`; o comentário de cada asserção diz a linha de origem).
 *
 * Conta: 32 literais listados viraram 30 recursos (os três da linha 285 são um `<plurals>` só), cada um com a
 * sua asserção; o plural tem os casos 0, 1 e 2. Dois textos que o contador não lista (`[consolidado]` e
 * `ATESTADO`) foram migrados junto e conferidos no fim.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosPdfEspelhoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosPdfEspelho))

    private fun frase(chave: TextoPdfEspelho, vararg args: Any): String = textos.de(chave.texto(*args))

    @Test
    fun `cabecalho da pagina`() {
        // :156 "Empresa: ${emprego.nome}"
        assertEquals("Empresa: Padaria São João", frase(TextoPdfEspelho.EMPRESA, "Padaria São João"))
        // :158
        assertEquals("[não consolidado]", frase(TextoPdfEspelho.STATUS_NAO_CONSOLIDADO))
        // :163 "Pág. $pageNumber"
        assertEquals("Pág. 3", frase(TextoPdfEspelho.PAGINA, 3))
    }

    @Test
    fun `cartoes do resumo do periodo`() {
        // :173
        assertEquals("Horas para o período", frase(TextoPdfEspelho.HORAS_PERIODO))
        // :183
        assertEquals("Horas trabalhadas", frase(TextoPdfEspelho.HORAS_TRABALHADAS))
        // :186
        assertEquals("Ausências", frase(TextoPdfEspelho.AUSENCIAS))
        // :194
        assertEquals("Tolerâncias", frase(TextoPdfEspelho.TOLERANCIAS))
        // :205
        assertEquals("Banco horas inicial", frase(TextoPdfEspelho.BANCO_INICIAL))
        // :215
        assertEquals("Saldo do mês", frase(TextoPdfEspelho.SALDO_MES))
        // :226
        assertEquals("Banco horas final", frase(TextoPdfEspelho.BANCO_FINAL))
    }

    @Test
    fun `eventos de saldo`() {
        // :255
        assertEquals("Eventos de saldo do banco de horas", frase(TextoPdfEspelho.EVENTOS_SALDO_TITULO))
        // :268
        assertEquals("Reinício", frase(TextoPdfEspelho.EVENTO_REINICIO))
    }

    @Test
    fun `eventos a mais, plural de 0, 1 e 2 igual ao que pluralizar devolvia`() {
        // :285 "+${pluralizar(n, "evento", "eventos")} de saldo no período" (três literais, um <plurals>)
        fun antes(n: Int) = "+${pluralizar(n, "evento", "eventos")} de saldo no período"
        fun depois(n: Int) = textos.de(TextoPdfEspelho.EVENTOS_A_MAIS.plural(n, n))

        assertEquals("+0 eventos de saldo no período", depois(0))
        assertEquals("+1 evento de saldo no período", depois(1))
        assertEquals("+2 eventos de saldo no período", depois(2))
        listOf(0, 1, 2, 17).forEach { n -> assertEquals(antes(n), depois(n)) }
    }

    @Test
    fun `cabecalho da tabela de dias`() {
        // :324
        assertEquals("Data", frase(TextoPdfEspelho.COLUNA_DATA))
        // :325
        assertEquals("Entrada", frase(TextoPdfEspelho.COLUNA_ENTRADA))
        // :326
        assertEquals("Saída", frase(TextoPdfEspelho.COLUNA_SAIDA))
        // :327
        assertEquals("Trab. no dia", frase(TextoPdfEspelho.COLUNA_TRABALHADO))
        // :328
        assertEquals("Saldo do dia", frase(TextoPdfEspelho.COLUNA_SALDO))
        // :329
        assertEquals("Banco Horas", frase(TextoPdfEspelho.COLUNA_BANCO))
    }

    @Test
    fun `bloco do dia`() {
        // :383
        assertEquals("Sem marcações", frase(TextoPdfEspelho.SEM_MARCACOES))
        // :436 "(abono) ${dia.tempoAbonadoMinutos.minutosParaHoraMinuto()}"
        assertEquals("(abono) 08h 00min", frase(TextoPdfEspelho.ABONO, "08h 00min"))
        // :448
        assertEquals("Resumo", frase(TextoPdfEspelho.RESUMO))
        // :495 "($sinal${formatarMinutosCompacto(abs(toleranciaTurno))} toler.)"
        assertEquals("(+5min toler.)", frase(TextoPdfEspelho.TOLERANCIA_TURNO, "+", "5min"))
        assertEquals("(-1h 05min toler.)", frase(TextoPdfEspelho.TOLERANCIA_TURNO, "-", "1h 05min"))
    }

    @Test
    fun `selo de motivo do dia`() {
        // :989
        assertEquals("DIA FUTURO", frase(TextoPdfEspelho.MOTIVO_DIA_FUTURO))
        // :992
        assertEquals("FÉRIAS", frase(TextoPdfEspelho.MOTIVO_FERIAS))
        // :994
        assertEquals("DAY OFF", frase(TextoPdfEspelho.MOTIVO_DAY_OFF))
        // :995
        assertEquals("FALTA JUSTIFICADA", frase(TextoPdfEspelho.MOTIVO_FALTA_JUSTIFICADA))
        // :996
        assertEquals("FALTA INJUSTIFICADA", frase(TextoPdfEspelho.MOTIVO_FALTA_INJUSTIFICADA))
        // :998 "FERIADO ${feriado.nome}"
        assertEquals("FERIADO Tiradentes", frase(TextoPdfEspelho.MOTIVO_FERIADO, "Tiradentes"))
        // :1000
        assertEquals("FOLGA SEMANAL", frase(TextoPdfEspelho.MOTIVO_FOLGA_SEMANAL))
    }

    @Test
    fun `textos do PDF que o contador nao lista`() {
        // :158 (par de "[não consolidado]"; uma palavra só não é contada)
        assertEquals("[consolidado]", frase(TextoPdfEspelho.STATUS_CONSOLIDADO))
        // :993 (selo irmão dos demais; uma palavra em maiúsculas não é contada)
        assertEquals("ATESTADO", frase(TextoPdfEspelho.MOTIVO_ATESTADO))
    }

    @Test
    fun `argumento com porcentagem sai como foi digitado`() {
        // Nome digitado pela pessoa entra como argumento, nunca como formato.
        assertEquals("Empresa: 100% Pão", frase(TextoPdfEspelho.EMPRESA, "100% Pão"))
        assertEquals("FERIADO 50% off", frase(TextoPdfEspelho.MOTIVO_FERIADO, "50% off"))
    }
}
