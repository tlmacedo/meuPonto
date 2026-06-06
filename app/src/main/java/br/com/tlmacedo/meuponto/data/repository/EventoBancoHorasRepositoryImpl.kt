package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.EventoBancoHorasDao
import br.com.tlmacedo.meuponto.data.local.database.entity.toDomain
import br.com.tlmacedo.meuponto.data.local.database.entity.toEntity
import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventoBancoHorasRepositoryImpl @Inject constructor(
    private val dao: EventoBancoHorasDao
) : EventoBancoHorasRepository {

    override suspend fun inserir(evento: EventoBancoHoras): Long =
        dao.insert(evento.toEntity())

    override suspend fun atualizar(evento: EventoBancoHoras) =
        dao.update(evento.toEntity())

    override suspend fun excluir(evento: EventoBancoHoras) =
        dao.delete(evento.toEntity())

    override suspend fun buscarPorId(id: Long): EventoBancoHoras? =
        dao.getById(id)?.toDomain()

    override suspend fun buscarPorEmpregoId(empregoId: Long): List<EventoBancoHoras> =
        dao.getByEmpregoId(empregoId).map { it.toDomain() }

    override fun observarPorEmpregoId(empregoId: Long): Flow<List<EventoBancoHoras>> =
        dao.observeByEmpregoId(empregoId).map { lista -> lista.map { it.toDomain() } }

    override suspend fun buscarEventosAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): List<EventoBancoHoras> =
        dao.getEventosAteDataHora(empregoId, ateDataHora).map { it.toDomain() }

    override suspend fun buscarUltimoEventoAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): EventoBancoHoras? =
        dao.getUltimoEventoAteDataHora(empregoId, ateDataHora)?.toDomain()

    override suspend fun buscarUltimoEventoDoTipoAteDataHora(
        empregoId: Long,
        tipoEvento: TipoEventoBancoHoras,
        ateDataHora: LocalDateTime
    ): EventoBancoHoras? =
        dao.getUltimoEventoDoTipoAteDataHora(
            empregoId = empregoId,
            tipoEvento = tipoEvento.name,
            ateDataHora = ateDataHora
        )?.toDomain()

    override suspend fun existeEventoNoInstante(
        empregoId: Long,
        dataHoraEvento: LocalDateTime,
        tipoEvento: TipoEventoBancoHoras
    ): Boolean =
        dao.existsEventoNoInstante(
            empregoId = empregoId,
            dataHoraEvento = dataHoraEvento,
            tipoEvento = tipoEvento.name
        )
}
