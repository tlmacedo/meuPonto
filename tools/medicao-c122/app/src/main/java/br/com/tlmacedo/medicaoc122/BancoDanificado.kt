package br.com.tlmacedo.medicaoc122

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/** Quanto da abertura conservadora da spec (7.4) está em volta do Room. */
enum class Embrulho(val nome: String) {
    NENHUM("nenhum"),
    SO_CORRUPCAO("so onCorruption"),
    COMPLETO("completo (7.4)"),
}

/** Fábrica com os três níveis de embrulho. Conta `onCorruption` em todos, inclusive quando o original apaga. */
class FabricaMedida(
    private val embrulho: Embrulho,
    private val perdaPermitida: Boolean,
    private val aoCorromper: () -> Unit,
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val original = configuration.callback
        val callback = object : SupportSQLiteOpenHelper.Callback(original.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) = original.onConfigure(db)
            override fun onCreate(db: SupportSQLiteDatabase) {
                check(embrulho != Embrulho.COMPLETO) { "embrulho: banco sem versão" }
                original.onCreate(db)
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onUpgrade(db, oldVersion, newVersion)
            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onDowngrade(db, oldVersion, newVersion)
            override fun onOpen(db: SupportSQLiteDatabase) = original.onOpen(db)
            override fun onCorruption(db: SupportSQLiteDatabase) {
                aoCorromper()
                if (embrulho == Embrulho.NENHUM) original.onCorruption(db)
            }
        }
        return FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
                .name(configuration.name)
                .callback(callback)
                .noBackupDirectory(configuration.useNoBackupDirectory)
                .allowDataLossOnRecovery(perdaPermitida && embrulho != Embrulho.COMPLETO)
                .build(),
        )
    }
}

/**
 * S15 ampliada. Cada dano passa pelos três embrulhos, com `allowDataLossOnRecovery` falso (o do Room) e verdadeiro.
 * Depois de cada passo da conferência da spec (7.4) grava o retrato do arquivo, para saber em qual deles ele foi apagado.
 */
class BancoDanificado(private val context: Context) {

    private class Caso(
        val nome: String,
        val esperado: Conteudo,
        val callback: RoomDatabase.Callback? = null,
        val estragar: (File) -> Any?,
    )

    private data class Conteudo(val linhas: Long, val sha: String)

    private val alvo = context.getDatabasePath("s15.db")
    private val mestre = Controle.arquivo(context, "s15_mestre.db")
    private val walAntigo = Controle.arquivo(context, "s15_antigo.wal")
    private val walDoProprio = Controle.arquivo(context, "s15_proprio.wal")
    private val raizes = mutableMapOf<String, Long>()

    fun medir(voltas: Int) = comMestre { inteiro, comWal ->
        repeat(voltas) { volta ->
            for (caso in casos(inteiro, comWal)) for (embrulho in Embrulho.entries) for (perda in listOf(false, true)) {
                medir(caso, embrulho, perda, volta + 1)
            }
        }
    }

    /** Banco de versão maior que a do app, com e sem o `fallbackToDestructiveMigrationOnDowngrade` do `DatabaseModule`. */
    fun medirVersaoMaior(voltas: Int) = comMestre { inteiro, comWal ->
        val escolhidos = casos(inteiro, comWal).filter { it.nome.startsWith("controle") || it.nome.startsWith("user_version 99") }
        check(escolhidos.size == 2)
        repeat(voltas) { volta ->
            for (caso in escolhidos) for (rebaixa in listOf(false, true)) for (embrulho in Embrulho.entries) for (perda in listOf(false, true)) {
                medir(caso, embrulho, perda, volta + 1, rebaixa)
            }
        }
    }

