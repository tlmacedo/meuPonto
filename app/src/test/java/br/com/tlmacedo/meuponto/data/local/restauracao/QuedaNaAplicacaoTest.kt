package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Queda e recusa em todos os pontos da aplicação (C-122, spec §7.3 e §7.5, plano Tarefa 1.7).
 *
 * Ponto é cada renomeação, cada sincronização e a conferência do banco. Quase todas as varreduras usam arquivos pequenos
 * e uma conferência de mentira, para caberem aos milhares; a primeira usa bancos e conferência do Room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class QuedaNaAplicacaoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private var contador = 0

    /** Os três quadros do plano. [pontos] é contado à mão: muda só se a sequência da spec mudar. */
    private enum class Quadro(val tipo: TipoPacote, val comPastasAntigas: Boolean, val pontos: Int) {
        // nome 1 + pronto→aplicando 2 + banco 5×3 + pastas 8×3 + fim 7 + aplicando→conferindo 2 + conferência 1 + →aplicado 2
        COMPLETO(TipoPacote.COMPLETO, true, 54),
        SO_BANCO(TipoPacote.SO_BANCO, true, 30),

        // Sem pasta antiga não há o que guardar: quatro renomeações a menos.
        SEM_PASTAS_ANTIGAS(TipoPacote.COMPLETO, false, 42)
    }

    private fun montar(quadro: Quadro) =
        CenarioRestauracao(File(temporaria.root, "c${contador++}"), quadro.tipo, quadro.comPastasAntigas).montar(PRONTO)

    private fun CenarioRestauracao.falhando(indice: Int, falha: Falha) = disco { i, _ -> falha.takeIf { i == indice } }

    /** Novo inteiro no lugar e antigo inteiro em `aplicado/antigo/`: a árvore toda, por hash. */
    private fun exigirConcluida(c: CenarioRestauracao, esperado: Map<String, String>, resultado: ResultadoDaPartida, caso: String) {
        assertWithMessage(caso).that(resultado).isEqualTo(ResultadoDaPartida.Aplicada)
        // `isEqualTo` de mapa é caro para montar a mensagem; só roda quando difere.
        val agora = c.retrato()
        if (agora != esperado) assertWithMessage(caso).that(agora).isEqualTo(esperado)
        assertWithMessage(caso).that(c.energia.violacoes).isEmpty()
        c.raiz.deleteRecursively()
    }

    private fun exigirParada(resultado: ResultadoDaPartida, caso: String) =
        assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)

    @Test
    fun `a aplicacao inteira tem os pontos contados a mao`() {
        for (quadro in Quadro.entries) {
            val c = montar(quadro)
            val esperado = c.aplicadoAPartirDe(c.retrato(), PRONTO)
            val disco = c.disco()
            exigirConcluida(c, esperado, c.partida(disco), "$quadro")
            assertWithMessage("$quadro").that(disco.operacoes).hasSize(quadro.pontos)
        }
    }

    /** Bancos do Room e a conferência de verdade, com o aparelho deixando `-wal` vazio e `-shm` ao lado do antigo. */
    @Test
    fun `queda antes e depois de cada ponto, com o banco real`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val antigo = BancosReais.criar(context, File(temporaria.newFolder(), "meuponto.db"), "Atual")
        val novo = BancosReais.criar(context, File(temporaria.newFolder(), "meuponto.db"), "Do backup")
        fun semBanco(retrato: Map<String, String>) = retrato.filterKeys { !it.startsWith("databases/meuponto.db") }

        for (falha in listOf(Falha.CAIR_ANTES, Falha.CAIR_DEPOIS)) {
            var ponto = 0
            while (true) {
                val caso = "$falha no ponto $ponto"
                val c = CenarioRestauracao(
                    File(temporaria.root, "real${contador++}"), auxiliaresAntigos = mapOf("-wal" to "", "-shm" to ""),
                    gravarBancoAntigo = { antigo.copyTo(it) }, gravarBancoNovo = { novo.copyTo(it) }
                ).montar(PRONTO)
                val conferir = { conferirBancoNovo(context, CenarioRestauracao.VERSAO, c.pastas.banco.absolutePath) }
                val esperado = semBanco(c.aplicadoAPartirDe(c.retrato(), PRONTO))
                val disco = c.falhando(ponto, falha)
                c.partida(disco, conferir = conferir)
                if (!disco.falhou) break

                assertWithMessage(caso).that(c.partida(conferir = conferir)).isEqualTo(ResultadoDaPartida.Aplicada)
                // Aberto, o banco novo muda de bytes: o que se confere dele é o conteúdo.
                assertWithMessage(caso).that(semBanco(c.retrato())).isEqualTo(esperado)
                assertWithMessage(caso).that(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
                assertWithMessage(caso).that(BancosReais.empregos(File(c.pastas.antigo(APLICADO), "banco/meuponto.db")))
                    .containsExactly("Atual")
                ponto++
            }
            // Um auxiliar a menos que nos quadros de mentira: 3 pontos a menos.
            assertThat(ponto).isEqualTo(Quadro.COMPLETO.pontos - 3)
        }
    }

    /** F20. Com [energia], a renomeação que ainda não tinha sido confirmada se perde junto. */
    @Test
    fun `queda antes e depois de cada ponto, com e sem queda de energia`() {
        for (quadro in Quadro.entries) for (falha in listOf(Falha.CAIR_ANTES, Falha.CAIR_DEPOIS)) for (energia in listOf(false, true)) {
            var desfeitas = 0
            for (ponto in 0 until quadro.pontos) {
                val caso = "$quadro $falha no ponto $ponto energia=$energia"
                val c = montar(quadro)
                val esperado = c.aplicadoAPartirDe(c.retrato(), PRONTO)
                val disco = c.falhando(ponto, falha)
                c.partida(disco)
                assertWithMessage(caso).that(disco.falhou).isTrue()
                if (energia && c.energia.cair()) desfeitas++
                exigirConcluida(c, esperado, c.partida(), caso)
            }
            if (energia) assertWithMessage("$quadro $falha").that(desfeitas).isGreaterThan(0)
        }
    }

    /**
     * Todos os pares: cair, retomar e cair de novo em cada ponto da retomada. A queda é sempre "antes" do ponto, porque
     * depois do ponto `n` e antes do `n + 1` o disco é o mesmo.
     */
    @Test
    fun `queda dupla em todos os pares`() {
        for (quadro in Quadro.entries) {
            var pares = 0
            // O mesmo para todos os pares do quadro: são milhares, e o retrato lê todos os arquivos.
            val esperado = montar(quadro).let { it.aplicadoAPartirDe(it.retrato(), PRONTO) }
            for (primeira in 0 until quadro.pontos) {
                var segunda = 0
                while (true) {
                    val caso = "$quadro pontos $primeira e $segunda"
                    val c = montar(quadro)
                    c.partida(c.falhando(primeira, Falha.CAIR_ANTES))
                    // Nos pares alternados a energia também cai, para a retomada partir dos dois discos possíveis.
                    if ((primeira + segunda) % 2 == 0) c.energia.cair()
                    val disco = c.falhando(segunda, Falha.CAIR_ANTES)
                    val resultado = c.partida(disco)
                    if (!disco.falhou) {
                        exigirConcluida(c, esperado, resultado, caso)
                        break
                    }
                    exigirConcluida(c, esperado, c.partida(), caso)
                    segunda++
                    pares++
                }
            }
            assertWithMessage("$quadro").that(pares).isGreaterThan(quadro.pontos * 5)
        }
    }

    @Test
    fun `recusa em cada ponto e parada na mesma partida, nada se perde, e sem ela conclui`() {
        for (quadro in Quadro.entries) for (ponto in 0 until quadro.pontos) {
            val c = montar(quadro)
            val esperado = c.aplicadoAPartirDe(c.retrato(), PRONTO)
            val conteudos = conteudosDe(c.raiz)
            val disco = c.falhando(ponto, Falha.RECUSAR)
            val resultado = c.partida(disco)
            val caso = "$quadro recusa no ponto $ponto, ${disco.operacoes.last()}"
            exigirParada(resultado, caso)
            val motivo = when (disco.operacoes.last().tipo) {
                TipoOperacao.MOVER -> MotivoParada.RENOMEACAO_RECUSADA
                TipoOperacao.SINCRONIZAR -> MotivoParada.SINCRONIZACAO_RECUSADA
                TipoOperacao.CONFERIR -> MotivoParada.BANCO_NAO_PASSOU
            }
            assertWithMessage(caso).that((resultado as ResultadoDaPartida.Parada).motivo).isEqualTo(motivo)
            // A recusa é a última operação: depois dela a partida não tenta mais nada.
            assertWithMessage(caso).that(disco.operacoes).hasSize(ponto + 1)
            assertWithMessage(caso).that(resultado.estado?.pasta).isEqualTo(c.estadoNoDisco())
            assertWithMessage(caso).that(conteudosDe(c.raiz)).isEqualTo(conteudos)
            exigirConcluida(c, esperado, c.partida(), caso)
        }
    }

    /** A recusa que dura: cada partida para no mesmo ponto, com o disco igual, até o sistema voltar a aceitar. */
    @Test
    fun `recusa que se repete nao move nada a cada tentativa`() {
        for (quadro in Quadro.entries) for (ponto in 0 until quadro.pontos) {
            val c = montar(quadro)
            val esperado = c.aplicadoAPartirDe(c.retrato(), PRONTO)
            val disco = c.falhando(ponto, Falha.RECUSAR)
            c.partida(disco)
            val recusada = disco.operacoes.last()
            val parado = c.retrato()
            // O nome `aplicado/` já está no disco: a partida seguinte abre, mesmo que a recusa continue.
            val aprovado = c.estadoNoDisco() == APLICADO.pasta
            repeat(2) {
                val resultado = c.partida(c.disco { _, op -> Falha.RECUSAR.takeIf { op.tipo == recusada.tipo && op.alvo == recusada.alvo } })
                val caso = "$quadro $recusada"
                if (aprovado) assertWithMessage(caso).that(resultado).isEqualTo(ResultadoDaPartida.Aplicada) else exigirParada(resultado, caso)
                assertWithMessage(caso).that(c.retrato()).isEqualTo(parado)
            }
            exigirConcluida(c, esperado, c.partida(), "$quadro $recusada")
        }
    }

    /** "Uma renomeação a menos" (spec §7.3): a energia cai enquanto a recusa de sincronizar dura. */
    @Test
    fun `sincronizacao recusada e renomeacao perdida na queda de energia ainda conclui`() {
        for (quadro in Quadro.entries) {
            var desfeitas = 0
            for (ponto in 0 until quadro.pontos) {
                val c = montar(quadro)
                val esperado = c.aplicadoAPartirDe(c.retrato(), PRONTO)
                val disco = c.falhando(ponto, Falha.RECUSAR)
                c.partida(disco)
                val caso = "$quadro ponto $ponto, ${disco.operacoes.last()}"
                if (c.energia.cair()) desfeitas++
                exigirConcluida(c, esperado, c.partida(), caso)
            }
            // Cada renomeação tem de uma a duas sincronizações: as dos três nomes de estado, uma; as outras, duas.
            val renomeacoes = (quadro.pontos - 1 - 7 - 1 - 3 * 2) / 3
            assertWithMessage("$quadro").that(desfeitas).isEqualTo(3 + renomeacoes * 2)
        }
    }

    /** F3: depois de qualquer recusa o processo fica vivo, e uma biblioteca escreve em `files/datastore`. */
    @Test
    fun `biblioteca que escreve em datastore depois de cada recusa nao impede a conclusao nem perde nada`() {
        for (quadro in Quadro.entries) for (ponto in 0 until quadro.pontos) for (energia in listOf(false, true)) {
            val c = montar(quadro)
            val disco = c.falhando(ponto, Falha.RECUSAR)
            c.partida(disco)
            val caso = "$quadro ponto $ponto energia=$energia, ${disco.operacoes.last()}"
            if (energia) c.energia.cair()
            File(c.pastas.arquivos, "datastore/firebaseSessions").mkdirs()
            File(c.pastas.arquivos, "datastore/firebaseSessions/s.data").writeText("escrito na parada")
            val conteudos = conteudosDe(c.raiz)
            assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
            assertWithMessage(caso).that(conteudosDe(c.raiz)).isEqualTo(conteudos)
            assertWithMessage(caso).that(c.pastas.banco.readText()).isEqualTo("banco-novo")
            if (quadro.tipo == TipoPacote.COMPLETO) {
                assertWithMessage(caso).that(File(c.pastas.arquivos, "datastore/p.preferences_pb").readText()).isEqualTo("preferencias-do-backup")
            }
            assertWithMessage(caso).that(c.energia.violacoes).isEmpty()
            c.raiz.deleteRecursively()
        }
    }

    /** A última renomeação: a partida que a faz não abre sem a confirmação; a seguinte encontra o banco já aprovado. */
    @Test
    fun `aplicado sem confirmacao fecha a primeira partida e abre a seguinte`() {
        val c = montar(Quadro.COMPLETO)
        val resultado = c.partida(c.falhando(Quadro.COMPLETO.pontos - 1, Falha.RECUSAR)) as ResultadoDaPartida.Parada
        assertThat(resultado.motivo).isEqualTo(MotivoParada.SINCRONIZACAO_RECUSADA)
        assertThat(resultado.estado).isEqualTo(APLICADO)
        assertThat(c.estadoNoDisco()).isEqualTo("aplicado")
        assertThat(c.partida(c.disco { _, _ -> Falha.RECUSAR })).isEqualTo(ResultadoDaPartida.Aplicada)
    }

    /** O pacote que não confere: 3 pontos (nome, renomear, sincronizar). O estado antigo vale em todos. */
    @Test
    fun `queda e recusa enquanto o pacote e recusado deixam o estado antigo inteiro`() {
        for (quadro in Quadro.entries) for (falha in listOf(Falha.CAIR_ANTES, Falha.CAIR_DEPOIS, Falha.RECUSAR)) {
            for (energia in listOf(false, true)) {
                var ponto = 0
                while (true) {
                    val c = montar(quadro)
                    File(c.pastas.novo(PRONTO), "banco/meuponto.db").appendText("x")
                    val esperado = c.retrato()
                        .mapKeys { (k, _) -> k.replace("restauracao_local/${PRONTO.pasta}", "restauracao_local/${PREPARANDO.pasta}") }.toSortedMap()
                    val disco = c.falhando(ponto, falha)
                    val resultado = c.partida(disco)
                    if (!disco.falhou) break
                    val caso = "$quadro $falha no ponto $ponto energia=$energia"
                    exigirParada(resultado, caso)
                    if (energia) c.energia.cair()
                    assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
                    assertWithMessage(caso).that(c.retrato()).isEqualTo(esperado)
                    ponto++
                }
                assertThat(ponto).isEqualTo(3)
            }
        }
    }
}
