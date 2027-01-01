package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import com.google.common.truth.Truth.assertWithMessage
import java.io.File

/** Pontos em que a falha foi injetada, por tipo de operação. */
internal data class PontosExercitados(val mover: Int = 0, val sincronizar: Int = 0, val conferir: Int = 0) {
    operator fun plus(tipo: TipoOperacao) = when (tipo) {
        TipoOperacao.MOVER -> copy(mover = mover + 1)
        TipoOperacao.SINCRONIZAR -> copy(sincronizar = sincronizar + 1)
        TipoOperacao.CONFERIR -> copy(conferir = conferir + 1)
    }
}

/**
 * Queda de processo, recusa e falta de memória em cada ponto da aplicação, com `Files.move` e `FileChannel.force` de verdade (C-122, spec
 * §7.3 e §7.5). A mesma matriz roda na JVM e no Android.
 *
 * Não prova nada sobre queda de energia: uma renomeação feita no disco real não volta atrás (spec §4, resíduo R2).
 *
 * @param pastaDosBancos onde ficam os bancos que servem de molde
 * @param novasPastas lugares vazios, só deste teste, a cada chamada
 */
internal class MatrizNoDiscoReal(
    private val context: Context,
    pastaDosBancos: File,
    private val novasPastas: () -> PastasRestauracao
) {
    private val antigo = BancosReais.criarComWal(context, File(pastaDosBancos, "antigo/meuponto.db"), "Atual", "So no wal")
    private val novo = BancosReais.criar(context, File(pastaDosBancos, "novo/meuponto.db"), "Do backup")

    /** [comBancoReal]: bancos e conferência do Room, com `-wal` e `-shm`. Sem ele, arquivos pequenos e também o `-journal`. */
    fun montar(tipo: TipoPacote, comBancoReal: Boolean = true): CenarioRestauracao {
        val pastas = novasPastas()
        return if (!comBancoReal) CenarioRestauracao(pastas.arquivos, tipo, pastas = pastas).montar(PRONTO)
        else CenarioRestauracao(
            pastas.arquivos, tipo, auxiliaresAntigos = emptyMap(), pastas = pastas,
            gravarBancoAntigo = { destino -> listOf("", "-wal", "-shm").forEach { File(antigo.path + it).copyTo(File(destino.path + it)) } },
            gravarBancoNovo = { novo.copyTo(it) }
        ).montar(PRONTO)
    }

    /** Injeta [falha] em todos os pontos, um por cenário, até a aplicação passar inteira sem alcançar o ponto. */
    fun falharEmCadaPonto(tipo: TipoPacote, falha: Falha, comBancoReal: Boolean = true): PontosExercitados {
        var exercitados = PontosExercitados()
        var ponto = 0
        while (true) {
            val c = montar(tipo, comBancoReal)
            val quadros = quadrosPrevistos(c.retrato(), tipo, if (comBancoReal) listOf("-wal", "-shm") else AUXILIARES)
            val conferencia = Conferencia(c, comBancoReal)
            val disco = c.discoReal(ponto, falha)
            val resultado = c.partida(disco, conferir = conferencia)
            val ultima = disco.operacoes.last()
            val caso = "$tipo bancoReal=$comBancoReal $falha no ponto $ponto, $ultima"
            if (!disco.falhou) {
                exigirConcluida(c, quadros.last(), resultado, conferencia, "$caso (sem falha)")
                return exercitados
            }

            // O processo morreu ou parou: o disco está exatamente na linha da sequência a que as renomeações feitas levam.
            assertWithMessage(caso).that(disco.operacoes).hasSize(ponto + 1)
            assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
            val parada = resultado as ResultadoDaPartida.Parada
            // Só a queda "depois" chega a fazer a operação em que a falha entrou.
            val renomeadas = disco.operacoes.count { it.tipo == TipoOperacao.MOVER } -
                if (falha != Falha.CAIR_DEPOIS && ultima.tipo == TipoOperacao.MOVER) 1 else 0
            exigirQuadro(c, quadros[renomeadas], conferencia, caso)
            if (falha == Falha.RECUSAR) {
                assertWithMessage(caso).that(parada.motivo).isEqualTo(motivoDaRecusa(ultima.tipo))
                assertWithMessage(caso).that(parada.estado?.pasta).isEqualTo(c.estadoNoDisco())
            }
            // Falta de memória não é recusa do sistema nem banco reprovado, nem mesmo durante a conferência.
            if (falha == Falha.FALTAR_MEMORIA) assertWithMessage(caso).that(parada.motivo).isEqualTo(MotivoParada.ERRO_INESPERADO)

            exigirConcluida(c, quadros.last(), c.partidaNoDiscoDoSistema(conferencia), conferencia, caso)
            exercitados += ultima.tipo
            ponto++
        }
    }

    /** Pacote que não confere: em qualquer ponto de falha, o que vale no fim é o estado antigo, byte a byte. */
    fun falharEmCadaPontoDaRecusaDoPacote(tipo: TipoPacote, falha: Falha): PontosExercitados {
        var exercitados = PontosExercitados()
        var ponto = 0
        while (true) {
            val c = montar(tipo)
            File(c.pastas.novo(PRONTO), "banco/meuponto.db").appendText("x")
            val esperado = mover(c.retrato(), "$TRABALHO/${PRONTO.pasta}", "$TRABALHO/${PREPARANDO.pasta}")
            val naoConfere = { throw AssertionError("o banco do pacote recusado não pode ser aberto") }
            val disco = c.discoReal(ponto, falha)
            val resultado = c.partida(disco, conferir = naoConfere)
            val caso = "$tipo pacote recusado, $falha no ponto $ponto, ${disco.operacoes.last()}"
            if (disco.falhou) assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
            val seguinte = if (disco.falhou) c.partidaNoDiscoDoSistema(naoConfere) else resultado
            assertWithMessage(caso).that(seguinte).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(caso).that(c.retrato()).isEqualTo(esperado)
            c.apagar()
            if (!disco.falhou) return exercitados
            exercitados += disco.operacoes.last().tipo
            ponto++
        }
    }

    /** A conferência do app, que antes de abrir o banco pela primeira vez prova que ele é o do pacote. */
    private inner class Conferencia(private val c: CenarioRestauracao, private val deVerdade: Boolean) : () -> ResultadoDaConferencia {
        var abriu = false
            private set

        override fun invoke(): ResultadoDaConferencia {
            if (!deVerdade) return ResultadoDaConferencia.Passou
            if (!abriu) {
                // `Error`, para a aplicação não tomar a falha do teste por um banco que não passou.
                if (sha256De(c.pastas.banco) != sha256De(novo)) throw AssertionError("o banco no lugar não é o do pacote")
                if (AUXILIARES.any { File(c.pastas.banco.path + it).exists() }) throw AssertionError("auxiliar ao lado do banco novo")
            }
            abriu = true
            return conferirBancoNovo(context, CenarioRestauracao.VERSAO, c.pastas.banco.absolutePath)
        }
    }

    /** Aberto, o banco novo muda de bytes e pode ter auxiliares: dali em diante o que se confere dele é o conteúdo. */
    private fun exigirQuadro(c: CenarioRestauracao, quadro: Map<String, String>, conferencia: Conferencia, caso: String) {
        fun comparavel(retrato: Map<String, String>) =
            if (conferencia.abriu) retrato.filterKeys { !it.startsWith("databases/meuponto.db") } else retrato
        assertWithMessage(caso).that(comparavel(c.retrato())).isEqualTo(comparavel(quadro))
    }

    private fun exigirConcluida(
        c: CenarioRestauracao, fim: Map<String, String>, resultado: ResultadoDaPartida, conferencia: Conferencia, caso: String
    ) {
        assertWithMessage(caso).that(resultado).isEqualTo(ResultadoDaPartida.Aplicada)
        exigirQuadro(c, fim, conferencia, caso)
        if (conferencia.abriu) {
            assertWithMessage(caso).that(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
            // Os dados que só estavam no `-wal` continuam com o banco antigo.
            assertWithMessage(caso).that(BancosReais.empregos(File(c.pastas.antigo(APLICADO), "banco/meuponto.db")))
                .containsExactly("Atual", "So no wal")
        }
        c.apagar()
    }

    private fun motivoDaRecusa(tipo: TipoOperacao) = when (tipo) {
        TipoOperacao.MOVER -> MotivoParada.RENOMEACAO_RECUSADA
        TipoOperacao.SINCRONIZAR -> MotivoParada.SINCRONIZACAO_RECUSADA
        TipoOperacao.CONFERIR -> MotivoParada.BANCO_NAO_PASSOU
    }

    private companion object {
        const val TRABALHO = "no_backup/restauracao_local"
        val AUXILIARES = listOf("-wal", "-journal", "-shm")

        fun mover(retrato: Map<String, String>, de: String, para: String): Map<String, String> = retrato.mapKeys { (caminho, _) ->
            if (caminho == de || caminho.startsWith("$de/")) para + caminho.removePrefix(de) else caminho
        }.toSortedMap()

        /**
         * O disco no começo e depois de cada renomeação: as linhas das tabelas de queda da spec §7.3, na ordem dela e
         * escritas à mão. O quadro `n` é o de quem fez `n` renomeações.
         */
        fun quadrosPrevistos(inicial: Map<String, String>, tipo: TipoPacote, auxiliares: List<String>): List<Map<String, String>> {
            val aplicando = "$TRABALHO/${APLICANDO.pasta}"
            val renomeacoes = buildList {
                add("$TRABALHO/${PRONTO.pasta}" to aplicando)
                for (sufixo in listOf("") + auxiliares) add("databases/meuponto.db$sufixo" to "$aplicando/antigo/banco/meuponto.db$sufixo")
                add("$aplicando/novo/banco/meuponto.db" to "databases/meuponto.db")
                if (tipo == TipoPacote.COMPLETO) for (pasta in listOf("comprovantes", "logos", "chamados", "datastore")) {
                    add("files/$pasta" to "$aplicando/antigo/$pasta")
                    add("$aplicando/novo/$pasta" to "files/$pasta")
                }
                add(aplicando to "$TRABALHO/${CONFERINDO.pasta}")
                add("$TRABALHO/${CONFERINDO.pasta}" to "$TRABALHO/${APLICADO.pasta}")
            }
            return renomeacoes.runningFold(inicial) { quadro, (de, para) -> mover(quadro, de, para) }
        }
    }
}
