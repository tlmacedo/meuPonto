package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PeriodoAquisitivoRepository {
    /** Insere se `ciclo.id == null`, senão atualiza; devolve o ciclo com `id` preenchido. */
    suspend fun salvar(ciclo: CicloFerias): CicloFerias
    suspend fun buscarPorInicio(empregoId: Long, inicio: LocalDate): CicloFerias?
    suspend fun listar(empregoId: Long): List<CicloFerias>
    fun observar(empregoId: Long): Flow<List<CicloFerias>>
}
