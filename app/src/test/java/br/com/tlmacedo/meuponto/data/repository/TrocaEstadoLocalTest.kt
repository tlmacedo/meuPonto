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
        arquivosDoBanco = cenario.arquivosDoBanco()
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

    /** Manifesto do banco de antes, fotografado na montagem do cenário (depois da troca ele já é outro). */
    private lateinit var arquivosDoBanco: Map<String, Long>

    /** O diário que a troca grava no cenário: havia banco, `comprovantes` e `datastore`; [guardadas] já saíram. */
    private fun diarioDoCenario(guardadas: Set<String> = emptySet()) = DiarioRestauracao(
        CenarioRestauracaoLocal.MARCA, FaseRestauracao.TROCANDO,
        haviaBanco = true, arquivosDoBanco = arquivosDoBanco, trocaPastas = true, pastasQueExistiam = setOf("comprovantes", "datastore"),
        pastasGuardadas = guardadas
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

        // O primeiro diário (PREPARANDO) vem antes da guarda: é nele que a falha aparece.
        assertThat(falha.etapa).isEqualTo(EtapaTroca.DIARIO_DE_PREPARO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(cenario.retrato()).isEqualTo(antes)
        // O que está no lugar do diário é ilegível: nada é apagado, nem ele nem o pacote extraído.
        assertThat(File(locais.diario, "intruso").readText()).isEqualTo("x")
        assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isTrue()
        assertThat(locais.guarda(CenarioRestauracaoLocal.MARCA).exists()).isFalse()
        assertThat(cenario.empregos()).containsExactly("Atual")
    }

    @Test
    fun `falha antes da troca com diario ilegivel em disco nao apaga nada`() {
        val antes = cenario.retrato()
        val pacote = cenario.pacote()
        // Diário estragado de uma restauração anterior; o novo não consegue entrar no lugar dele.
        locais.diario.writeText("marca=999\nfase=TROC")

        val falha = falhaDe { trocarEstadoLocal(locais, pacote, OperacoesArquivo(renomear = { _, _ -> false })) }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(locais.diario.readText()).isEqualTo("marca=999\nfase=TROC")
        assertThat(locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).exists()).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    @Test
    fun `arquivo no lugar de uma pasta oficial recusa a troca antes de tocar em qualquer coisa`() {
        arquivo("comprovantes").deleteRecursively()
        arquivo("comprovantes").writeText("não é pasta")
        val antes = cenario.retrato()

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote()) }

        // Aceitar viraria falha grave no desfazer: um arquivo na guarda não vale como a pasta de antes.
        assertThat(falha.etapa).isEqualTo(EtapaTroca.DIARIO_DE_PREPARO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `arquivo no lugar de uma pasta oficial nao impede o pacote so com o banco`() {
        arquivo("comprovantes").deleteRecursively()
        arquivo("comprovantes").writeText("não é pasta")

        trocarEstadoLocal(locais, cenario.pacote(soBanco = true))

        assertThat(arquivo("comprovantes").readText()).isEqualTo("não é pasta")
        assertThat(cenario.empregos()).containsExactly("Do backup")
    }

    @Test
    fun `falha ao gravar o diario TROCANDO nao muda nada e nao deixa guarda sem diario`() {
        val antes = cenario.retrato()
        var diarios = 0
        var guardaQuandoODiarioSaiu: Boolean? = null
        // O diário PREPARANDO entra; a renomeação do TROCANDO não passa.
        val ops = OperacoesArquivo(
            renomear = { origem, destino ->
                if (destino == locais.diario && diarios++ == 1) false else origem.renameTo(destino)
            },
            sincronizarPasta = { alvo ->
                // A última coisa a acontecer é o diário sair: nesse instante a guarda já não pode existir.
                if (alvo == locais.trabalho && !locais.diario.exists()) {
                    guardaQuandoODiarioSaiu = locais.guarda(CenarioRestauracaoLocal.MARCA).exists()
                }
            }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.etapa).isEqualTo(EtapaTroca.DIARIO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertWithMessage("a guarda saiu antes do diário").that(guardaQuandoODiarioSaiu).isFalse()
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `falha antes da troca com a pasta da marca presa deixa o diario PREPARANDO para a partida`() {
        val antes = cenario.retrato()
        val pastaDaMarca = locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA)
        val ops = OperacoesArquivo(
            copiar = { _, _ -> throw IOException("disco cheio") },
            apagarPasta = { alvo -> if (alvo == pastaDaMarca) false else alvo.deleteRecursively() }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.NADA_MUDOU)
        // A guarda não saiu: o diário fica, para ela nunca ser lida como "guarda sem diário".
        assertThat(locais.guarda(CenarioRestauracaoLocal.MARCA).exists()).isTrue()
        assertThat(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.PREPARANDO)

        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.LIMPOU_SOBRAS)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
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
    fun `desfazer termina e, depois da limpeza completa, a repeticao sem prova nao e sucesso`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.TROCA_DAS_PASTAS)
        // A queda não limpa nada: é da guarda e do diário que a próxima abertura desfaz.
        val diario = lerDiario(locais)!!
        assertThat(diario.fase).isEqualTo(FaseRestauracao.TROCANDO)
        assertThat(locais.guarda(diario.marca).exists()).isTrue()
        assertThat(cenario.empregos()).containsExactly("Do backup")

        val primeira = desfazerTroca(locais, diario)

        assertThat(primeira).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()

        // Limpeza concluída: não sobra prova em disco. Repetir com o diário TROCANDO velho é igual a
        // "estado de trabalho perdido": não é sucesso, e nada é tocado nem criado. Quem repete de
        // verdade é a partida, que não acha diário e devolve NADA.
        val contagem = OperacoesComQueda(alvo = -1, depois = false)
        assertThat(desfazerTroca(locais, diario, contagem.ops)).isFalse()
        assertThat(contagem.chamadas).isEqualTo(0)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.NADA)
    }

    @Test
    fun `diario DESFEITA em disco e a prova de ja desfeito, com ou sem a pasta da marca`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // O desfazer termina e a limpeza para depois de a pasta da marca sair, antes de o diário sair.
        val pastaDaMarca = locais.pastaDaMarca(diario.marca)
        val ops = OperacoesArquivo(
            sincronizarPasta = {
                if (lerDiario(locais)?.fase == FaseRestauracao.DESFEITA && !pastaDaMarca.exists()) throw QuedaSimulada()
            }
        )
        val queda = runCatching { desfazerTroca(locais, diario, ops) }.exceptionOrNull()
        assertThat(queda).isInstanceOf(QuedaSimulada::class.java)
        assertThat(pastaDaMarca.exists()).isFalse()
        assertThat(lerDiario(locais)).isEqualTo(diario.copy(fase = FaseRestauracao.DESFEITA))

        // A prova é o diário DESFEITA lido do disco, e não a ausência da pasta: sucesso, e só limpa.
        assertThat(desfazerTroca(locais, diario)).isTrue()

        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `desfazer repetido depois de queda no meio do desfazer devolve tudo`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // Primeira tentativa: o app morre com o banco e a primeira pasta já devolvidos, ao remover a
        // pasta que não existia (logos).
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
    fun `desfazer sem a pasta da marca nunca e sucesso, com ou sem diario em disco`() {
        val diario = diarioDoCenario()
        val antes = cenario.retrato()
        val contagem = OperacoesComQueda(alvo = -1, depois = false)

        // Sem pasta da marca e sem diário: não prova que já foi desfeito (pode ser a guarda perdida
        // antes do desfazer). Falha sem tocar em nada e sem criar a pasta de trabalho.
        assertThat(desfazerTroca(locais, diario, contagem.ops)).isFalse()
        assertThat(contagem.chamadas).isEqualTo(0)
        assertThat(locais.trabalho.exists()).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)

        // Com diário em disco e sem a guarda: não há de onde devolver.
        gravarDiario(locais, diario)
        assertThat(desfazerTroca(locais, diario, contagem.ops)).isFalse()
        assertThat(contagem.chamadas).isEqualTo(0)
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
    fun `diario fica PREPARANDO ate a guarda, TROCANDO ate a conferencia e CONCLUIDA antes da limpeza`() {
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
            EtapaTroca.DIARIO_DE_PREPARO to null,
            // O diário já existe quando a guarda é criada.
            EtapaTroca.GUARDA_DO_BANCO to FaseRestauracao.PREPARANDO,
            EtapaTroca.DIARIO to FaseRestauracao.PREPARANDO,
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
    fun `falha ao gravar CONCLUIDA desfaz na hora e nao deixa diario nem guarda`() {
        val antes = cenario.retrato()

        val falha = falhaDe {
            trocarEstadoLocal(
                locais, cenario.pacote(),
                antesDaEtapa = { if (it == EtapaTroca.CONCLUSAO) throw IOException("disco cheio") }
            )
        }

        // Sem CONCLUIDA em disco a restauração não vale. O diário TROCANDO não pode ficar (a partida
        // desfaria algo dado como concluído) nem sair com a guarda em disco (seria diário perdido).
        assertThat(falha.etapa).isEqualTo(EtapaTroca.CONCLUSAO)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(cenario.empregos()).containsExactly("Atual")
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `desfazer que nao consegue gravar DESFEITA devolve false e a repeticao termina`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        // Nenhuma renomeação sobre o diário passa: tudo é devolvido, mas o fim não fica registrado.
        val ops = OperacoesArquivo(
            renomear = { origem, destino -> if (destino == locais.diario) false else origem.renameTo(destino) }
        )

        assertThat(desfazerTroca(locais, diario, ops)).isFalse()

        // Nada é limpo: diário TROCANDO, guarda do banco e descarte continuam em disco.
        assertThat(lerDiario(locais)).isEqualTo(diario)
        // (Sem abrir o banco da guarda: abrir regravaria o -shm dela, que a repetição copia de volta.)
        assertThat(File(locais.guarda(diario.marca), locais.banco.name).length()).isGreaterThan(0L)
        assertThat(File(locais.descarte(diario.marca, "comprovantes"), "novo.jpg").exists()).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)

        assertThat(desfazerTroca(locais, diario)).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
    }

    @Test
    fun `limpeza do desfazer que nao termina deixa o diario DESFEITA e a repeticao so limpa`() {
        val antes = cenario.retrato()
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        val pastaDaMarca = locais.pastaDaMarca(diario.marca)
        val ops = OperacoesArquivo(
            apagarPasta = { alvo -> if (alvo == pastaDaMarca) false else alvo.deleteRecursively() }
        )

        // Tudo foi devolvido, mas sem prova da limpeza não é sucesso (revisão do Codex, rodada 5).
        assertThat(desfazerTroca(locais, diario, ops)).isFalse()
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertThat(pastaDaMarca.exists()).isTrue()
        assertThat(lerDiario(locais)).isEqualTo(diario.copy(fase = FaseRestauracao.DESFEITA))

        // Repetir (com o diário TROCANDO que quem chama tem em memória) não devolve nada de novo.
        assertThat(desfazerTroca(locais, diario)).isTrue()
        assertThat(cenario.retrato()).isEqualTo(antes)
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
    fun `diario registra cada pasta guardada antes de a do pacote entrar`() {
        val aoEntrar = mutableMapOf<String, Set<String>>()
        val aoGuardar = mutableMapOf<String, Set<String>>()
        val ops = OperacoesArquivo(
            renomear = { origem, destino ->
                if (destino.parentFile == locais.arquivos) aoEntrar[destino.name] = lerDiario(locais)!!.pastasGuardadas
                if (destino.parentFile == locais.guarda(CenarioRestauracaoLocal.MARCA)) {
                    aoGuardar[destino.name] = lerDiario(locais)!!.pastasGuardadas
                }
                origem.renameTo(destino)
            }
        )

        trocarEstadoLocal(locais, cenario.pacote(), ops)

        // Na ida o diário ainda não diz que saiu; na entrada da do pacote, já diz.
        assertThat(aoGuardar).containsExactly("comprovantes", emptySet<String>(), "datastore", setOf("comprovantes"))
        assertThat(aoEntrar).containsExactly("comprovantes", setOf("comprovantes"), "logos", setOf("comprovantes"))
    }

    @Test
    fun `falha ao registrar a pasta guardada no diario desfaz a troca`() {
        val antes = cenario.retrato()
        var recusou = false
        val ops = OperacoesArquivo(
            renomear = { origem, destino ->
                val registro = destino == locais.diario && origem.readText().contains("guardada.comprovantes=true")
                if (registro && !recusou) { recusou = true; false } else origem.renameTo(destino)
            }
        )

        val falha = falhaDe { trocarEstadoLocal(locais, cenario.pacote(), ops) }

        assertThat(recusou).isTrue()
        assertThat(falha.etapa).isEqualTo(EtapaTroca.TROCA_DAS_PASTAS)
        assertThat(falha.desfecho).isEqualTo(DesfechoFalha.DESFEITA)
        assertThat(cenario.retrato()).isEqualTo(antes)
        assertSemSobraDeTrabalho()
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
        assertThat(lerDiario(locais)).isEqualTo(diarioDoCenario(guardadas = setOf("comprovantes", "datastore")))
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

    // ---- Guarda exigida como pasta em toda troca em curso (revisão do Codex, rodada 3) ----

    /** Sem banco de antes: pacote só com o banco, e pacote completo sem nenhuma pasta anterior. */
    private data class SemBanco(val nome: String, val soBanco: Boolean, val comPastas: Boolean)

    private val variantesSemBanco = listOf(
        SemBanco("pacote só com o banco", soBanco = true, comPastas = true),
        SemBanco("pacote completo sem pasta anterior", soBanco = false, comPastas = false)
    )

    /** Estragos na guarda: some inteira, ou há um ARQUIVO no lugar dela. */
    private val estragosNaGuarda: List<Pair<String, (File) -> Unit>> = listOf(
        "guarda removida" to { guarda -> guarda.deleteRecursively() },
        "guarda virou arquivo" to { guarda -> guarda.deleteRecursively(); guarda.writeText("não é pasta") }
    )

    private fun cenarioSemBanco(variante: SemBanco) =
        CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = false, comPastasAtuais = variante.comPastas)
            .also { cenario = it; locais = it.locais }

    @Test
    fun `desfazer sem banco de antes e com a guarda perdida falha e preserva o banco oficial e o diario`() {
        for (variante in variantesSemBanco) {
            for ((estrago, estragar) in estragosNaGuarda) {
                val ponto = "${variante.nome}, $estrago"
                cenarioSemBanco(variante)
                quedaEm(EtapaTroca.CONFERENCIA, cenario.pacote(soBanco = variante.soBanco))
                val diario = lerDiario(locais)!!
                assertWithMessage(ponto).that(diario.fase).isEqualTo(FaseRestauracao.TROCANDO)
                assertWithMessage(ponto).that(diario.haviaBanco).isFalse()
                assertWithMessage(ponto).that(diario.trocaPastas).isEqualTo(!variante.soBanco)
                if (!variante.comPastas) assertWithMessage(ponto).that(diario.pastasQueExistiam).isEmpty()
                estragar(locais.guarda(diario.marca))
                val antes = cenario.retrato()
                val evidenciaAntes = evidencia()
                val contagem = OperacoesComQueda(alvo = -1, depois = false)

                val desfez = desfazerTroca(locais, diario, contagem.ops)

                assertWithMessage(ponto).that(desfez).isFalse()
                // O banco restaurado é o único no caminho oficial: fica, byte a byte.
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(antes)
                assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                // Nada foi gravado, renomeado nem apagado: o diário continua TROCANDO, sem DESFEITA.
                assertWithMessage(ponto).that(contagem.chamadas).isEqualTo(0)
                assertWithMessage(ponto).that(lerDiario(locais)).isEqualTo(diario)
                assertWithMessage(ponto).that(evidencia()).isEqualTo(evidenciaAntes)
            }
        }
    }

    @Test
    fun `guarda perdida no meio da troca sem banco de antes vira falha grave e o banco restaurado fica`() {
        for (variante in variantesSemBanco) {
            for ((estrago, estragar) in estragosNaGuarda) {
                val ponto = "${variante.nome}, $estrago"
                cenarioSemBanco(variante)
                var oficialNaFalha = emptyMap<String, String>()

                val falha = falhaDe {
                    trocarEstadoLocal(
                        locais, cenario.pacote(soBanco = variante.soBanco),
                        validarBanco = {
                            estragar(locais.guarda(CenarioRestauracaoLocal.MARCA))
                            oficialNaFalha = cenario.retrato()
                            throw IOException("banco inválido")
                        }
                    )
                }

                assertWithMessage(ponto).that(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
                assertWithMessage(ponto).that(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficialNaFalha)
                assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                assertWithMessage(ponto).that(lerDiario(locais)?.fase).isEqualTo(FaseRestauracao.TROCANDO)
            }
        }
    }

    @Test
    fun `guarda vazia mas presente sem banco de antes continua desfazendo`() {
        for (variante in variantesSemBanco) {
            cenarioSemBanco(variante)
            val antes = cenario.retrato()
            quedaEm(EtapaTroca.CONFERENCIA, cenario.pacote(soBanco = variante.soBanco))
            val diario = lerDiario(locais)!!
            val guarda = locais.guarda(diario.marca)
            // Controle: nada havia para guardar, e mesmo assim a guarda existe como pasta (vazia).
            assertWithMessage(variante.nome).that(guarda.isDirectory).isTrue()
            assertWithMessage(variante.nome).that(guarda.list()!!.toList()).isEmpty()

            assertWithMessage(variante.nome).that(desfazerTroca(locais, diario)).isTrue()

            assertWithMessage(variante.nome).that(locais.banco.exists()).isFalse()
            assertWithMessage(variante.nome).that(cenario.retrato()).isEqualTo(antes)
            assertSemSobraDeTrabalho()
        }
    }

    // ---- Estado de trabalho perdido no desfazer imediato (revisão adversária, rodada 4) ----

    /** Destino da restauração: com ou sem banco de antes, pacote completo ou só com o banco. */
    private data class Destino(val nome: String, val comBanco: Boolean, val comPastas: Boolean, val soBanco: Boolean)

    private val destinos = listOf(
        Destino("com banco, pacote completo", comBanco = true, comPastas = true, soBanco = false),
        Destino("com banco, pacote só com o banco", comBanco = true, comPastas = true, soBanco = true),
        Destino("sem banco, pacote completo", comBanco = false, comPastas = false, soBanco = false),
        Destino("sem banco, pacote só com o banco", comBanco = false, comPastas = true, soBanco = true)
    )

    /** O que se perde com o banco do pacote já no caminho oficial e o diário `TROCANDO` só na memória. */
    private val perdasDoTrabalho: List<Pair<String, () -> Unit>> = listOf(
        "trabalho/<marca> removida" to { locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).deleteRecursively() },
        "trabalho/<marca> e diário removidos" to {
            locais.pastaDaMarca(CenarioRestauracaoLocal.MARCA).deleteRecursively()
            locais.diario.delete()
        },
        "trabalho/ inteira removida" to { locais.trabalho.deleteRecursively() }
    )

    private fun cenarioDo(destino: Destino) =
        CenarioRestauracaoLocal(pasta.newFolder(), comBancoAtual = destino.comBanco, comPastasAtuais = destino.comPastas)
            .also { cenario = it; locais = it.locais }

    @Test
    fun `estado de trabalho perdido no desfazer imediato e falha grave, nunca DESFEITA, e nada e tocado`() {
        for (destino in destinos) {
            for ((perda, perder) in perdasDoTrabalho) {
                val ponto = "${destino.nome}, $perda"
                cenarioDo(destino)
                val contagem = OperacoesComQueda(alvo = -1, depois = false)
                var oficialNaFalha = emptyMap<String, String>()
                var evidenciaNaFalha = emptySet<String>()
                var chamadasNaFalha = -1

                val falha = falhaDe {
                    trocarEstadoLocal(
                        locais, cenario.pacote(soBanco = destino.soBanco), contagem.ops,
                        validarBanco = {
                            // O banco do pacote e as pastas dele já estão no lugar oficial.
                            perder()
                            oficialNaFalha = cenario.retrato()
                            evidenciaNaFalha = evidencia()
                            chamadasNaFalha = contagem.chamadas
                            throw IOException("banco inválido")
                        }
                    )
                }

                assertWithMessage(ponto).that(falha.etapa).isEqualTo(EtapaTroca.CONFERENCIA)
                // Sem a guarda não há de onde devolver: nunca "desfeita".
                assertWithMessage(ponto).that(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
                // O banco do pacote fica, byte a byte; nada oficial é apagado nem devolvido.
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficialNaFalha)
                assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                // Nenhuma operação de arquivo depois da falha, e a pasta de trabalho não é recriada.
                assertWithMessage(ponto).that(contagem.chamadas).isEqualTo(chamadasNaFalha)
                assertWithMessage(ponto).that(evidencia()).isEqualTo(evidenciaNaFalha)
                assertWithMessage(ponto).that(locais.trabalho.exists()).isEqualTo(perda != "trabalho/ inteira removida")
            }
        }
    }

    @Test
    fun `estado de trabalho perdido ao gravar CONCLUIDA e falha grave, nunca DESFEITA`() {
        for (destino in destinos) {
            for ((perda, perder) in perdasDoTrabalho) {
                val ponto = "${destino.nome}, $perda"
                cenarioDo(destino)
                var oficialNaFalha = emptyMap<String, String>()
                var evidenciaNaFalha = emptySet<String>()

                val falha = falhaDe {
                    trocarEstadoLocal(
                        locais, cenario.pacote(soBanco = destino.soBanco),
                        antesDaEtapa = {
                            if (it == EtapaTroca.CONCLUSAO) {
                                perder()
                                oficialNaFalha = cenario.retrato()
                                evidenciaNaFalha = evidencia()
                                throw IOException("disco cheio")
                            }
                        }
                    )
                }

                assertWithMessage(ponto).that(falha.etapa).isEqualTo(EtapaTroca.CONCLUSAO)
                assertWithMessage(ponto).that(falha.desfecho).isEqualTo(DesfechoFalha.GRAVE)
                assertWithMessage(ponto).that(cenario.retrato()).isEqualTo(oficialNaFalha)
                assertWithMessage(ponto).that(cenario.empregos()).containsExactly("Do backup")
                assertWithMessage(ponto).that(evidencia()).isEqualTo(evidenciaNaFalha)
                assertWithMessage(ponto).that(locais.trabalho.exists()).isEqualTo(perda != "trabalho/ inteira removida")
            }
        }
    }

    @Test
    fun `a guarda existe como pasta e foi ao disco antes de o diario dizer TROCANDO, mesmo sem nada a guardar`() {
        val todas = variantesSemBanco.map { Triple(it.nome, false, it) } +
            Triple("com banco e pastas", true, SemBanco("", soBanco = false, comPastas = true))
        for ((nome, comBanco, variante) in todas) {
            cenario = CenarioRestauracaoLocal(pasta.newFolder(), comBanco, variante.comPastas)
            locais = cenario.locais
            val guarda = locais.guarda(CenarioRestauracaoLocal.MARCA)
            val sincronizadas = mutableListOf<File>()
            var gravouTrocando = false
            val ops = OperacoesArquivo(
                renomear = { origem, destino ->
                    // O instante em que TROCANDO passa a valer é a renomeação do temporário do diário.
                    if (destino == locais.diario && origem.readText().contains("fase=TROCANDO")) {
                        gravouTrocando = true
                        // AssertionError atravessa a troca (só `Exception` é tratada).
                        assertWithMessage("$nome: guarda como pasta").that(guarda.isDirectory).isTrue()
                        assertWithMessage("$nome: guarda e pasta da marca sincronizadas")
                            .that(sincronizadas).containsAtLeast(guarda, guarda.parentFile)
                    }
                    origem.renameTo(destino)
                },
                sincronizarPasta = { sincronizadas += it }
            )

            trocarEstadoLocal(locais, cenario.pacote(soBanco = variante.soBanco), ops)

            assertWithMessage(nome).that(gravouTrocando).isTrue()
        }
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
            "ren:no_backup/restauracao_local/diario",
            "ren:databases/meuponto.db",
            // A ida de cada pasta é registrada no diário antes de a do pacote entrar.
            "ren:$marca/guarda/comprovantes",
            "ren:no_backup/restauracao_local/diario",
            "ren:files/comprovantes",
            "ren:files/logos",
            "ren:$marca/guarda/datastore",
            "ren:no_backup/restauracao_local/diario",
            "ren:no_backup/restauracao_local/diario"
        ).inOrder()
        assertThat(registro.passos.takeWhile { it != "ren:databases/meuponto.db" }).containsExactly(
            // O diário PREPARANDO e a pasta de trabalho vão ao disco ANTES de existir guarda.
            "ren:no_backup/restauracao_local/diario", "sync:no_backup/restauracao_local", "sync:no_backup",
            // A guarda do banco e as pastas criadas para ela vão ao disco ANTES de o diário dizer TROCANDO.
            "sync:$marca/guarda", "sync:$marca", "sync:no_backup/restauracao_local", "sync:no_backup",
            "ren:no_backup/restauracao_local/diario", "sync:no_backup/restauracao_local"
        ).inOrder()
        assertThat(registro.depoisDeRenomear("databases/meuponto.db"))
            .containsExactly("sync:databases", "sync:$marca/novo/database").inOrder()
        // Pasta para a guarda: as duas pastas e, depois, o marcador de passo.
        assertThat(registro.depoisDeRenomear("$marca/guarda/comprovantes"))
            .containsExactly("sync:$marca/guarda", "sync:files", "sync:$marca").inOrder()
        assertThat(registro.depoisDeRenomear("files/comprovantes"))
            .containsExactly("sync:files", "sync:$marca/novo/files").inOrder()
        assertThat(registro.depoisDeRenomear("files/logos"))
            .containsExactly("sync:files", "sync:$marca/novo/files").inOrder()
        // Fim: CONCLUIDA durável, limpeza da marca sincronizada e, por último, o diário sai (sincronizado).
        assertThat(registro.passos.takeLast(5)).containsExactly(
            "ren:no_backup/restauracao_local/diario", "sync:no_backup/restauracao_local",
            "del:$marca", "sync:no_backup/restauracao_local", "sync:no_backup/restauracao_local"
        ).inOrder()
    }

    @Test
    fun `desfazer sincroniza cada passo da devolucao e so apaga a guarda com DESFEITA em disco`() {
        quedaEm(EtapaTroca.CONFERENCIA)
        val diario = lerDiario(locais)!!
        val registro = registro()
        val marca = "no_backup/restauracao_local/${CenarioRestauracaoLocal.MARCA}"

        assertThat(desfazerTroca(locais, diario, registro.ops)).isTrue()

        // Banco: o temporário entra por renomeação, e a pasta é sincronizada na hora.
        assertThat(registro.depoisDeRenomear("databases/meuponto.db").first()).isEqualTo("sync:databases")
        assertThat(registro.passos.dropWhile { it != "sync:$marca" })
            .containsExactly(
                // comprovantes: a do backup vai para o descarte (nada é apagado), a guardada volta e só
                // então o marcador .devolvida é gravado.
                "sync:$marca",
                "ren:$marca/descarte/comprovantes", "sync:$marca/descarte", "sync:files",
                "ren:files/comprovantes", "sync:files", "sync:$marca/guarda",
                "sync:$marca",
                // logos não existia: sai a do backup.
                "del:files/logos",
                // datastore: o pacote não trouxe; o descarte vazio é a prova, depois volta e marca.
                "sync:$marca", "sync:$marca/descarte",
                "ren:files/datastore", "sync:files", "sync:$marca/guarda",
                "sync:$marca",
                // Auxiliares copiados e pastas removidas: as duas pastas oficiais vão ao disco antes do fim.
                "sync:databases", "sync:files",
                // DESFEITA durável ANTES de a guarda e o descarte serem apagados; o diário sai por último.
                "ren:no_backup/restauracao_local/diario", "sync:no_backup/restauracao_local",
                "del:$marca", "sync:no_backup/restauracao_local", "sync:no_backup/restauracao_local"
            ).inOrder()
    }

    @Test
    fun `desfazer sem banco de antes sincroniza as remocoes antes de o diario dizer DESFEITA`() {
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
        var faseNaSincronizacao: FaseRestauracao? = null
        val ops = OperacoesArquivo(
            apagarPasta = registro.ops.apagarPasta,
            sincronizarPasta = { alvo ->
                if (alvo == locais.arquivos) faseNaSincronizacao = lerDiario(locais)?.fase
                registro.ops.sincronizarPasta(alvo)
            }
        )

        assertThat(desfazerTroca(locais, diario, ops)).isTrue()

        val marca = "no_backup/restauracao_local/${CenarioRestauracaoLocal.MARCA}"
        // Banco novo apagado e pasta do backup removida: nenhuma renomeação sincronizaria essas pastas.
        assertThat(registro.passos).containsExactly(
            "del:files/logos", "sync:databases", "sync:files",
            // DESFEITA gravado, a marca apagada e sincronizada e, por último, o diário sai.
            "sync:no_backup/restauracao_local", "del:$marca",
            "sync:no_backup/restauracao_local", "sync:no_backup/restauracao_local"
        ).inOrder()
        assertWithMessage("o diário ainda mandava desfazer quando as remoções foram sincronizadas")
            .that(faseNaSincronizacao).isEqualTo(FaseRestauracao.TROCANDO)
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
        // Um `Error` não é tratado como falha de sincronização: é o app sendo encerrado. A nona
        // sincronização é a da troca do banco, já com o diário TROCANDO em disco.
        val ops = OperacoesArquivo(sincronizarPasta = { if (chamadas++ == 8) throw QuedaSimulada() })

        val erro = runCatching { trocarEstadoLocal(locais, cenario.pacote(), ops) }.exceptionOrNull()

        assertThat(erro).isInstanceOf(QuedaSimulada::class.java)
        assertThat(recuperarRestauracaoInterrompida(locais)).isEqualTo(Recuperacao.DESFEZ)
        assertThat(cenario.retrato()).isEqualTo(antes)
    }
}
