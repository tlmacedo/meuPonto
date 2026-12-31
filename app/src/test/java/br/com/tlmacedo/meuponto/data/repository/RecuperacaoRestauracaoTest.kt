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
import java.io.IOException

/**
 * Recuperação de uma restauração local interrompida, como a partida do app vai chamar (C-122, spec
 * §6 "Na partida" e §7; plano, Tarefa 2.4). A queda é simulada com um `Error` que atravessa a troca
 * sem que nada seja limpo, como um processo encerrado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class RecuperacaoRestauracaoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var cenario: CenarioRestauracaoLocal
    private lateinit var locais: LocaisRestauracao

    @Before
    fun setup() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder())
        locais = cenario.locais
    }

    /** Deixa a troca interrompida em [etapa], como se o app tivesse sido encerrado ali. */
    private fun quedaEm(cenario: CenarioRestauracaoLocal, etapa: EtapaTroca, soBanco: Boolean = false) {
        val erro = runCatching {
            trocarEstadoLocal(
                cenario.locais, cenario.pacote(soBanco = soBanco),
                antesDaEtapa = { if (it == etapa) throw QuedaSimulada() }
            )
        }.exceptionOrNull()
        assertWithMessage("a queda simulada em %s atravessou a troca", etapa)
            .that(erro).isInstanceOf(QuedaSimulada::class.java)
    }

    private fun assertTrabalhoVazio(locais: LocaisRestauracao = this.locais) {
        assertWithMessage("sobras em %s", locais.trabalho)
            .that(locais.trabalho.listFiles().orEmpty().map { it.name }).isEmpty()
    }

    @Test
    fun `sem pasta de trabalho devolve NADA e nao cria nada`() {
        val antes = cenario.retrato()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.NADA)
        assertThat(locais.trabalho.exists()).isFalse()
        assertThat(locais.trabalho.parentFile!!.exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `pasta de trabalho vazia, sem diario e sem pasta de marca, devolve NADA em toda abertura`() {
        // Estado normal de quem já restaurou (ou desfez) e limpou: sobra só a pasta de trabalho vazia.
        locais.trabalho.mkdirs()
        val antes = cenario.retrato()

        repeat(2) { assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA) }

        assertThat(locais.trabalho.list()!!.toList()).isEmpty()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `pasta de trabalho perdida inteira no meio da troca e falha grave na hora e NADA na partida`() {
        var oficialNaFalha = emptyMap<String, String>()
        val erro = runCatching {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                validarBanco = {
                    locais.trabalho.deleteRecursively()
                    oficialNaFalha = cenario.retrato()
                    throw IOException("banco inválido")
                }
            )
        }.exceptionOrNull()
        // Quem estava com a troca na memória sabe que não desfez.
        assertThat((erro as FalhaTrocaLocal).desfecho).isEqualTo(DesfechoFalha.GRAVE)

        // Resíduo 5: sem diário e sem pasta da marca, a partida não tem como distinguir isto de quem
        // nunca restaurou. Não apaga nada e o banco do pacote fica.
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA)
        assertThat(cenario.retrato()).isEqualTo(oficialNaFalha)
        assertThat(cenario.empregos()).containsExactly("Do backup")
    }

    /** Caminho relativo de tudo o que há em `trabalho/` (diário, guarda, marcadores, descarte, pacote). */
    private fun evidencia(locais: LocaisRestauracao = this.locais): Set<String> =
        locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet()

    @Test
    fun `sobra sem diario e sem guarda e apagada`() {
        val antes = cenario.retrato()
        // Restauração que morreu no preparo: pacote extraído, nada trocado, sem diário e sem guarda.
        cenario.pacote()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertTrabalhoVazio()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `queda em cada etapa volta ao estado de antes`() {
        val esperado = mapOf(
            // Sem diário e sem guarda: só o pacote extraído.
            EtapaTroca.DIARIO_DE_PREPARO to Recuperacao.LIMPOU_SOBRAS,
            // Diário PREPARANDO: nada oficial foi tocado.
            EtapaTroca.GUARDA_DO_BANCO to Recuperacao.LIMPOU_SOBRAS,
            EtapaTroca.DIARIO to Recuperacao.LIMPOU_SOBRAS,
            EtapaTroca.TROCA_DO_BANCO to Recuperacao.DESFEZ,
            EtapaTroca.TROCA_DAS_PASTAS to Recuperacao.DESFEZ,
            EtapaTroca.CONFERENCIA to Recuperacao.DESFEZ,
            // Spec §7, etapa 8: o diário ainda diz TROCANDO, então a partida desfaz e o usuário repete.
            EtapaTroca.CONCLUSAO to Recuperacao.DESFEZ
        )
        assertThat(esperado.keys).containsExactlyElementsIn(EtapaTroca.entries)

        esperado.forEach { (etapa, recuperacao) ->
            val cenario = CenarioRestauracaoLocal(pasta.newFolder())
            val antes = cenario.retrato()
            quedaEm(cenario, etapa)

            val resultado = recuperarRestauracaoInterrompida(cenario.locais)

            assertWithMessage("recuperação depois de queda em %s", etapa).that(resultado).isEqualTo(recuperacao)
            assertWithMessage("estado oficial depois de queda em %s", etapa).that(cenario.retrato()).isEqualTo(antes)
            assertWithMessage("empregos depois de queda em %s", etapa)
                .that(cenario.empregos()).containsExactly("Atual")
            assertTrabalhoVazio(cenario.locais)
        }
    }

    @Test
    fun `queda no meio das pastas volta ao estado de antes em cada pasta`() {
        // TROCA_DAS_PASTAS é anunciada uma vez por pasta: a queda pode vir com parte delas já trocada.
        PASTAS_RESTAURADAS.indices.forEach { pastasJaTrocadas ->
            val cenario = CenarioRestauracaoLocal(pasta.newFolder())
            val antes = cenario.retrato()
            var anuncios = 0
            val erro = runCatching {
                trocarEstadoLocal(
                    cenario.locais, cenario.pacote(),
                    antesDaEtapa = {
                        if (it == EtapaTroca.TROCA_DAS_PASTAS && anuncios++ == pastasJaTrocadas) throw QuedaSimulada()
                    }
                )
            }.exceptionOrNull()
            assertThat(erro).isInstanceOf(QuedaSimulada::class.java)

            val resultado = recuperarRestauracaoInterrompida(cenario.locais)

            assertWithMessage("com %s pastas já trocadas", pastasJaTrocadas).that(resultado).isEqualTo(Recuperacao.DESFEZ)
            assertWithMessage("com %s pastas já trocadas", pastasJaTrocadas).that(cenario.retrato()).isEqualTo(antes)
            assertTrabalhoVazio(cenario.locais)
        }
    }

    @Test
    fun `queda com pacote so de banco devolve o banco e nao toca nas pastas`() {
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA, soBanco = true)

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertTrabalhoVazio()
    }

    @Test
    fun `queda sem banco no destino volta a ficar sem banco`() {
        val cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false)
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        assertThat(cenario.locais.banco.exists()).isTrue()

        val resultado = recuperarRestauracaoInterrompida(cenario.locais)

        assertThat(resultado).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.locais.banco.exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `diario CONCLUIDA so limpa e mantem o estado novo`() {
        // O app morreu na limpeza, logo depois de gravar CONCLUIDA.
        val erro = runCatching {
            trocarEstadoLocal(locais, cenario.pacote(), OperacoesArquivo(apagarPasta = { throw QuedaSimulada() }))
        }.exceptionOrNull()
        assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.CONCLUIDA)
        val novo = cenario.retrato()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.CONCLUIU_LIMPEZA)
        assertThat(cenario.retrato()).isEqualTo(novo)
        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(File(locais.arquivos, "comprovantes").list()!!.toList()).containsExactly("novo.jpg")
        assertTrabalhoVazio()
    }

    @Test
    fun `restauracao que nao conseguiu gravar CONCLUIDA ja foi desfeita e a partida nao acha nada`() {
        val antes = cenario.retrato()
        val erro = runCatching {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                antesDaEtapa = { if (it == EtapaTroca.CONCLUSAO) throw IOException("disco cheio") }
            )
        }.exceptionOrNull()
        // Relatada como falha desfeita, na hora: nunca como concluída.
        assertThat((erro as FalhaTrocaLocal).desfecho).isEqualTo(DesfechoFalha.DESFEITA)

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.NADA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Atual")
    }

    @Test
    fun `diario ilegivel com guarda nao apaga nada e devolve FALHOU`() {
        // Troca interrompida de verdade (banco e pastas já trocados) e o diário estragado em disco.
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        locais.diario.writeText("marca=1000\nfase=TROC")
        val oficial = cenario.retrato()
        val guarda = locais.guarda(CenarioRestauracaoLocal.MARCA)
        val guardaAntes = guarda.walkTopDown().filter { it.isFile }.map { it.relativeTo(guarda).path }.toSet()
        assertThat(guardaAntes).contains(locais.banco.name)

        val primeira = recuperarRestauracaoInterrompida(locais)
        val segunda = recuperarRestauracaoInterrompida(locais)

        // Estado da troca desconhecido: a guarda pode ser a única cópia do estado de antes.
        assertThat(primeira).isEqualTo(Recuperacao.FALHOU)
        assertThat(segunda).isEqualTo(Recuperacao.FALHOU)
        assertThat(guarda.walkTopDown().filter { it.isFile }.map { it.relativeTo(guarda).path }.toSet())
            .isEqualTo(guardaAntes)
        assertThat(cenario.empregos(File(guarda, locais.banco.name))).containsExactly("Atual")
        assertThat(locais.diario.readText()).isEqualTo("marca=1000\nfase=TROC")
        assertThat(cenario.retrato()).isEqualTo(oficial)
    }

    @Test
    fun `diario ilegivel com pacote extraido tambem nao apaga nada`() {
        // Sem como saber se a pasta ao lado é só o pacote ou uma guarda: não apaga.
        val antes = cenario.retrato()
        cenario.pacote()
        locais.diario.writeText("\u0000lixo")

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.FALHOU)
        assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isTrue()
        assertThat(locais.diario.exists()).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `diario ilegivel sozinho devolve FALHOU em toda abertura e nao e apagado`() {
        val conteudos = listOf("marca=1000\nfase=TROC", "", "\u0000lixo", "x".repeat(10_000))
        conteudos.forEach { conteudo ->
            val cenario = CenarioRestauracaoLocal(pasta.newFolder())
            val locais = cenario.locais
            // Troca interrompida de verdade: a pasta da marca se perdeu e o diário estragou.
            quedaEm(cenario, EtapaTroca.CONFERENCIA)
            assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).deleteRecursively()).isTrue()
            locais.diario.writeText(conteudo)
            locais.diarioTemporario.writeText("marca=")
            val oficial = cenario.retrato()

            repeat(2) { assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU) }

            // O diário é o único sinal de que o banco no lugar oficial pode ser o do pacote.
            assertThat(locais.diario.readText()).isEqualTo(conteudo)
            assertThat(locais.diarioTemporario.readText()).isEqualTo("marca=")
            assertThat(cenario.retrato()).isEqualTo(oficial)
        }
    }

    @Test
    fun `temporario do diario sem diario e sobra de troca que nao comecou`() {
        // O app morreu ao gravar o primeiro diário, antes de renomear: não há guarda, nada foi tocado.
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.DIARIO_DE_PREPARO)
        locais.diarioTemporario.writeText("marca=1000\nfase=PREP")
        assertThat(locais.guarda(CenarioRestauracaoLocal.MARCA).exists()).isFalse()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertTrabalhoVazio()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `falha ao desfazer devolve FALHOU e preserva a guarda`() {
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        val ops = OperacoesArquivo(renomear = { _, _ -> false })

        val resultado = recuperarRestauracaoInterrompida(locais, ops)

        assertThat(resultado).isEqualTo(Recuperacao.FALHOU)
        assertThat(lerDiario(locais)).isEqualTo(diario)
        val guarda = locais.guarda(diario.marca)
        // Lê uma cópia: abrir o banco dentro da guarda regravaria os auxiliares dele, que o diário confere.
        val copia = File(guarda, locais.banco.name).copyTo(File(pasta.newFolder(), locais.banco.name))
        assertThat(cenario.empregos(copia)).containsExactly("Atual")
        assertThat(File(guarda, "comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
        // O caminho oficial não fica sem banco.
        assertThat(locais.banco.exists()).isTrue()

        // Na abertura seguinte, sem o defeito, a mesma guarda desfaz tudo.
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertThat(File(locais.arquivos, "comprovantes").list()!!.toList()).containsExactly("atual.jpg")
        assertTrabalhoVazio()
    }

    @Test
    fun `excecao inesperada devolve FALHOU e nao propaga`() {
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        val ops = OperacoesArquivo(copiar = { _, _ -> throw SecurityException("sem permissão") })

        val resultado = recuperarRestauracaoInterrompida(locais, ops)

        assertThat(resultado).isEqualTo(Recuperacao.FALHOU)
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.TROCANDO)
    }

    @Test
    fun `queda depois de desfazer e antes de limpar a guarda nao apaga o banco`() {
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        val pastaDaMarca = locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA)
        // O app morre de novo, já na limpeza do desfazer: tudo foi devolvido e o diário diz DESFEITA.
        val ops = OperacoesArquivo(
            apagarPasta = { alvo -> if (alvo == pastaDaMarca) throw QuedaSimulada() else alvo.deleteRecursively() }
        )
        val queda = runCatching { recuperarRestauracaoInterrompida(locais, ops) }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
        // O diário não sai antes da guarda: fica dizendo que o desfazer terminou.
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.DESFEITA)
        assertThat(pastaDaMarca.exists()).isTrue()

        val resultado = recuperarRestauracaoInterrompida(locais)

        // Só limpa: nada é devolvido de novo, e a guarda que sobrou não vira "não havia banco".
        assertThat(resultado).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertTrabalhoVazio()
    }

    @Test
    fun `recuperar duas vezes devolve NADA na segunda`() {
        quedaEm(cenario, EtapaTroca.TROCA_DAS_PASTAS)

        val primeira = recuperarRestauracaoInterrompida(locais)
        val depoisDaPrimeira = cenario.retrato()
        val segunda = recuperarRestauracaoInterrompida(locais)

        assertThat(primeira).isEqualTo(Recuperacao.DESFEZ)
        assertThat(segunda).isEqualTo(Recuperacao.NADA)
        assertThat(cenario.retrato()).isEqualTo(depoisDaPrimeira)
    }

    @Test
    fun `guarda de pasta sumida devolve FALHOU e preserva tudo`() {
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        val guarda = locais.guarda(diario.marca)
        assertThat(File(guarda, "comprovantes").deleteRecursively()).isTrue()
        val oficial = cenario.retrato()
        val trabalhoAntes = locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet()

        val primeira = recuperarRestauracaoInterrompida(locais)
        val segunda = recuperarRestauracaoInterrompida(locais)

        // A pasta do backup não é aceita em silêncio no lugar da que se perdeu.
        assertThat(primeira).isEqualTo(Recuperacao.FALHOU)
        assertThat(segunda).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet())
            .isEqualTo(trabalhoAntes)
        assertThat(lerDiario(locais)).isEqualTo(diario)
        assertThat(cenario.empregos(File(guarda, locais.banco.name))).containsExactly("Atual")
        assertThat(File(guarda, "datastore/p.preferences_pb").readText()).isEqualTo("preferencias-atuais")
    }

    @Test
    fun `diario sem manifesto de presenca devolve FALHOU e preserva tudo`() {
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        // Diário no formato de três linhas: não diz quais pastas existiam.
        val semManifesto = "marca=${CenarioRestauracaoLocal.MARCA}\nfase=TROCANDO\nhaviaBanco=true\n"
        locais.diario.writeText(semManifesto)
        val oficial = cenario.retrato()
        val trabalhoAntes = locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet()

        val resultado = recuperarRestauracaoInterrompida(locais)

        // Nunca "nenhuma pasta existia": isso mandaria apagar as pastas que estão no lugar.
        assertThat(resultado).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet())
            .isEqualTo(trabalhoAntes)
        assertThat(locais.diario.readText()).isEqualTo(semManifesto)
    }

    @Test
    fun `pasta que nao existia antes some na recuperacao`() {
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        assertThat(File(locais.arquivos, "logos/l.png").exists()).isTrue()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.DESFEZ)
        assertThat(File(locais.arquivos, "logos").exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertTrabalhoVazio()
    }

    // ---- Diário antes da guarda; guarda sem diário é diário perdido (revisão do Codex, rodada 2) ----

    @Test
    fun `diario PREPARANDO so limpa e o estado oficial fica intocado`() {
        // Queda antes da guarda (só o diário) e queda depois dela (diário e cópia do banco).
        listOf(EtapaTroca.GUARDA_DO_BANCO to false, EtapaTroca.DIARIO to true).forEach { (etapa, comGuarda) ->
            val cenario = CenarioRestauracaoLocal(pasta.newFolder())
            val antes = cenario.retrato()
            quedaEm(cenario, etapa)
            assertThat(lerDiario(cenario.locais)?.fase).isEqualTo(FaseRestauracao.PREPARANDO)
            assertWithMessage("guarda em disco na queda em %s", etapa)
                .that(File(cenario.locais.guarda(CenarioRestauracaoLocal.MARCA), cenario.locais.banco.name).exists())
                .isEqualTo(comGuarda)
            assertThat(cenario.retrato()).isEqualTo(antes)

            val resultado = recuperarRestauracaoInterrompida(cenario.locais)

            assertWithMessage("queda em %s", etapa).that(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
            assertThat(cenario.retrato()).isEqualTo(antes)
            assertThat(cenario.empregos()).containsExactly("Atual")
            assertTrabalhoVazio(cenario.locais)
        }
    }

    @Test
    fun `diario PREPARANDO com sinal de troca devolve FALHOU e preserva tudo`() {
        // Diário que voltou no tempo: diz PREPARANDO, mas uma pasta já tinha ido para a guarda.
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        gravarDiario(
            locais, lerDiario(locais)!!.copy(fase = FaseRestauracao.PREPARANDO, pastasGuardadas = emptySet())
        )
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(File(locais.guarda(CenarioRestauracaoLocal.MARCA), "comprovantes/atual.jpg").readText())
            .isEqualTo("foto-atual")
    }

    @Test
    fun `guarda sem diario devolve FALHOU e nada e apagado`() {
        // Troca interrompida de verdade e o diário se perdeu: a guarda é a única cópia do estado de antes.
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        assertThat(locais.diario.delete()).isTrue()
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()
        val guarda = locais.guarda(CenarioRestauracaoLocal.MARCA)

        val primeira = recuperarRestauracaoInterrompida(locais)
        val segunda = recuperarRestauracaoInterrompida(locais)

        assertThat(primeira).isEqualTo(Recuperacao.FALHOU)
        assertThat(segunda).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(cenario.empregos(File(guarda, locais.banco.name))).containsExactly("Atual")
        assertThat(File(guarda, "comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
        assertThat(File(guarda, "datastore/p.preferences_pb").readText()).isEqualTo("preferencias-atuais")
    }

    @Test
    fun `guarda, marcador ou descarte sozinhos sem diario tambem devolvem FALHOU`() {
        val marca = CenarioRestauracaoLocal.MARCA
        val sobras = mapOf<String, (LocaisRestauracao) -> Unit>(
            "guarda vazia" to { it.guarda(marca).mkdirs() },
            "marcador .guardada" to { it.pastaDaMarca(marca).mkdirs(); it.marcadorGuardada(marca, "logos").writeText("") },
            "marcador .devolvida" to { it.pastaDaMarca(marca).mkdirs(); it.marcadorDevolvida(marca, "logos").writeText("") },
            "descarte" to { it.descarte(marca, "comprovantes").mkdirs() }
        )

        sobras.forEach { (nome, plantar) ->
            val cenario = CenarioRestauracaoLocal(pasta.newFolder())
            cenario.pacote()
            plantar(cenario.locais)
            val oficial = cenario.retrato()
            val evidenciaAntes = evidencia(cenario.locais)

            val resultado = recuperarRestauracaoInterrompida(cenario.locais)

            assertWithMessage(nome).that(resultado).isEqualTo(Recuperacao.FALHOU)
            assertWithMessage(nome).that(cenario.retrato()).isEqualTo(oficial)
            assertWithMessage(nome).that(evidencia(cenario.locais)).isEqualTo(evidenciaAntes)
        }
    }

    @Test
    fun `diario DESFEITA so limpa e devolve DESFEZ`() {
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // O desfazer termina, mas a pasta da marca não sai: fica o diário DESFEITA.
        val pastaDaMarca = locais.pastaDaMarca(diario.marca)
        val ops = OperacoesArquivo(apagarPasta = { alvo -> if (alvo == pastaDaMarca) false else alvo.deleteRecursively() })
        // Sem prova da limpeza não é sucesso, mesmo com tudo devolvido (revisão do Codex, rodada 5).
        assertThat(recuperarRestauracaoInterrompida(locais, ops)).isEqualTo(Recuperacao.FALHOU)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.DESFEITA)
        assertThat(locais.guarda(diario.marca).exists()).isTrue()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertTrabalhoVazio()
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA)
    }

    @Test
    fun `limpeza nao apaga a guarda de outra marca e ela vira guarda sem diario`() {
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.CONFERENCIA)
        // Guarda de uma restauração mais antiga, que o diário em disco não cobre.
        val outra = locais.guarda(999L).apply { mkdirs() }
        File(outra, "comprovantes").mkdirs()
        File(outra, "comprovantes/antiga.jpg").writeText("foto-de-outra-guarda")

        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isFalse()
        assertThat(File(outra, "comprovantes/antiga.jpg").readText()).isEqualTo("foto-de-outra-guarda")
        // Sem diário que a explique, ela não é sobra: é falha, e continua em disco.
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)
        assertThat(File(outra, "comprovantes/antiga.jpg").readText()).isEqualTo("foto-de-outra-guarda")
    }

    @Test
    fun `partida com diario TROCANDO sem banco de antes e guarda perdida devolve FALHOU e preserva tudo`() {
        // (pacote só com o banco?, havia pastas antes?)
        val variantes = listOf(true to true, false to false)
        val estragos: List<Pair<String, (File) -> Unit>> = listOf(
            "guarda removida" to { guarda -> guarda.deleteRecursively() },
            "guarda virou arquivo" to { guarda -> guarda.deleteRecursively(); guarda.writeText("não é pasta") },
            // A pasta da marca inteira some: também não há de onde devolver.
            "pasta da marca removida" to { guarda -> guarda.parentFile!!.deleteRecursively() }
        )
        for ((soBanco, comPastas) in variantes) {
            for ((estrago, estragar) in estragos) {
                val ponto = "soBanco=$soBanco comPastas=$comPastas, $estrago"
                val cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false, comPastasAtuais = comPastas)
                val locais = cenario.locais
                quedaEm(cenario, EtapaTroca.CONFERENCIA, soBanco)
                val diario = lerDiario(locais)!!
                assertWithMessage(ponto).that(diario.fase).isEqualTo(FaseRestauracao.TROCANDO)
                assertWithMessage(ponto).that(diario.haviaBanco).isFalse()
                estragar(locais.guarda(diario.marca))
                val antes = cenario.retrato()
                val evidenciaAntes = evidencia(locais)
                val contagem = OperacoesComQueda(alvo = -1, depois = false)

                val resultado = recuperarRestauracaoInterrompida(locais, contagem.ops)

                assertWithMessage(ponto).that(resultado).isEqualTo(Recuperacao.FALHOU)
                // O banco restaurado é o único no caminho oficial: fica, byte a byte.
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                // Nenhuma operação: o diário continua TROCANDO (sem DESFEITA) e nada da pasta de trabalho sai.
                assertWithMessage(ponto).that(contagem.chamadas).isEqualTo(0)
                assertWithMessage(ponto).that(lerDiario(locais)).isEqualTo(diario)
                assertWithMessage(ponto).that(evidencia(locais)).isEqualTo(evidenciaAntes)
            }
        }
    }

    @Test
    fun `diario PREPARANDO com guarda que nao e pasta devolve FALHOU e nada e apagado`() {
        quedaEm(cenario, EtapaTroca.DIARIO)
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.PREPARANDO)
        val guarda = locais.guarda(CenarioRestauracaoLocal.MARCA)
        assertThat(guarda.deleteRecursively()).isTrue()
        guarda.writeText("não é pasta")
        val oficial = cenario.retrato()
        val evidenciaAntes = evidencia()

        // Não dá para listar o que há na guarda: "não consegui ler" não é "sem sinal de troca".
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.FALHOU)

        assertThat(cenario.retrato()).isEqualTo(oficial)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
    }

    /** Estado de antes de cada varredura de queda: com ou sem banco, com ou sem pastas, pacote completo ou só o banco. */
    private data class Variante(val nome: String, val comBanco: Boolean, val comPastas: Boolean, val soBanco: Boolean) {
        fun cenario(raiz: File) = CenarioRestauracaoLocal(raiz, comBancoAtual = comBanco, comPastasAtuais = comPastas)
    }

    @Test
    fun `queda em qualquer operacao da troca nunca deixa a partida em FALHOU nem com estado misto`() {
        val variantes = listOf(
            Variante("com banco e pastas, pacote completo", comBanco = true, comPastas = true, soBanco = false),
            Variante("com banco e pastas, pacote só com o banco", comBanco = true, comPastas = true, soBanco = true),
            Variante("sem banco, pacote só com o banco", comBanco = false, comPastas = true, soBanco = true),
            Variante("sem banco e sem pastas, pacote completo", comBanco = false, comPastas = false, soBanco = false),
            Variante("sem banco e sem pastas, pacote só com o banco", comBanco = false, comPastas = false, soBanco = true)
        )
        for (variante in variantes) {
            val referencia = variante.cenario(pasta.newFolder())
            val contagem = OperacoesComQueda(alvo = -1, depois = false)
            trocarEstadoLocal(referencia.locais, referencia.pacote(soBanco = variante.soBanco), contagem.ops)
            assertWithMessage(variante.nome).that(contagem.chamadas).isGreaterThan(if (variante.soBanco) 8 else 20)

            for (alvo in 0 until contagem.chamadas) {
                for (aposExecutar in listOf(false, true)) {
                    val cenario = variante.cenario(pasta.newFolder())
                    val locais = cenario.locais
                    val antes = cenario.retrato()
                    val queda = OperacoesComQueda(alvo, aposExecutar)
                    val erro = runCatching {
                        trocarEstadoLocal(locais, cenario.pacote(soBanco = variante.soBanco), queda.ops)
                    }.exceptionOrNull()
                    assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
                    val ponto = "${variante.nome}: queda ${if (aposExecutar) "depois" else "antes"} da operação " +
                        "$alvo (${queda.ultima})"
                    // Não há janela: se o diário em disco já diz TROCANDO, a guarda existe como pasta,
                    // mesmo quando não havia nada a guardar.
                    if (lerDiario(locais)?.fase == FaseRestauracao.TROCANDO) {
                        assertWithMessage(ponto).that(locais.guarda(CenarioRestauracaoLocal.MARCA).isDirectory).isTrue()
                    }

                    val resultado = recuperarRestauracaoInterrompida(locais)

                    // Queda limpa (sem perda de arquivo) nunca termina em falha: ou tudo de antes, ou tudo do backup.
                    assertWithMessage(ponto).that(resultado).isNotEqualTo(Recuperacao.FALHOU)
                    // O retrato vem antes de abrir o banco: abrir regrava o -shm.
                    val depois = cenario.retrato()
                    val ficouODeAntes =
                        if (variante.comBanco) cenario.empregos() == listOf("Atual") else !locais.banco.exists()
                    if (ficouODeAntes) {
                        assertWithMessage(ponto).that(resultado).isNotEqualTo(Recuperacao.CONCLUIU_LIMPEZA)
                        assertWithMessage(ponto).that(depois).isEqualTo(antes)
                    } else {
                        // Só fica o estado do backup se CONCLUIDA chegou ao disco.
                        assertWithMessage(ponto).that(resultado).isAnyOf(Recuperacao.CONCLUIU_LIMPEZA, Recuperacao.NADA)
                        assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                        val arquivos = depois.filterKeys { it.startsWith("files") }
                        if (variante.soBanco) {
                            // Pacote só com o banco: as pastas são as de antes.
                            assertWithMessage(ponto).that(arquivos).isEqualTo(antes.filterKeys { it.startsWith("files") })
                        } else {
                            assertWithMessage(ponto).that(arquivos.keys)
                                .containsExactly("files/comprovantes/novo.jpg", "files/logos/l.png")
                        }
                    }
                    assertWithMessage(ponto).that(evidencia(locais) - "").isEmpty()
                }
            }
        }
    }
}
