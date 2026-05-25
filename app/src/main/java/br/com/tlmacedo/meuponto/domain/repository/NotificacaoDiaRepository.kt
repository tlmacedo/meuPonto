package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface NotificacaoDiaRepository {
    fun observar(data: LocalDate): Flow<List<NotificacaoDia>>
    suspend fun listar(data: LocalDate): List<NotificacaoDia>
    suspend fun salvar(data: LocalDate, notificacoes: List<NotificacaoDia>)
}
