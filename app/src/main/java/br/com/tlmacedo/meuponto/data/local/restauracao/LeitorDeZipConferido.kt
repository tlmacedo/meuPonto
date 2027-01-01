package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import br.com.tlmacedo.meuponto.domain.usecase.backup.exigirNoBackup
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

private const val TAMANHO_DO_REGISTRO_FINAL = 22
private const val MAIOR_COMENTARIO = 0xFFFF

/** Com este valor a quantidade de verdade está no registro do ZIP64. */
private const val QUANTIDADE_NO_ZIP64 = 0xFFFF

/**
 * Lê um ZIP em sequência e confere o fim dele (C-122, spec §6.1). O `ZipInputStream` não exige o índice do fim: um
 * arquivo cortado entre duas entradas termina sem erro, e as fotos seguintes faltariam em silêncio.
 *
 * O CRC de cada entrada é conferido pelo próprio `ZipInputStream`, que lança no fim da leitura dela.
 *
 * Não fecha [origem]: quem abriu fecha.
 */
internal class LeitorDeZipConferido(origem: InputStream) {

    private val fluxo = FluxoComCauda(origem, TAMANHO_DO_REGISTRO_FINAL + MAIOR_COMENTARIO)
    private val zip = ZipInputStream(fluxo.buffered())
    private var quantas = 0

    /** A próxima entrada, ou nulo **depois** de conferir que o arquivo terminou inteiro. Falha se ele está cortado. */
    fun proxima(): ZipEntry? {
        val entrada = zip.nextEntry
        if (entrada != null) quantas++ else exigirNoBackup(terminouInteiro()) { TextoBackupLocal.PACOTE_CORTADO.texto() }
        return entrada
    }

    /** Conteúdo da entrada atual, como em `InputStream.read`. */
    fun ler(bloco: ByteArray): Int = zip.read(bloco)

    private fun terminouInteiro(): Boolean {
        val cauda = fluxo.consumirAteOFim()
        fun numero(posicao: Int) = (cauda[posicao].toInt() and 0xFF) or ((cauda[posicao + 1].toInt() and 0xFF) shl 8)
        // O comentário informado tem de acabar junto com o arquivo: é o que separa o registro de bytes parecidos.
        val inicio = (cauda.size - TAMANHO_DO_REGISTRO_FINAL downTo 0).firstOrNull { i ->
            cauda[i] == 'P'.code.toByte() && cauda[i + 1] == 'K'.code.toByte() && cauda[i + 2].toInt() == 5 &&
                cauda[i + 3].toInt() == 6 && i + TAMANHO_DO_REGISTRO_FINAL + numero(i + 20) == cauda.size
        } ?: return false
        val informadas = numero(inicio + 10)
        return informadas == QUANTIDADE_NO_ZIP64 || informadas == quantas
    }
}

/** Guarda os últimos [limite] bytes que passaram por aqui. */
private class FluxoComCauda(origem: InputStream, private val limite: Int) : FilterInputStream(origem) {

    private var cauda = ByteArray(0)

    override fun read(): Int {
        val um = ByteArray(1)
        return if (read(um, 0, 1) < 0) -1 else um[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val lidos = super.read(b, off, len)
        if (lidos > 0) {
            val doBloco = minOf(lidos, limite)
            val daCauda = minOf(cauda.size, limite - doBloco)
            cauda = cauda.copyOfRange(cauda.size - daCauda, cauda.size) + b.copyOfRange(off + lidos - doBloco, off + lidos)
        }
        return lidos
    }

    override fun markSupported() = false

    fun consumirAteOFim(): ByteArray {
        val bloco = ByteArray(64 * 1024)
        while (read(bloco) >= 0) Unit
        return cauda
    }
}
