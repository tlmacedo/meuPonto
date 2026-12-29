package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.descricaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.tituloRes
import br.com.tlmacedo.meuponto.domain.model.assinatura.PeriodoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.RecursoPremium
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos da assinatura (C-88): cada frase resolvida é igual, caractere a caractere, ao literal
 * que estava em `domain/model/assinatura/` antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAssinaturaFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosAssinatura))

    private fun frase(texto: TextoDominio?): String? = texto?.let { textos.de(it) }

    @Test
    fun `rotulos de PlanoAssinatura`() {
        assertEquals("Gratuito", context.getString(PlanoAssinatura.FREE.rotuloRes()))
        assertEquals("Premium", context.getString(PlanoAssinatura.PREMIUM.rotuloRes()))
        assertEquals("Profissional", context.getString(PlanoAssinatura.PRO.rotuloRes()))
    }

    @Test
    fun `rotulos de PeriodoAssinatura`() {
        assertEquals("Mensal", context.getString(PeriodoAssinatura.MENSAL.rotuloRes()))
        assertEquals("Anual", context.getString(PeriodoAssinatura.ANUAL.rotuloRes()))
    }

    @Test
    fun `titulos de RecursoPremium`() {
        assertEquals("Backup em nuvem", context.getString(RecursoPremium.BACKUP_NUVEM.tituloRes()))
        assertEquals("Relatório em PDF", context.getString(RecursoPremium.RELATORIO_PDF.tituloRes()))
        assertEquals("Exportação CSV/Excel", context.getString(RecursoPremium.EXPORTACAO_CSV_EXCEL.tituloRes()))
        assertEquals("Foto do comprovante", context.getString(RecursoPremium.FOTO_COMPROVANTE.tituloRes()))
        assertEquals("Insights inteligentes", context.getString(RecursoPremium.INSIGHTS_INTELIGENTES.tituloRes()))
        assertEquals("Múltiplos empregos", context.getString(RecursoPremium.MULTIPLOS_EMPREGOS.tituloRes()))
        assertEquals("Suporte prioritário", context.getString(RecursoPremium.SUPORTE_PRIORITARIO.tituloRes()))
    }

    @Test
    fun `descricoes de RecursoPremium`() {
        assertEquals(
            "Sincronização segura dos dados entre dispositivos.",
            context.getString(RecursoPremium.BACKUP_NUVEM.descricaoRes())
        )
        assertEquals(
            "Geração de extratos profissionais para conferência.",
            context.getString(RecursoPremium.RELATORIO_PDF.descricaoRes())
        )
        assertEquals(
            "Exportação dos registros para análise externa.",
            context.getString(RecursoPremium.EXPORTACAO_CSV_EXCEL.descricaoRes())
        )
        assertEquals(
            "Anexo de foto com metadados para auditoria.",
            context.getString(RecursoPremium.FOTO_COMPROVANTE.descricaoRes())
        )
        assertEquals(
            "Análises automáticas sobre atrasos, saldo e padrões.",
            context.getString(RecursoPremium.INSIGHTS_INTELIGENTES.descricaoRes())
        )
        assertEquals(
            "Controle separado para mais de um vínculo.",
            context.getString(RecursoPremium.MULTIPLOS_EMPREGOS.descricaoRes())
        )
        assertEquals(
            "Atendimento diferenciado para usuários pagantes.",
            context.getString(RecursoPremium.SUPORTE_PRIORITARIO.descricaoRes())
        )
    }

    /** Cada resultado da compra continua com a frase que tinha em `mensagemUsuario`. */
    @Test
    fun `frases de ResultadoCompraAssinatura`() {
        assertEquals(
            "Compra cancelada. Nenhuma cobrança foi realizada.",
            frase(ResultadoCompraAssinatura.Cancelada.textoUsuario)
        )
        assertEquals(
            "A Google Play está temporariamente indisponível. Tente novamente em instantes.",
            frase(ResultadoCompraAssinatura.ServicoIndisponivel.textoUsuario)
        )
        assertEquals(
            "Compras pela Google Play não estão disponíveis neste dispositivo ou conta.",
            frase(ResultadoCompraAssinatura.BillingIndisponivel.textoUsuario)
        )
        assertEquals(
            "Este plano ainda não está disponível para compra. Tente novamente mais tarde.",
            frase(ResultadoCompraAssinatura.ProdutoIndisponivel.textoUsuario)
        )
        assertEquals(
            "Este plano já está associado à sua conta. Use Restaurar compra para atualizar o status.",
            frase(ResultadoCompraAssinatura.ProdutoJaComprado.textoUsuario)
        )
        assertEquals(
            "Não foi possível abrir a compra pela Google Play. Verifique sua conexão e tente novamente.",
            frase(ResultadoCompraAssinatura.NaoIniciada.textoUsuario)
        )
        assertEquals(
            "Não foi possível iniciar a compra. Tente novamente mais tarde.",
            frase(ResultadoCompraAssinatura.Erro(codigo = 6, detalhe = "x").textoUsuario)
        )
    }

    /** Fora da conta dos 26: a compra iniciada continua sem frase, como antes (`mensagemUsuario = null`). */
    @Test
    fun `compra iniciada continua sem frase`() {
        assertNull(ResultadoCompraAssinatura.Iniciada.textoUsuario)
    }
}
