package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import java.time.LocalDate

interface JustificativaDiaRepository {
    /** Justifica o dia; se já havia justificativa, troca o motivo. */
    suspend fun salvar(empregoId: Long, data: LocalDate, motivo: String)
    suspend fun desfazer(empregoId: Long, data: LocalDate)
    suspend fun buscar(empregoId: Long, data: LocalDate): JustificativaDia?
    /** Limites inclusivos. */
    suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<JustificativaDia>
    suspend fun listarTodas(): List<JustificativaDia>
}
