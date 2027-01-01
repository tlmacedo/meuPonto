package br.com.tlmacedo.medicaoc122

import android.content.Context
import java.io.File
import java.io.RandomAccessFile

/** M10 (caminho absoluto) e S15 (banco danificado). M11 fica em [Aplicacao], que roda em `attachBaseContext`. */
object MedicaoBanco {

    fun caminhoAbsoluto(context: Context) {
        val oficial = context.getDatabasePath("m10_oficial.db")
        Bancos.criar(context, oficial, 2, 500)
        val aberto = Bancos.abrirV2(context, "m10_oficial.db")
        // Deixa o banco oficial aberto e com dados só no -wal, como no app em uso.
        aberto.openHelper.writableDatabase.execSQL("UPDATE registros SET extra = 'so no wal' WHERE id = 1")

        val pasta = File(Portao.raiz(context), "preparando/novo/banco")
        val copia = File(pasta, "meuponto.db")

        // Retrato antes de criar a cópia: assim aparece também o que o Room deixar fora da pasta (ex.: arquivo de trava).
        val antes = retrato(context)
        Bancos.criar(context, copia, 1, 20_000)
        val versaoAntes = Bancos.versaoNoCabecalho(copia)
        val inicio = System.nanoTime()
        var durante = emptyList<String>()
        var contagem = -1L
        var checkpoint = ""
        val resultado = tentar {
            val banco = Bancos.abrirV2(context, copia.path)
            contagem = banco.dao().contar()
            durante = pasta.list()!!.sorted()
            checkpoint = Bancos.fecharNumArquivoSo(banco)
        }
        val depois = retrato(context)
        Registro.gravar(
            context, "M10",
            mapOf(
                "caso" to "migra 1->2 por caminho absoluto", "resultado" to resultado, "caminho" to copia.path,
                "versao_antes" to versaoAntes, "versao_depois" to Bancos.versaoNoCabecalho(copia), "linhas" to contagem,
                "arquivos_com_banco_aberto" to durante, "checkpoint" to checkpoint,
                "arquivos_depois_de_fechar" to pasta.listFiles()!!.map { "${it.name}:${it.length()}" }.sorted(),
                "ms" to (System.nanoTime() - inicio) / 1_000_000,
                "mudou_fora_da_pasta" to (depois - antes).filterNot { it.startsWith("/no_backup/restauracao_local/preparando/") },
                "sumiu_fora_da_pasta" to (antes - depois).filterNot { it.startsWith("/no_backup/restauracao_local/preparando/") },
                "oficial_ainda_responde" to Bancos.consultar(
                    aberto.openHelper.writableDatabase, "SELECT extra FROM registros WHERE id = 1",
                ),
            ),
        )

        // Migração que falha: a cópia fica na versão antiga e o oficial não é tocado.
        Bancos.criar(context, copia, 1, 500)
        val falha = tentar {
            Bancos.abrirV2(context, copia.path, Bancos.MIGRACAO_QUE_FALHA).openHelper.writableDatabase
        }
        val releitura = android.database.sqlite.SQLiteDatabase
            .openDatabase(copia.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE)
            .use { db -> db.rawQuery("SELECT COUNT(*) FROM registros", null).use { it.moveToFirst(); it.getLong(0) to db.version } }
        Registro.gravar(
            context, "M10",
            mapOf(
                "caso" to "migração que falha", "resultado" to falha, "linhas_depois" to releitura.first,
                "versao_depois" to releitura.second,
                "oficial_ainda_responde" to Bancos.consultar(
                    aberto.openHelper.writableDatabase, "SELECT extra FROM registros WHERE id = 1",
                ),
            ),
        )
        aberto.close()
        Bancos.apagar(oficial)
        File(Portao.raiz(context), "preparando").deleteRecursively()
    }

    fun bancoDanificado(context: Context) {
        val danos = linkedMapOf<String, (File) -> Unit>(
            "arquivo inteiro é lixo" to { f -> f.writeBytes(ByteArray(200_000) { 0x5A }) },
            "cabeçalho bom, resto da página 1 é lixo" to { f -> estragar(f, 100, 3_996) },
            "cabeçalho e esquema bons, demais páginas são lixo" to { f -> estragar(f, 4_096 * 4, (f.length() - 4_096 * 4).toInt()) },
            "arquivo cortado ao meio" to { f -> RandomAccessFile(f, "rw").use { it.setLength(f.length() / 2) } },
        )
        for ((dano, aplicar) in danos) for (embrulhado in listOf(false, true)) {
            val arquivo = context.getDatabasePath("s15.db")
            Bancos.criar(context, arquivo, 2, 5_000)
            aplicar(arquivo)
            val tamanho = arquivo.length()
            var avisos = 0
            var quickCheck = ""
            var leitura = ""
            val inicio = System.nanoTime()
            val banco = Bancos.abrirV2(
                context, "s15.db", fabrica = if (embrulhado) FabricaQueNaoApaga { avisos++ } else null,
            )
            val abrir = tentar { banco.openHelper.writableDatabase }
            if (abrir == "ok") {
                quickCheck = tentar { quickCheck = Bancos.consultar(banco.openHelper.writableDatabase, "PRAGMA quick_check(1)") }
                    .let { if (it == "ok") quickCheck else it }
                val lida = tentar { leitura = Bancos.consultar(banco.openHelper.writableDatabase, "SELECT COUNT(*) FROM registros") }
                if (lida != "ok") leitura = lida
            }
            tentar { banco.close() }
            Registro.gravar(
                context, "S15",
                mapOf(
                    "dano" to dano, "embrulho" to embrulhado, "abrir" to abrir, "quick_check" to quickCheck.take(160),
                    "linhas_antes" to 5_000, "linhas_depois" to leitura, "avisos_onCorruption" to avisos, "tamanho_antes" to tamanho,
                    "arquivo_existe_depois" to arquivo.exists(), "tamanho_depois" to arquivo.length(),
                    "ms" to (System.nanoTime() - inicio) / 1_000_000,
                ),
            )
            Bancos.apagar(arquivo)
        }
    }

    private fun estragar(arquivo: File, inicio: Int, tamanho: Int) = RandomAccessFile(arquivo, "rw").use {
        it.seek(inicio.toLong())
        it.write(ByteArray(tamanho) { 0x5A })
    }

    /** Tudo que existe na área do app, com tamanho, menos os resultados da própria medição. */
    private fun retrato(context: Context): Set<String> = context.dataDir.walkTopDown()
        .filter { it.isFile && !it.path.contains("/files/medicao/") }
        .map { "${it.path.removePrefix(context.dataDir.path)}:${it.length()}" }
        .toSet()
}
