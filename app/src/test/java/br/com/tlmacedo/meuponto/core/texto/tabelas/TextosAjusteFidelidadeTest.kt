package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.repository.AjusteSaldoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.AuditLogRepositoryImpl
import br.com.tlmacedo.meuponto.di.TextosModule
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.service.AuditService
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.TextoAjuste
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Fidelidade dos textos do ajuste de saldo (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosAjusteFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val tabelas = setOf(TabelaTextosAjuste, TabelaTiposAjusteSaldo)
    private val textos = ResolvedorTextos(context, tabelas)

    private fun rotulo(tipo: TipoAjusteSaldo): String = context.getString(tipo.rotuloRes())

    @Test
    fun `rotulos de TipoAjusteSaldo`() {
        assertEquals("Ajuste Manual", rotulo(TipoAjusteSaldo.MANUAL))
        assertEquals("Correção", rotulo(TipoAjusteSaldo.CORRECAO))
        assertEquals("Migração", rotulo(TipoAjusteSaldo.MIGRACAO))
        assertEquals("Saldo Inicial", rotulo(TipoAjusteSaldo.SALDO_INICIAL))
        assertEquals("Zerar Banco", rotulo(TipoAjusteSaldo.ZERAR_BANCO))
        assertEquals("Zerar Banco Automático", rotulo(TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO))
        assertEquals("Zerar Banco Manual", rotulo(TipoAjusteSaldo.ZERAR_BANCO_MANUAL))
        assertEquals("Compensação", rotulo(TipoAjusteSaldo.COMPENSACAO))
        assertEquals("Abono", rotulo(TipoAjusteSaldo.ABONO))
        assertEquals("Desconto", rotulo(TipoAjusteSaldo.DESCONTO))
        assertEquals("Informativo", rotulo(TipoAjusteSaldo.INFORMATIVO))
        assertEquals("Conciliação de excedente", rotulo(TipoAjusteSaldo.CONCILIACAO_EXCEDENTE))
        assertEquals("Outro", rotulo(TipoAjusteSaldo.OUTRO))
    }

    @Test
    fun `erros e avisos de TextoAjuste`() {
        assertEquals(
            "Não foi possível excluir o ajuste. Tente novamente.",
            textos.de(TextoAjuste.EXCLUSAO_FALHOU.texto())
        )
        assertEquals(
            "Não foi possível verificar se este ajuste pode ser alterado. Tente novamente.",
            textos.de(TextoAjuste.VERIFICACAO_INDISPONIVEL.texto())
        )
        assertEquals(
            "Este ajuste vem de uma conciliação de excedente. Reverta a conciliação para desfazê-lo.",
            textos.de(TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto())
        )
        assertEquals("O ajuste não pode ser zero", textos.de(TextoAjuste.VALOR_ZERO.texto()))
        assertEquals("A justificativa é obrigatória", textos.de(TextoAjuste.JUSTIFICATIVA_OBRIGATORIA.texto()))
        assertEquals(
            "A justificativa deve ter pelo menos 10 caracteres",
            textos.de(TextoAjuste.JUSTIFICATIVA_CURTA.texto(10))
        )
        assertEquals(
            "A justificativa deve ter no máximo 500 caracteres",
            textos.de(TextoAjuste.JUSTIFICATIVA_LONGA.texto(500))
        )
        assertEquals(
            "Não é possível registrar ajuste para datas futuras",
            textos.de(TextoAjuste.DATA_FUTURA.texto())
        )
        assertEquals(
            "O ajuste não pode exceder 4 horas por vez",
            textos.de(TextoAjuste.VALOR_ACIMA_DO_LIMITE.texto(4))
        )
        assertEquals("Emprego inválido", textos.de(TextoAjuste.EMPREGO_INVALIDO.texto()))
        assertEquals(
            "Erro ao definir saldo inicial: disco cheio",
            textos.de(TextoAjuste.SALDO_INICIAL_FALHOU.texto("disco cheio"))
        )
    }

    @Test
    fun `o tipo como chave resolve o mesmo rotulo da tela`() {
        TipoAjusteSaldo.entries.forEach { assertEquals(rotulo(it), textos.de(it.texto())) }
    }

    /**
     * O registro de auditoria é gravado: a frase inteira tem de ser a de antes da migração (medida na base
     * d2ba234b com este mesmo cenário), mesmo com o aparelho em outro idioma.
     */
    @Test
    @Config(sdk = [35], qualifiers = "en")
    fun `auditoria de um ajuste MANUAL continua com o rotulo e o motivo em portugues`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MeuPontoDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repositorio = AjusteSaldoRepositoryImpl(
                db.ajusteSaldoDao(),
                AuditService(AuditLogRepositoryImpl(db.auditLogDao())),
                TextosModule.ptBrFixo(context, tabelas)
            )
            val empregoId = db.empregoDao().inserir(EmpregoEntity(nome = "E"))

            repositorio.inserir(
                AjusteSaldo(
                    empregoId = empregoId,
                    data = LocalDate.of(2026, 10, 15),
                    minutos = 90,
                    justificativa = "Ajuste de teste"
                )
            )

            val registro = db.auditLogDao().listarTodos().first().single()
            assertEquals(
                "{id=0, empregoId=1, data=15/10/2026, minutos=90, minutosFormatado=+1h 30min, tipo=MANUAL, " +
                    "tipoDescricao=Ajuste Manual, justificativa=Ajuste de teste}",
                registro.dadosNovos
            )
            assertEquals("Ajuste de saldo criado: ✏️ +1h 30min em 15/10/2026", registro.motivo)
        } finally {
            db.close()
        }
    }
}
