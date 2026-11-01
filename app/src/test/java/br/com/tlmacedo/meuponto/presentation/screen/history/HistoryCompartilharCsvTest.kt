package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Falha ao gravar o CSV avisa com texto fixo em vez de derrubar a tela (review do PR #100, item F). */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35])
class HistoryCompartilharCsvTest {

    @Test
    fun `falha de gravacao chama onErro com a mensagem fixa`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val erros = mutableListOf<String>()

        // Subpasta inexistente no cache: writeText lança FileNotFoundException (IOException).
        compartilharCsv(
            context = context,
            evento = HistoryUiEvent.CompartilharCsv("a;b", "pasta_que_nao_existe/relatorio.csv"),
            assunto = "Relatório",
            onErro = { erros += it }
        )

        assertEquals(listOf("Não foi possível compartilhar o CSV. Tente novamente."), erros)
    }

    @Test
    fun `arquivo fora do file_paths do provider chama onErro em vez de lancar`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        // Pacote sem provider registrado: getUriForFile lança IllegalArgumentException.
        val semProvider = object : ContextWrapper(base) {
            override fun getPackageName(): String = "pacote.sem.provider"
        }
        val erros = mutableListOf<String>()

        compartilharCsv(
            context = semProvider,
            evento = HistoryUiEvent.CompartilharCsv("a;b", "relatorio.csv"),
            assunto = "Relatório",
            onErro = { erros += it }
        )

        assertEquals(listOf("Não foi possível compartilhar o CSV. Tente novamente."), erros)
    }

    @Test
    fun `startActivity negado por seguranca chama onErro em vez de lancar`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val negaAbrir = object : ContextWrapper(base) {
            override fun startActivity(intent: Intent?) = throw SecurityException("negado")
        }
        val erros = mutableListOf<String>()

        compartilharCsv(
            context = negaAbrir,
            evento = HistoryUiEvent.CompartilharCsv("a;b", "relatorio.csv"),
            assunto = "Relatório",
            onErro = { erros += it }
        )

        assertEquals(listOf("Não foi possível compartilhar o CSV. Tente novamente."), erros)
    }
}
