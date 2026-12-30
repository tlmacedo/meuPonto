package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

/*
 * Peças da restauração local segura (C-122, spec §6 e §7). Nada aqui é chamado pelo app ainda: o
 * repositório e a partida passam a usar estas funções no PR 3.
 *
 * Regra que atravessa o arquivo: só `Exception` é tratada. Um `Error` (falta de memória, ou a queda
 * simulada dos testes) atravessa sem que nada seja limpo, porque a guarda e o diário em disco são o
 * que permite desfazer na próxima abertura do app.
 */

private const val LOG_TAG_RESTAURACAO_LOCAL = "MeuPontoBackup"

/** Maior tamanho aceito para o diário: três linhas curtas. Acima disso o arquivo não é nosso. */
private const val TAMANHO_MAXIMO_DIARIO = 256L

/** Pastas que a restauração local troca, relativas a `filesDir`. */
internal val PASTAS_RESTAURADAS: List<String> = listOf("comprovantes", "logos", "chamados", "datastore")

/**
 * Caminhos oficiais e a pasta de trabalho.
 *
 * @property banco arquivo oficial do banco (`databases/meuponto.db`).
 * @property arquivos pasta que contém as [PASTAS_RESTAURADAS] (`filesDir`).
 * @property trabalho pasta de trabalho da restauração. Tem de ficar no mesmo sistema de arquivos de
 * [banco] e [arquivos], porque a troca é feita por renomeação.
 */
internal data class LocaisRestauracao(val banco: File, val arquivos: File, val trabalho: File) {

    /** Pasta de uma restauração: `trabalho/<marca>`, com o pacote extraído e a guarda. */
    fun pastaDaMarca(marca: Long): File = File(trabalho, marca.toString())

    /** Estado de antes da troca: `trabalho/<marca>/guarda`. */
    fun guarda(marca: Long): File = File(pastaDaMarca(marca), "guarda")

    /** Diário da restauração em curso: `trabalho/diario`. */
    val diario: File get() = File(trabalho, "diario")

    /** Arquivo em que o diário é escrito antes de ser renomeado para [diario]. */
    val diarioTemporario: File get() = File(trabalho, "diario.tmp")

    companion object {
        /**
         * A pasta de trabalho fica em `noBackupFilesDir`: mesma partição de `databases/` e `files/`,
         * não é esvaziada pelo sistema como o cache e não entra no backup automático do Android.
         */
        fun de(context: Context): LocaisRestauracao = LocaisRestauracao(
            banco = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME),
            arquivos = context.filesDir,
            trabalho = File(context.noBackupFilesDir, "restauracao_local")
        )
    }
}

/**
 * Copia [origem] sobre [destino] e força a ida ao disco antes de devolver: a cópia de segurança do
 * banco precisa existir de verdade antes de o diário dizer que a troca começou.
 */
internal fun copiarParaODisco(origem: File, destino: File) {
    destino.parentFile?.mkdirs()
    origem.inputStream().use { entrada ->
        FileOutputStream(destino).use { saida ->
            entrada.copyTo(saida)
            saida.fd.sync()
        }
    }
}

/** Operações de arquivo, trocáveis nos testes para simular falha em cada ponto. */
internal class OperacoesArquivo(
    val copiar: (File, File) -> Unit = ::copiarParaODisco,
    val apagar: (File) -> Boolean = File::delete,
    val apagarPasta: (File) -> Boolean = File::deleteRecursively,
    val renomear: (File, File) -> Boolean = File::renameTo
)

internal enum class FaseRestauracao { TROCANDO, CONCLUIDA }

/**
 * O que fica gravado em disco enquanto a troca acontece.
 *
 * @property haviaBanco existia banco no caminho oficial antes da troca. Sem isso, desfazer não
 * apaga o banco oficial.
 */
internal data class DiarioRestauracao(val marca: Long, val fase: FaseRestauracao, val haviaBanco: Boolean)

/**
 * Grava em arquivo temporário, força a ida ao disco e renomeia: o diário nunca fica pela metade.
 * Formato: três linhas, `marca=<número>`, `fase=<nome>` e `haviaBanco=<true|false>`.
 */
internal fun gravarDiario(locais: LocaisRestauracao, diario: DiarioRestauracao) {
    locais.trabalho.mkdirs()
    val temporario = locais.diarioTemporario
    // Formato de arquivo, lido só por lerDiario: não é frase para a pessoa.
    val texto = textoTecnico("marca=${diario.marca}\nfase=${diario.fase.name}\nhaviaBanco=${diario.haviaBanco}\n")
    FileOutputStream(temporario).use { saida ->
        saida.write(texto.toByteArray(Charsets.UTF_8))
        saida.fd.sync()
    }
    check(temporario.renameTo(locais.diario)) { textoTecnico("renomear:diario") }
}

/**
 * Lê o diário. `null` se não existe ou não dá para ler (tratado como "sem diário"): faltou ou sobrou
 * qualquer linha, ou algum valor não é o esperado.
 */
internal fun lerDiario(locais: LocaisRestauracao): DiarioRestauracao? = try {
    val arquivo = locais.diario
    if (!arquivo.isFile || arquivo.length() > TAMANHO_MAXIMO_DIARIO) {
        null
    } else {
        val linhas = arquivo.readText(Charsets.UTF_8).split("\n").filter { it.isNotEmpty() }
        val campos = linhas.associate { it.substringBefore("=") to it.substringAfter("=", "") }
        val marca = campos["marca"]?.toLongOrNull()
        val fase = FaseRestauracao.entries.firstOrNull { it.name == campos["fase"] }
        val haviaBanco = campos["haviaBanco"]?.toBooleanStrictOrNull()
        if (linhas.size != 3 || campos.size != 3 || marca == null || fase == null || haviaBanco == null) {
            null
        } else {
            DiarioRestauracao(marca, fase, haviaBanco)
        }
    }
} catch (e: Exception) {
    Timber.tag(LOG_TAG_RESTAURACAO_LOCAL).w(e, "backup_local_restore_diario_ilegivel")
    null
}

/** Remove o diário e o temporário dele. Quem precisa saber se saiu confere [LocaisRestauracao.diario]. */
internal fun apagarDiario(locais: LocaisRestauracao) {
    locais.diarioTemporario.delete()
    locais.diario.delete()
}
