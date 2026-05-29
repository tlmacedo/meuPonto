package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import kotlinx.coroutines.flow.Flow

interface ConfiguracaoNotificacaoEmpregoRepository {
    suspend fun obterOuCriar(
        empregoId: Long,
        fallback: ConfiguracaoNotificacoes = ConfiguracaoNotificacoes()
    ): ConfiguracaoNotificacoes

    fun observar(empregoId: Long): Flow<ConfiguracaoNotificacoes>
    suspend fun salvar(empregoId: Long, config: ConfiguracaoNotificacoes)
    suspend fun garantirParaEmpregosSemConfiguracao(fallback: ConfiguracaoNotificacoes)
}
