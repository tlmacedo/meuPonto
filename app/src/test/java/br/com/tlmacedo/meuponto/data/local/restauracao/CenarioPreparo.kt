package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Disco real do preparo com um ponto de falha em cada operação, inclusive nas sincronizações dentro de `renomear`. As
 * sincronizações não chamam o sistema. Depois de uma queda o disco fica "morto": toda chamada seguinte lança.
 *
 * [aoOperar] recebe o nome da operação e o alvo.
 */
internal class DiscoDoPreparo(
    private val aoOperar: (String, File) -> Unit = { _, _ -> },
    private val falha: (indice: Int, operacao: String, alvo: File) -> Falha? = { _, _, _ -> null }
) : DiscoDoSistema() {

    val operacoes = mutableListOf<String>()
    var falhou = false
        private set
    private var morto = false

    override fun mover(origem: File, destino: File) = ponto("mover", destino) { super.mover(origem, destino) }
    override fun criarPasta(pasta: File) = ponto("criar", pasta) { super.criarPasta(pasta) }
    override fun sincronizarArquivo(arquivo: File) = ponto("sincronizar arquivo", arquivo) { check(arquivo.isFile) }
    override fun sincronizarPasta(pasta: File) = ponto("sincronizar pasta", pasta) { check(pasta.isDirectory) }

    /** A recusa de verdade não lança: devolve `false`. */
    override fun apagarTudo(alvo: File): Boolean = try {
        ponto("apagar", alvo) { super.apagarTudo(alvo) }
    } catch (_: IOException) {
        false
    }

    private fun <R> ponto(operacao: String, alvo: File, acao: () -> R): R {
        if (morto) throw QuedaSimulada()
        val indice = operacoes.size
        operacoes += "$operacao ${alvo.parentFile?.name}/${alvo.name}"
        aoOperar(operacao, alvo)
        val agora = falha(indice, operacao, alvo)
        if (agora != null) falhou = true
        when (agora) {
            null -> return acao()
            Falha.RECUSAR -> throw IOException("recusa simulada")
            Falha.FALTAR_MEMORIA -> throw OutOfMemoryError("falta de memória simulada")
            Falha.CAIR_ANTES -> Unit
            Falha.CAIR_DEPOIS -> acao()
        }
        morto = true
        throw QuedaSimulada()
    }
}

/** Estado oficial nos lugares de verdade do [context] e pacotes no formato do backup. */
internal class CenarioPreparo(val context: Context) {

    val pastas = PastasRestauracao.de(context)
    val marcador = MarcadorExclusaoConta(context)
    val noBackup: File = pastas.trabalho.parentFile!!
    val preparando = pastas.de(EstadoRestauracao.PREPARANDO)
    val pronto = pastas.de(EstadoRestauracao.PRONTO)

    /** Apaga tudo e põe o estado antigo no lugar. [gravarBanco] grava o banco oficial, com os auxiliares que quiser. */
    fun montar(gravarBanco: (File) -> Unit): CenarioPreparo {
        listOf(pastas.banco.parentFile!!, pastas.arquivos, noBackup, context.cacheDir).forEach {
            it.deleteRecursively()
            it.mkdirs()
        }
        gravarBanco(pastas.banco)
        gravar("comprovantes/atual.jpg", "foto-atual")
        gravar("datastore/p.preferences_pb", "preferencias-atuais")
        File(pastas.arquivos, "logos").mkdirs()
        gravar(".trash/lixo.jpg", "lixo")
        return this
    }

    private fun gravar(caminho: String, texto: String) = CenarioRestauracao.gravar(File(pastas.arquivos, caminho)) { it.writeText(texto) }

    /** Banco e pastas oficiais, por hash. O `-shm` fica de fora: só ler o banco já o muda. */
    fun oficial(): Map<String, String> =
        retratoDe(pastas.arquivos) + retratoDe(pastas.banco.parentFile!!).filterKeys { !it.endsWith("-shm") && !it.endsWith(".lck") }

    fun preparo(
        disco: OperacoesDisco = DiscoDoPreparo(),
        trava: TravaRestauracao = TravaRestauracao(),
        espacoLivre: (File) -> Long = { Long.MAX_VALUE / 4 },
        conferir: (File) -> ResultadoDaConferencia = { conferirDeVerdade(it) }
    ) = PreparoRestauracao(context, trava, marcador, disco, espacoLivre, conferir)

    fun conferirDeVerdade(banco: File, migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS) =
        conferirBancoNovo(context, VERSAO, banco.absolutePath, migracoes)

    /** Bytes de um banco real da versão anterior, criado do esquema versionado. Só ele faz o preparo migrar. */
    fun bancoAnterior(helper: MigrationTestHelper, linhas: Int): ByteArray {
        val nome = "anterior-${System.nanoTime()}"
        helper.createDatabase(nome, VERSAO - 1).use { BancosReais.preencher(it, "Do backup", linhas) }
        return context.getDatabasePath(nome).readBytes().also { context.deleteDatabase(nome) }
    }

    /** A abertura seguinte do app, com o disco e a conferência que o app usa. */
    fun abertura(app: Int = BuildConfig.VERSION_CODE, disco: OperacoesDisco = DiscoDoSistema()): ResultadoDaPartida =
        aplicarRestauracaoPendente(pastas, app, VERSAO, disco) { conferirDeVerdade(pastas.banco) }

    fun lista(estado: EstadoRestauracao): ListaDoPacote = (lerListaDoPacote(pastas.lista(estado)) as LeituraDaLista.Lida).lista

    companion object {
        val VERSAO = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
        const val BANCO = "database/meuponto.db"
        const val MANIFESTO = "manifest/backup_manifest.txt"
        const val TEXTO_DO_MANIFESTO = "backup_type=meuponto_full_zip\nversion=1\ndatabase=meuponto.db\n"

        fun fotos(): Map<String, ByteArray> = mapOf(
            "files/comprovantes/2026/nova foto.jpg" to "foto-do-backup".toByteArray(),
            "files/logos/l.png" to ByteArray(200_000) { (it * 31).toByte() },
            "datastore/migracoes.preferences_pb" to "migracoes-do-backup".toByteArray()
        )

        /** Pacote completo; [mudar] acrescenta, troca ou tira entradas antes de fechar. */
        fun pacote(banco: ByteArray, mudar: MutableMap<String, ByteArray>.() -> Unit = {}): ByteArray {
            val entradas = linkedMapOf(MANIFESTO to TEXTO_DO_MANIFESTO.toByteArray(), BANCO to banco)
            entradas += fotos()
            entradas.mudar()
            val saida = ByteArrayOutputStream()
            ZipOutputStream(saida).use { zip ->
                for ((nome, conteudo) in entradas) {
                    zip.putNextEntry(ZipEntry(nome))
                    zip.write(conteudo)
                    zip.closeEntry()
                }
            }
            return saida.toByteArray()
        }

        /** As migrações do app, com [acao] no lugar da última. */
        fun comUltimaMigracao(acao: (Migration, SupportSQLiteDatabase) -> Unit): Array<Migration> =
            MeuPontoDatabase.MIGRATIONS.map { real ->
                if (real.endVersion != VERSAO) real
                else object : Migration(real.startVersion, real.endVersion) {
                    override fun migrate(db: SupportSQLiteDatabase) = acao(real, db)
                }
            }.toTypedArray()

        fun chaveDa(resultado: Result<*>): ChaveTexto? = (resultado.exceptionOrNull() as? FalhaDominio)?.texto?.chave
    }
}
