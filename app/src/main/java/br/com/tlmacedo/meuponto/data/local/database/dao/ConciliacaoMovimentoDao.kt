package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import java.time.LocalDate
import java.time.LocalDateTime

@Dao
interface ConciliacaoMovimentoDao {

    /** Insere o movimento; se a chave de idempotência já existe, ignora e devolve -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(movimento: ConciliacaoMovimentoEntity): Long

    @Query("SELECT * FROM conciliacao_movimento WHERE empregoId = :empregoId AND dataReferencia = :data ORDER BY id")
    suspend fun listarPorData(empregoId: Long, data: LocalDate): List<ConciliacaoMovimentoEntity>

    /** Limites inclusivos, em ordem de data. */
    @Query(
        "SELECT * FROM conciliacao_movimento WHERE empregoId = :empregoId " +
            "AND dataReferencia >= :inicio AND dataReferencia <= :fim ORDER BY dataReferencia, id"
    )
    suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ConciliacaoMovimentoEntity>

    /** Soma os minutos dos movimentos não revertidos de um emprego, dia e categoria. */
    @Query(
        "SELECT COALESCE(SUM(minutos), 0) FROM conciliacao_movimento WHERE empregoId = :empregoId " +
            "AND dataReferencia = :data AND categoria = :categoria AND revertidoEm IS NULL"
    )
    suspend fun somarNaoRevertidos(empregoId: Long, data: LocalDate, categoria: String): Int

    @Query("UPDATE conciliacao_movimento SET revertidoEm = :revertidoEm WHERE id = :id")
    suspend fun carimbarRevertido(id: Long, revertidoEm: LocalDateTime)

    /**
     * Carimba a reversão e renomeia a chave para `<chave>#rev<id>`, liberando-a para uma nova aplicação
     * da mesma decisão. A linha (histórico) é mantida.
     */
    @Query(
        "UPDATE conciliacao_movimento SET revertidoEm = :revertidoEm, " +
            "chaveIdempotencia = chaveIdempotencia || '#rev' || id WHERE id = :id"
    )
    suspend fun carimbarRevertidoLiberandoChave(id: Long, revertidoEm: LocalDateTime)

    /** Movimentos não revertidos que apontam para o ajuste (não depende de mapear os enums). */
    @Query("SELECT COUNT(*) FROM conciliacao_movimento WHERE ajusteSaldoId = :ajusteId AND revertidoEm IS NULL")
    suspend fun contarAtivosDoAjuste(ajusteId: Long): Int

    @Query("SELECT * FROM conciliacao_movimento WHERE id = :id")
    suspend fun buscarPorId(id: Long): ConciliacaoMovimentoEntity?

    @Query("SELECT * FROM conciliacao_movimento WHERE chaveIdempotencia = :chave")
    suspend fun buscarPorChave(chave: String): ConciliacaoMovimentoEntity?
}
