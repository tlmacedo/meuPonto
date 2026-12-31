package br.com.tlmacedo.meuponto.data.repository

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Operações de arquivo que contam cada chamada e encerram o app (um `Error`, como um processo morto)
 * na de número [alvo], antes de executá-la ou logo depois. Com `alvo = -1` só contam.
 */
internal class OperacoesComQueda(private val alvo: Int, private val depois: Boolean) {
    var chamadas = 0
        private set

    /** A última operação pedida, para a mensagem do teste. */
    var ultima = ""
        private set

    private fun <T> passo(descricao: String, acao: () -> T): T {
        val numero = chamadas++
        ultima = descricao
        if (numero == alvo && !depois) throw QuedaSimulada()
        return acao().also { if (numero == alvo && depois) throw QuedaSimulada() }
    }

    val ops = OperacoesArquivo(
        copiar = { origem, destino -> passo("copiar ${destino.name}") { copiarParaODisco(origem, destino) } },
        apagar = { alvo -> passo("apagar ${alvo.name}") { alvo.delete() } },
        apagarPasta = { alvo -> passo("apagar pasta ${alvo.name}") { alvo.deleteRecursively() } },
        renomear = { origem, destino ->
            passo("renomear ${origem.parentFile?.name}/${origem.name} -> ${destino.parentFile?.name}/${destino.name}") {
                origem.renameTo(destino)
            }
        },
        sincronizarPasta = { alvo -> passo("sincronizar ${alvo.name}") { } }
    )
}

