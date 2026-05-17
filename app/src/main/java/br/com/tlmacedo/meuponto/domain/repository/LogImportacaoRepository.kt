package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.importacao.LogImportacao
import kotlinx.coroutines.flow.Flow

interface LogImportacaoRepository {
    suspend fun salvar(log: LogImportacao): Long
    fun observarPorEmprego(empregoId: Long): Flow<List<LogImportacao>>
    suspend fun buscarUltimos(limite: Int = 20): List<LogImportacao>
}
