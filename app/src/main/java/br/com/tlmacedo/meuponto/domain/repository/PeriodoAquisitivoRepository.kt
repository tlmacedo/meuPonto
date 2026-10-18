package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PeriodoAquisitivoRepository {
    /** Insere se `ciclo.id == null`, senão atualiza; devolve o ciclo com `id` preenchido. */
    suspend fun salvar(ciclo: CicloFerias): CicloFerias
    suspend fun buscarPorInicio(empregoId: Long, inicio: LocalDate): CicloFerias?
    /** Ciclos ativos de todos os empregos (exportação de dados); `numero` vem 0. */
    suspend fun listarTodos(): List<CicloFerias>
    /** Ciclos ativos persistidos; `numero` vem 0 (a numeração é recalculada por `GerarCiclosFerias`). */
    suspend fun listar(empregoId: Long): List<CicloFerias>
    /** Observa os ciclos ativos; `numero` vem 0 (a numeração é recalculada por `GerarCiclosFerias`). */
    fun observar(empregoId: Long): Flow<List<CicloFerias>>
}
