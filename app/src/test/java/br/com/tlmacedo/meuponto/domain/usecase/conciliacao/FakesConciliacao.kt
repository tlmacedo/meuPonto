package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import kotlinx.coroutines.flow.Flow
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

    override suspend fun inserirMovimentoIdempotente(movimento: ConciliacaoMovimento): Boolean {
        if (movimentos.any { it.chaveIdempotencia == movimento.chaveIdempotencia }) return false
        movimentos += movimento.copy(id = proximoId++)
        return true
    }
    override suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento> {
        if (data in datasComMovimentoDesconhecido) throw MovimentoConciliacaoDesconhecidoException()
        return movimentos.filter { it.empregoId == empregoId && it.dataReferencia == data }
    }
    override suspend fun listarMovimentosPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate) =
        movimentos.filter { it.empregoId == empregoId && it.dataReferencia in inicio..fim }
    override suspend fun somarNaoRevertidos(empregoId: Long, data: LocalDate, categoria: CategoriaHora) =
        movimentos.filter { it.empregoId == empregoId && it.dataReferencia == data && it.categoria == categoria && it.revertidoEm == null }
            .sumOf { it.minutos }
    override suspend fun carimbarRevertido(id: Long, revertidoEm: LocalDateTime) {
        val i = movimentos.indexOfFirst { it.id == id }
        movimentos[i] = movimentos[i].copy(revertidoEm = revertidoEm)
    }
    override suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento> {
        val comId = eventos.map { it.copy(id = proximoId++) }
        extrato += comId
        return comId
    }
    override suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate) =
        extrato.filter { it.empregoId == empregoId && it.data == data }
    override suspend fun buscarMovimentoPorId(id: Long): ConciliacaoMovimento? {
        if (id in idsDeMovimentoDesconhecido) throw MovimentoConciliacaoDesconhecidoException()
        return movimentos.firstOrNull { it.id == id }
    }
    override suspend fun existeMovimentoAtivoDoAjuste(ajusteId: Long) =
        movimentos.any { it.ajusteSaldoId == ajusteId && it.revertidoEm == null }

    override suspend fun aplicarMovimento(movimento: ConciliacaoMovimento, ajuste: AjusteSaldo?): Boolean {
        if (movimentos.any { it.chaveIdempotencia == movimento.chaveIdempotencia }) return false
        val ajusteId = ajuste?.let { ajustes.inserir(it) }
        return inserirMovimentoIdempotente(movimento.copy(ajusteSaldoId = ajusteId))
    }
    override suspend fun aplicarMovimentos(
        empregoId: Long, data: LocalDate, itens: List<MovimentoParaAplicar>,
        validar: suspend (List<ConciliacaoMovimento>, List<ConciliacaoMovimento>) -> Unit
    ): Int {
        val existentes = listarMovimentosDoDia(empregoId, data)
        val chaves = existentes.map { it.chaveIdempotencia }.toSet()
        val novos = itens.filter { it.movimento.chaveIdempotencia !in chaves }
        validar(existentes, novos.map { it.movimento }) // lançar aqui equivale a desfazer a transação
        novos.forEach { aplicarMovimento(it.movimento.copy(id = 0, revertidoEm = null), it.ajuste) }
        return novos.size
    }
    override suspend fun reverterMovimento(id: Long, revertidoEm: LocalDateTime, ajusteInverso: AjusteSaldo?): Boolean {
        val m = buscarMovimentoPorId(id) ?: return false
        if (m.revertidoEm != null) return false
        ajusteInverso?.let { ajustes.inserir(it) }
        val i = movimentos.indexOfFirst { it.id == id }
        movimentos[i] = m.copy(revertidoEm = revertidoEm, chaveIdempotencia = "${m.chaveIdempotencia}#rev$id")
        return true
    }
}

/** Provider com números do dia controláveis pelo teste. */
class FakeContextoConciliacao(var banco: Int = 0) : ContextoConciliacaoProvider {
    private val dias = mutableMapOf<LocalDate, ResumoConciliacaoDia>()
    fun dia(data: LocalDate, saldoDiaMinutos: Int, retidoMinutos: Int) {
        dias[data] = ResumoConciliacaoDia(saldoDiaMinutos, retidoMinutos)
    }
    override suspend fun resumoDoDia(empregoId: Long, data: LocalDate) = dias[data] ?: ResumoConciliacaoDia(0, 0)
    override suspend fun bancoAtualMinutos(empregoId: Long) = banco
}

fun extrato(data: LocalDate, credito: Int = 0, debito: Int = 0, codigo: String = "E1", empregoId: Long = 1L) =
    ExtratoOficialEvento(
        empregoId = empregoId, data = data, codigoEvento = codigo, descricao = "Evento $codigo",
        minutosCredito = credito, minutosDebito = debito, saldoOficialMin = null,
        statusOficial = "OK", criadoEm = LocalDateTime.of(2026, 12, 1, 8, 0)
    )
