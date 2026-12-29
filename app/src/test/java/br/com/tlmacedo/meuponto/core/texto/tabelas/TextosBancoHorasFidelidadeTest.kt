package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.texto.plural
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.banco.TextoBancoHoras
import br.com.tlmacedo.meuponto.domain.usecase.banco.VerificarCicloPendenteUseCase
import br.com.tlmacedo.meuponto.util.pluralizar
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos do banco de horas (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosBancoHorasFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosBancoHoras))

    @Test
    fun `rotulos de TipoFechamento`() {
        assertEquals("Fechamento Semanal", context.getString(TipoFechamento.SEMANAL.rotuloRes()))
        assertEquals("Fechamento Mensal (RH)", context.getString(TipoFechamento.MENSAL.rotuloRes()))
        assertEquals("Fechamento Banco de Horas", context.getString(TipoFechamento.BANCO_HORAS.rotuloRes()))
        assertEquals(
            "Fim de Ciclo (Automático)",
            context.getString(TipoFechamento.CICLO_BANCO_AUTOMATICO.rotuloRes())
        )
    }

    @Test
    fun `rotulos de TipoEventoBancoHoras`() {
        assertEquals("Zeramento de ciclo", context.getString(TipoEventoBancoHoras.ZERAMENTO_CICLO.rotuloRes()))
        assertEquals("Ajuste manual", context.getString(TipoEventoBancoHoras.AJUSTE_MANUAL.rotuloRes()))
        assertEquals("Importação", context.getString(TipoEventoBancoHoras.IMPORTACAO.rotuloRes()))
        assertEquals("Correção", context.getString(TipoEventoBancoHoras.CORRECAO.rotuloRes()))
    }

    @Test
    fun `erros do fechamento e da gestao de ciclo`() {
        // Estava em quatro pontos (FecharCiclo 59 e 194, GerenciarCiclo 48, InicializarCiclos 49).
        assertEquals(
            "Versão de jornada não encontrada",
            textos.de(TextoBancoHoras.VERSAO_JORNADA_NAO_ENCONTRADA.texto())
        )
        assertEquals("Banco de horas não habilitado", textos.de(TextoBancoHoras.BANCO_NAO_HABILITADO.texto()))
        // Estava em três pontos (FecharCiclo 66, GerenciarCiclo 55, InicializarCiclos 56).
        assertEquals(
            "Data de início do ciclo não configurada",
            textos.de(TextoBancoHoras.INICIO_CICLO_NAO_CONFIGURADO.texto())
        )
        assertEquals(
            "Não foi possível calcular fim do ciclo",
            textos.de(TextoBancoHoras.FIM_CICLO_NAO_CALCULADO.texto())
        )
        // Estava em dois pontos (FecharCiclo 72, GerenciarCiclo 58).
        assertEquals(
            "Não foi possível calcular próximo ciclo",
            textos.de(TextoBancoHoras.PROXIMO_CICLO_NAO_CALCULADO.texto())
        )
        assertEquals("Ciclo não configurado", textos.de(TextoBancoHoras.CICLO_NAO_CONFIGURADO.texto()))
    }

    @Test
    fun `resultado da inicializacao retroativa`() {
        assertEquals(
            "Nenhum ciclo retroativo necessário",
            textos.de(TextoBancoHoras.NENHUM_CICLO_RETROATIVO.texto())
        )
        // Era "Criados ${pluralizar(n, "ciclo retroativo", "ciclos retroativos")}": o zero fica no plural.
        assertEquals(
            "Criados 0 ciclos retroativos",
            textos.de(TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS.plural(0, 0))
        )
        assertEquals(
            "Criados 1 ciclo retroativo",
            textos.de(TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS.plural(1, 1))
        )
        assertEquals(
            "Criados 2 ciclos retroativos",
            textos.de(TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS.plural(2, 2))
        )
        // A função antiga continua existindo: confere contra ela numa faixa de quantidades.
        for (n in 0..25) {
            assertEquals(
                "Criados ${pluralizar(n, "ciclo retroativo", "ciclos retroativos")}",
                textos.de(TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS.plural(n, n))
            )
        }
    }

    @Test
    fun `erro da reversao de fechamento`() {
        assertEquals("Erro desconhecido", textos.de(TextoBancoHoras.ERRO_DESCONHECIDO.texto()))
        // Era `e.message` puro: a mensagem sai como chegou, inclusive com `%` e marcadores de formato.
        assertEquals("Erro de banco", textos.de(TextoBancoHoras.ERRO_COM_MENSAGEM.texto("Erro de banco")))
        assertEquals("100% %1\$s 'x' \n fim ", textos.de(TextoBancoHoras.ERRO_COM_MENSAGEM.texto("100% %1\$s 'x' \n fim ")))
    }

    @Test
    fun `estado do ciclo`() {
        assertEquals("Ciclo encerrou ontem", textos.de(TextoBancoHoras.CICLO_ENCERROU_ONTEM.texto()))
        assertEquals("Ciclo encerrou há 12 dias", textos.de(TextoBancoHoras.CICLO_ENCERROU_HA_DIAS.texto(12)))
        assertEquals("Ciclo encerra hoje", textos.de(TextoBancoHoras.CICLO_ENCERRA_HOJE.texto()))
        assertEquals("Ciclo encerra amanhã", textos.de(TextoBancoHoras.CICLO_ENCERRA_AMANHA.texto()))
        assertEquals("Ciclo encerra em 5 dias", textos.de(TextoBancoHoras.CICLO_ENCERRA_EM_DIAS.texto(5)))
    }

    @Test
    fun `os resultados do ciclo escolhem a mesma frase de antes`() {
        fun pendente(dias: Int) =
            textos.de(VerificarCicloPendenteUseCase.Resultado.CicloPendente(mockk(), dias).texto)

        fun proximo(dias: Int) =
            textos.de(VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim(mockk(), dias).texto)

        assertEquals("Ciclo encerrou ontem", pendente(1))
        assertEquals("Ciclo encerrou há 2 dias", pendente(2))
        assertEquals("Ciclo encerrou há 40 dias", pendente(40))
        assertEquals("Ciclo encerra hoje", proximo(0))
        assertEquals("Ciclo encerra amanhã", proximo(1))
        assertEquals("Ciclo encerra em 2 dias", proximo(2))
        assertEquals("Ciclo encerra em 10 dias", proximo(10))
    }
}
