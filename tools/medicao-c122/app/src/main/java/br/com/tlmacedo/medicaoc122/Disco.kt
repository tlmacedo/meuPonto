package br.com.tlmacedo.medicaoc122

import android.content.Context
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardOpenOption.READ

/** M1, M2 e M3: o que o sistema de arquivos aceita nas pastas internas do app. */
object Disco {

    fun locais(context: Context): Map<String, File> = linkedMapOf(
        "no_backup" to context.noBackupFilesDir,
        "files" to context.filesDir,
        "databases" to context.getDatabasePath("x").parentFile!!.apply { mkdirs() },
        "cache" to context.cacheDir,
    )

    private val formas: Map<String, (File, File) -> Any?> = linkedMapOf(
        "File.renameTo" to { de, para -> de.renameTo(para) },
        "Files.move(ATOMIC_MOVE)" to { de, para -> Files.move(de.toPath(), para.toPath(), ATOMIC_MOVE) },
        // Mesma chamada do sistema, mas com o errno cru.
        "Os.rename" to { de, para -> Os.rename(de.path, para.path) },
    )

    fun sincronizarPorCanal(pasta: File) = FileChannel.open(pasta.toPath(), READ).use { it.force(true) }

    private fun sincronizarPorOs(pasta: File) {
        val fd = Os.open(pasta.path, OsConstants.O_RDONLY, 0)
        try { Os.fsync(fd) } finally { Os.close(fd) }
    }

    // ---- M1 ----

    fun sincronizarPastas(context: Context) = locais(context).forEach { (nome, pasta) ->
        // Uma entrada nova na pasta dá ao fsync algo a gravar.
        val sujeira = File(pasta, "m1.tmp").apply { writeText("x") }
        var canalNs = 0L
        val canal = tentar { canalNs = medir { sincronizarPorCanal(pasta) } }
        sujeira.delete()
        var osNs = 0L
        val os = tentar { osNs = medir { sincronizarPorOs(pasta) } }
        Registro.gravar(
            context, "M1",
            mapOf(
                "pasta" to nome, "FileChannel.force" to canal, "canal_us" to canalNs / 1000,
                "Os.fsync" to os, "os_us" to osNs / 1000,
            ),
        )
    }

    // ---- M2 ----

    fun renomearEntrePastas(context: Context) {
        val locais = locais(context)
        locais.forEach { (nome, pasta) ->
            val s = Os.stat(pasta.path)
            val fs = Os.statvfs(pasta.path)
            Registro.gravar(
                context, "M2-stat",
                mapOf(
                    "pasta" to nome, "caminho" to pasta.path, "st_dev" to s.st_dev, "st_ino" to s.st_ino,
                    "st_gid" to s.st_gid, "modo" to Integer.toOctalString(s.st_mode), "bloco" to fs.f_bsize,
                ),
            )
        }
        for ((nomeDe, de) in locais) for ((nomePara, para) in locais) {
            if (nomeDe == nomePara) continue
            for (tipo in listOf("arquivo", "pasta")) for ((forma, renomear) in formas) {
                val origem = File(de, "m2_origem").also { it.deleteRecursively() }
                val destino = File(para, "m2_destino").also { it.deleteRecursively() }
                if (tipo == "arquivo") origem.writeText("conteudo") else criarPasta(origem, 3)
                val antes = Os.stat(origem.path).st_ino
                val conteudoAntes = conteudo(origem)
                val resultado = tentar { renomear(origem, destino) }
                Registro.gravar(
                    context, "M2",
                    mapOf(
                        "de" to nomeDe, "para" to nomePara, "tipo" to tipo, "forma" to forma, "resultado" to resultado,
                        "mesmo_inode" to (destino.exists() && Os.stat(destino.path).st_ino == antes),
                        "origem_sumiu" to !origem.exists(),
                        "conteudo_igual" to (destino.exists() && conteudo(destino) == conteudoAntes),
                    ),
                )
                origem.deleteRecursively()
                destino.deleteRecursively()
            }
        }
        medirTamanhos(context, locais)
    }

