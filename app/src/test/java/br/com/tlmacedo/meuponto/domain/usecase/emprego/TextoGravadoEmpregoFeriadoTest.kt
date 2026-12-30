package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.model.feriado.ConfiguracaoPontesAno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Trava dos textos GRAVADOS de emprego e feriado (C-88, PR 22): ficam em português fixo, no próprio código, e
 * não podem virar recurso nem mudar um caractere enquanto o plano dos gravados não chegar.
 *
 * - "Configuração inicial": descrição da primeira versão de jornada, gravada em `versoes_jornada.descricao`
 *   quando o emprego é criado.
 * - "Calculado automaticamente: …": observação de [ConfiguracaoPontesAno.calcular], que vai para a coluna
 *   `observacao` da configuração de pontes. Hoje a função não tem chamador; o texto fica travado mesmo assim.
 * - A frase fixa da falha de importação de feriados é mostrada, não gravada: saiu do domínio no PR 31 e hoje é
 *   o recurso `historico_erro_importar_feriados`, com a mesma redação.
 *
 * Lê a fonte, sem compilar nada, como as guardas de `GuardasTextoTest`.
 */
class TextoGravadoEmpregoFeriadoTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto/domain")

    private fun fonte(arquivo: String): String = File(raiz, arquivo).also {
        assertTrue("fonte não encontrada: ${it.path}", it.isFile)
    }.readText()

    @Test
    fun `a descricao gravada da primeira versao de jornada continua literal e igual`() {
        assertTrue(fonte("usecase/emprego/CriarEmpregoUseCase.kt").contains("descricao = \"Configuração inicial\","))
    }

    @Test
    fun `a observacao gravada da configuracao de pontes continua literal e igual`() {
        assertTrue(
            fonte("model/feriado/ConfiguracaoPontesAno.kt").contains("observacao = \"Calculado automaticamente: ")
        )
        val config = ConfiguracaoPontesAno.calcular(
            empregoId = 1, ano = 2025, diasPonte = 3, cargaHorariaDiariaMinutos = 480, diasUteisAno = 248
        )
        assertEquals(
            "Calculado automaticamente: 3 dias × 8h = 24h / 248 dias = 6min/dia",
            config.observacao
        )
    }

    @Test
    fun `a frase fixa da falha de importacao de feriados continua igual, agora em recurso`() {
        // Saiu do domínio no PR 31: a tela do Histórico lê `historico_erro_importar_feriados`.
        assertTrue(
            File("src/main/res/values/strings_historico.xml").readText().contains(
                "<string name=\"historico_erro_importar_feriados\">" +
                    "Não foi possível importar os feriados. Verifique a conexão e tente de novo.</string>"
            )
        )
        assertTrue(!fonte("usecase/feriado/ImportarFeriadosNacionaisUseCase.kt").contains("Não foi possível importar"))
    }
}
