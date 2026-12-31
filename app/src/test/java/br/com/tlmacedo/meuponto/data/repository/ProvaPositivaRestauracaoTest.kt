package br.com.tlmacedo.meuponto.data.repository

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/** Como uma operação de arquivo falha. */
internal enum class ModoFalha {
    /** Devolve `false` (a cópia, que não devolve nada, lança). */
    NEGA,

    /** Lança `IOException`. */
    LANCA,

    /** Informa sucesso sem ter feito: `true` sem apagar nem renomear, cópia pela metade. */
    MENTE
}

/**
 * Operações de arquivo em que a de número [alvo] falha como diz [modo]; com [persistente], todas as
 * seguintes também. O app continua vivo (é a diferença para [OperacoesComQueda]). `alvo = -1` só conta.
 */
internal class OperacoesComFalha(
    private val alvo: Int,
    private val modo: ModoFalha = ModoFalha.NEGA,
    private val persistente: Boolean = false
) {
    var chamadas = 0
        private set
    var falhou = ""
        private set

    private fun passo(descricao: String, acao: () -> Boolean): Boolean {
        val numero = chamadas++
        if (alvo < 0 || numero < alvo || (numero > alvo && !persistente)) return acao()
        if (falhou.isEmpty()) falhou = descricao
        return when (modo) {
            ModoFalha.NEGA -> false
            ModoFalha.LANCA -> throw IOException("falha simulada")
            ModoFalha.MENTE -> true
        }
    }

    val ops = OperacoesArquivo(
        copiar = { origem, destino ->
            var copiou = false
            val informado = passo("copiar ${destino.name}") { copiarParaODisco(origem, destino); copiou = true; true }
            if (!informado) throw IOException("falha simulada")
            if (!copiou) destino.writeBytes(origem.readBytes().let { it.copyOf(it.size / 2) })
        },
        apagar = { arquivo -> passo("apagar ${arquivo.name}") { arquivo.delete() } },
        apagarPasta = { pasta -> passo("apagar pasta ${pasta.name}") { pasta.deleteRecursively() } },
        renomear = { origem, destino ->
            passo("renomear ${origem.name} -> ${destino.parentFile?.name}/${destino.name}") { origem.renameTo(destino) }
        },
        sincronizarPasta = { }
    )
}

