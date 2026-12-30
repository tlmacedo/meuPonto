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
    fun `sobra sem diario e apagada`() {
        val antes = cenario.retrato()
        // Restauração que morreu no preparo: pacote extraído, nada trocado, sem diário.
        cenario.pacote()

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertTrabalhoVazio()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `queda em cada etapa volta ao estado de antes`() {
        val esperado = mapOf(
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
    fun `restauracao que nao conseguiu gravar CONCLUIDA nao e desfeita na partida`() {
        trocarEstadoLocal(
            locais, cenario.pacote(),
            antesDaEtapa = { if (it == EtapaTroca.CONCLUSAO) throw IOException("disco cheio") }
        )
        val novo = cenario.retrato()

        val resultado = recuperarRestauracaoInterrompida(locais)

        // A restauração foi dada como concluída: a partida não pode devolver o estado antigo.
        assertThat(resultado).isEqualTo(Recuperacao.NADA)
        assertThat(cenario.retrato()).isEqualTo(novo)
        assertThat(cenario.empregos()).containsExactly("Do backup")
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
    fun `diario ilegivel sozinho e apagado`() {
        val antes = cenario.retrato()
        locais.trabalho.mkdirs()
        locais.diario.writeText("marca=1000\nfase=TROC")
        locais.diarioTemporario.writeText("marca=")

        val resultado = recuperarRestauracaoInterrompida(locais)

        assertThat(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertTrabalhoVazio()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `temporario do diario sem diario e sobra de troca que nao comecou`() {
        // O app morreu ao gravar o primeiro diário, antes de renomear: nada oficial foi tocado.
        val antes = cenario.retrato()
        quedaEm(cenario, EtapaTroca.DIARIO)
        locais.diarioTemporario.writeText("marca=1000\nfase=TROC")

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
        assertThat(cenario.empregos(File(guarda, locais.banco.name))).containsExactly("Atual")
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
        // O app morre de novo, já na limpeza do desfazer: tudo foi devolvido e o diário já saiu.
        val ops = OperacoesArquivo(
            apagarPasta = { alvo -> if (alvo == pastaDaMarca) throw QuedaSimulada() else alvo.deleteRecursively() }
        )
        val queda = runCatching { recuperarRestauracaoInterrompida(locais, ops) }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
        assertThat(locais.diario.exists()).isFalse()
        assertThat(pastaDaMarca.exists()).isTrue()

        val resultado = recuperarRestauracaoInterrompida(locais)

        // Sobra sem diário: só apaga. A guarda vazia de sentido não pode virar "não havia banco".
        assertThat(resultado).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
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
}
