package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ChaveConciliacao
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

/** Fake em memória dos ajustes: só o que a conciliação usa. */
class FakeAjusteSaldoRepository : AjusteSaldoRepository {
    val ajustes = mutableListOf<AjusteSaldo>()
    private var proximoId = 1L

    override suspend fun inserir(ajuste: AjusteSaldo): Long {
        val id = proximoId++
        ajustes += ajuste.copy(id = id)
        return id
    }
    override suspend fun buscarPorId(id: Long) = ajustes.firstOrNull { it.id == id }
    override suspend fun atualizar(ajuste: AjusteSaldo) = TODO()
    override suspend fun excluir(ajuste: AjusteSaldo) { ajustes.removeAll { it.id == ajuste.id } }
    override suspend fun excluirPorId(id: Long) = TODO()
    override suspend fun buscarPorEmprego(empregoId: Long) = ajustes.filter { it.empregoId == empregoId }
    override suspend fun buscarPorData(empregoId: Long, data: LocalDate) = TODO()
    override suspend fun buscarPorPeriodo(empregoId: Long, dataInicio: LocalDate, dataFim: LocalDate) = TODO()
    override suspend fun somarTotalPorEmprego(empregoId: Long) = ajustes.sumOf { it.minutos }
    override suspend fun somarPorPeriodo(empregoId: Long, dataInicio: LocalDate, dataFim: LocalDate) = TODO()
    override suspend fun contarPorEmprego(empregoId: Long) = TODO()
    override fun observarPorEmprego(empregoId: Long): Flow<List<AjusteSaldo>> = TODO()
    override fun observarPorPeriodo(empregoId: Long, dataInicio: LocalDate, dataFim: LocalDate): Flow<List<AjusteSaldo>> = TODO()
    override fun observarUltimos(empregoId: Long, limite: Int): Flow<List<AjusteSaldo>> = TODO()
}

/** Fake em memória da conciliação; as operações atômicas imitam a transação do repositório real. */
class FakeConciliacaoRepository(val ajustes: FakeAjusteSaldoRepository = FakeAjusteSaldoRepository()) : ConciliacaoRepository {
    val movimentos = mutableListOf<ConciliacaoMovimento>()
    val extrato = mutableListOf<ExtratoOficialEvento>()
    private var proximoId = 1L

    /** Datas e ids que, no banco real, têm movimento com categoria/tipo desconhecido (backup de versão futura). */
    val datasComMovimentoDesconhecido = mutableSetOf<LocalDate>()
    val idsDeMovimentoDesconhecido = mutableSetOf<Long>()

    // Contadores de leitura, para medir quantas consultas cada caso de uso faz.
    var leiturasMovimentosDia = 0
    var leiturasMovimentosPeriodo = 0
    var leiturasExtratoDia = 0
    var chamadasAplicar = 0

    /** Se definido, aplicarMovimentos espera aqui (sem poder ser cancelado), simulando gravação lenta. */
    var portaoAplicar: CompletableDeferred<Unit>? = null

    /** Se definido, listarExtratoDoDia espera aqui (cancelável), simulando a carga lenta do dia. */
    var portaoLeituraExtrato: CompletableDeferred<Unit>? = null

    /**
     * Se verdadeiro, a leitura PÚBLICA listarMovimentosDoDia falha (simula erro de releitura depois de uma
     * gravação). A leitura estrita que o aplicarMovimentos faz por dentro, na transação, não é afetada.
     */
    var falharLeituraMovimentos = false

    /** Portões por data que seguram a leitura do extrato SEM poder ser cancelados (carga que não obedece ao cancelamento). */
    val portoesExtratoPorData = mutableMapOf<LocalDate, CompletableDeferred<Unit>>()

    /** Se definido, inserirExtrato espera aqui (sem poder ser cancelado). */
    var portaoInserirExtrato: CompletableDeferred<Unit>? = null

    /** Se definido, reverterMovimento espera aqui (sem poder ser cancelado). */
    var portaoReverter: CompletableDeferred<Unit>? = null

    var chamadasInserirExtrato = 0
    var chamadasReverter = 0

    override suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento> {
        leiturasMovimentosDia++
        if (falharLeituraMovimentos) throw IllegalStateException("leitura falhou")
        return leituraEstrita(empregoId, data)
    }

