package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** O que o pacote traz. Em [SO_BANCO] as quatro pastas do aparelho são preservadas. */
internal enum class TipoPacote { COMPLETO, SO_BANCO }

/** Ações que só rodam com `aplicado/` (spec §7.6). [soBanco]: só faz sentido em pacote só com o banco. */
internal enum class AcaoAoConcluir(val nome: String, val soBanco: Boolean) {
    ONBOARDING_CONCLUIDO("onboarding_concluido", false),
    LIMPAR_REFERENCIAS("limpar_referencias", true),
    REFAZER_RECALCULOS("refazer_recalculos", true)
}

internal data class BancoDaLista(val tamanho: Long, val sha256: String, val userVersion: Int)

/**
 * O único arquivo de controle da restauração (spec §6.2): diz o que tem de estar no pacote. Escrita uma vez, no preparo.
 *
 * As regras ficam no `init` para valerem igual na escrita e na leitura: o que não pode ser lido não chega a ser gravado.
 *
 * @property arquivos caminho dentro de `novo/` ("comprovantes/2026/a.jpg") → tamanho
 * @property criadoEm data do backup, só para o aviso de conclusão; nunca entra em decisão
 */
internal data class ListaDoPacote(
    val tipo: TipoPacote,
    val app: Int,
    val banco: BancoDaLista,
    val arquivos: Map<String, Long>,
    val aoConcluir: Set<AcaoAoConcluir>,
    val criadoEm: String? = null
) {
    init {
        require(app >= 0) { textoTecnico("app inválido") }
        require(banco.tamanho > 0 && banco.userVersion > 0 && banco.sha256.matches(SHA256)) { textoTecnico("banco inválido") }
        require(arquivos.values.all { it >= 0 }) { textoTecnico("tamanho negativo") }
        require(arquivos.keys.all(::caminhoSeguro)) { textoTecnico("caminho fora das quatro pastas") }
        require(criadoEm == null || (criadoEm.isNotEmpty() && criadoEm.none { it.isISOControl() })) { textoTecnico("data inválida") }
        if (tipo == TipoPacote.SO_BANCO) require(arquivos.isEmpty()) { textoTecnico("pastas em pacote só com o banco") }
        else require(aoConcluir.none { it.soBanco }) { textoTecnico("ação só de pacote com o banco") }
    }

    /** Os itens que este pacote troca, na ordem da troca. */
    val itens: List<ItemRestaurado>
        get() = if (tipo == TipoPacote.COMPLETO) ItemRestaurado.entries else listOf(ItemRestaurado.BANCO)

    /** Caminho dentro da pasta do [item] → tamanho. */
    fun arquivosDe(item: ItemRestaurado): Map<String, Long> = arquivos
        .filterKeys { it.startsWith("${item.pasta}/") }
        .mapKeys { (caminho, _) -> caminho.removePrefix("${item.pasta}/") }

    fun comoTexto(): String {
        val corpo = buildString {
            linha("formato", FORMATO)
            linha("tipo", tipo.name)
            linha("app", app)
            criadoEm?.let { linha("criadoEm", it) }
            aoConcluir.sorted().forEach { linha("aoConcluir", it.nome) }
            linha("banco", "${banco.tamanho};${banco.sha256};${banco.userVersion}")
            arquivos.toSortedMap().forEach { (caminho, tamanho) -> linha("arquivo", "${codificar(caminho)};$tamanho") }
            linha("total", arquivos.size)
        }
        return corpo + "fim=${sha256Hex(corpo.toByteArray())}\n"
    }
}

internal sealed interface LeituraDaLista {
    data class Lida(val lista: ListaDoPacote) : LeituraDaLista
    data class Ilegivel(val motivo: String) : LeituraDaLista
}

/** Nunca devolve uma lista pela metade: ou o arquivo está inteiro e dentro das regras, ou é [LeituraDaLista.Ilegivel]. */
internal fun lerListaDoPacote(arquivo: File): LeituraDaLista = try {
    LeituraDaLista.Lida(interpretar(arquivo.readBytes()))
} catch (e: IOException) {
    LeituraDaLista.Ilegivel(textoTecnico("lista não pôde ser lida: ${e.javaClass.simpleName}"))
} catch (_: IllegalArgumentException) {
    LeituraDaLista.Ilegivel(textoTecnico("lista cortada, alterada ou fora do formato"))
}

private const val FORMATO = 1
private val SHA256 = Regex("[0-9a-f]{64}")
private val NUMERO = Regex("0|[1-9][0-9]*")

