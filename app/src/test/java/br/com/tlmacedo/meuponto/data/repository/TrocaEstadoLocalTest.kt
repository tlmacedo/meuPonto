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
        assertThat(lerDiario(locais)).isEqualTo(
            DiarioRestauracao(CenarioRestauracaoLocal.MARCA, FaseRestauracao.TROCANDO, haviaBanco = true)
        )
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
        val diario = DiarioRestauracao(CenarioRestauracaoLocal.MARCA, FaseRestauracao.TROCANDO, haviaBanco = true)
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
}
