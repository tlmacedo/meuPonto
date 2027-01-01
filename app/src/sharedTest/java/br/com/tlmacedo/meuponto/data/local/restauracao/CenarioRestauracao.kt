package br.com.tlmacedo.meuponto.data.local.restauracao

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.MessageDigest

internal fun sha256De(arquivo: File): String =
    MessageDigest.getInstance("SHA-256").digest(arquivo.readBytes()).joinToString("") { "%02x".format(it) }

/** Caminho relativo → SHA-256 do arquivo, ou "pasta". As pastas entram para uma pasta vazia movida não passar despercebida. */
internal fun retratoDe(raiz: File): Map<String, String> =
    raiz.walkTopDown().onEnter { !Files.isSymbolicLink(it.toPath()) }.filter { it != raiz }.associate {
        it.relativeTo(raiz).path to when {
            Files.isSymbolicLink(it.toPath()) -> "link"
            Files.isDirectory(it.toPath(), LinkOption.NOFOLLOW_LINKS) -> "pasta"
            else -> sha256De(it)
        }
    }.toSortedMap()

/** Só os arquivos, sem o caminho: prova que nada foi apagado, esteja onde estiver. */
internal fun conteudosDe(raiz: File): List<String> = retratoDe(raiz).values.filter { it != "pasta" }.sorted()

/** O processo morreu aqui. `Error`, para nenhum tratamento de `Exception` confundir com recusa do sistema. */
internal class QuedaSimulada : Error("queda simulada")

internal enum class TipoOperacao { MOVER, SINCRONIZAR, CONFERIR }

/** [origem] só existe em [TipoOperacao.MOVER]; [alvo] é o destino ou a pasta sincronizada. */
internal data class Operacao(val tipo: TipoOperacao, val origem: File?, val alvo: File?) {
    override fun toString() = "$tipo ${origem?.let { "${it.parentFile!!.name}/${it.name} -> " }.orEmpty()}" +
        alvo?.let { "${it.parentFile!!.name}/${it.name}" }.orEmpty()
}

internal enum class Falha { CAIR_ANTES, CAIR_DEPOIS, RECUSAR, FALTAR_MEMORIA }

/**
 * O que uma queda de energia desfaria: a renomeação ainda não confirmada por sincronização. Atravessa partidas, porque o
 * disco atravessa. [violacoes] acusa a segunda renomeação feita com uma pendente, que o modelo proíbe (spec §4).
 */
internal class Energia {
    private val porSincronizar = mutableSetOf<File>()
    private var ultima: Pair<File, File>? = null
    val violacoes = mutableListOf<String>()

    fun moveu(operacao: Operacao) {
        if (porSincronizar.isNotEmpty()) violacoes += "$operacao com $porSincronizar por sincronizar"
        ultima = operacao.origem!! to operacao.alvo!!
        porSincronizar += listOf(operacao.alvo.parentFile!!, operacao.origem.parentFile!!)
    }

    fun sincronizou(pasta: File) {
        porSincronizar -= pasta
    }

    /** Desfaz a renomeação sem confirmação, se houver. `true` se desfez. */
    fun cair(): Boolean {
        val (origem, destino) = ultima?.takeIf { porSincronizar.isNotEmpty() } ?: return false
        check(destino.renameTo(origem)) { "a queda de energia simulada não conseguiu desfazer" }
        porSincronizar.clear()
        ultima = null
        return true
    }
}

/**
 * Disco real com um ponto de falha em cada chamada ao sistema e na conferência do banco. Depois de uma queda o disco
 * fica "morto": toda chamada seguinte lança sem efeito, porque o processo de verdade já não existiria.
 *
 * Por padrão a sincronização não chama o sistema (são dezenas de milhares nas varreduras). Com [sincronizaDeVerdade] cada
 * operação é a do [DiscoDoSistema] inteira, e a falha entra depois de ela voltar (queda) ou no lugar dela (recusa).
 */
