package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auditoria.TextoAuditoria
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos de auditoria (C-88): cada frase resolvida é igual, caractere a caractere, ao literal
 * que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`). Uma asserção por
 * literal listado (8); o comentário de cada uma diz o arquivo e a linha de origem.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAuditoriaFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(
        context, setOf(TabelaTextosAuditoria, TabelaAcoesAuditoria, TabelaTextosFerias)
    )

    @Test
    fun `rotulos de AcaoAuditoria, pela tela e pela chave`() {
        // AcaoAuditoria.kt:12–17, na ordem das constantes
        val esperados = listOf(
            AcaoAuditoria.INSERT to "Criação",
            AcaoAuditoria.UPDATE to "Atualização",
            AcaoAuditoria.DELETE to "Exclusão",
            AcaoAuditoria.SOFT_DELETE to "Movido para lixeira",
            AcaoAuditoria.RESTORE to "Restaurado",
            AcaoAuditoria.PERMANENT_DELETE to "Exclusão permanente",
        )
        assertEquals(AcaoAuditoria.entries, esperados.map { it.first })
        esperados.forEach { (acao, rotulo) ->
            assertEquals(rotulo, context.getString(acao.rotuloRes()))
            assertEquals(rotulo, textos.de(acao.texto()))
        }
    }

    @Test
    fun `descricao padrao do registro sem motivo`() {
        // AuditLog.kt:40 — "${acao.descricao} de $entidade #$entidadeId"
        val log = AuditLog(entidade = "Ponto", entidadeId = 1201, acao = AcaoAuditoria.SOFT_DELETE)
        assertEquals("Movido para lixeira de Ponto #1201", textos.de(log.descricaoPadrao))
    }

    @Test
    fun `descricao padrao de cada acao, com id grande sem separador de milhar`() {
        // AuditLog.kt:40, para todas as constantes: o id entrava por toString(), sem agrupamento.
        val antigos = mapOf(
            AcaoAuditoria.INSERT to "Criação de Emprego #1234567",
            AcaoAuditoria.UPDATE to "Atualização de Emprego #1234567",
            AcaoAuditoria.DELETE to "Exclusão de Emprego #1234567",
            AcaoAuditoria.SOFT_DELETE to "Movido para lixeira de Emprego #1234567",
            AcaoAuditoria.RESTORE to "Restaurado de Emprego #1234567",
            AcaoAuditoria.PERMANENT_DELETE to "Exclusão permanente de Emprego #1234567",
        )
        AcaoAuditoria.entries.forEach { acao ->
            val log = AuditLog(entidade = "Emprego", entidadeId = 1234567, acao = acao)
            assertEquals(antigos.getValue(acao), textos.de(log.descricaoPadrao))
        }
    }

    @Test
    fun `ciclo de ferias sem linha ao atualizar, sozinho e como causa na tela`() {
        // PeriodoAquisitivoRepositoryImpl.kt:31 — "Ciclo de férias com id $id não existe; não é possível atualizar."
        val falha = FalhaDominio(TextoAuditoria.CICLO_FERIAS_INEXISTENTE_AO_ATUALIZAR.texto(99L))
        assertEquals("Ciclo de férias com id 99 não existe; não é possível atualizar.", textos.deFalha(falha))
        // Como chega à tela: causa de "Não foi possível salvar o ciclo: …" (AjustarCicloFeriasUseCases).
        assertEquals(
            "Não foi possível salvar o ciclo: Ciclo de férias com id 99 não existe; não é possível atualizar.",
            textos.de(TextoFerias.FALHA_SALVAR_CICLO.texto(falha.comoArgumento()))
        )
    }
}
