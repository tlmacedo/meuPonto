package br.com.tlmacedo.meuponto

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import java.io.File

/**
 * Uma partida da [MeuPontoApplication] de verdade, à mão, para o disco poder ser montado **antes** de ela existir. O teste
 * usa `application = android.app.Application::class`, e aqui as etapas do sistema viram chamadas.
 *
 * [aoConsultarBanco] roda a cada `getDatabasePath`, que a aplicação da restauração chama logo antes de abrir o banco.
 */
internal class PartidaSimulada(
    doTeste: Application,
    private val aoConsultarBanco: () -> Unit = {},
    private val semBackup: () -> File = { doTeste.noBackupFilesDir },
    private val aoConsultarServico: () -> Unit = {}
) {
    val app = MeuPontoApplication()
    private var publicada = false

    private val base = object : ContextWrapper(doTeste.baseContext) {
        // Como no Android: durante `attachBaseContext` a aplicação ainda não foi publicada, e isto é nulo (spec §7.1).
        override fun getApplicationContext(): Context? = app.takeIf { publicada }

        override fun getSystemService(name: String): Any? {
            if (!publicada) aoConsultarServico()
            return super.getSystemService(name)
        }

        override fun getNoBackupFilesDir(): File = semBackup()

        override fun getDatabasePath(name: String): File {
            aoConsultarBanco()
            return super.getDatabasePath(name)
        }
    }

    /** O processo nasce sem decisão nenhuma. */
    fun anexar(): PartidaSimulada {
        PortaoDaPartida.redefinir()
        generateSequence<Class<*>>(MeuPontoApplication::class.java) { it.superclass }
            .firstNotNullOf { classe -> classe.declaredMethods.find { it.name == "attachBaseContext" } }
            .apply { isAccessible = true }
            .invoke(app, base)
        publicada = true
        return this
    }

    /** O Hilt só injeta em `super.onCreate()`. */
    fun injetou(): Boolean = campoDaInjecao().getBoolean(app)

    /** Para [MeuPontoApplication.onCreate] usar o que o teste puser nos campos, sem montar o grafo nem abrir o Room (C-116). */
    fun dispensarInjecao() = campoDaInjecao().setBoolean(app, true)

    private fun campoDaInjecao() =
        MeuPontoApplication::class.java.superclass.getDeclaredField("injected").apply { isAccessible = true }
}
