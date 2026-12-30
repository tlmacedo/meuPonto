package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager.CheckpointResult
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import kotlin.coroutines.cancellation.CancellationException

/** Arquivos que o SQLite mantém ao lado do banco e que não podem sobrar ao lado do banco novo. */
internal val SUFIXOS_AUXILIARES = listOf("-wal", "-shm", "-journal")

/** Desfecho de [fecharBancoParaTroca]. */
internal enum class FechamentoBanco {
    /** Banco fechado e sem dado pendente em `-wal` nem `-journal`. */
    FECHADO_E_LIMPO,

    /** Checkpoint bloqueado por leitor ou escritor: o banco NÃO foi fechado. */
    OCUPADO,

    /** Banco fechado, mas sobrou dado em `-wal` ou `-journal`: nada pode ser apagado. */
    SOBROU_WAL
}

/**
 * Incorpora o WAL, fecha o banco e confere que não sobrou dado. É o fechamento que antecede qualquer
 * troca do arquivo do banco, usado pela restauração da nuvem e pela restauração local (C-122).
 *
 * Bloqueado (sem erro) = há leitor ou escritor ativo: desiste com o banco ainda aberto. Erro do
 * checkpoint que não seja "ocupado" (banco atual danificado, por exemplo) segue adiante, e a
 * conferência do WAL decide (regra que a nuvem já usava).
 *
 * O `close()` não garante que o WAL foi incorporado: apagar um WAL com dados os perderia. Por isso
 * só `-wal` e `-journal` contam como dado pendente; o `-shm` é só o índice do `-wal`.
 */
internal suspend fun fecharBancoParaTroca(
    dbFile: File,
    checkpoint: suspend () -> CheckpointResult,
    fecharBanco: () -> Unit
): FechamentoBanco {
    val resultado = checkpoint()
    if (!resultado.success && resultado.error == null) return FechamentoBanco.OCUPADO

    fecharBanco()

    val pendente = listOf("-wal", "-journal").any { File(dbFile.path + it).length() > 0L }
    return if (pendente) FechamentoBanco.SOBROU_WAL else FechamentoBanco.FECHADO_E_LIMPO
}

/**
 * Troca o banco pelo que está no pacote [zip] sem arriscar o atual. Usada pela restauração dos três
 * provedores de nuvem.
 *
 * 1. extrai o banco para um temporário na mesma pasta e o valida, com o banco em uso intocado;
 * 2. incorpora o WAL ([checkpoint]) e fecha o banco; se sobrar dado no WAL, desiste;
 * 3. copia banco e auxiliares; se qualquer cópia falhar, desiste;
 * 4. remove os auxiliares e renomeia o temporário sobre o banco (troca atômica, sem gastar espaço).
 *
 * O `.db` original nunca é apagado: se a troca falhar ele continua no lugar e só os auxiliares
 * voltam, também por rename.
 *
 * @throws RestauracaoNuvemException em qualquer falha, com a mensagem a ser mostrada ao usuário.
 */
internal suspend fun restaurarBancoDoZip(
    context: Context,
    zip: File,
    dbFile: File,
    checkpoint: suspend () -> CheckpointResult,
    fecharBanco: () -> Unit,
    copiar: (File, File) -> Unit = { origem, destino -> origem.copyTo(destino, overwrite = true) },
    apagar: (File) -> Boolean = File::delete,
    renomear: (File, File) -> Boolean = File::renameTo
) {
    val marca = System.currentTimeMillis()
    val temporario = File("${dbFile.path}.restore_tmp_$marca")
    var bancoFechado = false
    try {
        extrairBancoValidado(context, zip, temporario)

        // Ocupado (banco ainda aberto) e WAL pendente (banco já fechado) têm a mesma mensagem; o
        // que muda é bancoFechado, que só vira true depois de fecharBanco() devolver.
        val fechamento = fecharBancoParaTroca(dbFile, checkpoint) {
            fecharBanco()
            bancoFechado = true
        }
        if (fechamento != FechamentoBanco.FECHADO_E_LIMPO) {
            throw falha(context, R.string.backup_restauracao_banco_ocupado)
        }

        trocarBanco(context, dbFile, temporario, marca, copiar, apagar, renomear)
    } catch (e: Exception) {
        // Falha depois de fechar o banco: quem chamou precisa saber que o app tem de reiniciar.
        val falha = falhaDeRestauracaoNuvem(context, e)
        throw if (bancoFechado) RestauracaoNuvemException(falha.message.orEmpty(), falha.cause ?: e, true) else falha
    } finally {
        // A validação também pode criar auxiliares ao lado do temporário.
        (listOf("") + SUFIXOS_AUXILIARES).forEach { sufixo ->
            val arquivo = File(temporario.path + sufixo)
            if (arquivo.exists() && !arquivo.delete()) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .w("evento=backup_nuvem_temporario_sobrou arquivo=%s", arquivo.name)
            }
        }
    }
}

