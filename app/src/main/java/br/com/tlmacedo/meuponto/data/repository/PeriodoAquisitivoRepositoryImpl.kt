package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.PeriodoAquisitivoDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PeriodoAquisitivoRepositoryImpl @Inject constructor(
    private val dao: PeriodoAquisitivoDao
) : PeriodoAquisitivoRepository {

    override suspend fun salvar(ciclo: CicloFerias): CicloFerias {
        val entity = ciclo.toEntity()
        return if (ciclo.id == null) {
            ciclo.copy(id = dao.inserir(entity))
        } else {
            dao.atualizar(entity)
            ciclo
        }
    }

    override suspend fun buscarPorInicio(empregoId: Long, inicio: LocalDate): CicloFerias? =
        dao.buscarPorInicio(empregoId, inicio)?.toDomain()

    override suspend fun listar(empregoId: Long): List<CicloFerias> =
        dao.buscarAtivosPorEmprego(empregoId).map { it.toDomain() }

    override fun observar(empregoId: Long): Flow<List<CicloFerias>> =
        dao.observarAtivosPorEmprego(empregoId).map { lista -> lista.map { it.toDomain() } }
}
