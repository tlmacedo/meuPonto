package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

interface EventoBancoHorasRepository {
    suspend fun inserir(evento: EventoBancoHoras): Long
    suspend fun atualizar(evento: EventoBancoHoras)
    suspend fun excluir(evento: EventoBancoHoras)

    suspend fun buscarPorId(id: Long): EventoBancoHoras?
    suspend fun buscarPorEmpregoId(empregoId: Long): List<EventoBancoHoras>
    fun observarPorEmpregoId(empregoId: Long): Flow<List<EventoBancoHoras>>

    suspend fun buscarEventosAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): List<EventoBancoHoras>

    suspend fun buscarUltimoEventoAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): EventoBancoHoras?

    suspend fun buscarUltimoEventoDoTipoAteDataHora(
        empregoId: Long,
        tipoEvento: TipoEventoBancoHoras,
        ateDataHora: LocalDateTime
    ): EventoBancoHoras?

    suspend fun existeEventoNoInstante(
        empregoId: Long,
        dataHoraEvento: LocalDateTime,
        tipoEvento: TipoEventoBancoHoras
    ): Boolean
}