    // Leitura estrita (a do banco real): só recusa movimento desconhecido, sem contar como releitura da tela.
    private fun leituraEstrita(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento> {
        if (data in datasComMovimentoDesconhecido) throw MovimentoConciliacaoDesconhecidoException()
        return movimentos.filter { it.empregoId == empregoId && it.dataReferencia == data }
    }
    override suspend fun listarMovimentosPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ConciliacaoMovimento> {
        leiturasMovimentosPeriodo++
        return movimentos.filter { it.empregoId == empregoId && it.dataReferencia in inicio..fim }
    }
    override suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento> {
        chamadasInserirExtrato++
        portaoInserirExtrato?.let { p -> withContext(NonCancellable) { p.await() } }
        val comId = eventos.map { it.copy(id = proximoId++) }
        extrato += comId
        return comId
    }
    override suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento> {
        leiturasExtratoDia++
        portaoLeituraExtrato?.await()
        portoesExtratoPorData[data]?.let { p -> withContext(NonCancellable) { p.await() } }
        return extrato.filter { it.empregoId == empregoId && it.data == data }
    }
    override suspend fun existeMovimentoAtivoDoAjuste(ajusteId: Long) =
        movimentos.any { it.ajusteSaldoId == ajusteId && it.revertidoEm == null }

    override suspend fun aplicarMovimentos(
        empregoId: Long, data: LocalDate, itens: List<MovimentoParaAplicar>,
        validar: suspend (List<ConciliacaoMovimento>, List<ConciliacaoMovimento>) -> Unit
    ): Int {
        chamadasAplicar++
        portaoAplicar?.let { p -> withContext(NonCancellable) { p.await() } }
        val existentes = leituraEstrita(empregoId, data)
        val chaves = existentes.map { it.chaveIdempotencia }.toSet()
        val novos = itens.filter { it.movimento.chaveIdempotencia !in chaves }.distinctBy { it.movimento.chaveIdempotencia }
        validar(existentes.filter { it.revertidoEm == null }, novos.map { it.movimento }) // lançar aqui equivale a desfazer a transação
        novos.forEach { item ->
            val ajusteId = item.ajuste?.let { ajustes.inserir(it) }
            movimentos += item.movimento.copy(id = proximoId++, ajusteSaldoId = ajusteId, revertidoEm = null)
        }
        return novos.size
    }
    override suspend fun reverterMovimento(
        id: Long, revertidoEm: LocalDateTime, montarInverso: (AjusteSaldo) -> AjusteSaldo
    ): ResultadoReversao {
        chamadasReverter++
        portaoReverter?.let { p -> withContext(NonCancellable) { p.await() } }
        if (id in idsDeMovimentoDesconhecido) throw MovimentoConciliacaoDesconhecidoException()
        val i = movimentos.indexOfFirst { it.id == id }
        if (i < 0) return ResultadoReversao.NAO_ENCONTRADO
        val m = movimentos[i]
        if (m.revertidoEm != null) return ResultadoReversao.JA_REVERTIDO
        val original = m.ajusteSaldoId?.let { ajustes.buscarPorId(it) }
        original?.let { ajustes.inserir(montarInverso(it)) }
        movimentos[i] = m.copy(revertidoEm = revertidoEm, chaveIdempotencia = ChaveConciliacao.revertida(m.chaveIdempotencia, id))
        return if (original != null) ResultadoReversao.REVERTIDO else ResultadoReversao.REVERTIDO_SEM_AJUSTE
    }
}

/** Provider com números do dia controláveis pelo teste. */
class FakeContextoConciliacao(var banco: Int = 0) : ContextoConciliacaoProvider {
    private val dias = mutableMapOf<LocalDate, ResumoConciliacaoDia>()
    var leiturasResumo = 0

    /** Se definido, bancoAtualMinutos (chamado pela prévia) espera aqui sem poder ser cancelado. */
    var portaoBanco: CompletableDeferred<Unit>? = null

    /**
     * Gate CANCELÁVEL e de uso único: a primeira chamada de [resumoDoDia] depois de definido espera aqui (e o
     * gate é consumido), sem [NonCancellable]. Serve para suspender uma prévia de reprocessamento no meio,
     * deixar a segunda correr e provar o descarte da primeira.
     */
    var portaoResumo: CompletableDeferred<Unit>? = null

    /** Falhas injetadas por data em [resumoDoDia] (qualquer Throwable, inclusive CancellationException). */
    val falhasResumoPorData = mutableMapOf<LocalDate, Throwable>()
    fun dia(data: LocalDate, saldoDiaMinutos: Int, retidoMinutos: Int, ajustesManuaisMinutos: Int = 0) {
        dias[data] = ResumoConciliacaoDia(saldoDiaMinutos, retidoMinutos, ajustesManuaisMinutos)
    }
    override suspend fun resumoDoDia(empregoId: Long, data: LocalDate): ResumoConciliacaoDia {
        leiturasResumo++
        portaoResumo?.let { p -> portaoResumo = null; p.await() }
        falhasResumoPorData[data]?.let { throw it }
        return dias[data] ?: ResumoConciliacaoDia(0, 0)
    }
    override suspend fun bancoAtualMinutos(empregoId: Long): Int {
        portaoBanco?.let { p -> withContext(NonCancellable) { p.await() } }
        return banco
    }
}

fun extrato(data: LocalDate, credito: Int = 0, debito: Int = 0, codigo: String = "E1", empregoId: Long = 1L) =
    ExtratoOficialEvento(
        empregoId = empregoId, data = data, codigoEvento = codigo, descricao = "Evento $codigo",
        minutosCredito = credito, minutosDebito = debito, saldoOficialMin = null,
        statusOficial = "OK", criadoEm = LocalDateTime.of(2026, 12, 1, 8, 0)
    )

private val textosDeTeste by lazy { resolvedorDeTeste() }

/**
 * Frase em pt-BR que a tela mostraria para esta falha: resolvida pelas tabelas e pelos textos reais do app
 * (`res/values`), como o `ResolvedorTextos` faz em produção. Exceção sem frase própria devolve a mensagem crua.
 */
fun Throwable.fraseDaFalha(): String? = textosDeTeste.deFalha(this)

/** Frase em pt-BR da falha deste resultado, ou nulo se ele não falhou. */
fun Result<*>.fraseDaFalha(): String? = exceptionOrNull()?.fraseDaFalha()
