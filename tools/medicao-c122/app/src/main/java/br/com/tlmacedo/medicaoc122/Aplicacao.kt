package br.com.tlmacedo.medicaoc122

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.util.Random

/**
 * M4, M8 e M11. A troca segue as seções 7.2 a 7.4 da spec no caminho feliz: confere `pronto/`, move o antigo, põe o novo,
 * confere, abre o Room com o `base` e só então renomeia para `aplicado/`. Não trata retomada nem recusa: aqui só se mede.
 */
object Aplicacao {

    private const val BANCO = "meuponto.db"
    private val PASTAS = listOf("comprovantes", "logos", "chamados", "datastore")

    private class Lista(val shaBanco: String, val tamanhoBanco: Long, val arquivos: Map<String, Map<String, Long>>)

    // ---- preparo dos dados sintéticos ----

    fun gerar(context: Context, quantidade: Int, tamanhoKb: Int) {
        val raiz = Portao.raiz(context).also { it.deleteRecursively() }
        PASTAS.forEach { File(context.filesDir, it).deleteRecursively() }
        // ~450 bytes por linha mais o índice: 105 mil linhas dão perto de 50 MB.
        for (versao in 1..2) Bancos.criar(context, Controle.arquivo(context, "mestre_v$versao.db"), versao, 105_000)
        gerarPastas(context.filesDir, quantidade, tamanhoKb, 1)
        gerarPastas(File(raiz, "aplicado/antigo"), quantidade, tamanhoKb, 2)
        Controle.arquivo(context, "mestre_v2.db").copyTo(context.getDatabasePath(BANCO), overwrite = true)
        Registro.gravar(
            context, "M4-dados",
            mapOf(
                "arquivos" to quantidade, "kb" to tamanhoKb,
                "banco_v1" to Controle.arquivo(context, "mestre_v1.db").length(),
                "banco_v2" to Controle.arquivo(context, "mestre_v2.db").length(),
            ),
        )
    }

    private fun gerarPastas(destino: File, quantidade: Int, tamanhoKb: Int, semente: Long) {
        val sorteio = Random(semente)
        val bloco = ByteArray(tamanhoKb * 1024)
        repeat(quantidade) { i ->
            val pasta = when {
                i < 10 -> "datastore"
                i < 60 -> "logos"
                i < 110 -> "chamados"
                else -> "comprovantes/2026/${i % 24}"
            }
            sorteio.nextBytes(bloco)
            File(destino, "$pasta/$i.bin").apply { parentFile!!.mkdirs() }.writeBytes(bloco)
        }
    }

    /** Pingue-pongue: o que saiu na rodada anterior vira o pacote da próxima. */
    fun repor(context: Context, versaoBanco: Int) {
        val aplicado = File(Portao.raiz(context), "aplicado")
        val preparando = File(Portao.raiz(context), "preparando")
        check(aplicado.renameTo(preparando)) { "sem aplicado/ para repor" }
        val novo = File(preparando, "novo").also { it.deleteRecursively() }
        val antigo = File(preparando, "antigo")
        File(antigo, "banco").deleteRecursively()
        check(antigo.renameTo(novo))
        copiar(Controle.arquivo(context, "mestre_v$versaoBanco.db"), File(novo, "banco/$BANCO"), sincronizar = true)
        // Auxiliares do banco oficial, como os que o processo encerrado deixa para trás.
        val oficial = context.getDatabasePath(BANCO)
        File(oficial.path + "-wal").writeBytes(ByteArray(4 shl 20))
        File(oficial.path + "-shm").writeBytes(ByteArray(32 shl 10))
        gravarLista(preparando)
        descarregarCache()
        check(preparando.renameTo(File(Portao.raiz(context), "pronto")))
        Controle.gravar(context, "aplicar", "v$versaoBanco")
    }

    private fun gravarLista(pacote: File) {
        val novo = File(pacote, "novo")
        val banco = File(novo, "banco/$BANCO")
        File(pacote, "pacote.lista").bufferedWriter().use { saida ->
            saida.appendLine("banco\t${sha256(banco)}\t${banco.length()}")
            for (pasta in PASTAS) listar(File(novo, pasta)).forEach { (nome, tamanho) -> saida.appendLine("$pasta\t$nome\t$tamanho") }
        }
    }

