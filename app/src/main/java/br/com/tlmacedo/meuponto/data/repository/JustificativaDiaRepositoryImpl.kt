package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.JustificativaDiaDao
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JustificativaDiaRepositoryImpl @Inject constructor(
    private val dao: JustificativaDiaDao
) : JustificativaDiaRepository {

    override suspend fun salvar(empregoId: Long, data: LocalDate, motivo: String) {
        // Normaliza o motivo e recusa texto em branco: justificativa vazia não pode virar linha.
        val motivoNormalizado = motivo.trim()
        require(motivoNormalizado.isNotEmpty()) {
            textoTecnico("O motivo da justificativa do dia não pode ficar em branco.")
        }
        dao.salvar(
            JustificativaDiaEntity(
                empregoId = empregoId, data = data, motivo = motivoNormalizado, criadoEm = LocalDateTime.now()
            )
        )
    }

    override suspend fun desfazer(empregoId: Long, data: LocalDate) = dao.excluir(empregoId, data)

    override suspend fun buscar(empregoId: Long, data: LocalDate): JustificativaDia? =
        dao.buscar(empregoId, data)?.toDomain()

    override suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<JustificativaDia> =
        dao.listarPorPeriodo(empregoId, inicio, fim).map { it.toDomain() }

    override suspend fun listarTodas(): List<JustificativaDia> = dao.listarTodas().map { it.toDomain() }
}