    private fun comMestre(acao: (Conteudo, Conteudo) -> Unit) {
        Bancos.criar(context, mestre, 2, 5_000)
        // Só por cópia: abrir o mestre fora do Room tiraria o modo WAL do cabeçalho dele, e nenhum arquivo ficaria igual.
        mestre.copyTo(alvo, overwrite = true)
        naCopia { db ->
            db.rawQuery("SELECT name, rootpage FROM sqlite_master WHERE rootpage > 0", null).use {
                while (it.moveToNext()) raizes[it.getString(0)] = it.getLong(1)
            }
            "ok"
        }
        check(raizes.isNotEmpty()) { "mestre ilegível" }
        val inteiro = tentarConteudo()!!
        // Um -wal do banco antigo (linhas alteradas) e um do próprio banco (100 linhas que só existem nele).
        gerarWal(walAntigo) { it.execSQL("UPDATE registros SET texto = upper(texto) WHERE id BETWEEN 2000 AND 2100") }
        val comWal = gerarWal(walDoProprio) { db ->
            for (i in 5_000 until 5_100) db.execSQL("INSERT INTO registros (id, dia, texto) VALUES ($i, '2027-01-01', 'so no wal')")
        }
        Registro.gravar(context, "S15b-mestre", mapOf("bytes" to mestre.length(), "raizes" to raizes, "conteudo" to inteiro.toString()))

        acao(inteiro, comWal)
        listOf(alvo, mestre).forEach(Bancos::apagar)
        listOf(walAntigo, walDoProprio).forEach { it.delete() }
    }

    private fun casos(inteiro: Conteudo, comWal: Conteudo): List<Caso> {
        fun lixo(f: File, de: Long, ate: Long, valor: Int = 0x5A) = gravar(f, de, ByteArray((ate - de).toInt()) { valor.toByte() })
        fun pagina(f: File, tipo: Int, valor: Int): String {
            val n = paginaDoMeio(f, tipo)
            lixo(f, (n - 1L) * PAGINA, n.toLong() * PAGINA, valor)
            return "página $n, tipo $tipo"
        }
        val lanca = IllegalStateException("callback de teste")
        val lancaSqlite = SQLiteException("callback de teste")
        fun aoAbrir(erro: Exception) = object : RoomDatabase.Callback() { override fun onOpen(db: SupportSQLiteDatabase) = throw erro }
        fun aoCriar(erro: Exception) = object : RoomDatabase.Callback() { override fun onCreate(db: SupportSQLiteDatabase) = throw erro }
        fun semVersao(f: File) = gravar(f, 60, ByteArray(4))
        return listOf(
            Caso("controle: sem dano", inteiro) {},
            // Os quatro de 30/12.
            Caso("arquivo inteiro é lixo", inteiro) { f -> f.writeBytes(ByteArray(200_000) { 0x5A }) },
            Caso("resto da página 1 é lixo", inteiro) { f -> lixo(f, 100, 4_096) },
            Caso("página 5 em diante é lixo", inteiro) { f -> lixo(f, 4L * PAGINA, f.length()) },
            Caso("arquivo cortado ao meio", inteiro) { f -> RandomAccessFile(f, "rw").use { it.setLength(f.length() / 2) } },
            // Danos longe do esquema: a abertura não lê estas páginas.
            Caso("uma folha da tabela é lixo", inteiro) { f -> pagina(f, FOLHA_TABELA, 0x5A) },
            Caso("uma folha da tabela zerada", inteiro) { f -> pagina(f, FOLHA_TABELA, 0) },
            Caso("uma folha do índice é lixo", inteiro) { f -> pagina(f, FOLHA_INDICE, 0x5A) },
            // Estrutura perfeita, conteúdo errado.
            Caso("texto de uma linha trocado", inteiro) { f ->
                val fim = paginaDoMeio(f, FOLHA_TABELA).toLong() * PAGINA
                lixo(f, fim - 50, fim)
            },
            Caso("data trocada só no índice", inteiro) { f -> gravar(f, entradaDoIndice(f), "1999".toByteArray()) },
            Caso("índice aponta para outra linha", inteiro) { f ->
                val rowid = entradaDoIndice(f) + 11
                RandomAccessFile(f, "rw").use { it.seek(rowid); val b = it.read(); it.seek(rowid); it.write(b xor 1) }
            },
            Caso("-wal do banco antigo ao lado", inteiro) { walAntigo.copyTo(File(alvo.path + "-wal"), overwrite = true) },
            Caso("-wal do próprio banco estragado", comWal) {
                val wal = walDoProprio.copyTo(File(alvo.path + "-wal"), overwrite = true)
                gravar(wal, 32 + 16, ByteArray(8) { 0x5A })
            },
            // Versão no cabeçalho e arquivo vazio: levam ao onCreate ou ao onDowngrade.
            Caso("user_version zerado, dados inteiros", inteiro) { f -> semVersao(f) },
            Caso("user_version 99, dados inteiros", inteiro) { f -> gravar(f, 60, byteArrayOf(0, 0, 0, 99)) },
            Caso("arquivo de 0 byte", inteiro) { f -> f.writeBytes(ByteArray(0)) },
            Caso("arquivo ausente", inteiro) { f -> f.delete() },
            // Callbacks que lançam.
            Caso("onOpen lança IllegalStateException", inteiro, aoAbrir(lanca)) {},
            Caso("onOpen lança SQLiteException", inteiro, aoAbrir(lancaSqlite)) {},
            Caso("user_version zerado e onCreate lança IllegalStateException", inteiro, aoCriar(lanca)) { f -> semVersao(f) },
            Caso("user_version zerado e onCreate lança SQLiteException", inteiro, aoCriar(lancaSqlite)) { f -> semVersao(f) },
        )
    }

