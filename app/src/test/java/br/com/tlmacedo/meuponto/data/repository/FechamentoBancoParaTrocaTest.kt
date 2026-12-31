package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager.CheckpointResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Fechamento do banco antes de uma troca de arquivo (C-122, spec §6, etapa 2). É o protocolo que a
 * restauração da nuvem já usava, extraído para servir também à restauração local.
 */
class FechamentoBancoParaTrocaTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var db: File
    private var fechamentos = 0

    @Before
    fun setup() {
        db = File(pasta.newFolder("databases"), "meuponto.db").apply { writeText("banco") }
        fechamentos = 0
    }

    private fun auxiliar(sufixo: String) = File(db.path + sufixo)

    private fun fechar(
        checkpoint: CheckpointResult = CheckpointResult(success = true),
        aoFechar: () -> Unit = {}
    ): FechamentoBanco = runBlocking {
        fecharBancoParaTroca(
            dbFile = db,
            checkpoint = { checkpoint },
            fecharBanco = { fechamentos++; aoFechar() }
        )
    }

    @Test
    fun `checkpoint bloqueado devolve OCUPADO e nao fecha`() {
        val resultado = fechar(checkpoint = CheckpointResult(success = false))

        assertThat(resultado).isEqualTo(FechamentoBanco.OCUPADO)
        assertThat(fechamentos).isEqualTo(0)
    }

    @Test
    fun `checkpoint com erro segue e fecha`() {
        auxiliar("-wal").writeText("")

        val resultado = fechar(checkpoint = CheckpointResult(success = false, error = "x"))

        assertThat(resultado).isEqualTo(FechamentoBanco.FECHADO_E_LIMPO)
        assertThat(fechamentos).isEqualTo(1)
    }

    @Test
    fun `wal com dados depois de fechar devolve SOBROU_WAL`() {
        val resultado = fechar(aoFechar = { auxiliar("-wal").writeText("gravacoes-nao-incorporadas") })

        assertThat(resultado).isEqualTo(FechamentoBanco.SOBROU_WAL)
        assertThat(fechamentos).isEqualTo(1)
        // Nada é apagado: quem decide o que fazer com o dado pendente é quem chamou.
        assertThat(auxiliar("-wal").readText()).isEqualTo("gravacoes-nao-incorporadas")
    }

    @Test
    fun `journal com dados depois de fechar devolve SOBROU_WAL`() {
        val resultado = fechar(aoFechar = { auxiliar("-journal").writeText("transacao-pendente") })

        assertThat(resultado).isEqualTo(FechamentoBanco.SOBROU_WAL)
        assertThat(auxiliar("-journal").readText()).isEqualTo("transacao-pendente")
    }

    @Test
    fun `shm com dados nao conta como dado pendente`() {
        // O -shm é só o índice do -wal: o SQLite o refaz. Só -wal e -journal guardam dado.
        auxiliar("-wal").writeText("")
        auxiliar("-shm").writeText("indice")

        assertThat(fechar()).isEqualTo(FechamentoBanco.FECHADO_E_LIMPO)
    }

    @Test
    fun `sem auxiliares devolve FECHADO_E_LIMPO`() {
        val resultado = fechar()

        assertThat(resultado).isEqualTo(FechamentoBanco.FECHADO_E_LIMPO)
        assertThat(fechamentos).isEqualTo(1)
    }

    @Test
    fun `auxiliar que nao e arquivo nao prova que o banco esta limpo`() {
        listOf("-wal", "-journal").forEach { sufixo ->
            // O tamanho não diz que não há dado pendente.
            auxiliar(sufixo).mkdirs()
            assertThat(fechar()).isEqualTo(FechamentoBanco.SOBROU_WAL)
            auxiliar(sufixo).delete()
        }
    }

    @Test
    fun `auxiliar que nao da para olhar nao prova que o banco esta limpo`() {
        assumeFalse("root lê tudo", System.getProperty("user.name") == "root")
        auxiliar("-wal").writeText("gravacoes-nao-incorporadas")
        val pasta = db.parentFile!!
        try {
            // Pasta fechada: `length()` devolve 0 para um -wal com dados.
            pasta.setExecutable(false)
            assertThat(auxiliar("-wal").length()).isEqualTo(0L)
            assertThat(fechar()).isEqualTo(FechamentoBanco.SOBROU_WAL)
        } finally {
            pasta.setExecutable(true)
        }
    }
}
