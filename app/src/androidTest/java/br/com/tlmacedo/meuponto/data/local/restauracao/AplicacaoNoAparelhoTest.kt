package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.FileAlreadyExistsException

/**
 * Aplicação na abertura com o sistema de arquivos e o SQLite do Android (C-122, spec §7.3 a §7.5).
 *
 * O teste roda no processo do app instalado e enxerga os dados DELE, não uma pasta própria do pacote de teste. Por isso
 * tudo fica em subpastas [PASTA_DO_TESTE] de `databases/`, `files/` e `no_backup/`, e só elas são apagadas. Nunca aplique
 * aqui sobre `PastasRestauracao.de(context)`, que são os dados de verdade.
 */
@RunWith(AndroidJUnit4::class)
class AplicacaoNoAparelhoTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databases = context.getDatabasePath("qualquer.db").parentFile!!
    private val doTeste = listOf(databases, context.filesDir, context.noBackupFilesDir).map { File(it, PASTA_DO_TESTE) }
    private val disco = DiscoDoSistema()
    private var contador = 0
    private lateinit var matriz: MatrizNoDiscoReal

    @Before
    fun setup() {
        limpar()
        doTeste.forEach { check(it.mkdirs()) { "não criou $it" } }
        matriz = MatrizNoDiscoReal(context, File(doTeste[0], "moldes")) {
            val (banco, arquivos, trabalho) = doTeste.map { File(it, "c$contador") }
            contador++
            PastasRestauracao(File(banco, "meuponto.db"), arquivos, File(trabalho, "restauracao_local"))
        }
    }

    @After
    fun limpar() {
        doTeste.forEach { it.deleteRecursively() }
    }

    /** O pacote inteiro entra e o antigo inteiro sai, sem nenhuma peça do teste entre a aplicação e o sistema. */
    @Test
    fun aplicaOPacoteComODiscoDoSistema() {
        Log.i(TAG, "API ${Build.VERSION.SDK_INT}, pacote ${context.packageName}, dados em ${context.dataDir}")
        for (tipo in TipoPacote.entries) {
            val c = matriz.montar(tipo)
            val esperado = c.aplicadoAPartirDe(c.retrato(), EstadoRestauracao.PRONTO)
            val resultado = c.partidaNoDiscoDoSistema {
                conferirBancoNovo(context, CenarioRestauracao.VERSAO, c.pastas.banco.absolutePath)
            }
            fun semBanco(retrato: Map<String, String>) = retrato.filterKeys { !it.startsWith("databases/meuponto.db") }
            assertWithMessage("$tipo").that(resultado).isEqualTo(ResultadoDaPartida.Aplicada)
            assertWithMessage("$tipo").that(semBanco(c.retrato())).isEqualTo(semBanco(esperado))
            assertWithMessage("$tipo").that(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
            assertWithMessage("$tipo").that(BancosReais.integridade(c.pastas.banco)).isEqualTo("ok")
            assertWithMessage("$tipo")
                .that(BancosReais.empregos(File(c.pastas.antigo(EstadoRestauracao.APLICADO), "banco/meuponto.db")))
                .containsExactly("Atual", "So no wal")
            c.apagar()
        }
    }

    @Test
    fun quedaAntesDeCadaOperacao() = exigirTodosOsPontos(Falha.CAIR_ANTES)

    @Test
    fun quedaDepoisDeCadaOperacao() = exigirTodosOsPontos(Falha.CAIR_DEPOIS)

    @Test
    fun recusaNoLugarDeCadaOperacao() = exigirTodosOsPontos(Falha.RECUSAR)

    @Test
    fun faltaDeMemoriaNoLugarDeCadaOperacao() = exigirTodosOsPontos(Falha.FALTAR_MEMORIA)

    @Test
    fun qualquerFalhaComOPacoteRecusadoDeixaOEstadoAntigo() {
        for (tipo in TipoPacote.entries) for (falha in Falha.entries) {
            val pontos = matriz.falharEmCadaPontoDaRecusaDoPacote(tipo, falha)
            Log.i(TAG, "$falha com o pacote recusado: $tipo $pontos")
            assertWithMessage("$tipo $falha").that(pontos).isEqualTo(PontosExercitados(mover = 1, sincronizar = 2))
        }
    }

    /** Entre `databases/`, `files/` e `no_backup/`: o sistema substituiria arquivo por arquivo e pasta vazia sem erro (M3). */
    @Test
    fun destinoExistenteERecusadoENadaMuda() {
        for (de in doTeste) for (para in doTeste) {
            val origens = listOf(
                File(de, "origem.txt").apply { writeText("origem") }, File(de, "origem").apply { mkdirs() }
            )
            val destinos = listOf(
                File(para, "destino.txt").apply { writeText("destino") }, File(para, "vazio.txt").apply { createNewFile() },
                File(para, "destino").apply { mkdirs() }
            )
            val antes = doTeste.map(::retratoDe)
            for (origem in origens) for (destino in destinos) {
                assertThrows(FileAlreadyExistsException::class.java) { disco.renomear(origem, destino) }
            }
            assertThat(doTeste.map(::retratoDe)).isEqualTo(antes)
        }
    }

    /** As pastas de verdade do app, as três que a aplicação sincroniza fora da pasta de trabalho. Sincronizar não muda nada nelas. */
    @Test
    fun sincronizaAsPastasDoApp() {
        val doApp = PastasRestauracao.de(context)
        assertThat(listOf(doApp.banco.parentFile, doApp.arquivos, doApp.trabalho.parentFile))
            .containsExactly(databases, context.filesDir, context.noBackupFilesDir).inOrder()
        for (pasta in listOf(databases, context.filesDir, context.noBackupFilesDir) + doTeste) disco.sincronizarPasta(pasta)
    }

    private fun exigirTodosOsPontos(falha: Falha) {
        val completo = matriz.falharEmCadaPonto(TipoPacote.COMPLETO, falha)
        val soBanco = matriz.falharEmCadaPonto(TipoPacote.SO_BANCO, falha)
        Log.i(TAG, "$falha: COMPLETO $completo, SO_BANCO $soBanco")
        assertThat(completo).isEqualTo(PontosExercitados(mover = 15, sincronizar = 35, conferir = 1))
        assertThat(soBanco).isEqualTo(PontosExercitados(mover = 7, sincronizar = 19, conferir = 1))
    }

    private companion object {
        const val PASTA_DO_TESTE = "c122_teste_instrumentado"
        const val TAG = "C122Teste"
    }
}
