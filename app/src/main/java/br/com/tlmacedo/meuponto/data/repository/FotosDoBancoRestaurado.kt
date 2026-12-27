package br.com.tlmacedo.meuponto.data.repository

import android.database.sqlite.SQLiteDatabase
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import timber.log.Timber
import java.io.File
import java.time.LocalDate

/** Foto de comprovante referenciada pelo banco restaurado. */
internal data class FotoRestauravel(val fotoPath: String, val data: LocalDate)

/** O que a restauração de fotos precisa saber do banco recém-restaurado. */
internal data class FotosDoBancoRestaurado(val nomeEmprego: String, val fotos: List<FotoRestauravel>)

/**
 * Lê as fotos de comprovante direto do arquivo do banco restaurado, sem passar pelo Room.
 *
 * A restauração da nuvem fecha o Room antes de trocar o arquivo, e uma consulta a um Room fechado
 * nunca retorna: a restauração ficava parada depois da troca, sem reiniciar o app nem avisar. O
 * banco pode ser de uma versão antiga, ainda não migrada; se a leitura falhar, as fotos são puladas
 * (o banco já foi restaurado) e o motivo vai para o log.
 *
 * @return `null` se o emprego não existe no banco restaurado ou se não foi possível ler.
 */
internal fun lerFotosDoBancoRestaurado(dbFile: File, empregoId: Long): FotosDoBancoRestaurado? = try {
    SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { banco ->
        val nome = banco.rawQuery(
            "SELECT COALESCE(apelido, nome) FROM empregos WHERE id = ?",
            arrayOf(empregoId.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

        if (nome == null) {
            null
        } else {
            val fotos = banco.rawQuery(
                "SELECT fotoPath, data FROM fotos_comprovante WHERE empregoId = ? AND EXISTS " +
                    "(SELECT 1 FROM pontos p WHERE p.id = pontoId AND p.is_deleted = 0) " +
                    "ORDER BY data ASC, hora ASC",
                arrayOf(empregoId.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(FotoRestauravel(cursor.getString(0), LocalDate.parse(cursor.getString(1))))
                    }
                }
            }
            FotosDoBancoRestaurado(nome, fotos)
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_BACKUP_NUVEM).e(e, "evento=backup_nuvem_ler_fotos_restauradas_falha")
    null
}

/**
 * Destino de uma foto dentro da pasta de comprovantes, ou `null` se o caminho escaparia dela.
 *
 * O caminho vem do banco restaurado, que pode ter sido adulterado: um `../` gravaria o arquivo
 * baixado fora da pasta de comprovantes.
 */
internal fun destinoSeguroDaFoto(raizComprovantes: File, fotoPath: String): File? {
    val raiz = raizComprovantes.canonicalFile
    val destino = File(raiz, fotoPath).canonicalFile
    if (destino.path.startsWith(raiz.path + File.separator)) return destino
    Timber.tag(LOG_TAG_BACKUP_NUVEM).w("evento=backup_nuvem_restaurar_foto_caminho_recusado")
    return null
}
