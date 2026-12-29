package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTiposAjusteSaldo
import br.com.tlmacedo.meuponto.di.TextosModule
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ChaveConciliacao
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.fraseDaFalha
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.service.AuditService
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Prova a atomicidade com Room real em memória: [ConciliacaoRepositoryImpl] e [AjusteSaldoRepositoryImpl]
 * REAIS (com auditoria no mesmo banco), sem fakes. Cobre rollback do lote (ajuste, auditoria e movimento),
 * pendente revalidado, reverter/reaplicar com o índice único real e o pareamento do extrato.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ConciliacaoRepositoryImplTransacaoTest {

    private lateinit var db: MeuPontoDatabase
    private lateinit var ajustes: AjusteSaldoRepositoryImpl
    private lateinit var repo: ConciliacaoRepositoryImpl
    private val ctx = FakeContextoConciliacao(banco = 0)
    private lateinit var conciliar: ConciliarExcedenteUseCase
    private lateinit var reverter: ReverterConciliacaoUseCase
    private val t0 = LocalDateTime.of(2026, 10, 18, 9, 0, 0)
    private val dia = LocalDate.of(2026, 10, 5)
    private var emp = 0L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        ajustes = AjusteSaldoRepositoryImpl(
            db.ajusteSaldoDao(), AuditService(AuditLogRepositoryImpl(db.auditLogDao())),
            TextosModule.ptBrFixo(contexto, setOf(TabelaTiposAjusteSaldo))
        )
        repo = ConciliacaoRepositoryImpl(db.conciliacaoMovimentoDao(), db.extratoOficialEventoDao(), ajustes, db)
        conciliar = ConciliarExcedenteUseCase(repo, ctx)
        reverter = ReverterConciliacaoUseCase(repo)
        emp = runBlocking { db.empregoDao().inserir(EmpregoEntity(nome = "E")) }
    }

    @After
    fun tearDown() = db.close()

    private fun decisao(tipo: TipoMovimentoConciliacao, min: Int, competencia: String? = null) =
        DecisaoConciliacao(
            if (tipo == TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA) CategoriaHora.TOLERANCIA else CategoriaHora.DIURNA,
            tipo, min, "j", competencia
        )

    private fun movimento(chave: String, data: LocalDate = dia, minutos: Int = 30) = ConciliacaoMovimento(
        empregoId = emp, dataReferencia = data, categoria = CategoriaHora.DIURNA,
        tipo = TipoMovimentoConciliacao.RESTITUIDO, minutos = minutos, chaveIdempotencia = chave,
        extratoEventoId = null, competencia = null, justificativa = "j", ajusteSaldoId = null,
        criadoEm = t0, revertidoEm = null
    )

    private fun ajusteDe(minutos: Int) = AjusteSaldo(
        empregoId = emp, data = dia, minutos = minutos,
        tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE, justificativa = "j"
    )

    private suspend fun totalAuditoria() = db.auditLogDao().contarTodos()

    private suspend fun aplicarUma(tipo: TipoMovimentoConciliacao, min: Int, competencia: String? = null) {
        val previa = conciliar.previa(emp, dia, listOf(decisao(tipo, min, competencia))).getOrThrow()
        conciliar.aplicar(previa).getOrThrow()
    }

    // ---- (1) validar que lança e (2) falha no meio do lote: nada fica gravado ----

    @Test
    fun validar_que_lanca_nao_deixa_ajuste_auditoria_nem_movimento() = runBlocking<Unit> {
        val itens = listOf(MovimentoParaAplicar(movimento("k1"), ajusteDe(30)))

        val erro = runCatching {
            repo.aplicarMovimentos(emp, dia, itens) { _, _ -> throw IllegalArgumentException("recusado") }
        }.exceptionOrNull()

        assertThat(erro).isInstanceOf(IllegalArgumentException::class.java)
        assertThat(erro!!.message).isEqualTo("recusado")
        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(0)
        assertThat(totalAuditoria()).isEqualTo(0)
        assertThat(db.conciliacaoMovimentoDao().listarPorData(emp, dia)).isEmpty()
    }

    @Test
    fun falha_no_segundo_item_desfaz_ajuste_auditoria_e_movimento_do_primeiro() = runBlocking<Unit> {
        // A chave do 2º item já existe em OUTRO dia (a chave é única no banco inteiro): o insert é ignorado
        // (-1) e o check lança dentro da transação, depois de o 1º item já ter gravado ajuste e auditoria.
        val outroDia = dia.plusDays(1)
        db.conciliacaoMovimentoDao().inserir(
            ConciliacaoMovimentoEntity(
                empregoId = emp, dataReferencia = outroDia, categoria = "DIURNA", tipo = "PAGO", minutos = 5,
                chaveIdempotencia = "k2", extratoEventoId = null, competencia = null, justificativa = "x",
                ajusteSaldoId = null, criadoEm = t0, revertidoEm = null
            )
        )
        val itens = listOf(
            MovimentoParaAplicar(movimento("k1"), ajusteDe(30)),
            MovimentoParaAplicar(movimento("k2"), ajusteDe(30))
        )

        val erro = runCatching { repo.aplicarMovimentos(emp, dia, itens) { _, _ -> } }.exceptionOrNull()

        assertThat(erro).isInstanceOf(IllegalStateException::class.java)
        assertThat(erro!!.message).isEqualTo("Movimento de conciliação não gravado: k2")
        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(0)
        assertThat(totalAuditoria()).isEqualTo(0)
        assertThat(db.conciliacaoMovimentoDao().listarPorData(emp, dia)).isEmpty()
        // O movimento pré-existente do outro dia segue intacto.
        assertThat(db.conciliacaoMovimentoDao().listarPorData(emp, outroDia)).hasSize(1)
    }

    @Test
    fun aplicacao_com_sucesso_grava_ajuste_auditoria_e_movimento_juntos() = runBlocking<Unit> {
        val itens = listOf(MovimentoParaAplicar(movimento("k1"), ajusteDe(30)))

        assertThat(repo.aplicarMovimentos(emp, dia, itens) { _, _ -> }).isEqualTo(1)

        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(1)
        assertThat(totalAuditoria()).isEqualTo(1)
        val gravado = repo.listarMovimentosDoDia(emp, dia).single()
        assertThat(gravado.ajusteSaldoId).isEqualTo(ajustes.buscarPorEmprego(emp).single().id)
    }

    @Test
    fun itens_repetidos_no_lote_sao_gravados_uma_vez() = runBlocking<Unit> {
        val item = MovimentoParaAplicar(movimento("k1"), ajusteDe(30))

        assertThat(repo.aplicarMovimentos(emp, dia, listOf(item, item)) { _, _ -> }).isEqualTo(1)

        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(1)
    }

    @Test
    fun validar_recebe_so_os_movimentos_ativos() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        aplicarUma(TipoMovimentoConciliacao.PAGO, 10, "c1")
        val id = repo.listarMovimentosDoDia(emp, dia).single().id
        reverter(id, "erro").getOrThrow()
        var recebidos: List<ConciliacaoMovimento>? = null

        repo.aplicarMovimentos(emp, dia, emptyList()) { existentes, _ -> recebidos = existentes }

        assertThat(recebidos).isEmpty()
        assertThat(repo.listarMovimentosDoDia(emp, dia)).hasSize(1) // o histórico revertido continua listado
    }

    // ---- (3) pendente revalidado: a soma não passa do retido ----

    @Test
    fun duas_aplicacoes_em_sequencia_cuja_soma_passa_do_pendente_gravam_so_a_primeira() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        val previa1 = conciliar.previa(emp, dia, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, "a"))).getOrThrow()
        val previa2 = conciliar.previa(emp, dia, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, "b"))).getOrThrow()

        conciliar.aplicar(previa1).getOrThrow()
        val segunda = conciliar.aplicar(previa2)

        assertThat(segunda.fraseDaFalha())
            .isEqualTo("A decisão (60 min) é maior que o excedente pendente do dia (40 min).")
        assertThat(repo.listarMovimentosDoDia(emp, dia)).hasSize(1)
        assertThat(ajustes.buscarPorEmprego(emp).single().minutos).isEqualTo(60)
        assertThat(totalAuditoria()).isEqualTo(1)
    }

    @Test
    fun duas_aplicacoes_concorrentes_cuja_soma_passa_do_pendente_gravam_so_uma() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        val previa1 = conciliar.previa(emp, dia, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, "a"))).getOrThrow()
        val previa2 = conciliar.previa(emp, dia, listOf(decisao(TipoMovimentoConciliacao.RESTITUIDO, 60, "b"))).getOrThrow()

        val resultados = listOf(previa1, previa2).map { async(Dispatchers.Default) { conciliar.aplicar(it) } }.awaitAll()

        // Seja qual for a ordem, exatamente uma entra e a outra é recusada pela revalidação transacional.
        assertThat(resultados.count { it.isSuccess }).isEqualTo(1)
        assertThat(repo.listarMovimentosDoDia(emp, dia)).hasSize(1)
        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(1)
    }

    // ---- (4) reverter e reaplicar com o índice único real ----

    @Test
    fun reverter_e_reaplicar_a_mesma_decisao_nao_viola_o_indice_unico_e_mantem_o_historico() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 50, "c")
        val chave = ChaveConciliacao.montar(emp, dia, CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, "c", 50)
        val id1 = repo.listarMovimentosDoDia(emp, dia).single().id

        reverter(id1, "erro 1").getOrThrow()
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 50, "c") // mesma decisão, chave liberada
        val id2 = repo.listarMovimentosDoDia(emp, dia).first { it.revertidoEm == null }.id
        reverter(id2, "erro 2").getOrThrow() // e reverte de novo: #rev<id2> não colide com #rev<id1>

        val todos = repo.listarMovimentosDoDia(emp, dia)
        assertThat(todos.map { it.chaveIdempotencia })
            .containsExactly(ChaveConciliacao.revertida(chave, id1), ChaveConciliacao.revertida(chave, id2))
        assertThat(todos.all { it.revertidoEm != null }).isTrue()
        // +50, -50, +50, -50: o saldo líquido é zero e os 4 ajustes ficam no histórico.
        assertThat(ajustes.buscarPorEmprego(emp).map { it.minutos }).containsExactly(50, -50, 50, -50)
        assertThat(ajustes.somarTotalPorEmprego(emp)).isEqualTo(0)
    }

    @Test
    fun a_chave_do_sql_e_a_do_kotlin_coincidem() = runBlocking<Unit> {
        val id = db.conciliacaoMovimentoDao().inserir(
            ConciliacaoMovimentoEntity(
                empregoId = emp, dataReferencia = dia, categoria = "DIURNA", tipo = "PAGO", minutos = 5,
                chaveIdempotencia = "kx", extratoEventoId = null, competencia = null, justificativa = "x",
                ajusteSaldoId = null, criadoEm = t0, revertidoEm = null
            )
        )

        db.conciliacaoMovimentoDao().carimbarRevertidoLiberandoChave(id, t0)

        assertThat(db.conciliacaoMovimentoDao().buscarPorId(id)!!.chaveIdempotencia)
            .isEqualTo(ChaveConciliacao.revertida("kx", id))
    }

    @Test
    fun reverter_duas_vezes_devolve_ja_revertido_e_nao_grava_segundo_inverso() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 50)
        val id = repo.listarMovimentosDoDia(emp, dia).single().id

        val primeira = repo.reverterMovimento(id, t0) { it.copy(id = 0, minutos = -it.minutos) }
        val segunda = repo.reverterMovimento(id, t0.plusHours(1)) { it.copy(id = 0, minutos = -it.minutos) }
        val inexistente = repo.reverterMovimento(9999, t0) { it }

        assertThat(primeira).isEqualTo(ResultadoReversao.REVERTIDO)
        assertThat(segunda).isEqualTo(ResultadoReversao.JA_REVERTIDO)
        assertThat(inexistente).isEqualTo(ResultadoReversao.NAO_ENCONTRADO)
        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(2) // original + um único inverso
    }

    @Test
    fun reverter_movimento_cujo_ajuste_original_sumiu_carimba_sem_inverso() = runBlocking<Unit> {
        ctx.dia(dia, 0, 100)
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 50)
        val m = repo.listarMovimentosDoDia(emp, dia).single()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=OFF")
        db.openHelper.writableDatabase.execSQL("DELETE FROM ajustes_saldo WHERE id = ${m.ajusteSaldoId}")

        val r = repo.reverterMovimento(m.id, t0) { it }

        assertThat(r).isEqualTo(ResultadoReversao.REVERTIDO_SEM_AJUSTE)
        assertThat(repo.listarMovimentosDoDia(emp, dia).single().revertidoEm).isEqualTo(t0)
        assertThat(ajustes.contarPorEmprego(emp)).isEqualTo(0)
    }

    // ---- (5) existeMovimentoAtivoDoAjuste (contarAtivosDoAjuste) ----

    @Test
    fun existeMovimentoAtivoDoAjuste_considera_revertidos_e_ajustes_de_outro_movimento() = runBlocking<Unit> {
        ctx.dia(dia, 0, 200)
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 50, "a")
        aplicarUma(TipoMovimentoConciliacao.RESTITUIDO, 30, "b")
        val (m1, m2) = repo.listarMovimentosDoDia(emp, dia)

        assertThat(repo.existeMovimentoAtivoDoAjuste(m1.ajusteSaldoId!!)).isTrue()
        reverter(m1.id, "erro").getOrThrow()

        assertThat(repo.existeMovimentoAtivoDoAjuste(m1.ajusteSaldoId!!)).isFalse() // revertido: já não bloqueia
        assertThat(repo.existeMovimentoAtivoDoAjuste(m2.ajusteSaldoId!!)).isTrue() // outro movimento segue ativo
        assertThat(repo.existeMovimentoAtivoDoAjuste(123456)).isFalse() // ajuste sem movimento
    }

    // ---- (6) extrato: ordem dos ids ----

    @Test
    fun inserirExtrato_devolve_ids_na_mesma_ordem_dos_eventos() = runBlocking<Unit> {
        val eventos = listOf("C", "A", "B").map { codigo ->
            ExtratoOficialEvento(
                empregoId = emp, data = dia, codigoEvento = codigo, descricao = "Evento $codigo",
                minutosCredito = 10, minutosDebito = 0, saldoOficialMin = null, statusOficial = "OK", criadoEm = t0
            )
        }

        val gravados = repo.inserirExtrato(eventos)
        val noBanco = repo.listarExtratoDoDia(emp, dia).associateBy { it.id }

        assertThat(gravados.map { it.codigoEvento }).containsExactly("C", "A", "B").inOrder()
        gravados.forEach { assertThat(noBanco[it.id]!!.codigoEvento).isEqualTo(it.codigoEvento) }
        assertThat(gravados.map { it.id }).isInOrder()
    }

    // ---- enum desconhecido: ativo bloqueia, revertido não ----

    @Test
    fun enum_desconhecido_em_movimento_revertido_nao_bloqueia_o_dia_mas_em_ativo_sim() = runBlocking<Unit> {
        val dao = db.conciliacaoMovimentoDao()
        fun linha(chave: String, tipo: String, revertidoEm: LocalDateTime?) = ConciliacaoMovimentoEntity(
            empregoId = emp, dataReferencia = dia, categoria = "DIURNA", tipo = tipo, minutos = 5,
            chaveIdempotencia = chave, extratoEventoId = null, competencia = null, justificativa = "x",
            ajusteSaldoId = null, criadoEm = t0, revertidoEm = revertidoEm
        )
        dao.inserir(linha("r", "TIPO_FUTURO", t0))
        dao.inserir(linha("v", "PAGO", null))

        assertThat(repo.listarMovimentosDoDia(emp, dia).map { it.chaveIdempotencia }).containsExactly("v")

        dao.inserir(linha("a", "TIPO_FUTURO", null))
        assertThrows(MovimentoConciliacaoDesconhecidoException::class.java) {
            runBlocking { repo.listarMovimentosDoDia(emp, dia) }
        }
    }
}
