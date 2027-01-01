package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.io.RandomAccessFile

/** Bancos do app de verdade, criados pelo Room, e danos como os da medição S15 (`tools/medicao-c122`). */
internal object BancosReais {

    private const val FOLHA_TABELA = 0x0D
    private const val FOLHA_INDICE = 0x0A

    /** Banco da versão atual com um emprego e [linhas] registros de auditoria, num arquivo só. */
    fun criar(context: Context, arquivo: File, emprego: String, linhas: Int = 0): File {
        arquivo.parentFile!!.mkdirs()
        val banco = construtorDoBanco(context, arquivo.absolutePath).build()
        preencher(banco.openHelper.writableDatabase, emprego, linhas)
        fecharNumArquivoSo(banco, arquivo)
        return arquivo
    }

    /**
     * Banco aberto na hora da queda: [noPrincipal] está no arquivo e [soNoWal] só existe no `-wal`. Os três arquivos são
     * copiados com a conexão aberta; fechar com educação incorporaria o `-wal`.
     */
    fun criarComWal(context: Context, arquivo: File, noPrincipal: String, soNoWal: String): File {
        val original = File(arquivo.parentFile, "original/meuponto.db").apply { parentFile!!.mkdirs() }
        val banco = construtorDoBanco(context, original.absolutePath).setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING).build()
        try {
            val db = banco.openHelper.writableDatabase
            preencher(db, noPrincipal, linhas = 0)
            db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            preencher(db, soNoWal, linhas = 0)
            for (sufixo in listOf("", "-wal", "-shm")) File(original.path + sufixo).copyTo(File(arquivo.path + sufixo))
        } finally {
            banco.close()
        }
        check(File(arquivo.path + "-wal").length() > 0) { "o -wal deveria ter dados" }
        return arquivo
    }

    fun preencher(db: SupportSQLiteDatabase, emprego: String, linhas: Int) {
        db.beginTransaction()
        db.execSQL(
            "INSERT INTO empregos (nome, ativo, arquivado, ordem, criadoEm, atualizadoEm) " +
                "VALUES ('$emprego', 1, 0, 0, '2026-01-01T00:00:00', '2026-01-01T00:00:00')"
        )
        for (i in 1..linhas) db.execSQL(
            "INSERT INTO audit_logs (entidade, entidade_id, acao, motivo, criado_em) " +
                "VALUES ('Ponto', $i, 'EDITAR', '${"abcdefghij".repeat(30)}', '2026-%02d-%02dT%05d')".format(1 + i % 12, 1 + i % 28, i)
        )
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    fun fecharNumArquivoSo(banco: RoomDatabase, arquivo: File) {
        banco.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        banco.close()
        AUXILIARES_NA_ORDEM.forEach { File(arquivo.path + it).delete() }
    }

    /** Lê uma cópia, com os auxiliares, para a leitura não mexer no arquivo do teste. Nunca apaga. */
    fun <R> ler(arquivo: File, acao: (SQLiteDatabase) -> R): R {
        val pasta = File.createTempFile("leitura", "").apply { delete(); mkdirs() }
        try {
            val copia = File(pasta, "copia.db")
            arquivo.copyTo(copia)
            listOf("-wal", "-journal").forEach { s -> File(arquivo.path + s).takeIf { it.exists() }?.copyTo(File(copia.path + s)) }
            return SQLiteDatabase.openDatabase(copia.path, null, SQLiteDatabase.OPEN_READWRITE, DatabaseErrorHandler {}).use(acao)
        } finally {
            pasta.deleteRecursively()
        }
    }

    fun empregos(arquivo: File): List<String> = ler(arquivo) { db ->
        db.rawQuery("SELECT nome FROM empregos ORDER BY nome", null).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
    }

    fun auditorias(arquivo: File): Int = ler(arquivo) { numero(it, "SELECT COUNT(*) FROM audit_logs NOT INDEXED") }
    fun versao(arquivo: File): Int = ler(arquivo) { it.version }
    fun integridade(arquivo: File): String = ler(arquivo) { db ->
        db.rawQuery("PRAGMA integrity_check(1)", null).use { it.moveToFirst(); it.getString(0) }
    }

    private fun numero(db: SQLiteDatabase, sql: String): Int = db.rawQuery(sql, null).use { it.moveToFirst(); it.getInt(0) }

    // ---- danos ----

    private fun tamanhoDaPagina(f: File): Int = RandomAccessFile(f, "r").use { it.seek(16); it.readUnsignedShort() }

    fun gravarEm(f: File, posicao: Long, bytes: ByteArray) = RandomAccessFile(f, "rw").use { it.seek(posicao); it.write(bytes) }

    private fun lixo(quantos: Int, valor: Int = 0x5A) = ByteArray(quantos) { valor.toByte() }

    fun esquemaComLixo(f: File) = gravarEm(f, 100, lixo(tamanhoDaPagina(f) - 100))
    fun cortadoAoMeio(f: File) = RandomAccessFile(f, "rw").use { it.setLength(f.length() / 2) }
    fun tudoLixo(f: File) = f.writeBytes(lixo(200_000))
    fun semVersao(f: File) = gravarEm(f, 60, ByteArray(4))
    fun versaoMaior(f: File) = gravarEm(f, 60, byteArrayOf(0, 0, 0, 99))
    fun folhaDaTabela(f: File) = pagina(f, folhaDeAuditoria(f, FOLHA_TABELA))
    fun folhaDoIndice(f: File) = pagina(f, folhaDeAuditoria(f, FOLHA_INDICE))

    /** Troca letras do motivo de uma linha: a estrutura continua perfeita. */
    fun textoTrocado(f: File) {
        val pagina = tamanhoDaPagina(f)
        val fim = folhaDeAuditoria(f, FOLHA_TABELA).toLong() * pagina
        val bytes = ByteArray(pagina).also { b -> RandomAccessFile(f, "r").use { it.seek(fim - pagina); it.readFully(b) } }
        val posicao = String(bytes, Charsets.ISO_8859_1).lastIndexOf("abcdefghij")
        gravarEm(f, fim - pagina + posicao, "XXXXXXXXXX".toByteArray())
    }

    /** Muda o ano só no índice de datas: ele deixa de combinar com a tabela. */
    fun indiceIncoerente(f: File) {
        val pagina = tamanhoDaPagina(f)
        val inicio = (folhaDeAuditoria(f, FOLHA_INDICE) - 1L) * pagina
        val bytes = ByteArray(pagina).also { b -> RandomAccessFile(f, "r").use { it.seek(inicio); it.readFully(b) } }
        gravarEm(f, inicio + String(bytes, Charsets.ISO_8859_1).lastIndexOf("2026-"), "1999".toByteArray())
    }

    private fun pagina(f: File, numero: Int) =
        tamanhoDaPagina(f).let { gravarEm(f, (numero - 1L) * it, lixo(it)) }

    /** Uma folha do meio da tabela ou do índice de datas de `audit_logs`, reconhecida pelo conteúdo. */
    private fun folhaDeAuditoria(f: File, tipo: Int): Int {
        val tamanho = tamanhoDaPagina(f)
        val marca = if (tipo == FOLHA_TABELA) "abcdefghij" else "2026-"
        val folhas = RandomAccessFile(f, "r").use { r ->
            (2..(f.length() / tamanho).toInt()).filter { n ->
                val bytes = ByteArray(tamanho)
                r.seek((n - 1L) * tamanho)
                r.readFully(bytes)
                bytes[0].toInt() == tipo && String(bytes, Charsets.ISO_8859_1).split(marca).size > 5
            }
        }
        check(folhas.size >= 3) { "banco pequeno demais para o dano" }
        return folhas[folhas.size / 2]
    }
}