/**
 * Devolução de uma pasta no desfazer, com descarte (C-122, spec §6; revisão do Codex, rodada 2): a
 * pasta do pacote é renomeada para o descarte, a guardada volta e só então o marcador `.devolvida` é
 * gravado. O que não pode acontecer, em nenhum ponto: sucesso com a pasta do pacote no lugar da antiga.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DevolucaoPastaNoDesfazerTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var cenario: CenarioRestauracaoLocal
    private lateinit var locais: LocaisRestauracao

    private val marca = CenarioRestauracaoLocal.MARCA

    @Before
    fun setup() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder())
        locais = cenario.locais
    }

    private fun evidencia(locais: LocaisRestauracao = this.locais): Set<String> =
        locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet() - ""

    /** Troca interrompida com banco e pastas já trocados; devolve o diário `TROCANDO` que ficou em disco. */
    private fun trocaInterrompida(cenario: CenarioRestauracaoLocal = this.cenario): DiarioRestauracao {
        val erro = runCatching {
            trocarEstadoLocal(
                cenario.locais, cenario.pacote(),
                antesDaEtapa = { if (it == EtapaTroca.CONFERENCIA) throw QuedaSimulada() }
            )
        }.exceptionOrNull()
        assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
        return lerDiario(cenario.locais)!!
    }

    /** O desfazer morre logo depois da renomeação que chega em [destino]. */
    private fun desfazerAteRenomearPara(destino: File, diario: DiarioRestauracao) {
        val queda = runCatching {
            desfazerTroca(
                locais, diario,
                OperacoesArquivo(
                    renomear = { origem, alvo -> origem.renameTo(alvo).also { if (alvo == destino) throw QuedaSimulada() } }
                )
            )
        }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
    }

    private fun estado(nome: String) = estadoDaPastaNoDesfazer(locais, lerDiario(locais)!!, nome)

    /** Diário `TROCANDO` em que `comprovantes` existia e, conforme [saiu], já foi para a guarda. */
    private fun diarioDeComprovantes(saiu: Boolean) = DiarioRestauracao(
        marca, FaseRestauracao.TROCANDO, haviaBanco = true, arquivosDoBanco = mapOf("" to 1L), trocaPastas = true,
        pastasQueExistiam = setOf("comprovantes"), pastasGuardadas = if (saiu) setOf("comprovantes") else emptySet()
    )

    @Test
    fun `tabela de estados de uma pasta que existia`() {
        // guarda, oficial, descarte, .guardada, .devolvida → estado
        val linhas = listOf(
            // Ainda não mexida: só a oficial.
            listOf(false, true, false, false, false) to EstadoPastaNoDesfazer.NAO_MEXIDA,
            // Foi para a guarda e o app morreu antes do marcador, ou depois dele, com ou sem a do pacote no lugar.
            listOf(true, false, false, false, false) to EstadoPastaNoDesfazer.A_DEVOLVER,
            listOf(true, false, false, true, false) to EstadoPastaNoDesfazer.A_DEVOLVER,
            listOf(true, true, false, true, false) to EstadoPastaNoDesfazer.A_DEVOLVER,
            // Devolução pela metade: a do pacote já está no descarte e a guardada ainda não voltou.
            listOf(true, false, true, true, false) to EstadoPastaNoDesfazer.A_DEVOLVER,
            // Voltou, sem o marcador: o descarte é a prova.
            listOf(false, true, true, true, false) to EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR,
            listOf(false, true, true, false, false) to EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR,
            // Voltou e está marcada.
            listOf(false, true, true, true, true) to EstadoPastaNoDesfazer.DEVOLVIDA,
            listOf(false, true, false, true, true) to EstadoPastaNoDesfazer.DEVOLVIDA,
            // Guarda perdida: foi guardada, não está na guarda, e não há prova de que voltou.
            listOf(false, true, false, true, false) to EstadoPastaNoDesfazer.NAO_FECHA,
            // Guarda perdida depois de a do pacote ir para o descarte: a pasta não está em lugar nenhum.
            listOf(false, false, true, true, false) to EstadoPastaNoDesfazer.NAO_FECHA,
            listOf(false, false, false, true, false) to EstadoPastaNoDesfazer.NAO_FECHA,
            listOf(false, false, false, false, false) to EstadoPastaNoDesfazer.NAO_FECHA,
            listOf(false, false, true, true, true) to EstadoPastaNoDesfazer.NAO_FECHA,
            // Marcador de devolvida com a guardada ainda na guarda: o marcador só é gravado depois da volta.
            listOf(true, false, true, true, true) to EstadoPastaNoDesfazer.NAO_FECHA,
            listOf(true, true, false, true, true) to EstadoPastaNoDesfazer.NAO_FECHA,
            // Guarda, oficial e descarte juntos: outra pasta apareceu no lugar oficial no meio da devolução.
            listOf(true, true, true, true, false) to EstadoPastaNoDesfazer.NAO_FECHA
        )

        linhas.forEach { (presencas, esperado) ->
            val locais = CenarioRestauracaoLocal(pasta.newFolder()).locais
            val (naGuarda, oficial, descarte, guardada, devolvida) = presencas
            fun por(arquivo: File, presente: Boolean, pasta: Boolean) {
                arquivo.deleteRecursively()
                if (!presente) return
                arquivo.parentFile!!.mkdirs()
                if (pasta) arquivo.mkdirs() else arquivo.writeText("")
            }
            por(File(locais.guarda(marca), "comprovantes"), naGuarda, pasta = true)
            por(File(locais.arquivos, "comprovantes"), oficial, pasta = true)
            por(locais.descarte(marca, "comprovantes"), descarte, pasta = true)
            por(locais.marcadorGuardada(marca, "comprovantes"), guardada, pasta = false)
            por(locais.marcadorDevolvida(marca, "comprovantes"), devolvida, pasta = false)

            // O diário ainda não registrou a ida: é o caso em que o marcador é a única evidência.
            assertWithMessage("diário=não guardada; guarda, oficial, descarte, .guardada, .devolvida = %s", presencas)
                .that(estadoDaPastaNoDesfazer(locais, diarioDeComprovantes(saiu = false), "comprovantes")).isEqualTo(esperado)
            // Com a ida registrada, só muda o que era "não mexida": sem a guardada, ela se perdeu.
            val comRegistro =
                if (esperado == EstadoPastaNoDesfazer.NAO_MEXIDA) EstadoPastaNoDesfazer.NAO_FECHA else esperado
            assertWithMessage("diário=guardada; guarda, oficial, descarte, .guardada, .devolvida = %s", presencas)
                .that(estadoDaPastaNoDesfazer(locais, diarioDeComprovantes(saiu = true), "comprovantes")).isEqualTo(comRegistro)
        }
    }

    @Test
    fun `devolucao renomeia a pasta do pacote para o descarte e so marca depois da volta`() {
        val antes = cenario.retrato()
        val diario = trocaInterrompida()

        // Passo 1 feito: a do pacote está no descarte, inteira, e o lugar oficial ficou vazio.
        desfazerAteRenomearPara(locais.descarte(marca, "comprovantes"), diario)
        assertThat(File(locais.descarte(marca, "comprovantes"), "novo.jpg").readText()).isEqualTo("foto-do-backup")
        assertThat(File(locais.arquivos, "comprovantes").exists()).isFalse()
        assertThat(locais.marcadorDevolvida(marca, "comprovantes").exists()).isFalse()
        assertThat(estado("comprovantes")).isEqualTo(EstadoPastaNoDesfazer.A_DEVOLVER)

        // Passo 2 feito: a de antes voltou; o marcador ainda não existe e o descarte é a prova.
        desfazerAteRenomearPara(File(locais.arquivos, "comprovantes"), diario)
        assertThat(File(locais.arquivos, "comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
        assertThat(locais.marcadorDevolvida(marca, "comprovantes").exists()).isFalse()
        assertThat(estado("comprovantes")).isEqualTo(EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR)

        // Repetir termina, e a partida seguinte não acha nada a fazer.
        assertThat(desfazerTroca(locais, diario)).isTrue()
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEmpty()
    }

    @Test
    fun `pasta que o pacote nao trouxe volta com descarte vazio como prova`() {
        val antes = cenario.retrato()
        val diario = trocaInterrompida()
        // datastore existia e o pacote não trouxe: não há pasta no lugar oficial para descartar.
        assertThat(File(locais.arquivos, "datastore").exists()).isFalse()

        desfazerAteRenomearPara(File(locais.arquivos, "datastore"), diario)

        // Voltou e o app morreu antes do marcador. Sem o descarte vazio isto seria lido como guarda perdida.
        assertThat(locais.descarte(marca, "datastore").list()!!.toList()).isEmpty()
        assertThat(locais.marcadorDevolvida(marca, "datastore").exists()).isFalse()
        assertThat(estado("datastore")).isEqualTo(EstadoPastaNoDesfazer.DEVOLVIDA_SEM_MARCADOR)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEmpty()
    }

    @Test
    fun `desfazer completo deixa a partida sem nada a fazer e a repeticao sem prova nao e sucesso`() {
        val antes = cenario.retrato()
        val diario = trocaInterrompida()

        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEmpty()
        // A repetição legítima é a da partida: sem diário e sem pasta da marca, NADA, quantas vezes for.
        repeat(2) { assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA) }
        // Com a limpeza concluída não há prova em disco: o diário TROCANDO velho não vale como sucesso.
        repeat(2) { assertWithMessage("tentativa %s", it).that(desfazerTroca(locais, diario)).isFalse() }
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEmpty()
    }

    @Test
    fun `o que existe e nao e pasta na guarda, no lugar oficial ou no descarte nunca fecha`() {
        // guarda, oficial, descarte: "pasta", "arquivo" ou "nada". Marcadores: .guardada, .devolvida.
        val linhas = listOf(
            // Arquivo no lugar da guardada: não é a pasta de antes, e também não é "guarda ausente".
            Triple(listOf("arquivo", "pasta", "nada"), listOf(true, false), "arquivo na guarda, do pacote no lugar"),
            Triple(listOf("arquivo", "nada", "nada"), listOf(true, false), "arquivo na guarda, lugar oficial vazio"),
            Triple(listOf("arquivo", "pasta", "nada"), listOf(false, false), "arquivo na guarda sem marcador (seria não mexida)"),
            Triple(listOf("arquivo", "pasta", "nada"), listOf(true, true), "arquivo na guarda com .devolvida (seria devolvida)"),
            Triple(listOf("arquivo", "pasta", "pasta"), listOf(true, false), "arquivo na guarda com descarte (seria devolvida sem marcador)"),
            // Arquivo no descarte não prova que a pasta do pacote saiu do lugar oficial.
            Triple(listOf("nada", "pasta", "arquivo"), listOf(true, false), "arquivo no descarte como prova da volta"),
            Triple(listOf("pasta", "nada", "arquivo"), listOf(true, false), "arquivo no descarte com a guardada na guarda"),
            // Arquivo no lugar oficial não é a pasta devolvida nem a que nunca saiu.
            Triple(listOf("nada", "arquivo", "nada"), listOf(false, false), "arquivo no lugar oficial (seria não mexida)"),
            Triple(listOf("nada", "arquivo", "pasta"), listOf(true, true), "arquivo no lugar oficial (seria devolvida)"),
            Triple(listOf("pasta", "arquivo", "nada"), listOf(true, false), "arquivo no lugar oficial com a guardada na guarda")
        )

        linhas.forEach { (entradas, marcadores, caso) ->
            val locais = CenarioRestauracaoLocal(pasta.newFolder()).locais
            fun por(arquivo: File, tipo: String) {
                arquivo.deleteRecursively()
                arquivo.parentFile!!.mkdirs()
                when (tipo) {
                    "pasta" -> arquivo.mkdirs()
                    "arquivo" -> arquivo.writeText("não é pasta")
                }
            }
            por(File(locais.guarda(marca), "comprovantes"), entradas[0])
            por(File(locais.arquivos, "comprovantes"), entradas[1])
            por(locais.descarte(marca, "comprovantes"), entradas[2])
            if (marcadores[0]) locais.marcadorGuardada(marca, "comprovantes").writeText("")
            if (marcadores[1]) locais.marcadorDevolvida(marca, "comprovantes").writeText("")

            assertWithMessage(caso)
                .that(estadoDaPastaNoDesfazer(locais, diarioDeComprovantes(saiu = false), "comprovantes"))
                .isEqualTo(EstadoPastaNoDesfazer.NAO_FECHA)
        }
    }

    @Test
    fun `arquivo no lugar da pasta guardada e falha no desfazer e nada e apagado`() {
        val diario = trocaInterrompida()
        val guardada = File(locais.guarda(marca), "comprovantes")
        assertThat(guardada.deleteRecursively()).isTrue()
        guardada.writeText("não é pasta")
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()
        val contagem = OperacoesComQueda(alvo = -1, depois = false)

        // Antes: o arquivo era devolvido como se fosse a pasta de antes, e o desfazer dava sucesso.
        assertThat(desfazerTroca(locais, diario, contagem.ops)).isFalse()

        assertThat(contagem.chamadas).isEqualTo(0)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
    }

    @Test
    fun `marcador devolvida com a guarda perdida nao encobre a perda`() {
        // O defeito da rodada anterior: o marcador era gravado ANTES de a pasta voltar.
        val diario = trocaInterrompida()
        locais.marcadorDevolvida(marca, "comprovantes").writeText("")
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        // Com a guardada ainda na guarda, o marcador é uma contradição: nada é tocado.
        assertThat(desfazerTroca(locais, diario)).isFalse()
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)

        // No protocolo novo o marcador não existe antes da volta: guarda perdida é sempre falha.
        locais.marcadorDevolvida(marca, "comprovantes").delete()
        assertThat(File(locais.guarda(marca), "comprovantes").deleteRecursively()).isTrue()
        val semGuarda = evidencia()
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(semGuarda)
        assertThat(File(locais.arquivos, "comprovantes").list()!!.toList()).containsExactly("novo.jpg")
    }

    @Test
    fun `guarda, oficial e descarte juntos e falha e nada e apagado`() {
        val diario = trocaInterrompida()
        desfazerAteRenomearPara(locais.descarte(marca, "comprovantes"), diario)
        // Outro código do app recria a pasta oficial antes de a guardada voltar.
        File(locais.arquivos, "comprovantes").mkdirs()
        File(locais.arquivos, "comprovantes/intrusa.jpg").writeText("foto-de-agora")
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        val primeira = recuperarRestauracaoInterrompida(locais)
        val segunda = recuperarRestauracaoInterrompida(locais)

        assertThat(primeira).isEqualTo(Recuperacao.FALHOU)
        assertThat(segunda).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        // As três versões continuam em disco: a de antes, a do pacote e a que apareceu.
        assertThat(File(locais.guarda(marca), "comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
        assertThat(File(locais.descarte(marca, "comprovantes"), "novo.jpg").readText()).isEqualTo("foto-do-backup")
        assertThat(File(locais.arquivos, "comprovantes/intrusa.jpg").readText()).isEqualTo("foto-de-agora")
    }

    @Test
    fun `banco da guarda apagado em qualquer tentativa e falha, sem marcador que encubra`() {
        val diario = trocaInterrompida()
        // Uma tentativa já devolveu o banco (por cópia) e as pastas, e morreu antes de registrar o fim.
        desfazerAteRenomearPara(File(locais.arquivos, "datastore"), diario)
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertThat(File(locais.guarda(marca), locais.banco.name).delete()).isTrue()
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        // O banco volta por cópia e a guarda dele é exigida em toda tentativa, até o diário dizer DESFEITA.
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
    }

    @Test
    fun `queda em qualquer operacao do desfazer termina no estado de antes`() {
        val contagem = OperacoesComQueda(alvo = -1, depois = false)
        CenarioRestauracaoLocal(pasta.newFolder()).let { desfazerTroca(it.locais, trocaInterrompida(it), contagem.ops) }
        assertThat(contagem.chamadas).isGreaterThan(20)

        for (alvo in 0 until contagem.chamadas) {
            for (depois in listOf(false, true)) {
                val cenario = CenarioRestauracaoLocal(pasta.newFolder())
                val antes = cenario.retrato()
                val diario = trocaInterrompida(cenario)
                val queda = OperacoesComQueda(alvo, depois)
                val erro = runCatching { desfazerTroca(cenario.locais, diario, queda.ops) }.exceptionOrNull()
                assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
                val ponto = "queda ${if (depois) "depois" else "antes"} da operação $alvo (${queda.ultima})"

                val resultado = recuperarRestauracaoInterrompida(cenario.locais)

                // NADA só quando a queda veio depois de o diário sair (não havia mais o que fazer).
                assertWithMessage(ponto).that(resultado).isAnyOf(Recuperacao.DESFEZ, Recuperacao.NADA)
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                assertWithMessage(ponto).that(evidencia(cenario.locais)).isEmpty()
                // Repetir a partida depois disso não acha nada a fazer, sem mudar nada.
                assertWithMessage(ponto).that(recuperarRestauracaoInterrompida(cenario.locais)).isEqualTo(Recuperacao.NADA)
                // E o diário TROCANDO velho, sem prova em disco, não vale como sucesso nem toca em nada.
                assertWithMessage(ponto).that(desfazerTroca(cenario.locais, diario)).isFalse()
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                assertWithMessage(ponto).that(evidencia(cenario.locais)).isEmpty()
            }
        }
    }

    @Test
    fun `guarda apagada em qualquer ponto do desfazer nunca vira sucesso com a pasta do pacote`() {
        val contagem = OperacoesComQueda(alvo = -1, depois = false)
        CenarioRestauracaoLocal(pasta.newFolder()).let { desfazerTroca(it.locais, trocaInterrompida(it), contagem.ops) }
        var falhas = 0
        var sucessos = 0

        // comprovantes: o pacote trouxe outra no lugar. datastore: o pacote não trouxe.
        for (nome in listOf("comprovantes", "datastore")) {
            for (alvo in 0 until contagem.chamadas) {
                for (depois in listOf(false, true)) {
                    val cenario = CenarioRestauracaoLocal(pasta.newFolder())
                    val locais = cenario.locais
                    val antes = cenario.retrato()
                    val diario = trocaInterrompida(cenario)
                    val queda = OperacoesComQueda(alvo, depois)
                    runCatching { desfazerTroca(locais, diario, queda.ops) }
                    val ponto = "$nome, queda ${if (depois) "depois" else "antes"} da operação $alvo (${queda.ultima})"
                    // A guarda da pasta some entre uma tentativa e outra (se ainda estava lá).
                    val guardada = File(locais.guarda(marca), nome)
                    val perdeu = guardada.exists() && guardada.deleteRecursively()
                    val oficial = cenario.retrato()
                    val evidenciaAntes = evidencia(locais)

                    val resultado = recuperarRestauracaoInterrompida(locais)

                    if (resultado == Recuperacao.FALHOU) {
                        falhas++
                        // Falha preservando tudo: nada oficial muda e nada da pasta de trabalho é apagado.
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficial)
                        assertWithMessage(ponto).that(evidencia(locais)).isEqualTo(evidenciaAntes)
                    } else {
                        sucessos++
                        // Sucesso só com o estado de antes íntegro: a guardada já tinha voltado.
                        assertWithMessage(ponto).that(perdeu).isFalse()
                        assertWithMessage(ponto).that(resultado).isAnyOf(Recuperacao.DESFEZ, Recuperacao.NADA)
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                    }
                    // Com a guardada perdida, o resultado é sempre falha.
                    if (perdeu) assertWithMessage(ponto).that(resultado).isEqualTo(Recuperacao.FALHOU)
                }
            }
        }
        // Os dois lados da varredura aconteceram: pontos antes da volta (falha) e depois dela (sucesso).
        assertThat(falhas).isGreaterThan(0)
        assertThat(sucessos).isGreaterThan(0)
    }

    // ---- Perda parcial da guarda: guardada e marcador somem juntos (C-122, conferência depois da rodada 4) ----

    /** Some com a pasta guardada e com o marcador `.guardada` dela; o resto de `guarda/` (o banco) fica. */
    private fun perderGuardaEMarcador(locais: LocaisRestauracao, nome: String) {
        File(locais.guarda(marca), nome).deleteRecursively()
        locais.marcadorGuardada(marca, nome).delete()
    }

    @Test
    fun `guardada e marcador perdidos juntos e falha na partida e nada e apagado`() {
        trocaInterrompida()
        perderGuardaEMarcador(locais, "comprovantes")
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        // Antes: sem o marcador, a pasta do pacote era lida como "nunca saiu" e o desfazer dava sucesso.
        repeat(2) { assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU) }

        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(cenario.empregos(File(locais.guarda(marca), locais.banco.name))).containsExactly("Atual")
    }

    @Test
    fun `guardada e marcador perdidos juntos no desfazer imediato e falha grave`() {
        var oficial = emptyMap<String, String>()
        var evidenciaNaFalha = emptySet<String>()

        val erro = runCatching {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                validarBanco = {
                    perderGuardaEMarcador(locais, "comprovantes")
                    oficial = cenario.retrato()
                    evidenciaNaFalha = evidencia()
                    throw java.io.IOException("banco inválido")
                }
            )
        }.exceptionOrNull()

        // O diário usado aqui é o da memória: o avanço de cada pasta tem de estar nele também.
        assertThat((erro as FalhaTrocaLocal).desfecho).isEqualTo(DesfechoFalha.GRAVE)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaNaFalha)
    }

    @Test
    fun `perda parcial em qualquer ponto da troca ou do desfazer nunca vira sucesso com a pasta do pacote`() {
        val naTroca = OperacoesComQueda(alvo = -1, depois = false)
        CenarioRestauracaoLocal(pasta.newFolder()).let { trocarEstadoLocal(it.locais, it.pacote(), naTroca.ops) }
        val noDesfazer = OperacoesComQueda(alvo = -1, depois = false)
        CenarioRestauracaoLocal(pasta.newFolder()).let { desfazerTroca(it.locais, trocaInterrompida(it), noDesfazer.ops) }

        // O que some, de uma vez, entre a queda e a abertura seguinte.
        val perdas: List<Pair<String, (LocaisRestauracao, String) -> Unit>> = listOf(
            "guardada e .guardada" to ::perderGuardaEMarcador,
            "guardada, marcadores e descarte" to { locais, nome ->
                perderGuardaEMarcador(locais, nome)
                locais.marcadorDevolvida(marca, nome).delete()
                locais.descarte(marca, nome).deleteRecursively()
            }
        )
        val resultados = mutableMapOf<Recuperacao, Int>()

        for ((fase, chamadas) in listOf("troca" to naTroca.chamadas, "desfazer" to noDesfazer.chamadas)) {
            for ((perda, perder) in perdas) for (nome in listOf("comprovantes", "datastore")) {
                for (alvo in 0 until chamadas) for (depois in listOf(false, true)) {
                    val cenario = CenarioRestauracaoLocal(pasta.newFolder())
                    val locais = cenario.locais
                    val antes = cenario.retrato()
                    val queda = OperacoesComQueda(alvo, depois)
                    if (fase == "troca") {
                        runCatching { trocarEstadoLocal(locais, cenario.pacote(), queda.ops) }
                    } else {
                        val diario = trocaInterrompida(cenario)
                        runCatching { desfazerTroca(locais, diario, queda.ops) }
                    }
                    val ponto = "$perda de $nome, queda ${if (depois) "depois" else "antes"} da operação $alvo " +
                        "(${queda.ultima}) em $fase"
                    val perdeu = File(locais.guarda(marca), nome).exists()
                    // CONCLUIDA em disco: a restauração já vale e a guarda é só lixo.
                    val valia = lerDiario(locais)?.fase == FaseRestauracao.CONCLUIDA ||
                        (fase == "troca" && !locais.diario.exists() && !locais.pastaDaMarca(marca).exists())
                    perder(locais, nome)
                    val oficial = cenario.retrato()
                    val evidenciaAntes = evidencia(locais)

                    val resultado = recuperarRestauracaoInterrompida(locais)
                    resultados.merge(resultado, 1, Int::plus)

                    if (valia) {
                        assertWithMessage(ponto).that(resultado).isAnyOf(Recuperacao.CONCLUIU_LIMPEZA, Recuperacao.NADA)
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficial)
                    } else if (resultado == Recuperacao.FALHOU) {
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficial)
                        assertWithMessage(ponto).that(evidencia(locais)).isEqualTo(evidenciaAntes)
                    } else {
                        // Sucesso só com o estado de antes íntegro, e nunca com a guardada perdida.
                        assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                        val jaDesfeita = resultado == Recuperacao.NADA || fase == "desfazer"
                        if (!jaDesfeita) assertWithMessage(ponto).that(perdeu).isFalse()
                    }
                }
            }
        }
        // Os dois lados aconteceram: pontos em que ainda dá para desfazer e pontos em que a guarda se perdeu.
        assertThat(resultados[Recuperacao.FALHOU] ?: 0).isGreaterThan(0)
        assertThat(resultados[Recuperacao.DESFEZ] ?: 0).isGreaterThan(0)
    }

    @Test
    fun `marcador que existe e nao e arquivo nunca fecha`() {
        // Só a oficial no lugar e o diário dizendo que não saiu: seria "não mexida" ou "devolvida".
        listOf(LocaisRestauracao::marcadorGuardada, LocaisRestauracao::marcadorDevolvida).forEach { marcador ->
            val locais = CenarioRestauracaoLocal(pasta.newFolder()).locais
            marcador(locais, marca, "comprovantes").mkdirs()
            assertThat(estadoDaPastaNoDesfazer(locais, diarioDeComprovantes(saiu = false), "comprovantes"))
                .isEqualTo(EstadoPastaNoDesfazer.NAO_FECHA)
        }

        val diario = trocaInterrompida()
        // Pasta com o nome do marcador: não prova a volta nem conta como marcador ausente.
        perderGuardaEMarcador(locais, "comprovantes")
        locais.marcadorDevolvida(marca, "comprovantes").mkdirs()
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
    }
}
