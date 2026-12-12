package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConciliacaoMovimentoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ExtratoOficialEventoDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConciliacaoRepositoryImpl @Inject constructor(
    private val movimentoDao: ConciliacaoMovimentoDao,
    private val extratoDao: ExtratoOficialEventoDao
) : ConciliacaoRepository {

    override suspend fun inserirMovimentoIdempotente(movimento: ConciliacaoMovimento): Boolean =
        movimentoDao.inserir(movimento.toEntity()) != -1L

    override suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento> =
        movimentoDao.listarPorData(empregoId, data).map { it.toDomain() }

    override suspend fun listarMovimentosPorPeriodo(
        empregoId: Long, inicio: LocalDate, fim: LocalDate
    ): List<ConciliacaoMovimento> = movimentoDao.listarPorPeriodo(empregoId, inicio, fim).map { it.toDomain() }

    override suspend fun somarNaoRevertidos(empregoId: Long, data: LocalDate, categoria: CategoriaHora): Int =
        movimentoDao.somarNaoRevertidos(empregoId, data, categoria.name)

    override suspend fun carimbarRevertido(id: Long, revertidoEm: LocalDateTime) =
        movimentoDao.carimbarRevertido(id, revertidoEm)

    override suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento> {
        val ids = extratoDao.inserirTodos(eventos.map { it.toEntity() })
        return eventos.zip(ids) { evento, id -> evento.copy(id = id) }
    }

    override suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento> =
        extratoDao.listarPorData(empregoId, data).map { it.toDomain() }
}