    private fun lerLista(pacote: File): Lista {
        val linhas = File(pacote, "pacote.lista").readLines().map { it.split('\t') }
        val arquivos = linhas.drop(1).groupBy({ it[0] }, { it[1] to it[2].toLong() }).mapValues { it.value.toMap() }
        return Lista(linhas[0][1], linhas[0][2].toLong(), arquivos)
    }

    // ---- M4 e M11, em attachBaseContext ----

    fun aplicar(base: Context) {
        val modo = Controle.ler(base, "aplicar") ?: return
        Controle.apagar(base, "aplicar")
        val fases = linkedMapOf<String, Long>()
        fun <T> fase(nome: String, acao: () -> T): T {
            val inicio = System.nanoTime()
            return acao().also { fases[nome] = (System.nanoTime() - inicio) / 1000 }
        }
        val inicio = System.nanoTime()
        val raiz = Portao.raiz(base)
        val pronto = File(raiz, "pronto")
        val aplicando = File(raiz, "aplicando")
        val conferindo = File(raiz, "conferindo")
        val oficial = base.getDatabasePath(BANCO)
        var quickCheck = ""
        var checkpoint = ""
        var contagem = -1L
        var versao = -1
        val resultado = tentar {
            val lista = fase("ler_lista") { lerLista(pronto) }
            fase("conferir_pronto_pastas") {
                PASTAS.forEach { check(listar(File(pronto, "novo/$it")) == lista.arquivos.getValue(it)) { "$it não confere" } }
            }
            fase("conferir_pronto_hash_banco") { conferirBanco(File(pronto, "novo/banco/$BANCO"), lista) }
            mover(pronto, aplicando)
            val novo = File(aplicando, "novo")
            val antigo = File(aplicando, "antigo")
            fase("mover_banco") {
                val guarda = File(antigo, "banco").apply { mkdirs() }
                (listOf(oficial) + Bancos.auxiliares(oficial)).filter { it.exists() }.forEach { mover(it, File(guarda, it.name)) }
                mover(File(novo, "banco/$BANCO"), oficial)
            }
            fase("mover_pastas") {
                for (pasta in PASTAS) {
                    mover(File(base.filesDir, pasta), File(antigo, pasta))
                    mover(File(novo, pasta), File(base.filesDir, pasta))
                }
            }
            fase("conferir_final_pastas") {
                PASTAS.forEach { check(listar(File(base.filesDir, it)) == lista.arquivos.getValue(it)) { "$it não confere no fim" } }
            }
            fase("conferir_final_hash_banco") { conferirBanco(oficial, lista) }
            mover(aplicando, conferindo)
            // M11: o Room dentro de attachBaseContext, com getApplicationContext() nulo.
            val banco = fase("room_abrir_e_migrar") {
                Bancos.abrirV2(base, BANCO, fabrica = FabricaQueNaoApaga { error("banco danificado") })
                    .also { it.openHelper.writableDatabase }
            }
            fase("room_quick_check") {
                quickCheck = Bancos.consultar(banco.openHelper.writableDatabase, "PRAGMA quick_check(1)")
            }
            fase("room_leitura_dao") { contagem = banco.dao().contar() }
            versao = banco.openHelper.writableDatabase.version
            fase("room_checkpoint_e_fechar") { checkpoint = Bancos.fecharNumArquivoSo(banco) }
            mover(conferindo, File(raiz, "aplicado"))
        }
        val totalUs = (System.nanoTime() - inicio) / 1000
        val conferencia = fases.filterKeys { it.startsWith("room") }.values.sum()
        Registro.gravar(
            base, "M4",
            mapOf(
                "banco_entrou_como" to modo, "resultado" to resultado, "total_ms" to totalUs / 1000,
                "troca_ms" to (totalUs - conferencia) / 1000, "room_ms" to conferencia / 1000, "fases_us" to fases,
                "applicationContext_nulo" to (base.applicationContext == null), "quick_check" to quickCheck,
                "checkpoint" to checkpoint, "linhas" to contagem, "versao" to versao,
                "ligado_ha_ms" to android.os.SystemClock.elapsedRealtime(),
                "sobrou_em_databases" to oficial.parentFile!!.list()!!.filter { it.startsWith(BANCO) }.sorted(),
            ),
        )
    }