/**
 * Converte qualquer falha da restauração numa mensagem própria, que afirma que nada mudou. As
 * falhas graves já chegam como [RestauracaoNuvemException] e passam intactas. O cancelamento nunca
 * vira falha: é relançado para a corrotina terminar como cancelada.
 */
internal fun falhaDeRestauracaoNuvem(context: Context, erro: Throwable): Throwable = when (erro) {
    is CancellationException -> throw erro
    is RestauracaoNuvemException -> erro
    else -> falha(context, R.string.backup_restauracao_nao_concluida, erro)
}

private fun falha(context: Context, mensagem: Int, causa: Throwable? = null) =
    RestauracaoNuvemException(context.getString(mensagem), causa)

private fun extrairBancoValidado(context: Context, zip: File, destino: File) {
    var encontrado = false
    ZipInputStream(zip.inputStream().buffered()).use { entradas ->
        var entrada = entradas.nextEntry
        while (entrada != null && !encontrado) {
            if (entrada.name == MeuPontoDatabase.DATABASE_NAME) {
                FileOutputStream(destino).use { saida ->
                    entradas.copyTo(saida)
                    // Precisa estar no disco antes do rename, para resistir a queda de energia.
                    saida.fd.sync()
                }
                encontrado = true
            } else {
                entrada = entradas.nextEntry
            }
        }
    }
    if (!encontrado) throw falha(context, R.string.backup_restauracao_arquivo_invalido)

    try {
        validarBancoSQLite(destino)
    } catch (e: BancoDeVersaoMaisNovaException) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
            "evento=backup_nuvem_banco_versao_mais_nova versao=%d maxima=%d", e.versao, e.maxima
        )
        throw falha(context, R.string.backup_restauracao_versao_mais_nova, e)
    } catch (e: Exception) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM).w(e, "evento=backup_nuvem_banco_invalido")
        throw falha(context, R.string.backup_restauracao_arquivo_invalido, e)
    }
}

private fun trocarBanco(
    context: Context,
    dbFile: File,
    temporario: File,
    marca: Long,
    copiar: (File, File) -> Unit,
    apagar: (File) -> Boolean,
    renomear: (File, File) -> Boolean
) {
    // Cada tentativa usa um nome próprio: cópias preservadas por falha grave não são sobrescritas.
    val base = "${dbFile.path}.pre_restore_$marca"
    val copias = (listOf("") + SUFIXOS_AUXILIARES)
        .map { File(dbFile.path + it) to File(base + it) }
        .filter { (original, _) -> original.exists() }

    try {
        copias.forEach { (original, copia) -> copiar(original, copia) }
    } catch (e: Exception) {
        removerCopias(copias)
        Timber.tag(LOG_TAG_BACKUP_NUVEM).e(e, "evento=backup_nuvem_copia_seguranca_falha")
        throw falha(context, R.string.backup_restauracao_copia_seguranca_falhou, e)
    }

    try {
        SUFIXOS_AUXILIARES.map { File(dbFile.path + it) }.forEach { auxiliar ->
            check(!auxiliar.exists() || apagar(auxiliar)) { "remover:${auxiliar.name}" }
        }
        check(renomear(temporario, dbFile)) { "renomear:${dbFile.name}" }
    } catch (e: Throwable) {
        Timber.tag(LOG_TAG_BACKUP_NUVEM).e(e, "evento=backup_nuvem_troca_banco_falha")
        // Só volta o que sumiu; o que ainda está no lugar é o original e não é tocado.
        val naoDevolvidos = copias.filter { (original, copia) ->
            !original.exists() && !renomear(copia, original)
        }
        if (naoDevolvidos.isNotEmpty()) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                "evento=backup_nuvem_rollback_falha copia=%s", File(base).name
            )
            throw falha(context, R.string.backup_restauracao_falha_grave, e)
        }
        removerCopias(copias)
        throw falha(context, R.string.backup_restauracao_troca_falhou, e)
    }

    removerCopias(copias)
}

private fun removerCopias(copias: List<Pair<File, File>>) {
    copias.forEach { (_, copia) ->
        if (copia.exists() && !copia.delete()) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .w("evento=backup_nuvem_copia_seguranca_sobrou arquivo=%s", copia.name)
        }
    }
}
