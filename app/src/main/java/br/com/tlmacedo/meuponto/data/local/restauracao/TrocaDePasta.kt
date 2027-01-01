package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** Deduzida do disco, nunca gravada (spec §7.3). Uma pasta vazia existe, e um arquivo no lugar dela também. */
internal sealed interface EtapaDaPasta {
    /** P0: a antiga ainda no lugar. */
    data object Intacta : EtapaDaPasta

    /** P0 em aparelho que nunca usou a pasta. */
    data object NaoExistia : EtapaDaPasta

    /** P1: a antiga já está em `antigo/` e o lugar está livre. */
    data object Guardada : EtapaDaPasta

    /**
     * P1, só `datastore`: uma biblioteca recriou a pasta no processo que ficou vivo depois de uma Parada. O que está no
     * lugar não é a antiga (já guardada) nem a nova (ainda no pacote). Vai para [nome], dentro de `antigo/`.
     */
    data class Recriada(val nome: String) : EtapaDaPasta

    /** P2: a nova está no lugar e confere. */
    data object Trocada : EtapaDaPasta

    /** Todo o resto: Parada, nada é movido. */
    data class ForaDaSequencia(val detalhe: String) : EtapaDaPasta
}

private const val PREFIXO_RECRIADA = "datastore-recriada-"
private val NOME_RECRIADA = Regex("$PREFIXO_RECRIADA[1-9][0-9]*")

/** Número a partir de 1, sem zero à esquerda. Outro nome parecido não foi este app que criou. */
internal fun ehRecriada(nome: String): Boolean = nome.matches(NOME_RECRIADA)

private fun noPacote(pastas: PastasRestauracao, item: ItemRestaurado) = File(pastas.novo(APLICANDO), item.pasta)
private fun guardada(pastas: PastasRestauracao, item: ItemRestaurado) = File(pastas.antigo(APLICANDO), item.pasta)
private fun oficial(pastas: PastasRestauracao, item: ItemRestaurado) = File(pastas.arquivos, item.pasta)

/**
 * O primeiro número livre, contado no disco na hora de mover. Não é guardado: depois de uma queda, ou a pasta já foi
 * movida e ocupa o nome, ou não foi e o mesmo nome está livre.
 */
private fun proximaRecriada(pastas: PastasRestauracao): String =
    generateSequence(1) { it + 1 }.map { "$PREFIXO_RECRIADA$it" }.first { !existe(File(pastas.antigo(APLICANDO), it)) }

/** Lê em que ponto da troca a pasta do [item] está. [confere] só é chamada quando a nova já saiu do pacote. */
internal fun lerEtapaDaPasta(pastas: PastasRestauracao, item: ItemRestaurado, confere: () -> Boolean): EtapaDaPasta {
    val nova = existe(noPacote(pastas, item))
    val noLugar = existe(oficial(pastas, item))
    val antiga = existe(guardada(pastas, item))
    return when {
        nova && !antiga -> if (noLugar) EtapaDaPasta.Intacta else EtapaDaPasta.NaoExistia
        nova && !noLugar -> EtapaDaPasta.Guardada
        nova && item == ItemRestaurado.DATASTORE -> EtapaDaPasta.Recriada(proximaRecriada(pastas))
        !nova && noLugar && confere() -> EtapaDaPasta.Trocada
        else -> EtapaDaPasta.ForaDaSequencia(textoTecnico("${item.pasta}: nova=$nova oficial=$noLugar antiga=$antiga"))
    }
}

/** A única renomeação que a [etapa] permite, ou nula se a pasta já está trocada. */
internal fun renomeacaoDaPasta(pastas: PastasRestauracao, item: ItemRestaurado, etapa: EtapaDaPasta): Renomeacao? = when (etapa) {
    EtapaDaPasta.Intacta -> Renomeacao(oficial(pastas, item), guardada(pastas, item))
    EtapaDaPasta.NaoExistia, EtapaDaPasta.Guardada -> Renomeacao(noPacote(pastas, item), oficial(pastas, item))
    is EtapaDaPasta.Recriada -> Renomeacao(oficial(pastas, item), File(pastas.antigo(APLICANDO), etapa.nome))
    EtapaDaPasta.Trocada, is EtapaDaPasta.ForaDaSequencia -> null
}

/**
 * A pasta do lugar oficial é a do pacote? Todo arquivo da lista presente, com o tamanho certo; arquivo a mais não é
 * falha. Em `datastore` o tamanho não conta: uma biblioteca pode ter regravado um deles durante uma Parada.
 */
internal fun pastaNoLugarConfere(pastas: PastasRestauracao, item: ItemRestaurado, esperados: Map<String, Long>): Boolean {
    val pasta = oficial(pastas, item)
    return ehPasta(pasta) && esperados.all { (caminho, tamanho) ->
        val achado = tamanhoDoArquivo(File(pasta, caminho))
        if (item == ItemRestaurado.DATASTORE) achado != null else achado == tamanho
    }
}

/** A pasta do pacote tem exatamente os arquivos da lista? Aqui arquivo a mais também é defeito: ninguém mais escreve ali. */
internal fun pastaDoPacoteConfere(pasta: File, esperados: Map<String, Long>): Boolean = ehPasta(pasta) && tamanhosEm(pasta) == esperados

/** Tamanho de um arquivo comum, ou nulo se ele não existe ou é outra coisa. Lança quando não dá para saber. */
internal fun tamanhoDoArquivo(arquivo: File): Long? = try {
    Files.readAttributes(arquivo.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        .takeIf { it.isRegularFile }?.size()
} catch (_: NoSuchFileException) {
    null
}

/** Caminho relativo → tamanho, numa passada só: são milhares de fotos e isto roda com o app fechado. */
internal fun tamanhosEm(pasta: File): Map<String, Long> {
    val raiz = pasta.toPath()
    val achados = HashMap<String, Long>()
    Files.walkFileTree(raiz, object : SimpleFileVisitor<Path>() {
        override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
            if (!attrs.isRegularFile) throw IOException(textoTecnico("o pacote tem algo que não é arquivo nem pasta"))
            achados[raiz.relativize(file).joinToString("/")] = attrs.size()
            return FileVisitResult.CONTINUE
        }
    })
    return achados
}
