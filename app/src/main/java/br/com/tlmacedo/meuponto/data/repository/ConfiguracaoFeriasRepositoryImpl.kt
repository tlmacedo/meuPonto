package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoFeriasDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfiguracaoFeriasRepositoryImpl @Inject constructor(
    private val dao: ConfiguracaoFeriasDao
) : ConfiguracaoFeriasRepository {
    override suspend fun obter(empregoId: Long): ConfiguracaoFerias =
        dao.buscar(empregoId)?.toDomain() ?: ConfiguracaoFerias(empregoId)

    override suspend fun listarTodas(): List<ConfiguracaoFerias> =
        dao.buscarTodas().map { it.toDomain() }

    override fun observar(empregoId: Long): Flow<ConfiguracaoFerias> =
        dao.observar(empregoId).map { it?.toDomain() ?: ConfiguracaoFerias(empregoId) }

    override suspend fun salvar(config: ConfiguracaoFerias) = dao.salvar(config.toEntity())
}
