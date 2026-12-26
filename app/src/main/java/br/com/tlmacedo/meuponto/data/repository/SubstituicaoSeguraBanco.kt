package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import timber.log.Timber
import java.io.File

/** Arquivo principal (sufixo vazio), WAL e índice de memória compartilhada do SQLite. */
private val SUFIXOS_BANCO = listOf("", "-wal", "-shm")

/**
 * Troca o banco por outro sem arriscar o atual. Usada pela restauração dos três provedores de nuvem.
 *
 * 1. fecha o banco, para que as últimas gravações estejam no disco antes da cópia;
 * 2. copia banco, `-wal` e `-shm`; se qualquer cópia falhar, aborta sem chamar [gravarNovoBanco];
 * 3. chama [gravarNovoBanco]; se falhar, devolve os três arquivos ao estado anterior.
 *
 * Cada tentativa usa um nome de cópia próprio. Se o rollback falhar, a cópia fica no aparelho e uma
 * nova tentativa não a sobrescreve.
 *
 * @throws IllegalStateException se a cópia de segurança ou o rollback falharem (mensagem ao usuário).
 */
internal fun substituirBancoComSeguranca(
    context: Context,
    dbFile: File,
    fecharBanco: () -> Unit,
    gravarNovoBanco: () -> Unit,
    copiar: (File, File) -> Unit = { origem, destino -> origem.copyTo(destino, overwrite = true) }
) {
    fecharBanco()

    val base = "${dbFile.path}.pre_restore_${System.currentTimeMillis()}"
    val arquivos = SUFIXOS_BANCO.map { File(dbFile.path + it) to File(base + it) }
    // Só o que existe agora volta no rollback; o que surgir depois é apagado.
    val existentes = arquivos.filter { (original, _) -> original.exists() }.toSet()

    try {
        existentes.forEach { (original, copia) -> copiar(original, copia) }
    } catch (e: Exception) {
        removerCopias(arquivos)
        Timber.tag(LOG_TAG_BACKUP_NUVEM)
            .e(e, "evento=backup_nuvem_copia_seguranca_falha motivo=%s", e.message)
        throw IllegalStateException(
            context.getString(R.string.backup_restauracao_copia_seguranca_falhou, e.message),
            e
        )
    }

    try {
        gravarNovoBanco()
    } catch (falha: Throwable) {
        val errosRollback = devolverArquivos(arquivos, existentes, copiar)
        if (errosRollback.isEmpty()) {
            removerCopias(arquivos)
            throw falha
        }
        // A tela mostra só a mensagem: ela precisa dizer que o rollback falhou.
        throw IllegalStateException(
            context.getString(
                R.string.backup_restauracao_rollback_falhou,
                falha.message,
                File(base).name
            ),
            falha
        ).apply { errosRollback.forEach(::addSuppressed) }
    }

    removerCopias(arquivos)
}

/** Tenta devolver todos os arquivos, mesmo que um deles falhe, e retorna os erros. */
private fun devolverArquivos(
    arquivos: List<Pair<File, File>>,
    existentes: Set<Pair<File, File>>,
    copiar: (File, File) -> Unit
): List<Throwable> = arquivos.mapNotNull { par ->
    val (original, copia) = par
    runCatching {
        check(!original.exists() || original.delete()) { original.name }
        if (par in existentes) copiar(copia, original)
    }.exceptionOrNull()?.also {
        Timber.tag(LOG_TAG_BACKUP_NUVEM)
            .e(it, "evento=backup_nuvem_rollback_falha arquivo=%s motivo=%s", original.name, it.message)
    }
}

private fun removerCopias(arquivos: List<Pair<File, File>>) {
    arquivos.forEach { (_, copia) ->
        if (copia.exists() && !copia.delete()) {
            Timber.tag(LOG_TAG_BACKUP_NUVEM)
                .w("evento=backup_nuvem_copia_seguranca_sobrou arquivo=%s", copia.name)
        }
    }
}