    /** Renomeação durável da spec: destino e origem são sincronizados antes do passo seguinte. */
    private fun mover(de: File, para: File) {
        Files.move(de.toPath(), para.toPath(), ATOMIC_MOVE)
        Disco.sincronizarPorCanal(para.parentFile!!)
        if (de.parentFile != para.parentFile) Disco.sincronizarPorCanal(de.parentFile!!)
    }

    private fun conferirBanco(arquivo: File, lista: Lista) {
        check(arquivo.length() == lista.tamanhoBanco && sha256(arquivo) == lista.shaBanco) { "banco não confere" }
    }

    private fun listar(pasta: File): Map<String, Long> =
        pasta.walkTopDown().filter { it.isFile }.associate { it.relativeTo(pasta).path to it.length() }

    private fun sha256(arquivo: File): String {
        val resumo = MessageDigest.getInstance("SHA-256")
        val bloco = ByteArray(1 shl 18)
        arquivo.inputStream().use { entrada ->
            while (true) {
                val lidos = entrada.read(bloco)
                if (lidos < 0) break
                resumo.update(bloco, 0, lidos)
            }
        }
        return resumo.digest().joinToString("") { "%02x".format(it) }
    }

    // ---- M8 ----

    fun medirPreparo(context: Context) {
        val destino = Controle.arquivo(context, "m8")
        val origens = PASTAS.map { File(context.filesDir, it) } + Controle.arquivo(context, "mestre_v2.db")
        repeat(5) { rodada ->
            for (modo in listOf("sem_fsync", "fsync_por_arquivo", "fsync_em_lote_no_fim")) {
                destino.deleteRecursively()
                descarregarCache()
                var bytes = 0L
                var arquivos = 0
                val ns = Disco.medir {
                    val gravados = mutableListOf<File>()
                    for (origem in origens) origem.walkTopDown().filter { it.isFile }.forEach { arquivo ->
                        val copia = File(destino, origem.name + "/" + arquivo.relativeTo(origem).path.ifEmpty { "banco" })
                        copiar(arquivo, copia, sincronizar = modo == "fsync_por_arquivo")
                        gravados += copia
                        bytes += arquivo.length()
                        arquivos++
                    }
                    if (modo == "fsync_em_lote_no_fim") {
                        gravados.forEach { f -> FileOutputStream(f, true).use { it.fd.sync() } }
                    }
                    if (modo != "sem_fsync") destino.walkBottomUp().filter { it.isDirectory }.forEach(Disco::sincronizarPorCanal)
                }
                Registro.gravar(
                    context, "M8",
                    mapOf("rodada" to rodada + 1, "modo" to modo, "ms" to ns / 1_000_000, "arquivos" to arquivos, "mb" to (bytes shr 20)),
                )
            }
        }
        destino.deleteRecursively()
    }

    /** Leva ao disco o que o preparo deixou pendente, para não pesar na medição seguinte. */
    private fun descarregarCache() { Runtime.getRuntime().exec(arrayOf("sync")).waitFor() }

    private fun copiar(de: File, para: File, sincronizar: Boolean) {
        para.parentFile!!.mkdirs()
        de.inputStream().use { entrada ->
            FileOutputStream(para).use { saida ->
                entrada.copyTo(saida, 1 shl 16)
                if (sincronizar) saida.fd.sync()
            }
        }
    }

    fun limpar(context: Context) {
        Portao.raiz(context).deleteRecursively()
        PASTAS.forEach { File(context.filesDir, it).deleteRecursively() }
        Bancos.apagar(context.getDatabasePath(BANCO))
        Controle.arquivo(context, "x").parentFile!!.deleteRecursively()
    }
}
