package br.com.tlmacedo.meuponto.data.repository

import androidx.room.withTransaction
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.dao.LogImportacaoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.toDomain
import br.com.tlmacedo.meuponto.data.local.database.entity.toEntity
import br.com.tlmacedo.meuponto.domain.model.importacao.LogImportacao
import br.com.tlmacedo.meuponto.domain.repository.LogImportacaoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogImportacaoRepositoryImpl @Inject constructor(
    private val database: MeuPontoDatabase,
    private val logImportacaoDao: LogImportacaoDao,
) : LogImportacaoRepository {

    override suspend fun salvar(log: LogImportacao): Long = database.withTransaction {
        val logId = logImportacaoDao.inserir(log.toEntity())
        if (log.itens.isNotEmpty()) {
            logImportacaoDao.inserirItens(log.itens.map { it.toEntity(logId) })
        }
        logId
    }

    override fun observarPorEmprego(empregoId: Long): Flow<List<LogImportacao>> =
        logImportacaoDao.observarPorEmprego(empregoId).map { lista ->
            lista.map { it.toDomain() }
        }

    override suspend fun buscarUltimos(limite: Int): List<LogImportacao> =
        logImportacaoDao.buscarUltimos(limite).map { it.toDomain() }
}