    private fun medir(caso: Caso, embrulho: Embrulho, perda: Boolean, volta: Int, rebaixa: Boolean = false) {
        Bancos.apagar(alvo)
        mestre.copyTo(alvo, overwrite = true)
        val detalhe = caso.estragar(alvo).takeIf { it is String }
        val integridade = naCopia { db -> texto(db, "PRAGMA integrity_check(1)") }
        val antes = retrato()
        val temCabecalho = alvo.exists() && alvo.inputStream().use { e -> ByteArray(16).also { e.read(it) } }
            .contentEquals("SQLite format 3\u0000".toByteArray())
        var avisos = 0
        val passos = linkedMapOf<String, Any?>()
        fun passo(nome: String, acao: () -> String): String {
            val inicio = System.nanoTime()
            var resposta = ""
            val fim = tentar { resposta = acao() }
            if (fim != "ok") resposta = fim
            passos[nome] = mapOf(
                "resposta" to resposta.take(200), "us" to (System.nanoTime() - inicio) / 1_000, "onCorruption" to avisos,
                "arquivo" to retrato(),
            )
            return resposta
        }

        val banco = Room.databaseBuilder(context, BancoV2::class.java, alvo.name)
            .addMigrations(Bancos.MIGRACAO_1_2)
            .allowMainThreadQueries()
            .openHelperFactory(FabricaMedida(embrulho, perda) { avisos++ })
            .apply { caso.callback?.let(::addCallback) }
            .apply { if (rebaixa) fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true) }
            .build()
        val db by lazy { banco.openHelper }
        val abriu = passo("abrir") { db.writableDatabase; "ok" } == "ok"
        var passou = false
        if (abriu) {
            val rapida = passo("quick_check") { Bancos.consultar(db.writableDatabase, "PRAGMA quick_check(1)") }
            val versao = passo("user_version") { db.writableDatabase.version.toString() }
            val contagem = passo("contar_dao") { banco.dao().contar().toString() }
            passou = temCabecalho && rapida == "ok" && versao == "2" && contagem.toLongOrNull() != null
            if (passou) passo("checkpoint") { Bancos.consultar(db.writableDatabase, "PRAGMA wal_checkpoint(TRUNCATE)") }
        }
        // Fora da conferência da spec: o que faria quem seguisse usando o mesmo helper.
        passo("varrer_tabela") { Bancos.consultar(db.writableDatabase, "SELECT SUM(LENGTH(texto)) FROM registros") }
        passo("contar_de_novo") { Bancos.consultar(db.writableDatabase, "SELECT COUNT(*) FROM registros") }
        passo("fechar") { banco.close(); "ok" }

