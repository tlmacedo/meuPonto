package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import kotlinx.coroutines.flow.Flow

interface ConfiguracaoFeriasRepository {
    /** Devolve o padrão (sem corte, avisos desligados) quando não há linha gravada. */
    suspend fun obter(empregoId: Long): ConfiguracaoFerias
    /** Configurações gravadas de todos os empregos (exportação de dados); não inclui padrões. */
    suspend fun listarTodas(): List<ConfiguracaoFerias>
    fun observar(empregoId: Long): Flow<ConfiguracaoFerias>
    suspend fun salvar(config: ConfiguracaoFerias)
}