/** Leitura em ordem fixa, a mesma da escrita: linha a mais, a menos ou fora do lugar é recusada. */
private fun interpretar(bytes: ByteArray): ListaDoPacote {
    val texto = String(bytes, Charsets.UTF_8)
    // Sem a última quebra de linha o arquivo foi cortado, mesmo que o resto confira.
    require(texto.endsWith("\n"))
    val inicioDoFim = texto.lastIndexOf('\n', texto.length - 2) + 1
    val corpo = texto.substring(0, inicioDoFim)
    require(texto.substring(inicioDoFim) == "fim=${sha256Hex(corpo.toByteArray())}\n")

    val linhas = ArrayDeque(corpo.removeSuffix("\n").split("\n"))
    fun proxima(campo: String): String? =
        linhas.firstOrNull()?.takeIf { it.startsWith("$campo=") }?.let { linhas.removeFirst().substring(campo.length + 1) }

    require(proxima("formato") == FORMATO.toString())
    val nomeDoTipo = proxima("tipo")
    val tipo = requireNotNull(TipoPacote.entries.find { it.name == nomeDoTipo })
    val app = numero(proxima("app")).paraInt()
    val criadoEm = proxima("criadoEm")
    val acoes = generateSequence { proxima("aoConcluir") }
        .map { nome -> requireNotNull(AcaoAoConcluir.entries.find { it.nome == nome }) }.toList()
    require(acoes.size == acoes.toSet().size)

    val banco = requireNotNull(proxima("banco")).split(";")
    require(banco.size == 3)

    val arquivos = LinkedHashMap<String, Long>()
    generateSequence { proxima("arquivo") }.forEach { valor ->
        val partes = valor.split(";")
        require(partes.size == 2)
        require(arquivos.put(decodificar(partes[0]), numero(partes[1])) == null)
    }
    require(numero(proxima("total")) == arquivos.size.toLong())
    require(linhas.isEmpty())
    return ListaDoPacote(
        tipo, app, BancoDaLista(numero(banco[0]), banco[1], numero(banco[2]).paraInt()), arquivos, acoes.toSet(), criadoEm
    )
}

private fun StringBuilder.linha(campo: String, valor: Any) {
    append(campo).append('=').append(valor).append('\n')
}

private fun numero(texto: String?): Long {
    require(texto != null && texto.matches(NUMERO))
    return requireNotNull(texto.toLongOrNull())
}

private fun Long.paraInt(): Int {
    require(this <= Int.MAX_VALUE)
    return toInt()
}

/** Só `<uma das quatro pastas>/<caminho>`, sem parte vazia, `.` ou `..`: nada aponta para fora de `novo/` ou de `files/`. */
private fun caminhoSeguro(caminho: String): Boolean {
    val partes = caminho.split('/')
    return partes.size >= 2 && ItemRestaurado.PASTAS.any { it.pasta == partes.first() } &&
        partes.none { it.isEmpty() || it == "." || it == ".." } && '\u0000' !in caminho &&
        // Nome que não sobrevive à ida e volta em UTF-8 (meio par substituto) nunca conferiria com o disco.
        String(caminho.toByteArray(), Charsets.UTF_8) == caminho
}

private fun semCodigo(letra: Char) = letra in 'a'..'z' || letra in 'A'..'Z' || letra in '0'..'9' || letra in "._-/"

/** Deixa a linha só com ASCII, sem `;`, `%` solto nem quebra de linha. */
private fun codificar(caminho: String): String = buildString {
    for (byte in caminho.toByteArray()) {
        val letra = (byte.toInt() and 0xFF).toChar()
        if (semCodigo(letra)) append(letra) else append('%').append("%02X".format(byte.toInt() and 0xFF))
    }
}

private fun decodificar(codificado: String): String {
    val bytes = ByteArrayOutputStream()
    var i = 0
    while (i < codificado.length) {
        if (codificado[i] == '%') {
            require(i + 2 < codificado.length)
            bytes.write(requireNotNull(codificado.substring(i + 1, i + 3).toIntOrNull(16)))
            i += 3
        } else {
            bytes.write(codificado[i].code)
            i++
        }
    }
    val caminho = bytes.toString("UTF-8")
    // Uma escrita só para cada caminho: qualquer outra forma não foi gravada por este app.
    require(codificar(caminho) == codificado)
    return caminho
}

internal fun sha256Hex(bytes: ByteArray): String = emHex(MessageDigest.getInstance("SHA-256").digest(bytes))

/** SHA-256 de [arquivo], lido em blocos: o banco pode ter dezenas de megabytes. */
internal fun sha256Hex(arquivo: File): String {
    val resumo = MessageDigest.getInstance("SHA-256")
    arquivo.inputStream().use { entrada ->
        val bloco = ByteArray(64 * 1024)
        while (true) {
            val lidos = entrada.read(bloco)
            if (lidos < 0) break
            resumo.update(bloco, 0, lidos)
        }
    }
    return emHex(resumo.digest())
}

private fun emHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
