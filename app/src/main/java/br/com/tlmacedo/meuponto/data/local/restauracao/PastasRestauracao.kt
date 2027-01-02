package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import java.io.File

/*
 * Restauração local aplicada na abertura (C-122). A partida já chama a aplicação, mas nada
 * no app cria `pronto/` ainda: a ligação do preparo é do PR 5.
 *
 * O código roda em `Application.attachBaseContext`: sem Hilt, Timber nem DataStore, e sem
 * `applicationContext`, que ali é nulo (spec §7.1).
 */

/** O nome da pasta de trabalho é o estado (spec §5). [ativo]: o portão não abre enquanto ele existir. */
internal enum class EstadoRestauracao(val pasta: String, val ativo: Boolean) {
    /** Nada oficial foi tocado e o pacote não está aprovado: em preparo, interrompido ou recusado. */
    PREPARANDO("preparando", false),

    /** Pacote inteiro e gravado. Nada oficial foi tocado. */
    PRONTO("pronto", true),

    /** A troca pode ter começado. Ninguém abriu o banco novo. */
    APLICANDO("aplicando", true),

    /** Tudo no lugar. O banco novo pode ter sido aberto e migrado. */
    CONFERINDO("conferindo", true),

    /** O banco novo abriu e passou. Falta apagar o antigo, avisar e limpar. */
    APLICADO("aplicado", false)
}

/** O que a restauração troca, na ordem da troca (spec §7.3). [pasta]: nome em `novo/` e em `antigo/`. */
internal enum class ItemRestaurado(val pasta: String) {
    BANCO("banco"),
    COMPROVANTES("comprovantes"),
    LOGOS("logos"),
    CHAMADOS("chamados"),

    /** Por último: é a pasta em que as bibliotecas escrevem se o app ficar parado. */
    DATASTORE("datastore");

    companion object {
        /** Os itens que são pastas de `files/`. */
        val PASTAS: List<ItemRestaurado> = entries - BANCO
    }
}

/** Onde cada coisa fica (spec §5). [banco] e [arquivos] são os lugares oficiais; [trabalho] guarda a pasta do estado. */
internal class PastasRestauracao(val banco: File, val arquivos: File, val trabalho: File) {

    fun de(estado: EstadoRestauracao): File = File(trabalho, estado.pasta)

    fun lista(estado: EstadoRestauracao): File = File(de(estado), NOME_DA_LISTA)
    fun novo(estado: EstadoRestauracao): File = File(de(estado), NOME_NOVO)
    fun antigo(estado: EstadoRestauracao): File = File(de(estado), NOME_ANTIGO)

    companion object {
        const val NOME_TRABALHO = "restauracao_local"
        const val NOME_DA_LISTA = "pacote.lista"
        const val NOME_NOVO = "novo"
        const val NOME_ANTIGO = "antigo"

        /** Não usa `applicationContext`: em `attachBaseContext` ele é nulo (spec §7.1). */
        fun de(context: Context): PastasRestauracao = PastasRestauracao(
            banco = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME),
            arquivos = context.filesDir,
            trabalho = trabalhoEm(context.noBackupFilesDir)
        )

        /** Só monta o caminho: na partida, consultar os outros lugares pode ter sido o que falhou (spec §7.1). */
        fun trabalhoEm(noBackup: File): File = File(noBackup, NOME_TRABALHO)
    }
}
