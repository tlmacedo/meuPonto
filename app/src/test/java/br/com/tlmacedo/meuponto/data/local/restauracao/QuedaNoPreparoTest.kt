package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.pacote
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

/**
 * Queda e recusa em cada operação de arquivo do preparo e da confirmação, seguidas da abertura do PR 1 (C-122, spec §17,
 * plano Tarefa 2.4): estado antigo inteiro enquanto não há `pronto/`, e novo inteiro depois.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class QuedaNoPreparoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private lateinit var c: CenarioPreparo
    private lateinit var antigo: File
    private lateinit var bancoNovo: ByteArray

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        antigo = BancosReais.criarComWal(context, File(temporaria.newFolder("antigo"), "meuponto.db"), "Atual", "So no wal")
        bancoNovo = BancosReais.criar(context, File(temporaria.newFolder("novo"), "meuponto.db"), "Do backup").readBytes()
        c = CenarioPreparo(context)
    }

    /** O banco antigo com `-wal` de verdade, e uma sobra de restauração anterior para o preparo apagar. */
    private fun montar(comSobra: Boolean) {
        c.montar { destino -> listOf("", "-wal", "-shm").forEach { File(antigo.path + it).copyTo(File(destino.path + it)) } }
        if (comSobra) File(c.pastas.de(APLICADO), "antigo/banco/meuponto.db").apply { parentFile!!.mkdirs(); writeText("sobra") }
    }

    /** Prepara e confirma; devolve o resultado, ou nulo se o processo "morreu". */
    private fun restaurar(disco: DiscoDoPreparo, trava: TravaRestauracao, bytes: ByteArray): Result<Unit>? = try {
        runBlocking {
            val preparo = c.preparo(disco, trava)
            preparo.preparar(ByteArrayInputStream(bytes), bytes.size.toLong(), primeiroUso = false)
                .fold(onSuccess = { preparo.confirmar() }, onFailure = { Result.failure(it) })
        }
    } catch (_: QuedaSimulada) {
        null
    }

    private fun exigirNovoInteiro(caso: String) {
        assertWithMessage(caso).that(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
        assertWithMessage(caso).that(BancosReais.empregos(File(c.pastas.antigo(APLICADO), "banco/meuponto.db")))
            .containsExactly("Atual", "So no wal")
    }

    /** Percorre todos os pontos com [falha] e devolve quantos são. */
    private fun percorrer(falha: Falha, bytes: ByteArray, comSobra: Boolean): Int {
        var ponto = 0
        while (true) {
            montar(comSobra)
            val antes = c.oficial()
            val trava = TravaRestauracao()
            val disco = DiscoDoPreparo { i, _, _ -> falha.takeIf { i == ponto } }
            val resultado = restaurar(disco, trava, bytes)
            val caso = "$falha no ponto $ponto, ${disco.operacoes.getOrNull(ponto)}"
            assertWithMessage(caso).that(c.oficial()).isEqualTo(antes)
            val pronto = c.pronto.exists()

            if (falha == Falha.RECUSAR || falha == Falha.FALTAR_MEMORIA) {
                // O processo continua: o que foi dito à pessoa tem de ser o que está no disco.
                assertWithMessage(caso).that(resultado).isNotNull()
                assertWithMessage(caso).that(resultado!!.isSuccess).isEqualTo(pronto)
                assertWithMessage(caso).that(trava.estado.value).isEqualTo(if (pronto) EstadoDaTrava.LOCAL else EstadoDaTrava.LIVRE)
                if (!pronto) {
                    assertWithMessage(caso).that(resultado.exceptionOrNull()).isInstanceOf(FalhaDominio::class.java)
                    assertWithMessage(caso).that(c.preparando.exists()).isFalse()
                }
            }

            val partida = c.abertura()
            if (pronto) {
                assertWithMessage(caso).that(partida).isEqualTo(ResultadoDaPartida.Aplicada)
                exigirNovoInteiro(caso)
            } else {
                // Com a sobra ainda lá, ela é a restauração anterior, já concluída.
                assertWithMessage(caso).that(partida).isAnyOf(
                    ResultadoDaPartida.NadaAFazer, ResultadoDaPartida.NaoConcluida, ResultadoDaPartida.Aplicada
                )
                assertWithMessage(caso).that(c.oficial()).isEqualTo(antes)
                // Repetir a restauração depois da queda funciona, qualquer que seja a sobra.
                assertWithMessage(caso).that(restaurar(DiscoDoPreparo(), TravaRestauracao(), bytes)?.exceptionOrNull()).isNull()
                assertWithMessage(caso).that(c.abertura()).isEqualTo(ResultadoDaPartida.Aplicada)
                exigirNovoInteiro(caso)
            }
            if (!disco.falhou) return ponto
            ponto++
        }
    }

    private fun percorrerTudo(falha: Falha) {
        val completo = percorrer(falha, pacote(bancoNovo), comSobra = true)
        val soBanco = percorrer(falha, bancoNovo, comSobra = false)
        // Contados à mão: 3 pastas oficiais + sobra 3 + criar 2 + 4 arquivos × 2 + fsync do banco migrado + 4 pastas + lista
        // + sincronizar 10 pastas de `preparando/` + 2 acima + renomear 1 + sincronizar 1.
        assertThat(completo).isEqualTo(3 + 3 + 2 + 8 + 1 + 4 + 1 + 10 + 2 + 2)
        // Sem sobra nem pastas: 3 + criar 2 + 1 arquivo × 2 + banco + lista + 5 pastas + 2 acima + renomear 2.
        assertThat(soBanco).isEqualTo(3 + 2 + 2 + 1 + 1 + 5 + 2 + 2)
    }

    @Test
    fun `queda antes de cada operacao`() = percorrerTudo(Falha.CAIR_ANTES)

    @Test
    fun `queda depois de cada operacao`() = percorrerTudo(Falha.CAIR_DEPOIS)

    @Test
    fun `recusa de cada operacao`() = percorrerTudo(Falha.RECUSAR)

    @Test
    fun `falta de memoria em cada operacao`() = percorrerTudo(Falha.FALTAR_MEMORIA)

    @Test
    fun `queda antes, durante e depois de migrar`() {
        for (caso in listOf("antes", "durante", "depois")) {
            montar(comSobra = false)
            val antes = c.oficial()
            val preparo = c.preparo(conferir = { banco ->
                if (caso == "durante") abrirBancoConservador(c.context, banco.absolutePath).openHelper.writableDatabase
                if (caso == "depois") c.conferirDeVerdade(banco)
                throw QuedaSimulada()
            }, disco = DiscoDoPreparo { _, op, _ -> Falha.CAIR_ANTES.takeIf { op == "apagar" } })
            val bytes = pacote(bancoNovo)
            runCatching { runBlocking { preparo.preparar(ByteArrayInputStream(bytes), null, primeiroUso = false) } }
            assertWithMessage(caso).that(c.preparando.exists()).isTrue()
            assertWithMessage(caso).that(c.abertura()).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(caso).that(c.oficial()).isEqualTo(antes)
        }
    }
}