    /** Se houvesse cópia, a pasta de 2.000 arquivos e o arquivo de 50 MB levariam muito mais que os pequenos. */
    private fun medirTamanhos(context: Context, locais: Map<String, File>) {
        val base = locais.getValue("no_backup")
        val itens = linkedMapOf<String, (File) -> Unit>(
            "pasta_1_arquivo" to { f -> criarPasta(f, 1) },
            "pasta_2000_arquivos" to { f -> criarPasta(f, 2000) },
            "arquivo_1KB" to { f -> f.writeBytes(ByteArray(1024)) },
            "arquivo_50MB" to { f -> f.outputStream().use { s -> repeat(50) { s.write(ByteArray(1 shl 20)) } } },
        )
        for ((item, criar) in itens) {
            val origem = File(base, "m2_tamanho").also { it.deleteRecursively() }
            criar(origem)
            for (nomePara in listOf("files", "databases")) {
                val destino = File(locais.getValue(nomePara), "m2_tamanho")
                val ida = mutableListOf<Long>()
                val volta = mutableListOf<Long>()
                repeat(5) {
                    ida += medir { Files.move(origem.toPath(), destino.toPath(), ATOMIC_MOVE) } / 1000
                    volta += medir { Files.move(destino.toPath(), origem.toPath(), ATOMIC_MOVE) } / 1000
                }
                Registro.gravar(
                    context, "M2-tempo",
                    mapOf("item" to item, "entre" to "no_backup<->$nomePara", "ida_us" to ida, "volta_us" to volta),
                )
            }
            origem.deleteRecursively()
        }
    }

    // ---- M3 ----

    fun renomearSobreExistente(context: Context) {
        val origem = File(context.noBackupFilesDir, "m3_origem")
        val destino = File(context.filesDir, "m3_destino")
        val casos = linkedMapOf<String, Pair<() -> Unit, () -> Unit>>(
            "arquivo sobre arquivo" to ({ origem.writeText("novo") } to { destino.writeText("velho") }),
            "pasta sobre pasta vazia" to ({ criarPasta(origem, 2) } to { destino.mkdirs() }),
            "pasta sobre pasta com arquivos" to
                ({ criarPasta(origem, 2) } to { destino.mkdirs(); File(destino, "velho.txt").writeText("velho") }),
            "pasta sobre arquivo" to ({ criarPasta(origem, 2) } to { destino.writeText("velho") }),
            "arquivo sobre pasta vazia" to ({ origem.writeText("novo") } to { destino.mkdirs() }),
        )
        for ((caso, preparo) in casos) for ((forma, renomear) in formas) {
            origem.deleteRecursively()
            destino.deleteRecursively()
            preparo.first()
            preparo.second()
            val antes = conteudo(origem) to conteudo(destino)
            val resultado = tentar { renomear(origem, destino) }
            Registro.gravar(
                context, "M3",
                mapOf(
                    "caso" to caso, "forma" to forma, "resultado" to resultado,
                    "nada_mudou" to (antes == conteudo(origem) to conteudo(destino)),
                    "destino_virou_origem" to (!origem.exists() && conteudo(destino) == antes.first),
                ),
            )
        }
        origem.deleteRecursively()
        destino.deleteRecursively()
    }

    // ---- apoio ----

    inline fun medir(acao: () -> Unit): Long {
        val inicio = System.nanoTime()
        acao()
        return System.nanoTime() - inicio
    }

    private fun criarPasta(pasta: File, arquivos: Int) {
        val sub = File(pasta, "sub").apply { mkdirs() }
        repeat(arquivos) { File(sub, "$it.bin").writeText("conteudo $it") }
    }

    /** Retrato de um arquivo ou de uma pasta inteira, para comparar antes e depois. */
    private fun conteudo(item: File): String = when {
        !item.exists() -> "(nada)"
        item.isFile -> item.readText()
        else -> item.walkTopDown().sortedBy { it.path }
            .joinToString("|") { it.relativeTo(item).path + if (it.isFile) "=" + it.readText() else "/" }
    }

}
