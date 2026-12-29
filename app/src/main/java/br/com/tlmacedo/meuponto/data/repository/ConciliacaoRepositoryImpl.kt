package br.com.tlmacedo.meuponto.data.repository

import androidx.room.withTransaction
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.ConciliacaoMovimentoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ExtratoOficialEventoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toDomainEstrito
import br.com.tlmacedo.meuponto.data.mapper.toDomainOrNull
import br.com.tlmacedo.meuponto.data.mapper.toDomainSeguro
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConciliacaoRepositoryImpl @Inject constructor(
    private val movimentoDao: ConciliacaoMovimentoDao,
    private val extratoDao: ExtratoOficialEventoDao,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val database: MeuPontoDatabase
) : ConciliacaoRepository {

    /**
     * Estrito para movimentos ATIVOS (enum desconhecido lança). Revertido é histórico e não decide pendente
     * nem idempotência: é convertido de forma tolerante, então um enum desconhecido numa linha já
     * revertida não bloqueia o dia.
     */
    override suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento> =
        movimentoDao.listarPorData(empregoId, data).paraDominioDoDia()

    override suspend fun listarMovimentosPorPeriodo(
        empregoId: Long, inicio: LocalDate, fim: LocalDate
    ): List<ConciliacaoMovimento> = movimentoDao.listarPorPeriodo(empregoId, inicio, fim).toDomainSeguro()

    override suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento> {
        val ids = extratoDao.inserirTodos(eventos.map { it.toEntity() })
        // O DAO devolve um id por evento, na ordem do lote; se não for assim, o pareamento falsearia os ids.
        check(ids.size == eventos.size) {
            textoTecnico("Extrato oficial: ${eventos.size} eventos, ${ids.size} ids gravados.")
        }
        return eventos.zip(ids) { evento, id -> evento.copy(id = id) }
    }

    override suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento> =
        extratoDao.listarPorData(empregoId, data).map { it.toDomain() }

    override suspend fun existeMovimentoAtivoDoAjuste(ajusteId: Long): Boolean =
        movimentoDao.contarAtivosDoAjuste(ajusteId) > 0

    /**
     * Atomicidade: leitura dos movimentos do dia, [validar] e gravação ocorrem dentro de um único
     * `withTransaction`. O SQLite admite um escritor por vez, então duas aplicações concorrentes são
     * serializadas e a segunda enxerga os movimentos da primeira ao validar. Se [validar] lançar, o
     * Room desfaz a transação inteira (nenhum ajuste, auditoria ou movimento fica gravado).
     *
     * Auditoria × transação: [AjusteSaldoRepository.inserir] grava o ajuste e o log de auditoria pelo
     * mesmo banco Room (AuditLogDao) com chamadas `suspend` feitas de dentro do bloco da transação; elas
     * herdam a transação do contexto de corrotina, então o log também é desfeito num rollback.
     */
    override suspend fun aplicarMovimentos(
        empregoId: Long,
        data: LocalDate,
        itens: List<MovimentoParaAplicar>,
        validar: suspend (List<ConciliacaoMovimento>, List<ConciliacaoMovimento>) -> Unit
    ): Int = database.withTransaction {
        val linhas = movimentoDao.listarPorData(empregoId, data)
        // Idempotência olha TODAS as chaves (inclusive de revertidos, já renomeadas); a validação só vê os ativos.
        val chaves = linhas.map { it.chaveIdempotencia }.toSet()
        val ativos = linhas.filter { it.revertidoEm == null }.toDomainEstrito()
        val novos = itens
            .filter { it.movimento.chaveIdempotencia !in chaves }
            .distinctBy { it.movimento.chaveIdempotencia }
        validar(ativos, novos.map { it.movimento })
        novos.forEach { item ->
            val ajusteId = item.ajuste?.let { ajusteSaldoRepository.inserir(it) }
            val movimento = item.movimento.copy(id = 0, ajusteSaldoId = ajusteId, revertidoEm = null)
            check(movimentoDao.inserir(movimento.toEntity()) != -1L) {
                textoTecnico("Movimento de conciliação não gravado: ${movimento.chaveIdempotencia}")
            }
        }
        novos.size
    }

    /**
     * Tudo na mesma transação: o movimento e o ajuste original são lidos aqui dentro, então uma reversão
     * concorrente (a segunda vê o carimbo da primeira e devolve [ResultadoReversao.JA_REVERTIDO]) nunca
     * grava dois inversos, e o inverso é calculado sobre o ajuste realmente gravado.
     */
    override suspend fun reverterMovimento(
        id: Long,
        revertidoEm: LocalDateTime,
        montarInverso: (AjusteSaldo) -> AjusteSaldo
    ): ResultadoReversao = database.withTransaction {
        val atual = movimentoDao.buscarPorId(id) ?: return@withTransaction ResultadoReversao.NAO_ENCONTRADO
        if (atual.revertidoEm != null) return@withTransaction ResultadoReversao.JA_REVERTIDO
        // Estrito: movimento ativo de versão futura não pode ser revertido por esta versão.
        val movimento = atual.toDomainEstrito()
        val original = movimento.ajusteSaldoId?.let { ajusteSaldoRepository.buscarPorId(it) }
        original?.let { ajusteSaldoRepository.inserir(montarInverso(it)) }
        movimentoDao.carimbarRevertidoLiberandoChave(id, revertidoEm)
        if (movimento.ajusteSaldoId != null && original == null) {
            Timber.w(
                "evento=conciliacao_reversao_sem_ajuste movimento=%d esperado=ajuste_%d_existente recebido=ausente",
                id, movimento.ajusteSaldoId
            )
        }
        if (original != null) ResultadoReversao.REVERTIDO else ResultadoReversao.REVERTIDO_SEM_AJUSTE
    }

    private fun List<ConciliacaoMovimentoEntity>.paraDominioDoDia(): List<ConciliacaoMovimento> =
        mapNotNull { if (it.revertidoEm == null) it.toDomainEstrito() else it.toDomainOrNull() }
}