internal class DiscoDeTeste(
    val energia: Energia = Energia(),
    private val sincronizaDeVerdade: Boolean = false,
    private val aoOperar: (Operacao) -> Unit = {},
    private val falha: (indice: Int, operacao: Operacao) -> Falha? = { _, _ -> null }
) : DiscoDoSistema() {

    val operacoes = mutableListOf<Operacao>()
    var falhou = false
        private set
    private var morto = false

    override fun mover(origem: File, destino: File) = ponto(Operacao(TipoOperacao.MOVER, origem, destino)) {
        super.mover(origem, destino)
        energia.moveu(it)
    }

    override fun sincronizarPasta(pasta: File) = ponto(Operacao(TipoOperacao.SINCRONIZAR, null, pasta)) {
        if (sincronizaDeVerdade) super.sincronizarPasta(pasta)
        else if (!pasta.isDirectory) throw IOException("não é pasta: $pasta")
        energia.sincronizou(pasta)
    }

    fun conferindo(conferir: () -> ResultadoDaConferencia): ResultadoDaConferencia =
        ponto(Operacao(TipoOperacao.CONFERIR, null, null)) { conferir() }

    override fun criarPasta(pasta: File) = throw AssertionError("a aplicação não cria pasta")
    override fun apagarTudo(alvo: File): Boolean = throw AssertionError("a aplicação não apaga nada")

    private fun <R> ponto(operacao: Operacao, acao: (Operacao) -> R): R {
        if (morto) throw QuedaSimulada()
        val indice = operacoes.size
        operacoes += operacao
        aoOperar(operacao)
        val agora = falha(indice, operacao)
        if (agora != null) falhou = true
        when (agora) {
            null -> return acao(operacao)
            Falha.RECUSAR -> throw IOException("recusa simulada")
            Falha.FALTAR_MEMORIA -> throw OutOfMemoryError("falta de memória simulada")
            Falha.CAIR_ANTES -> Unit
            Falha.CAIR_DEPOIS -> acao(operacao)
        }
        morto = true
        throw QuedaSimulada()
    }
}

/**
 * Cenário comum da aplicação na abertura, com arquivos reais em [raiz]. Estado antigo no lugar oficial e pacote na pasta
 * do estado pedido.
 *
 * [auxiliaresAntigos] `-wal` de 0 byte e `-shm` é o que o aparelho do dono deixa depois de fechar o banco; os três de uma
 * vez dão o maior número de renomeações. [pastas] separadas servem ao teste no Android, em que os três lugares não têm uma
 * raiz comum que possa ser do teste.
 */
