package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File
import java.io.InputStream

internal sealed interface ResultadoDaConferencia {
    data object Passou : ResultadoDaConferencia

    /** [erro] é a exceção que impediu a conferência, se houve uma: o preparo separa falta de espaço de banco ruim. */
    data class NaoPassou(val detalhe: String, val erro: Exception? = null) : ResultadoDaConferencia
}

internal val CABECALHO_SQLITE = textoTecnico("SQLite format 3\u0000").toByteArray(Charsets.US_ASCII)
private const val LIMITE_DO_DETALHE = 200

/**
 * Abre, migra se preciso e confere o banco novo, antes de o portão abrir (spec §7.4). É o único ponto da aplicação que
 * usa SQLite, e nunca apaga nem cria o arquivo do banco.
 *
 * Só [Exception] vira [ResultadoDaConferencia.NaoPassou]. Falta de memória sobe, com o banco já fechado, e quem aplica a
 * transforma em Parada.
 *
 * Tudo passa pelo `openHelper`, e não por DAO: isto roda na thread principal, em `attachBaseContext`, com
 * `getApplicationContext()` nulo.
 *
 * @param versaoDoBanco a versão do banco deste app
 * @param nome o banco oficial, ou um caminho absoluto
 */
internal fun conferirBancoNovo(
    context: Context,
    versaoDoBanco: Int,
    nome: String = MeuPontoDatabase.DATABASE_NAME,
    migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS
): ResultadoDaConferencia = try {
    // Antes de abrir: abrir um arquivo ausente ou de 0 byte criaria um banco.
    if (!temCabecalhoDeBanco(context.getDatabasePath(nome))) {
        ResultadoDaConferencia.NaoPassou(textoTecnico("sem arquivo de banco no lugar"))
    } else {
        val banco = abrirBancoConservador(context, nome, migracoes)
        try {
            conferirAberto(banco.openHelper.writableDatabase, versaoDoBanco)
        } finally {
            banco.close()
        }
    }
} catch (e: Exception) {
    ResultadoDaConferencia.NaoPassou(descrever(e), e)
}

private fun conferirAberto(db: SupportSQLiteDatabase, versaoDoBanco: Int): ResultadoDaConferencia {
    val rapida = db.query("PRAGMA quick_check(1)").use { if (it.moveToFirst()) it.getString(0) else null }
    if (!rapida.equals("ok", ignoreCase = true)) {
        return ResultadoDaConferencia.NaoPassou(textoTecnico("quick_check: ${rapida?.take(LIMITE_DO_DETALHE)}"))
    }
    if (db.version != versaoDoBanco) {
        return ResultadoDaConferencia.NaoPassou(textoTecnico("versão ${db.version}, esperada $versaoDoBanco"))
    }
    // Basta responder: um backup sem emprego é legítimo.
    db.query("SELECT id, nome FROM empregos LIMIT 1").use { it.moveToFirst() }
    // O checkpoint não concluído não é falha: o `-wal` é do banco novo e fica com ele.
    db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
    return ResultadoDaConferencia.Passou
}

private fun temCabecalhoDeBanco(arquivo: File): Boolean {
    val tamanho = tamanhoDoArquivo(arquivo) ?: return false
    if (tamanho < CABECALHO_SQLITE.size) return false
    return arquivo.inputStream().use { lerInicio(it, CABECALHO_SQLITE.size) }.contentEquals(CABECALHO_SQLITE)
}

/** Até [quantos] bytes do começo de [entrada]; menos só se ela acabar antes. */
internal fun lerInicio(entrada: InputStream, quantos: Int): ByteArray {
    val lidos = ByteArray(quantos)
    var total = 0
    while (total < quantos) {
        val n = entrada.read(lidos, total, quantos - total)
        if (n < 0) break
        total += n
    }
    return lidos.copyOf(total)
}
