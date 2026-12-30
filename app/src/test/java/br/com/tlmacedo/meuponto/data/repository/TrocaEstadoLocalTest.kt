package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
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
 * Troca do estado local com guarda e desfazer (C-122, spec §6 e §7; plano, Tarefa 2.3). Arquivos
 * reais em pasta temporária; "nada mudou" é comparado por hash de todo arquivo oficial.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class TrocaEstadoLocalTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var cenario: CenarioRestauracaoLocal
    private lateinit var locais: LocaisRestauracao

    @Before
    fun setup() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder())
        locais = cenario.locais
    }

    private fun arquivo(nome: String) = File(locais.arquivos, nome)

    private fun falhaDe(bloco: () -> Unit): FalhaTrocaLocal {
        val erro = runCatching(bloco).exceptionOrNull()
        assertWithMessage("o que a troca lançou").that(erro).isInstanceOf(FalhaTrocaLocal::class.java)
        return erro as FalhaTrocaLocal
    }

    private fun assertSemSobraDeTrabalho() {
        assertWithMessage("trabalho/<marca>").that(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isFalse()
        assertWithMessage("diário").that(locais.diario.exists()).isFalse()
        assertWithMessage("temporário do diário").that(locais.diarioTemporario.exists()).isFalse()
    }

    /** O diário que a troca grava no cenário: havia banco, `comprovantes` e `datastore`. */
    private fun diarioDoCenario() = DiarioRestauracao(
        CenarioRestauracaoLocal.MARCA, FaseRestauracao.TROCANDO,
        haviaBanco = true, trocaPastas = true, pastasQueExistiam = setOf("comprovantes", "datastore")
    )

    /** Caminho relativo de todo arquivo e pasta dentro de `trabalho/` (guarda, marcadores, diário). */
    private fun evidencia(): Set<String> =
        locais.trabalho.walkTopDown().map { it.relativeTo(locais.trabalho).path }.toSet()

    /** Deixa a troca interrompida em [etapa], como se o app tivesse sido encerrado ali. */
    private fun quedaEm(etapa: EtapaTroca, pacote: PacotePreparado = cenario.pacote()) {
        val erro = runCatching {
            trocarEstadoLocal(locais, pacote, antesDaEtapa = { if (it == etapa) throw QuedaSimulada() })
        }.exceptionOrNull()
        assertWithMessage("a queda simulada atravessou a troca").that(erro).isInstanceOf(QuedaSimulada::class.java)
    }

    @Test
    fun `locais de producao apontam para o banco oficial, filesDir e no_backup`() {
        val context: Context = ApplicationProvider.getApplicationContext()

        val deProducao = LocaisRestauracao.de(context)

        assertThat(deProducao.banco).isEqualTo(context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME))
        assertThat(deProducao.arquivos).isEqualTo(context.filesDir)
        assertThat(deProducao.trabalho).isEqualTo(File(context.noBackupFilesDir, "restauracao_local"))
        assertThat(PASTAS_RESTAURADAS).containsExactly("comprovantes", "logos", "chamados", "datastore").inOrder()
    }

    @Test
    fun `sucesso troca banco e pastas e nao deixa sobra`() {
        trocarEstadoLocal(locais, cenario.pacote())

        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(arquivo("comprovantes").list()!!.toList()).containsExactly("novo.jpg")
        assertThat(arquivo("logos/l.png").readText()).isEqualTo("logo-do-backup")
        // O pacote completo não trouxe datastore: continua significando "não havia arquivos".
        assertThat(arquivo("datastore").exists()).isFalse()
        // Ao lado do banco só pode haver auxiliar sem dados: nem temporário nem cópia.
        cenario.vizinhosDoBanco().forEach { vizinho ->
            assertWithMessage("vizinho do banco: %s", vizinho.name)
                .that(SUFIXOS_AUXILIARES.map { locais.banco.name + it }).contains(vizinho.name)
        }
        assertThat(cenario.wal.length()).isEqualTo(0L)
        assertThat(cenario.journal.length()).isEqualTo(0L)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `pacote so com o banco preserva as pastas`() {
        val pastasAntes = cenario.retrato().filterKeys { it.startsWith("files") }

        trocarEstadoLocal(locais, cenario.pacote(soBanco = true))

        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(cenario.retrato().filterKeys { it.startsWith("files") }).isEqualTo(pastasAntes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `restaura sem banco atual no destino`() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false)
        locais = cenario.locais
        assertThat(locais.banco.parentFile!!.exists()).isFalse()

        trocarEstadoLocal(locais, cenario.pacote())

        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(arquivo("comprovantes").list()!!.toList()).containsExactly("novo.jpg")
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha sem banco atual no destino desfaz apagando o banco novo`() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false)
        locais = cenario.locais
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(locais, cenario.pacote(), validarBanco = { throw IOException("banco inválido") })
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        // O diário dizia que não havia banco: o estado de antes é "sem banco".
        assertThat(locais.banco.exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha ao copiar o banco para a guarda nao muda nada`() {
        val antes = cenario.retrato()
        val ops = OperacoesArquivo(copiar = { _, _ -> throw IOException("disco cheio") })

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.GUARDA_DO_BANCO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(falha.cause).hasMessageThat().isEqualTo("disco cheio")
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha ao gravar o diario nao muda nada`() {
        val antes = cenario.retrato()
        // Uma pasta com conteúdo no lugar do diário: a renomeação do temporário não passa.
        File(locais.diario, "intruso").apply { parentFile!!.mkdirs() }.writeText("x")

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote()) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.DIARIO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(cenario.retrato()).isEqualTo(antes)
        // Nada foi trocado e não há diário legível: a pasta da marca não fica para trás.
        assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isFalse()
        assertThat(cenario.empregos()).containsExactly("Atual")
    }

    @Test
    fun `falha ao renomear o banco novo desfaz`() {
        val antes = cenario.retrato()
        val pacote = cenario.pacote()
        val ops = OperacoesArquivo(
            renomear = { origem, destino -> if (origem == pacote.banco) false else origem.renameTo(destino) }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, pacote, ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DO_BANCO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha ao remover um auxiliar do banco desfaz e devolve os auxiliares`() {
        val antes = cenario.retrato()
        var tentativas = 0
        // Só a primeira remoção do -shm falha (a da ida); a do desfazer passa.
        val ops = OperacoesArquivo(
            apagar = { alvo -> if (alvo == cenario.shm && tentativas++ == 0) false else alvo.delete() }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DO_BANCO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `falha na segunda pasta desfaz tudo`() {
        val antes = cenario.retrato()
        val pacote = cenario.pacote()
        val ops = OperacoesArquivo(
            renomear = { origem, destino ->
                if (origem == pacote.pastas.getValue("logos")) false else origem.renameTo(destino)
            }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, pacote, ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DAS_PASTAS)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        // Inclusive o banco, que já tinha sido trocado.
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `pasta que nao existia volta a nao ter arquivos`() {
        val antes = cenario.retrato()
        var logosEntrou = false
        // logos (que não existia) já entrou; a falha vem na última pasta, datastore.
        val ops = OperacoesArquivo(
            renomear = { origem, destino ->
                if (origem == arquivo("datastore")) {
                    logosEntrou = arquivo("logos/l.png").exists()
                    false
                } else {
                    origem.renameTo(destino)
                }
            }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertWithMessage("a pasta do pacote tinha entrado antes da falha").that(logosEntrou).isTrue()
        assertThat(arquivo("logos").listFiles().orEmpty().toList()).isEmpty()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `banco invalido na conferencia desfaz`() {
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(locais, cenario.pacote(), validarBanco = { throw IOException("banco inválido") })
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `auxiliar com dados ao lado do banco novo desfaz a troca`() {
        val antes = cenario.retrato()
        var validou = false

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                validarBanco = { validou = true },
                antesDaEtapa = { if (it == EtapaTroca.CONFERENCIA) cenario.wal.writeText("gravacoes-de-outro-banco") }
            )
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        // O banco nem chega a ser aberto: abrir incorporaria o -wal e a conferência passaria em falso.
        assertThat(validou).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `wal orfao real ao lado do banco novo desfaz a troca mesmo passando no integrity_check`() {
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                antesDaEtapa = { if (it == EtapaTroca.CONFERENCIA) cenario.plantarWalOrfaoReal() }
            )
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Atual")
    }

    @Test
    fun `auxiliar com dados que aparece durante a validacao desfaz a troca`() {
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                validarBanco = { cenario.journal.writeText("transacao-pendente") }
            )
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `desfazer que falha preserva guarda e diario`() {
        // Nenhuma renomeação sobre o banco oficial passa: nem a da ida nem a da volta.
        val ops = OperacoesArquivo(
            renomear = { origem, destino -> if (destino == locais.banco) false else origem.renameTo(destino) }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DO_BANCO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
        val guarda = locais.guarda(CenarioRestauracaoLocal.MARCA)
        assertThat(cenario.empregos(File(guarda, locais.banco.name))).containsExactly("Atual")
        assertThat(lerDiario(locais)).isEqualTo(diarioDoCenario())
        // O banco oficial nunca fica ausente, e o temporário do desfazer não sobra.
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertThat(File(locais.banco.path + SUFIXO_TEMPORARIO_DESFAZER).exists()).isFalse()
    }

    @Test
    fun `guarda sem banco com haviaBanco verdadeiro nao apaga o banco oficial`() {
        quedaEm(EtapaTroca.TROCA_DAS_PASTAS)
        val diario = lerDiario(locais)!!
        assertThat(diario.haviaBanco).isTrue()
        File(locais.guarda(diario.marca), locais.banco.name).delete()
        val antes = cenario.retrato()

        val desfez = desfazerTroca(locais, diario)

        assertThat(desfez).isFalse()
        assertThat(locais.banco.exists()).isTrue()
        // Nada é tocado: nem o banco, nem os auxiliares, nem as pastas.
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `desfazer e idempotente`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.TROCA_DAS_PASTAS)
        // A queda não limpa nada: é da guarda e do diário que a próxima abertura desfaz.
        val diario = lerDiario(locais)!!
        assertThat(diario.fase).isEqualTo(FaseRestauracao.TROCANDO)
        assertThat(locais.guarda(diario.marca).exists()).isTrue()
        assertThat(cenario.empregos()).containsExactly("Do backup")

        val primeira = desfazerTroca(locais, diario)
        val segunda = desfazerTroca(locais, diario)

        assertThat(primeira).isTrue()
        assertThat(segunda).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `desfazer repetido depois de queda no meio do desfazer devolve tudo`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // Primeira tentativa: o app morre depois de devolver o banco, ao devolver a primeira pasta.
        val queda = runCatching {
            desfazerTroca(locais, diario, OperacoesArquivo(apagarPasta = { throw QuedaSimulada() }))
        }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
        assertThat(lerDiario(locais)).isEqualTo(diario)

        val desfez = desfazerTroca(locais, diario)

        assertThat(desfez).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `desfazer sem a pasta da marca so e sucesso quando nao ha diario em disco`() {
        val diario = diarioDoCenario()
        val antes = cenario.retrato()

        // Sem pasta da marca e sem diário: já foi desfeito.
        assertThat(desfazerTroca(locais, diario)).isTrue()

        // Com diário em disco e sem a guarda: não há de onde devolver.
        gravarDiario(locais, diario)
        assertThat(desfazerTroca(locais, diario)).isFalse()
        assertThat(lerDiario(locais)).isEqualTo(diario)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `desfazer recusa restauracao ja concluida`() {
        quedaEm(EtapaTroca.CONCLUSAO)
        val diario = lerDiario(locais)!!
        val antes = cenario.retrato()

        val desfez = desfazerTroca(locais, diario.copy(fase = FaseRestauracao.CONCLUIDA))

        assertThat(desfez).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Do backup")
    }

    @Test
    fun `diario fica TROCANDO do inicio da troca ate a conferencia e CONCLUIDA antes da limpeza`() {
        val fases = mutableListOf<Pair<EtapaTroca, FaseRestauracao?>>()
        var faseNaLimpeza: FaseRestauracao? = null
        val ops = OperacoesArquivo(
            apagarPasta = { alvo ->
                if (alvo == locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA)) faseNaLimpeza = lerDiario(locais)?.fase
                alvo.deleteRecursively()
            }
        )

        trocarEstadoLocal(locais, cenario.pacote(), ops, antesDaEtapa = { fases += it to lerDiario(locais)?.fase })

        assertThat(fases).containsExactly(
            EtapaTroca.GUARDA_DO_BANCO to null,
            EtapaTroca.DIARIO to null,
            EtapaTroca.TROCA_DO_BANCO to FaseRestauracao.TROCANDO,
            // Uma chamada por pasta.
            EtapaTroca.TROCA_DAS_PASTAS to FaseRestauracao.TROCANDO,
            EtapaTroca.TROCA_DAS_PASTAS to FaseRestauracao.TROCANDO,
            EtapaTroca.TROCA_DAS_PASTAS to FaseRestauracao.TROCANDO,
            EtapaTroca.TROCA_DAS_PASTAS to FaseRestauracao.TROCANDO,
            EtapaTroca.CONFERENCIA to FaseRestauracao.TROCANDO,
            EtapaTroca.CONCLUSAO to FaseRestauracao.TROCANDO
        ).inOrder()
        assertThat(faseNaLimpeza).isEqualTo(FaseRestauracao.CONCLUIDA)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha ao gravar CONCLUIDA nao deixa diario TROCANDO para a partida desfazer`() {
        trocarEstadoLocal(
            locais, cenario.pacote(),
            antesDaEtapa = { if (it == EtapaTroca.CONCLUSAO) throw IOException("disco cheio") }
        )

        // A troca já valia: o que não pode sobrar é um diário mandando desfazer na próxima abertura.
        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(lerDiario(locais)).isNull()
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `pacote com pasta desconhecida e recusado antes de tocar em qualquer coisa`() {
        val antes = cenario.retrato()
        val pacote = cenario.pacote()
        val estranho = PacotePreparado(pacote.marca, pacote.banco, mapOf("shared_prefs" to pacote.banco), soBanco = false)

        val erro = runCatching { trocarEstadoLocal(locais, estranho) }.exceptionOrNull()

        assertThat(erro).isInstanceOf(IllegalArgumentException::class.java)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(locais.diario.exists()).isFalse()
    }

    // ---- Manifesto de presença das pastas (revisão do Codex, ponto 1) ----

    @Test
    fun `diario registra quais pastas existiam e se elas entram na troca`() {
        quedaEm(EtapaTroca.TROCA_DO_BANCO)
        assertThat(lerDiario(locais)).isEqualTo(diarioDoCenario())

        val soBanco = CenarioRestauracaoLocal(pasta.newFolder())
        runCatching {
            trocarEstadoLocal(
                soBanco.locais, soBanco.pacote(soBanco = true),
                antesDaEtapa = { if (it == EtapaTroca.CONFERENCIA) throw QuedaSimulada() }
            )
        }
        assertThat(lerDiario(soBanco.locais)).isEqualTo(diarioDoCenario().copy(trocaPastas = false))
    }

    @Test
    fun `guarda de pasta sumida nao declara sucesso e nada e apagado`() {
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // A pasta oficial foi para a guarda e a guarda dela se perdeu: no lugar está a do backup.
        assertThat(File(locais.guarda(diario.marca), "comprovantes").deleteRecursively()).isTrue()
        assertThat(arquivo("comprovantes").list()!!.toList()).containsExactly("novo.jpg")
        val antes = cenario.retrato()
        val evidenciaAntes = evidencia()

        val primeira = desfazerTroca(locais, diario)
        val segunda = desfazerTroca(locais, diario)

        assertThat(primeira).isFalse()
        assertThat(segunda).isFalse()
        // Nem o banco é devolvido: nada oficial muda, e diário e guarda ficam como evidência.
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
        assertThat(lerDiario(locais)).isEqualTo(diario)
        assertThat(cenario.empregos(File(locais.guarda(diario.marca), locais.banco.name))).containsExactly("Atual")
    }

    @Test
    fun `guarda de pasta sumida durante a troca vira falha grave`() {
        // A guarda de comprovantes some logo depois de a pasta do backup entrar; a falha vem na conferência.
        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                validarBanco = {
                    File(locais.guarda(CenarioRestauracaoLocal.MARCA), "comprovantes").deleteRecursively()
                    throw IOException("banco inválido")
                }
            )
        }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
        assertThat(lerDiario(locais)).isEqualTo(diarioDoCenario())
        assertThat(locais.guarda(CenarioRestauracaoLocal.MARCA).exists()).isTrue()
        assertThat(arquivo("comprovantes").list()!!.toList()).containsExactly("novo.jpg")
    }

    @Test
    fun `pasta que existia e sumiu do lugar oficial e da guarda e falha grave`() {
        // Pacote sem datastore: a oficial saiu para a guarda e nada entrou no lugar.
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        assertThat(arquivo("datastore").exists()).isFalse()
        assertThat(File(locais.guarda(diario.marca), "datastore").deleteRecursively()).isTrue()
        // Sem o marcador o caso continua sendo falha: a pasta não está em lugar nenhum.
        locais.marcadorGuardada(diario.marca, "datastore").delete()
        val antes = cenario.retrato()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `pasta que nao existia antes some no desfazer`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        assertThat(diario.pastasQueExistiam).doesNotContain("logos")
        assertThat(arquivo("logos/l.png").exists()).isTrue()
        // Não há marca nenhuma na guarda para a pasta que não existia: quem manda é o diário.
        assertThat(File(locais.guarda(diario.marca), "logos").exists()).isFalse()

        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(arquivo("logos").exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `guarda com pasta que o diario diz que nao existia e falha e nada e apagado`() {
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        File(locais.guarda(diario.marca), "logos").apply { mkdirs() }.resolve("antigo.png").writeText("logo-antigo")
        val antes = cenario.retrato()
        val evidenciaAntes = evidencia()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(evidencia()).isEqualTo(evidenciaAntes)
    }

    @Test
    fun `guarda com banco que o diario diz que nao havia nao apaga o banco oficial`() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false)
        locais = cenario.locais
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        assertThat(diario.haviaBanco).isFalse()
        locais.banco.copyTo(File(locais.guarda(diario.marca), locais.banco.name))
        val antes = cenario.retrato()

        assertThat(desfazerTroca(locais, diario)).isFalse()

        assertThat(locais.banco.exists()).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `pacote so de banco nao toca nas pastas no desfazer mesmo com pasta nova no lugar`() {
        quedaEm(EtapaTroca.CONFERENCIA, cenario.pacote(soBanco = true))
        val diario = lerDiario(locais)!!
        assertThat(diario.trocaPastas).isFalse()
        // Uma pasta que não existia antes aparece (outro código do app): não é da troca, fica.
        arquivo("logos").mkdirs()
        arquivo("logos/depois.png").writeText("logo-novo")

        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(arquivo("logos/depois.png").readText()).isEqualTo("logo-novo")
        assertThat(arquivo("comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
        assertThat(cenario.empregos()).containsExactly("Atual")
    }

    @Test
    fun `desfazer repetido depois de devolver uma pasta nao confunde devolvida com perdida`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // O app morre no desfazer logo depois de comprovantes voltar ao lugar (datastore ainda na guarda).
        val queda = runCatching {
            desfazerTroca(
                locais, diario,
                OperacoesArquivo(
                    renomear = { origem, destino ->
                        origem.renameTo(destino).also { if (destino == arquivo("comprovantes")) throw QuedaSimulada() }
                    }
                )
            )
        }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
        assertThat(File(locais.guarda(diario.marca), "comprovantes").exists()).isFalse()
        assertThat(arquivo("comprovantes/atual.jpg").exists()).isTrue()

        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `pasta que nao existia e aparece antes da vez dela desfaz a troca`() {
        val antes = cenario.retrato()
        var anuncios = 0

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                antesDaEtapa = {
                    // Segunda pasta da lista: logos, que não existia quando o diário foi gravado.
                    if (it == EtapaTroca.TROCA_DAS_PASTAS && anuncios++ == 1) arquivo("logos").mkdirs()
                }
            )
        }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DAS_PASTAS)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(arquivo("logos").exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    // ---- Renomeações duráveis (revisão do Codex, ponto 2) ----

    /** Registra, em ordem, renomeações (`ren:<destino>`), sincronizações (`sync:<pasta>`) e remoções de pasta. */
    private class Registro(private val raiz: File) {
        val passos = mutableListOf<String>()
        private fun nome(arquivo: File) = arquivo.absoluteFile.relativeTo(raiz).path
        val ops = OperacoesArquivo(
            renomear = { origem, destino -> origem.renameTo(destino).also { if (it) passos += "ren:${nome(destino)}" } },
            apagarPasta = { alvo -> alvo.deleteRecursively().also { passos += "del:${nome(alvo)}" } },
            sincronizarPasta = { alvo -> passos += "sync:${nome(alvo)}" }
        )

        /** Os passos entre a renomeação para [destino] e a renomeação seguinte. */
        fun depoisDeRenomear(destino: String): List<String> =
            passos.drop(passos.indexOf("ren:$destino") + 1).takeWhile { !it.startsWith("ren:") }
    }

    private fun registro() = Registro(locais.banco.parentFile!!.parentFile!!)

    @Test
    fun `cada renomeacao da troca e seguida da sincronizacao das pastas de origem e destino`() {
        val registro = registro()
        val marca = "no_backup/restauracao_local/${CenarioRestauracaoLocal.MARCA}"

        trocarEstadoLocal(locais, cenario.pacote(), registro.ops)

        val renomeacoes = registro.passos.filter { it.startsWith("ren:") }
        assertThat(renomeacoes).containsExactly(
            "ren:no_backup/restauracao_local/diario",
            "ren:databases/meuponto.db",
            "ren:$marca/guarda/comprovantes",
            "ren:files/comprovantes",
            "ren:files/logos",
            "ren:$marca/guarda/datastore",
            "ren:no_backup/restauracao_local/diario"
        ).inOrder()
        // A guarda do banco e as pastas criadas para ela vão ao disco ANTES de o diário dizer TROCANDO.
        assertThat(registro.passos.takeWhile { !it.startsWith("ren:") }).containsExactly(
            "sync:$marca/guarda", "sync:$marca", "sync:no_backup/restauracao_local", "sync:no_backup"
        ).inOrder()
        assertThat(registro.depoisDeRenomear("no_backup/restauracao_local/diario"))
            .containsExactly("sync:no_backup/restauracao_local")
        assertThat(registro.depoisDeRenomear("databases/meuponto.db"))
            .containsExactly("sync:databases", "sync:$marca/novo/database").inOrder()
        // Pasta para a guarda: as duas pastas e, depois, o marcador de passo.
        assertThat(registro.depoisDeRenomear("$marca/guarda/comprovantes"))
            .containsExactly("sync:$marca/guarda", "sync:files", "sync:$marca").inOrder()
        assertThat(registro.depoisDeRenomear("files/comprovantes"))
            .containsExactly("sync:files", "sync:$marca/novo/files").inOrder()
        assertThat(registro.depoisDeRenomear("files/logos"))
            .containsExactly("sync:files", "sync:$marca/novo/files").inOrder()
        // Fim: CONCLUIDA durável, limpeza, diário apagado e a pasta de trabalho sincronizada de novo.
        assertThat(registro.passos.takeLast(4)).containsExactly(
            "ren:no_backup/restauracao_local/diario", "sync:no_backup/restauracao_local",
            "del:$marca", "sync:no_backup/restauracao_local"
        ).inOrder()
    }

    @Test
    fun `desfazer sincroniza cada devolucao e a saida do diario antes de limpar a guarda`() {
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        val registro = registro()
        val marca = "no_backup/restauracao_local/${CenarioRestauracaoLocal.MARCA}"

        assertThat(desfazerTroca(locais, diario, registro.ops)).isTrue()

        // Banco: o temporário entra por renomeação, e a pasta é sincronizada na hora.
        assertThat(registro.depoisDeRenomear("databases/meuponto.db").first()).isEqualTo("sync:databases")
        assertThat(registro.passos.dropWhile { it != "sync:$marca" })
            .containsExactly(
                // comprovantes: marcador .devolvida, sai a do backup, volta a guardada.
                "sync:$marca", "del:files/comprovantes", "ren:files/comprovantes", "sync:files", "sync:$marca/guarda",
                // logos não existia: sai a do backup.
                "del:files/logos",
                // datastore: o pacote não trouxe, não há o que apagar.
                "sync:$marca", "ren:files/datastore", "sync:files", "sync:$marca/guarda",
                // Auxiliares copiados e pastas removidas: as duas pastas oficiais vão ao disco antes de o diário sair.
                "sync:databases", "sync:files",
                // O diário sai e a saída vai ao disco ANTES de a guarda ser apagada.
                "sync:no_backup/restauracao_local", "del:$marca"
            ).inOrder()
    }

    @Test
    fun `desfazer sem banco de antes sincroniza as remocoes antes de o diario sair`() {
        cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false)
        locais = cenario.locais
        // Só logos (que não existia) entra: a última coisa que o desfazer faz nas pastas é uma remoção.
        File(locais.arquivos, "datastore").deleteRecursively()
        File(locais.arquivos, "comprovantes").deleteRecursively()
        val completo = cenario.pacote()
        val pacote = PacotePreparado(completo.marca, completo.banco, completo.pastas.filterKeys { it == "logos" }, false)
        quedaEm(EtapaTroca.CONFERENCIA, pacote)
        val diario = lerDiario(locais)!!
        assertThat(diario.haviaBanco).isFalse()
        assertThat(diario.pastasQueExistiam).isEmpty()
        val registro = registro()
        var diarioNaSincronizacao: Boolean? = null
        val ops = OperacoesArquivo(
            apagarPasta = registro.ops.apagarPasta,
            sincronizarPasta = { alvo ->
                if (alvo == locais.arquivos) diarioNaSincronizacao = locais.diario.exists()
                registro.ops.sincronizarPasta(alvo)
            }
        )

        assertThat(desfazerTroca(locais, diario, ops)).isTrue()

        val marca = "no_backup/restauracao_local/${CenarioRestauracaoLocal.MARCA}"
        // Banco novo apagado e pasta do backup removida: nenhuma renomeação sincronizaria essas pastas.
        assertThat(registro.passos).containsExactly(
            "del:files/logos", "sync:databases", "sync:files", "sync:no_backup/restauracao_local", "del:$marca"
        ).inOrder()
        assertWithMessage("o diário ainda estava em disco quando as remoções foram sincronizadas")
            .that(diarioNaSincronizacao).isTrue()
        assertThat(locais.banco.exists()).isFalse()
        assertThat(arquivo("logos").exists()).isFalse()
    }

    @Test
    fun `falha da sincronizacao nao quebra a troca`() {
        var tentativas = 0
        val ops = OperacoesArquivo(sincronizarPasta = { tentativas++; throw IOException("pasta não abre") })

        trocarEstadoLocal(locais, cenario.pacote(), ops)

        assertThat(tentativas).isGreaterThan(0)
        assertThat(cenario.empregos()).containsExactly("Do backup")
        assertThat(arquivo("comprovantes").list()!!.toList()).containsExactly("novo.jpg")
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha da sincronizacao nao quebra o desfazer`() {
        val antes = cenario.retrato()
        val ops = OperacoesArquivo(sincronizarPasta = { throw IOException("pasta não abre") })

        val falha = falhaDe {
            trocarEstadoLocal(locais, cenario.pacote(), ops, validarBanco = { throw IOException("banco inválido") })
        }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `queda dentro da sincronizacao atravessa e a recuperacao desfaz`() {
        val antes = cenario.retrato()
        var chamadas = 0
        // Um `Error` não é tratado como falha de sincronização: é o app sendo encerrado.
        val ops = OperacoesArquivo(sincronizarPasta = { if (chamadas++ == 8) throw QuedaSimulada() })

        val erro = runCatching { trocarEstadoLocal(locais, cenario.pacote(), ops) }.exceptionOrNull()

        assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }
}
