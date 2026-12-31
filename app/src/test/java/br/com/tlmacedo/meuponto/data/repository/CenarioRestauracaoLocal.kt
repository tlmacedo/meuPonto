package br.com.tlmacedo.meuponto.data.repository

import android.database.sqlite.SQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import java.io.File
import java.security.MessageDigest

/**
 * Cenário comum dos testes da troca local (C-122, plano, Tarefas 2.3 e 2.4), montado em [raiz] com
 * arquivos reais. Precisa do Robolectric por causa do `SQLiteDatabase`.
 *
 * Estado "de antes": `databases/meuponto.db` (banco real com o emprego "Atual", fechado com
 * checkpoint TRUNCATE), `-wal` de 0 byte, `-shm`, `files/comprovantes/atual.jpg`,
 * `files/datastore/p.preferences_pb`; não existem `files/logos` nem `files/chamados`.
 *
 * Pacote: banco real com o emprego "Do backup", `comprovantes/novo.jpg` e `logos/l.png`.
 *
 * Com `comPastasAtuais = false`, `files/` existe vazia: nenhuma das pastas restauradas existia antes.
 */
internal class CenarioRestauracaoLocal(
    private val raiz: File,
    comBancoAtual: Boolean = true,
    comPastasAtuais: Boolean = true
) {

    val locais = LocaisRestauracao(
        banco = File(raiz, "databases/${MeuPontoDatabase.DATABASE_NAME}"),
        arquivos = File(raiz, "files"),
        trabalho = File(raiz, "no_backup/restauracao_local")
    )

    val wal = File(locais.banco.path + "-wal")
    val shm = File(locais.banco.path + "-shm")
    val journal = File(locais.banco.path + "-journal")

    init {
        if (comBancoAtual) {
            criarBanco(locais.banco, "Atual")
            // WAL vazio: é o que sobra depois de um checkpoint TRUNCATE. O -shm é só o índice.
            wal.writeText("")
            shm.writeText("shm-antigo")
        }
        locais.arquivos.mkdirs()
        if (comPastasAtuais) {
            File(locais.arquivos, "comprovantes").mkdirs()
            File(locais.arquivos, "comprovantes/atual.jpg").writeText("foto-atual")
            File(locais.arquivos, "datastore").mkdirs()
            File(locais.arquivos, "datastore/p.preferences_pb").writeText("preferencias-atuais")
        }
    }

    /** Pacote extraído em `trabalho/<marca>/novo`, como o preparo (etapa 1) vai deixar. */
    fun pacote(marca: Long = MARCA, soBanco: Boolean = false): PacotePreparado {
        val novo = File(locais.pastaDaMarca(marca), "novo")
        val banco = File(novo, "database/${MeuPontoDatabase.DATABASE_NAME}")
        criarBanco(banco, "Do backup")
        if (soBanco) return PacotePreparado(marca, banco, emptyMap(), soBanco = true)

        val comprovantes = File(novo, "files/comprovantes").apply { mkdirs() }
        File(comprovantes, "novo.jpg").writeText("foto-do-backup")
        val logos = File(novo, "files/logos").apply { mkdirs() }
        File(logos, "l.png").writeText("logo-do-backup")
        return PacotePreparado(
            marca, banco, mapOf("comprovantes" to comprovantes, "logos" to logos), soBanco = false
        )
    }

    /** Caminho relativo → SHA-256 de todo arquivo oficial (banco, auxiliares e as pastas de `files`). */
    fun retrato(): Map<String, String> =
        listOf(locais.banco.parentFile!!, locais.arquivos)
            .flatMap { pasta -> pasta.walkTopDown().filter { it.isFile }.toList() }
            .associate { it.relativeTo(raiz).path to sha256(it) }
            .toSortedMap()

    /** Sufixo → tamanho do banco e dos auxiliares que estão agora no lugar oficial (manifesto do diário). */
    fun arquivosDoBanco(): Map<String, Long> =
        (listOf("") + SUFIXOS_AUXILIARES).map { it to File(locais.banco.path + it) }
            .filter { (_, arquivo) -> arquivo.exists() }
            .associate { (sufixo, arquivo) -> sufixo to arquivo.length() }

    /** Nomes dos empregos gravados em [db], lidos sem alterar o arquivo. */
    fun empregos(db: File = locais.banco): List<String> =
        SQLiteDatabase.openDatabase(db.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { sqlite ->
            sqlite.rawQuery("SELECT nome FROM empregos ORDER BY nome", null).use { cursor ->
                generateSequence { if (cursor.moveToNext()) cursor.getString(0) else null }.toList()
            }
        }

    /** Arquivos de `databases/` além do banco: auxiliares, temporários e cópias. */
    fun vizinhosDoBanco(): List<File> =
        locais.banco.parentFile!!.listFiles().orEmpty().filter { it != locais.banco }

    /**
     * Grava ao lado do banco oficial o `-wal` de OUTRO banco, vazio, com a conexão dele ainda aberta
     * (foco de revisão F2: fechar com educação incorporaria e removeria o `-wal`). É o que uma
     * reabertura indevida durante a troca deixaria.
     */
    fun plantarWalOrfaoReal() {
        val vazio = File(raiz, "orfao/${MeuPontoDatabase.DATABASE_NAME}").apply { parentFile!!.mkdirs() }
        val conexao = SQLiteDatabase.openOrCreateDatabase(vazio, null)
        try {
            conexao.enableWriteAheadLogging()
            conexao.execSQL("CREATE TABLE empregos (nome TEXT)")
            conexao.version = VERSAO
            val walDoVazio = File(vazio.path + "-wal")
            // AssertionError, e não exceção comum: a troca trata `Exception` como falha da etapa, e
            // o teste passaria em falso se o -wal plantado estivesse vazio.
            if (walDoVazio.length() == 0L) throw AssertionError("o -wal do banco vazio deveria ter dados")
            walDoVazio.copyTo(wal, overwrite = true)
        } finally {
            conexao.close()
        }
    }

    private fun criarBanco(arquivo: File, emprego: String) {
        arquivo.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { sqlite ->
            sqlite.enableWriteAheadLogging()
            sqlite.execSQL("CREATE TABLE empregos (nome TEXT)")
            sqlite.execSQL("INSERT INTO empregos VALUES ('$emprego')")
            sqlite.version = VERSAO
            sqlite.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        // O pacote e o banco de antes não levam auxiliares do SQLite: os do cenário são postos à mão.
        SUFIXOS_AUXILIARES.forEach { File(arquivo.path + it).delete() }
    }

    private fun sha256(arquivo: File): String =
        MessageDigest.getInstance("SHA-256").digest(arquivo.readBytes()).joinToString("") { "%02x".format(it) }

    companion object {
        const val MARCA = 1_000L

        /** Versão atual do esquema: o banco do pacote tem de passar em `validarBancoSQLite`. */
        val VERSAO: Int = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
    }
}