internal class CenarioRestauracao(
    val raiz: File,
    val tipo: TipoPacote = TipoPacote.COMPLETO,
    private val comPastasAntigas: Boolean = true,
    private val auxiliaresAntigos: Map<String, String> = mapOf("-wal" to "", "-journal" to "journal-antigo", "-shm" to "shm-antigo"),
    private val gravarBancoAntigo: (File) -> Unit = { it.writeText("banco-antigo") },
    private val gravarBancoNovo: (File) -> Unit = { it.writeText("banco-novo") },
    val pastas: PastasRestauracao = PastasRestauracao(
        banco = File(raiz, "databases/meuponto.db"),
        arquivos = File(raiz, "files"),
        trabalho = File(raiz, "no_backup/restauracao_local")
    )
) {
    private val lugares = mapOf(
        "databases" to pastas.banco.parentFile!!, "files" to pastas.arquivos, "no_backup" to pastas.trabalho.parentFile!!
    )
    val energia = Energia()

    init {
        gravar(pastas.banco, gravarBancoAntigo)
        auxiliaresAntigos.forEach { (sufixo, texto) -> File(pastas.banco.path + sufixo).writeText(texto) }
        // De biblioteca: mora ao lado do banco e nunca pode ser tocado.
        gravar(File(pastas.banco.parentFile, "biblioteca.db")) { it.writeText("biblioteca") }
        pastas.arquivos.mkdirs()
        gravar(File(pastas.arquivos, ".trash/lixo.jpg")) { it.writeText("lixo") }
        if (comPastasAntigas) {
            gravar(File(pastas.arquivos, "comprovantes/atual.jpg")) { it.writeText("foto-atual") }
            File(pastas.arquivos, "logos").mkdirs()
            gravar(File(pastas.arquivos, "chamados/c.txt")) { it.writeText("chamado-atual") }
            gravar(File(pastas.arquivos, "datastore/p.preferences_pb")) { it.writeText("preferencias-atuais") }
        }
        pastas.trabalho.parentFile!!.mkdirs()
    }

    /** Pacote inteiro em [estado], como o preparo deixa. `aplicando/` assim é a queda antes do primeiro item. */
    fun montar(estado: EstadoRestauracao, app: Int = APP, userVersion: Int = VERSAO): CenarioRestauracao {
        val novo = pastas.novo(estado)
        val banco = File(novo, "banco/meuponto.db")
        gravar(banco, gravarBancoNovo)
        if (tipo == TipoPacote.COMPLETO) {
            gravar(File(novo, "comprovantes/2026/nova foto.jpg")) { it.writeText("foto-do-backup") }
            gravar(File(novo, "logos/l.png")) { it.writeText("logo-do-backup") }
            // Pacote completo cria vazia a pasta que não veio (spec §6, passo 9).
            File(novo, "chamados").mkdirs()
            gravar(File(novo, "datastore/p.preferences_pb")) { it.writeText("preferencias-do-backup") }
            gravar(File(novo, "datastore/migracoes/m.preferences_pb")) { it.writeText("migracoes-do-backup") }
        }
        File(pastas.antigo(estado), "banco").mkdirs()
        pastas.lista(estado).writeText(
            ListaDoPacote(
                tipo, app, BancoDaLista(banco.length(), sha256De(banco), userVersion),
                novo.walkTopDown().filter { it.isFile && it != banco }.associate { it.relativeTo(novo).path to it.length() },
                setOf(AcaoAoConcluir.ONBOARDING_CONCLUIDO)
            ).comoTexto()
        )
        return this
    }

    /** Os caminhos começam sempre por `databases/`, `files/` ou `no_backup/`, estejam onde estiverem as [pastas]. */
    fun retrato(): Map<String, String> = lugares.flatMap { (nome, pasta) ->
        retratoDe(pasta).map { (caminho, conteudo) -> "$nome/$caminho" to conteudo } + (nome to "pasta")
    }.toMap().toSortedMap()

    /** Apaga só o que este cenário criou. */
    fun apagar() {
        (lugares.values + raiz).forEach { it.deleteRecursively() }
    }

    /**
     * A árvore inteira que uma aplicação sem falha deixa, calculada a partir do [retrato] com o pacote em [estado]: o
     * novo no lugar oficial e o antigo, inteiro, em `aplicado/antigo/`.
     */
    fun aplicadoAPartirDe(retrato: Map<String, String>, estado: EstadoRestauracao): Map<String, String> {
        val trabalho = "no_backup/restauracao_local"
        val trocadas = if (tipo == TipoPacote.COMPLETO) listOf("comprovantes", "logos", "chamados", "datastore") else emptyList()
        return retrato.mapKeys { (caminho, _) ->
            val dentro = caminho.removePrefix("$trabalho/${estado.pasta}/")
            val pastaNova = trocadas.find { dentro == "novo/$it" || dentro.startsWith("novo/$it/") }
            val pastaAntiga = trocadas.find { caminho == "files/$it" || caminho.startsWith("files/$it/") }
            when {
                dentro == "novo/banco/meuponto.db" -> "databases/meuponto.db"
                dentro != caminho && pastaNova != null -> "files/" + dentro.removePrefix("novo/")
                dentro != caminho -> "$trabalho/aplicado/$dentro"
                caminho == "$trabalho/${estado.pasta}" -> "$trabalho/aplicado"
                caminho.startsWith("databases/meuponto.db") -> "$trabalho/aplicado/antigo/banco/" + caminho.removePrefix("databases/")
                pastaAntiga != null -> "$trabalho/aplicado/antigo/" + caminho.removePrefix("files/")
                else -> caminho
            }
        }.toSortedMap()
    }

    /** Uma partida do app. O processo é novo a cada chamada; o disco e o que falta confirmar nele são os mesmos. */
    fun partida(
        disco: DiscoDeTeste = disco(),
        app: Int = APP,
        versao: Int = VERSAO,
        conferir: () -> ResultadoDaConferencia = { ResultadoDaConferencia.Passou }
    ): ResultadoDaPartida = aplicarRestauracaoPendente(pastas, app, versao, disco) { disco.conferindo(conferir) }

    fun disco(aoOperar: (Operacao) -> Unit = {}, falha: (Int, Operacao) -> Falha? = { _, _ -> null }) =
        DiscoDeTeste(energia, false, aoOperar, falha)

    /** As operações do sistema inteiras, com uma falha injetada no ponto [indice]. */
    fun discoReal(indice: Int, falha: Falha) = DiscoDeTeste(energia, sincronizaDeVerdade = true) { i, _ -> falha.takeIf { i == indice } }

    /** Uma partida com o [DiscoDoSistema] que o app usa, sem nada do teste no caminho. */
    fun partidaNoDiscoDoSistema(conferir: () -> ResultadoDaConferencia): ResultadoDaPartida =
        aplicarRestauracaoPendente(pastas, APP, VERSAO, DiscoDoSistema(), conferir)

    /** O estado que está no disco agora, pelo nome. */
    fun estadoNoDisco(): String? = pastas.trabalho.list()?.singleOrNull()

    companion object {
        const val APP = 41
        const val VERSAO = 80

        fun gravar(arquivo: File, acao: (File) -> Unit) {
            arquivo.parentFile!!.mkdirs()
            acao(arquivo)
        }
    }
}
