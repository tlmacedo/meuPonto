package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.presentation.components.tituloDaPausa
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos rótulos de ponto (C-88): cada rótulo resolvido é igual, caractere a caractere, ao literal que
 * estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`). Uma asserção por literal
 * listado (27); o comentário de cada grupo diz o arquivo e as linhas de origem.
 *
 * Dos 27: 19 viraram recurso; 6 (`TipoPausa`) não tinham leitor e foram apagados, e aqui se confere que o
 * texto que a tela já mostrava é o mesmo; 2 (`proximoPontoDescricao`) ficaram sem leitor no PR 17 e
 * foram apagados no PR 31; aqui se confere que o rótulo do tipo dá a mesma frase.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosPontoRotulosFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTiposPonto, TabelaMotivosEdicao))

    @Test
    fun `rotulos de TipoPonto`() {
        // TipoPonto.kt:19–20
        assertEquals("Entrada", context.getString(TipoPonto.ENTRADA.rotuloRes()))
        assertEquals("Saída", context.getString(TipoPonto.SAIDA.rotuloRes()))
        assertEquals(2, TipoPonto.entries.size)
    }

    @Test
    fun `rotulos de MotivoEdicao`() {
        // MotivoEdicao.kt:14–24
        assertEquals("Selecione um motivo...", context.getString(MotivoEdicao.NENHUM.rotuloRes()))
        assertEquals("Esqueci de registrar o ponto", context.getString(MotivoEdicao.ESQUECI_REGISTRAR.rotuloRes()))
        assertEquals("Erro de digitação/horário incorreto", context.getString(MotivoEdicao.ERRO_HORARIO.rotuloRes()))
        assertEquals("Sistema indisponível no momento", context.getString(MotivoEdicao.SISTEMA_INDISPONIVEL.rotuloRes()))
        assertEquals("Ajuste de horário autorizado", context.getString(MotivoEdicao.AJUSTE_AUTORIZADO.rotuloRes()))
        assertEquals("Trabalho externo/reunião fora", context.getString(MotivoEdicao.TRABALHO_EXTERNO.rotuloRes()))
        assertEquals("Compensação de horário flexível", context.getString(MotivoEdicao.HORARIO_FLEXIVEL.rotuloRes()))
        assertEquals("Falta justificada", context.getString(MotivoEdicao.FALTA_JUSTIFICADA.rotuloRes()))
        assertEquals("Atestado médico", context.getString(MotivoEdicao.ATESTADO_MEDICO.rotuloRes()))
        assertEquals("Ajuste de NSR", context.getString(MotivoEdicao.AJUSTE_NSR.rotuloRes()))
        assertEquals("Outro motivo (especificar)", context.getString(MotivoEdicao.OUTRO.rotuloRes()))
        assertEquals(11, MotivoEdicao.entries.size)
    }

    @Test
    fun `rotulos de StatusDiaPonto`() {
        // StatusDiaPonto.kt:17–22
        assertEquals("Normal", context.getString(StatusDiaPonto.NORMAL.rotuloRes()))
        assertEquals("Em andamento", context.getString(StatusDiaPonto.EM_ANDAMENTO.rotuloRes()))
        assertEquals("Informativo", context.getString(StatusDiaPonto.INFO.rotuloRes()))
        assertEquals("Com problemas", context.getString(StatusDiaPonto.COM_PROBLEMAS.rotuloRes()))
        assertEquals("Pendente de justificativa", context.getString(StatusDiaPonto.PENDENTE_JUSTIFICATIVA.rotuloRes()))
        assertEquals("Bloqueado", context.getString(StatusDiaPonto.BLOQUEADO.rotuloRes()))
        assertEquals(6, StatusDiaPonto.entries.size)
    }

    @Test
    fun `nome das pausas na tela e o que o dominio dizia`() {
        // TipoPausa.kt:21–36: a propriedade não tinha leitor; a tela já usava os recursos da linha do tempo.
        val recursos = context.resources
        assertEquals("Café", tituloDaPausa(recursos, TipoPausa.CAFE))
        assertEquals("Almoço", tituloDaPausa(recursos, TipoPausa.ALMOCO))
        assertEquals("Saída rápida", tituloDaPausa(recursos, TipoPausa.SAIDA_RAPIDA))
        assertEquals("Saída com retorno", tituloDaPausa(recursos, TipoPausa.SAIDA_COM_RETORNO))
        assertEquals("Lanche", tituloDaPausa(recursos, TipoPausa.LANCHE))
        assertEquals("Jantar", tituloDaPausa(recursos, TipoPausa.JANTAR))
        assertEquals(6, TipoPausa.entries.size)
    }

    @Test
    fun `o rotulo do proximo tipo e a frase que proximoPontoDescricao dava`() {
        // TipoPonto.kt:64: os dois literais saíram do domínio (PR 31); o rótulo do tipo dá a mesma frase.
        assertEquals("Entrada", context.getString(TipoPonto.getProximoTipo(0).rotuloRes()))
        assertEquals("Saída", context.getString(TipoPonto.getProximoTipo(1).rotuloRes()))
    }

    /** Frase fixa que `proximoPontoDescricao(indice)` devolvia antes de ser apagada (PR 31). */
    private fun proximoPontoDescricao(indice: Int): String = if (indice % 2 == 0) "Entrada" else "Saída"

    @Test
    fun `tipo de ponto e motivo de edicao resolvem como chave, igual ao rotulo da tela`() {
        // É por aqui que o relógio recebe o tipo do último ponto e que o motivo entra na observação gravada.
        TipoPonto.entries.forEach { assertEquals(context.getString(it.rotuloRes()), textos.de(it.texto())) }
        MotivoEdicao.entries.forEach { assertEquals(context.getString(it.rotuloRes()), textos.de(it.texto())) }
    }

    @Test
    fun `o tipo enviado ao relogio pelo indice e o mesmo que a descricao antiga dava`() {
        // SyncPontoStatusWithWearUseCase: antes proximoPontoDescricao(indice); agora o rótulo do tipo do índice.
        (0..9).forEach { indice ->
            assertEquals(proximoPontoDescricao(indice), textos.de(TipoPonto.getTipoPorIndice(indice).texto()))
            assertEquals(proximoPontoDescricao(indice), textos.de(TipoPonto.getProximoTipo(indice).texto()))
        }
    }
}
