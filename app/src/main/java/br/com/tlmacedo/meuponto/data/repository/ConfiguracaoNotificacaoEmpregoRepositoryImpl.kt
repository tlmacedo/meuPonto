package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoNotificacaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.toDomain
import br.com.tlmacedo.meuponto.data.local.database.entity.toNotificacaoEmpregoEntity
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfiguracaoNotificacaoEmpregoRepositoryImpl @Inject constructor(
    private val dao: ConfiguracaoNotificacaoEmpregoDao
) : ConfiguracaoNotificacaoEmpregoRepository {

    override suspend fun obterOuCriar(
        empregoId: Long,
        fallback: ConfiguracaoNotificacoes
    ): ConfiguracaoNotificacoes {
        val existente = dao.buscarPorEmpregoId(empregoId)
        if (existente != null) return existente.toDomain()

        if (dao.existeEmprego(empregoId)) {
            dao.inserir(fallback.toNotificacaoEmpregoEntity(empregoId = empregoId))
        }
        return fallback
    }

    override fun observar(empregoId: Long): Flow<ConfiguracaoNotificacoes> =
        dao.observarPorEmpregoId(empregoId).map { entity ->
            entity?.toDomain() ?: ConfiguracaoNotificacoes()
        }

    override suspend fun salvar(empregoId: Long, config: ConfiguracaoNotificacoes) {
        if (!dao.existeEmprego(empregoId)) return

        val existente = dao.buscarPorEmpregoId(empregoId)
        dao.inserir(
            config.toNotificacaoEmpregoEntity(
                empregoId = empregoId,
                id = existente?.id ?: 0
            )
        )
    }

    override suspend fun garantirParaEmpregosSemConfiguracao(fallback: ConfiguracaoNotificacoes) {
        dao.listarEmpregosSemConfiguracao().forEach { empregoId ->
            dao.inserir(fallback.toNotificacaoEmpregoEntity(empregoId = empregoId))
        }
    }
}