        val depois = retrato()
        val lido = tentarConteudo()
        Registro.gravar(
            context, "S15b",
            mapOf(
                "dano" to caso.nome, "detalhe" to detalhe, "embrulho" to embrulho.nome, "allowDataLossOnRecovery" to perda, "volta" to volta,
                "fallbackOnDowngrade" to rebaixa,
                "integrity_check_antes" to integridade.take(200), "cabecalho_ok" to temCabecalho,
                "abriu" to abriu, "conferencia" to if (passou) "passou" else "recusou",
                "linhas_antes" to caso.esperado.linhas, "linhas_depois" to (lido?.linhas ?: "ilegível"),
                "dados_certos_depois" to (lido == caso.esperado),
                "arquivo_antes" to antes, "arquivo_depois" to depois, "arquivo_igual" to (antes == depois), "passos" to passos,
            ),
        )
        Bancos.apagar(alvo)
    }

    // ---- escolha das páginas ----

    /** Página do meio entre as do tipo pedido, fora as raízes. O tipo é o primeiro byte da página. */
    private fun paginaDoMeio(f: File, tipo: Int): Int = RandomAccessFile(f, "r").use { r ->
        val paginas = (2..(f.length() / PAGINA).toInt()).filter { n -> r.seek((n - 1L) * PAGINA); r.read() == tipo && n.toLong() !in raizes.values }
        paginas[paginas.size / 2]
    }

    /** Posição da data ("2026-MM-DD") de uma entrada no meio de uma folha do índice. */
    private fun entradaDoIndice(f: File): Long {
        val inicio = (paginaDoMeio(f, FOLHA_INDICE) - 1L) * PAGINA
        val bytes = ByteArray(PAGINA)
        RandomAccessFile(f, "r").use { it.seek(inicio); it.readFully(bytes) }
        val posicao = String(bytes, Charsets.ISO_8859_1).indexOf("2026-", PAGINA * 3 / 4)
        check(posicao > 0) { "entrada do índice não achada" }
        return inicio + posicao
    }

    private fun gravar(f: File, posicao: Long, bytes: ByteArray) = RandomAccessFile(f, "rw").use { it.seek(posicao); it.write(bytes) }

    // ---- leitura independente, que nunca apaga ----

    private fun <T> aberto(f: File, acao: (SQLiteDatabase) -> T): T =
        SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READWRITE, DatabaseErrorHandler {}).use(acao)

    private fun texto(db: SQLiteDatabase, sql: String): String = db.rawQuery(sql, null).use { it.moveToFirst(); it.getString(0) }

    /** Abre uma cópia do alvo (com o -wal), para a leitura não mexer no arquivo medido. */
    private fun naCopia(acao: (SQLiteDatabase) -> String): String {
        if (!alvo.exists()) return "(ausente)"
        val copia = Controle.arquivo(context, "s15_copia.db")
        Bancos.apagar(copia)
        alvo.copyTo(copia, overwrite = true)
        File(alvo.path + "-wal").takeIf { it.exists() }?.copyTo(File(copia.path + "-wal"), overwrite = true)
        var resposta = ""
        val fim = tentar { resposta = aberto(copia, acao) }
        Bancos.apagar(copia)
        return if (fim == "ok") resposta else fim
    }

    private fun tentarConteudo(): Conteudo? {
        var lido: Conteudo? = null
        naCopia { db -> lido = conteudo(db); "ok" }
        return lido
    }

    private fun conteudo(db: SQLiteDatabase): Conteudo {
        val resumo = MessageDigest.getInstance("SHA-256")
        var linhas = 0L
        db.rawQuery("SELECT id, dia, texto, extra FROM registros ORDER BY id", null).use { c ->
            while (c.moveToNext()) {
                linhas++
                resumo.update("${c.getLong(0)}|${c.getString(1)}|${c.getString(2)}|${c.getString(3)}\n".toByteArray())
            }
        }
        return Conteudo(linhas, hex(resumo))
    }

    /** Altera uma cópia do mestre e guarda o -wal antes de fechar. Devolve o conteúdo com a alteração. */
    private fun gerarWal(destino: File, alterar: (SQLiteDatabase) -> Unit): Conteudo {
        val copia = Controle.arquivo(context, "s15_wal.db")
        Bancos.apagar(copia)
        mestre.copyTo(copia, overwrite = true)
        return aberto(copia) { db ->
            db.enableWriteAheadLogging()
            db.beginTransaction()
            alterar(db)
            db.setTransactionSuccessful()
            db.endTransaction()
            File(copia.path + "-wal").copyTo(destino, overwrite = true)
            conteudo(db)
        }.also { Bancos.apagar(copia) }
    }

    private fun retrato(): Map<String, Any> {
        if (!alvo.exists()) return mapOf("existe" to false)
        val resumo = MessageDigest.getInstance("SHA-256").apply { update(alvo.readBytes()) }
        return mapOf("existe" to true, "bytes" to alvo.length(), "sha" to hex(resumo).take(16))
    }

    private fun hex(resumo: MessageDigest) = resumo.digest().joinToString("") { "%02x".format(it) }

    private companion object {
        const val PAGINA = 4_096
        const val FOLHA_TABELA = 0x0D
        const val FOLHA_INDICE = 0x0A
    }
}