/**
 * Sucesso só com prova positiva (C-122, spec §6, "Prova de cada sucesso"; revisão do Codex, rodada 5).
 *
 * As duas varreduras cobrem as classes de defeito que as rodadas de revisão acharam uma a uma:
 * operação de arquivo que falha (ou mente) com o app vivo, e arquivo da pasta de trabalho que some.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ProvaPositivaRestauracaoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var cenario: CenarioRestauracaoLocal
    private lateinit var locais: LocaisRestauracao

    private val marca = CenarioRestauracaoLocal.MARCA

    @Before
    fun setup() {
        novoCenario()
    }

    /** Com `-journal` com conteúdo ao lado do banco: os três auxiliares existem antes da troca. */
    private fun novoCenario(comBanco: Boolean = true, comPastas: Boolean = true) {
        cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBanco, comPastas)
        locais = cenario.locais
        if (comBanco) cenario.journal.writeText("journal-antigo")
    }

    private fun evidencia(): Set<String> =
        locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet() - ""

    private fun assertLimpo(ponto: String = "") {
        assertWithMessage("$ponto: trabalho/<marca>").that(locais.pastaDaMarca(marca).exists()).isFalse()
        assertWithMessage("$ponto: diário").that(locais.diario.exists()).isFalse()
    }

    private fun assertEstadoDoBackup(ponto: String, soBanco: Boolean = false) {
        assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
        if (!soBanco) {
            assertWithMessage(ponto).that(cenario.retrato().keys.filter { it.startsWith("files") })
                .containsExactly("files/comprovantes/novo.jpg", "files/logos/l.png")
        }
    }

    private fun interromperEm(etapa: EtapaTroca, soBanco: Boolean = false): DiarioRestauracao {
        val erro = runCatching {
            trocarEstadoLocal(
                locais, cenario.pacote(soBanco = soBanco), antesDaEtapa = { if (it == etapa) throw QuedaSimulada() }
            )
        }.exceptionOrNull()
        assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
        return lerDiario(locais)!!
    }

    private fun falhaDe(bloco: () -> Unit): FalhaTrocaLocal {
        val erro = runCatching(bloco).exceptionOrNull()
        assertWithMessage("o que a troca lançou").that(erro).isInstanceOf(FalhaTrocaLocal::class.java)
        return erro as FalhaTrocaLocal
    }

    private fun naoApaga(alvo: File) = OperacoesArquivo(
        apagar = { if (it == alvo) false else it.delete() },
        apagarPasta = { if (it == alvo) false else it.deleteRecursively() }
    )

    /** A pasta da marca e o diário: qualquer um dos dois que fique impede o sucesso. */
    private fun restosPossiveis() = listOf(locais.pastaDaMarca(marca), locais.diario)

    // ---- Defeito A: a limpeza final precisa de prova ----

    @Test
    fun `desfazer com a limpeza presa nao e sucesso, e a repeticao so limpa`() {
        for (indice in 0..1) {
            novoCenario()
            val antes = cenario.retrato()
            val diario = interromperEm(EtapaTroca.CONFERENCIA)
            val preso = restosPossiveis()[indice]

            // Enquanto o resto não sai, é falha: na hora, na repetição e na partida.
            assertWithMessage(preso.name).that(desfazerTroca(locais, diario, naoApaga(preso))).isFalse()
            assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.DESFEITA)
            assertThat(cenario.retrato()).isEqualTo(antes)
            assertThat(desfazerTroca(locais, diario, naoApaga(preso))).isFalse()
            assertThat(recuperarRestauracaoInterrompida(locais, naoApaga(preso))).isEqualTo(Recuperacao.FALHOU)
            assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.DESFEITA)

            // Dados gravados depois do desfazer não podem ser cobertos por outra devolução: só limpa.
            File(locais.arquivos, "comprovantes/depois.jpg").writeText("foto-nova")
            val comNova = cenario.retrato()
            assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)
            assertThat(cenario.retrato()).isEqualTo(comNova)
            assertLimpo(preso.name)
        }
    }

    @Test
    fun `conclusao com a limpeza presa e falha grave, sem desfazer, e a partida so limpa`() {
        for (indice in 0..1) {
            novoCenario()
            val preso = restosPossiveis()[indice]

            val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), naoApaga(preso)) }

            assertThat(falha.etapa).isEqualTo(EtapaTroca.CONCLUSAO)
            assertThat(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
            // CONCLUIDA está em disco: a troca não pode ser desfeita, nem agora nem na partida.
            assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.CONCLUIDA)
            assertEstadoDoBackup(preso.name)
            assertThat(recuperarRestauracaoInterrompida(locais, naoApaga(preso))).isEqualTo(Recuperacao.FALHOU)
            assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.CONCLUIDA)
            assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.CONCLUIU_LIMPEZA)
            assertEstadoDoBackup(preso.name)
            assertLimpo(preso.name)
        }
    }

    @Test
    fun `diario CONCLUIDA em disco nunca e desfeito, mesmo com o TROCANDO na memoria`() {
        val diario = interromperEm(EtapaTroca.CONCLUSAO)
        gravarDiario(locais, diario.copy(fase = FaseRestauracao.CONCLUIDA))
        val evidenciaAntes = evidencia()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertEstadoDoBackup("CONCLUIDA em disco")
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.CONCLUIU_LIMPEZA)
    }

    @Test
    fun `partida que nao consegue limpar o preparo devolve FALHOU ate conseguir`() {
        val antes = cenario.retrato()
        interromperEm(EtapaTroca.DIARIO)
        restosPossiveis().forEach { preso ->
            assertWithMessage(preso.name).that(recuperarRestauracaoInterrompida(locais, naoApaga(preso)))
                .isEqualTo(Recuperacao.FALHOU)
            // O diário não sai antes do resto.
            assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.PREPARANDO)
        }
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.LIMPOU_SOBRAS)

        // Sem diário: só o pacote extraído.
        cenario.pacote()
        assertThat(recuperarRestauracaoInterrompida(locais, naoApaga(locais.pastaDaMarca(marca))))
            .isEqualTo(Recuperacao.FALHOU)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    // ---- Defeito B: os auxiliares do banco têm manifesto ----

    @Test
    fun `auxiliar perdido, cortado ou trocado na guarda e falha e nada e tocado`() {
        val estragos: List<Pair<String, (File) -> Unit>> = listOf(
            "sumiu" to { it.delete() },
            "mudou de tamanho" to { it.appendText("x") },
            "virou pasta" to { it.delete(); it.mkdirs() }
        )
        for (sufixo in listOf("") + SUFIXOS_AUXILIARES) for ((estrago, estragar) in estragos) {
            novoCenario()
            val ponto = "guarda/meuponto.db$sufixo $estrago"
            val diario = interromperEm(EtapaTroca.CONFERENCIA)
            estragar(File(locais.guarda(marca), locais.banco.name + sufixo))
            val oficial = cenario.retrato()
            val evidenciaAntes = evidencia()
            val contagem = OperacoesComQueda(alvo = -1, depois = false)

            assertWithMessage(ponto).that(desfazerTroca(locais, diario, contagem.ops)).isFalse()
            assertWithMessage(ponto).that(recuperarRestauracaoInterrompida(locais, contagem.ops)).isEqualTo(Recuperacao.FALHOU)

            assertWithMessage(ponto).that(contagem.chamadas).isEqualTo(0)
            assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficial)
            assertWithMessage(ponto).that(evidencia()).isEqualTo(evidenciaAntes)
            assertWithMessage(ponto).that(lerDiario(locais)).isEqualTo(diario)
        }
    }

    @Test
    fun `auxiliar na guarda que nao existia antes e falha e nada e tocado`() {
        cenario.journal.delete()
        val diario = interromperEm(EtapaTroca.CONFERENCIA)
        File(locais.guarda(marca), locais.banco.name + "-journal").writeText("de onde veio?")
        val oficial = cenario.retrato()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `auxiliar sem banco volta como estava`() {
        // Sem o arquivo principal, o que houver ao lado também é estado de antes.
        novoCenario(comBanco = false)
        locais.banco.parentFile!!.mkdirs()
        cenario.journal.writeText("journal-sem-banco")
        val antes = cenario.retrato()
        val diario = interromperEm(EtapaTroca.CONFERENCIA)

        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    // ---- Outros pontos da varredura ----

    @Test
    fun `nova troca nao usa nem apaga a guarda que ja existe com a mesma marca`() {
        interromperEm(EtapaTroca.CONFERENCIA)
        // O diário se perdeu: a guarda é a única cópia do estado de antes.
        locais.diario.delete()
        val evidenciaAntes = evidencia()
        val oficial = cenario.retrato()
        val pacote = PacotePreparado(marca, File(locais.pastaDaMarca(marca), "novo/outro.db"), emptyMap(), soBanco = true)

        val falha = falhaDe { trocarEstadoLocal(locais, pacote) }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
    }

    @Test
    fun `falha antes da troca nao apaga o diario de outra restauracao`() {
        val antes = cenario.retrato()
        val outra = interromperEm(EtapaTroca.DIARIO)
        val pacote = cenario.pacote(marca = 2_000L)

        // O diário da nova não entra: em disco continua o da outra.
        val falha = falhaDe { trocarEstadoLocal(locais, pacote, OperacoesArquivo(renomear = { _, _ -> false })) }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(lerDiario(locais)).isEqualTo(outra)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEmpty()
    }

    @Test
    fun `temporario de um diario que ja passou do preparo, sem o diario, e diario perdido`() {
        val diario = interromperEm(EtapaTroca.CONFERENCIA)
        locais.diario.renameTo(locais.diarioTemporario)
        locais.pastaDaMarca(diario.marca).deleteRecursively()

        repeat(2) { assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU) }

        assertThat(evidencia()).containsExactly("diario.tmp")
        assertEstadoDoBackup("banco do pacote no lugar")
    }

    @Test
    fun `pacote sem o banco ou com arquivo no lugar de pasta e recusado antes de tocar em qualquer coisa`() {
        val antes = cenario.retrato()
        val estragos = listOf<(PacotePreparado) -> Unit>(
            { it.banco.delete() },
            { it.banco.writeText("") },
            { it.pastas.getValue("logos").run { deleteRecursively(); writeText("não é pasta") } }
        )
        estragos.forEach { estragar ->
            val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote().also(estragar)) }
            assertThat(falha.etapa).isEqualTo(EtapaTroca.DIARIO_DE_PREPARO)
            assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
            assertThat(cenario.retrato()).isEqualTo(antes)
        }
    }

    @Test
    fun `pasta do pacote que some depois de entrar nao vira restauracao concluida`() {
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(), validarBanco = { File(locais.arquivos, "comprovantes").deleteRecursively() }
            )
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `nao conseguir olhar nao e o mesmo que nao existir`() {
        assumeFalse("root lê tudo", System.getProperty("user.name") == "root")
        interromperEm(EtapaTroca.CONFERENCIA)
        val pai = locais.trabalho.parentFile!!
        val databases = locais.banco.parentFile!!
        val outro = CenarioRestauracaoLocal(pasta.newFolder())
        val bancosDoOutro = outro.locais.banco.parentFile!!
        try {
            // Pasta fechada: `File.exists()` devolve false para o que está dentro dela.
            pai.setExecutable(false)
            assertThat(locais.trabalho.exists()).isFalse()
            assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
            pai.setExecutable(true)

            // Banco que não dá para ver não é "sem banco": a troca nem começa.
            val pacote = outro.pacote()
            bancosDoOutro.setExecutable(false)
            val falha = falhaDe { trocarEstadoLocal(outro.locais, pacote) }
            assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        } finally {
            listOf(pai, databases, bancosDoOutro).forEach { it.setExecutable(true) }
        }
        assertThat(outro.empregos()).containsExactly("Atual")
    }

    // ---- Varreduras ----

    private data class Variante(val comBanco: Boolean, val comPastas: Boolean, val soBanco: Boolean)

    private val variantes = listOf(
        Variante(comBanco = true, comPastas = true, soBanco = false),
        Variante(comBanco = true, comPastas = true, soBanco = true),
        Variante(comBanco = false, comPastas = false, soBanco = false)
    )

    /** Falha sem perda de arquivo: a partida seguinte, sem o defeito, sempre resolve para um dos dois estados. */
    private fun assertPartidaResolve(ponto: String, antes: Map<String, String>, soBanco: Boolean) {
        val fase = lerDiario(locais)?.fase
        val resultado = recuperarRestauracaoInterrompida(locais)
        assertWithMessage(ponto).that(resultado).isNotEqualTo(Recuperacao.FALHOU)
        if (fase == FaseRestauracao.CONCLUIDA) {
            assertWithMessage(ponto).that(resultado).isEqualTo(Recuperacao.CONCLUIU_LIMPEZA)
            assertEstadoDoBackup(ponto, soBanco)
        } else {
            assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
        }
        assertWithMessage(ponto).that(evidencia()).isEmpty()
    }

    @Test
    fun `operacao que falha ou mente em qualquer ponto da troca nunca vira sucesso indevido`() {
        for (variante in variantes) {
            novoCenario(variante.comBanco, variante.comPastas)
            val contagem = OperacoesComFalha(alvo = -1)
            trocarEstadoLocal(locais, cenario.pacote(soBanco = variante.soBanco), contagem.ops)

            for (alvo in 0 until contagem.chamadas) for (modo in ModoFalha.entries) for (persistente in listOf(false, true)) {
                novoCenario(variante.comBanco, variante.comPastas)
                val antes = cenario.retrato()
                val falhas = OperacoesComFalha(alvo, modo, persistente)
                val erro = runCatching {
                    trocarEstadoLocal(locais, cenario.pacote(soBanco = variante.soBanco), falhas.ops)
                }.exceptionOrNull()
                val ponto = "$variante: $modo na operação $alvo (${falhas.falhou}), persistente=$persistente, erro=$erro"

                if (erro == null) {
                    assertEstadoDoBackup(ponto, variante.soBanco)
                    assertLimpo(ponto)
                    continue
                }
                when ((erro as FalhaTrocaLocal).desfecho) {
                    DesfechoFalha.NADA_MUDOU -> assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                    DesfechoFalha.DESFEITA -> {
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                        assertLimpo(ponto)
                    }
                    DesfechoFalha.GRAVE -> assertWithMessage(ponto).that(lerDiario(locais)).isNotNull()
                }
                assertPartidaResolve(ponto, antes, variante.soBanco)
            }
        }
    }

    @Test
    fun `operacao que falha ou mente em qualquer ponto da partida nunca vira sucesso indevido`() {
        for (variante in variantes) for (etapa in listOf(EtapaTroca.DIARIO, EtapaTroca.CONFERENCIA)) {
            fun preparar(): Map<String, String> {
                novoCenario(variante.comBanco, variante.comPastas)
                return cenario.retrato().also { interromperEm(etapa, variante.soBanco) }
            }
            preparar()
            val contagem = OperacoesComFalha(alvo = -1)
            recuperarRestauracaoInterrompida(locais, contagem.ops)

            for (alvo in 0 until contagem.chamadas) for (modo in ModoFalha.entries) for (persistente in listOf(false, true)) {
                val antes = preparar()
                val falhas = OperacoesComFalha(alvo, modo, persistente)
                val resultado = recuperarRestauracaoInterrompida(locais, falhas.ops)
                val ponto = "$variante, $etapa: $modo na operação $alvo (${falhas.falhou}), persistente=$persistente → $resultado"

                if (resultado != Recuperacao.FALHOU) {
                    assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                    assertLimpo(ponto)
                }
                assertPartidaResolve(ponto, antes, variante.soBanco)
            }
        }
    }

    @Test
    fun `cada arquivo da pasta de trabalho que some sozinho nunca vira sucesso indevido`() {
        // Resíduo 8 da spec: arquivo perdido DENTRO de uma pasta guardada não tem manifesto que acuse.
        fun residuo(caminho: String) = Regex("""\d+/guarda/(comprovantes|datastore)/.+""").matches(caminho)
        var falhas = 0
        var sucessos = 0
        for (noDesfazer in listOf(false, true)) {
            fun executar(queda: OperacoesComQueda) {
                if (noDesfazer) {
                    val diario = interromperEm(EtapaTroca.CONFERENCIA)
                    runCatching { desfazerTroca(locais, diario, queda.ops) }
                } else {
                    runCatching { trocarEstadoLocal(locais, cenario.pacote(), queda.ops) }
                }
            }
            novoCenario()
            val contagem = OperacoesComQueda(alvo = -1, depois = false)
            executar(contagem)

            for (alvo in 0 until contagem.chamadas) {
                var indice = 0
                while (true) {
                    novoCenario()
                    val antes = cenario.retrato()
                    val queda = OperacoesComQueda(alvo, depois = true)
                    executar(queda)
                    val caminho = evidencia().filterNot(::residuo).sorted().getOrNull(indice++) ?: break
                    val valia = lerDiario(locais)?.fase == FaseRestauracao.CONCLUIDA
                    File(locais.trabalho, caminho).deleteRecursively()
                    val oficial = cenario.retrato()
                    val evidenciaAntes = evidencia()
                    val ponto = "desfazer=$noDesfazer, queda depois de $alvo (${queda.ultima}), sumiu $caminho"

                    when (recuperarRestauracaoInterrompida(locais)) {
                        Recuperacao.FALHOU -> {
                            falhas++
                            assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficial)
                            assertWithMessage(ponto).that(evidencia()).isEqualTo(evidenciaAntes)
                        }
                        else -> {
                            sucessos++
                            if (valia) assertEstadoDoBackup(ponto)
                            else assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                            assertLimpo(ponto)
                        }
                    }
                }
            }
        }
        assertThat(falhas).isGreaterThan(0)
        assertThat(sucessos).isGreaterThan(0)
    }
}
