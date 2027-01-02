package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.DirectoryIteratorException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes

/** A renomeação já aconteceu e aparece no disco; só a sincronização foi recusada pelo sistema (spec §7.3). */
internal class SincronizacaoRecusadaException(pasta: File, causa: Exception) :
    IOException(textoTecnico("sincronização recusada: ${pasta.name}"), causa)

/** Trocável nos testes: cada operação é um ponto de queda e de recusa. */
internal interface OperacoesDisco {
    /**
     * Atômica; nunca copia. Recusa qualquer destino que já exista, porque o sistema o substituiria sem erro (spec §7.3).
     * Depois sincroniza destino e origem. Lança com o motivo; [SincronizacaoRecusadaException] diz que a renomeação já
     * aconteceu e só a sincronização foi recusada.
     */
    fun renomear(origem: File, destino: File)

    /** Cria [pasta] e as que faltarem acima dela; já existir não é erro. Lança se não conseguir. */
    fun criarPasta(pasta: File)

    /** Apaga [alvo] com tudo dentro, sem seguir links. `true` só se nada sobrou. */
    fun apagarTudo(alvo: File): Boolean

    /** Força a ida ao disco do conteúdo de [arquivo]. Lança se o sistema recusar. */
    fun sincronizarArquivo(arquivo: File)

    /** Força a ida ao disco das entradas de [pasta] (o que foi criado, renomeado ou removido nela). Lança se recusada. */
    fun sincronizarPasta(pasta: File)
}

/** As operações de verdade. Aberta para os testes interceptarem cada chamada ao sistema, inclusive dentro de [renomear]. */
internal open class DiscoDoSistema : OperacoesDisco {

    /** Só a chamada ao sistema, sem conferir nem sincronizar. Lança com o motivo, ao contrário de `File.renameTo`. */
    protected open fun mover(origem: File, destino: File) {
        Files.move(origem.toPath(), destino.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    final override fun renomear(origem: File, destino: File) {
        // O sistema não faz esta defesa: arquivo sobre arquivo e pasta sobre pasta vazia substituem o destino (M3).
        if (existe(destino)) throw FileAlreadyExistsException(destino.path)
        mover(origem, destino)
        for (pasta in listOfNotNull(destino.absoluteFile.parentFile, origem.absoluteFile.parentFile).distinct()) {
            try {
                sincronizarPasta(pasta)
            } catch (e: Exception) {
                throw SincronizacaoRecusadaException(pasta, e)
            }
        }
    }

    override fun criarPasta(pasta: File) {
        Files.createDirectories(pasta.toPath())
    }

    override fun apagarTudo(alvo: File): Boolean = try {
        if (existe(alvo)) Files.walkFileTree(alvo.toPath(), ApagaTudo)
        !existe(alvo)
    } catch (_: IOException) {
        // Recusa no meio: o que sobrou continua lá e quem chama decide. Repetir termina o serviço.
        false
    }

    override fun sincronizarArquivo(arquivo: File) {
        FileChannel.open(arquivo.toPath(), StandardOpenOption.WRITE).use { it.force(true) }
    }

    /** `FileChannel.force` em pasta é aceito em `no_backup/`, `files/` e `databases/` (M1). */
    override fun sincronizarPasta(pasta: File) {
        FileChannel.open(pasta.toPath(), StandardOpenOption.READ).use { it.force(true) }
    }

    private object ApagaTudo : SimpleFileVisitor<Path>() {
        override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
            Files.delete(file)
            return FileVisitResult.CONTINUE
        }

        override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
            if (exc != null) throw exc
            Files.delete(dir)
            return FileVisitResult.CONTINUE
        }
    }
}

/**
 * `true` só quando o sistema CONFIRMA que [arquivo] não existe. `File.exists() == false` não serve de prova: é também o
 * que ele devolve quando não dá para olhar (sem permissão, erro de leitura). Na dúvida, `false`.
 */
internal fun comprovadamenteAusente(arquivo: File): Boolean =
    Files.notExists(arquivo.toPath(), LinkOption.NOFOLLOW_LINKS)

/**
 * O nome existe? Pasta vazia, arquivo de 0 byte e arquivo no lugar de pasta existem (spec §7.3). Lança quando não dá
 * para saber: "não dá para ver" não é "não existe".
 */
internal fun existe(arquivo: File): Boolean = when {
    comprovadamenteAusente(arquivo) -> false
    Files.exists(arquivo.toPath(), LinkOption.NOFOLLOW_LINKS) -> true
    else -> throw IOException(textoTecnico("não dá para ver: ${arquivo.name}"))
}

/** Pasta de verdade, sem seguir link. Lança quando não dá para saber. */
internal fun ehPasta(arquivo: File): Boolean =
    existe(arquivo) && Files.isDirectory(arquivo.toPath(), LinkOption.NOFOLLOW_LINKS)

/** Remove [pasta] só se estiver vazia: com algo dentro o sistema recusa, e um preparo que começou nunca é atingido. */
internal fun removerSeVazia(pasta: File): Boolean = try {
    Files.deleteIfExists(pasta.toPath())
    true
} catch (_: IOException) {
    false
}

/** O que há em [pasta]. Lança se ela não puder ser listada, em vez do `null` de `File.listFiles`. */
internal fun listar(pasta: File): List<File> = try {
    Files.newDirectoryStream(pasta.toPath()).use { entradas -> entradas.map { it.toFile() } }
} catch (e: DirectoryIteratorException) {
    throw IOException(e)
}
