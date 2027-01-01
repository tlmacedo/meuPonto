package br.com.tlmacedo.medicaoc122

import android.content.Context
import java.io.File

/** Portão da spec (seção 8), reduzido ao que as medições precisam. Decidido uma vez, em `attachBaseContext`. */
object Portao {

    /** `null` = aberto; senão, o nome do estado ativo encontrado no disco. */
    @Volatile
    var motivoFechado: String? = null
        private set

    val aberto get() = motivoFechado == null

    fun raiz(context: Context) = File(context.noBackupFilesDir, "restauracao_local")

    fun decidir(base: Context) {
        motivoFechado = listOf("pronto", "aplicando", "conferindo").firstOrNull { File(raiz(base), it).exists() }
    }
}

/** Arquivos pequenos que dizem à próxima partida o que medir. */
object Controle {
    private fun pasta(context: Context) = File(context.noBackupFilesDir, "medicao").apply { mkdirs() }

    fun arquivo(context: Context, nome: String) = File(pasta(context), nome)
    fun ler(context: Context, nome: String): String? = arquivo(context, nome).takeIf { it.exists() }?.readText()
    fun gravar(context: Context, nome: String, valor: String) = arquivo(context, nome).writeText(valor)
    fun apagar(context: Context, nome: String) = arquivo(context, nome).delete()
}
