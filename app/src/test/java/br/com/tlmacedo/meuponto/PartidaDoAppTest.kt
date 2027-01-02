package br.com.tlmacedo.meuponto

import android.app.Application
import android.os.UserManager
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.restauracao.BancosReais
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoDoPortao
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.data.local.restauracao.MotivoDoPortao
import br.com.tlmacedo.meuponto.data.local.restauracao.MotivoParada
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.TAG_DA_PARTIDA
import br.com.tlmacedo.meuponto.data.local.restauracao.retratoDe
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File

/** A partida com a [MeuPontoApplication] de verdade e arquivos reais (C-122, spec §7.1, §8 e §8.2, plano Tarefa 3.2). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PartidaDoAppTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private lateinit var context: Application
    private lateinit var pastas: PastasRestauracao

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        pastas = PastasRestauracao.de(context)
    }

    @After
    fun fechar() = PortaoDaPartida.redefinir()

    private fun cenario(estragarNovo: (File) -> Unit = {}) = CenarioRestauracao(
        raiz = temporaria.root,
        auxiliaresAntigos = emptyMap(),
        gravarBancoAntigo = { BancosReais.criar(context, it, "Atual") },
        gravarBancoNovo = { BancosReais.criar(context, it, "Do backup"); estragarNovo(it) },
        pastas = pastas
    )

    private fun CenarioRestauracao.comPacote(estado: EstadoRestauracao) = montar(estado, app = BuildConfig.VERSION_CODE)

    private fun motivoDaParada(): MotivoParada? =
        ((PortaoDaPartida.estado as? EstadoDoPortao.Fechado)?.motivo as? MotivoDoPortao.RestauracaoParada)?.parada?.motivo

    @Test
    fun `sem restauracao, o portao abre e nada e criado`() {
        val antes = pastas.trabalho.parentFile!!.list()!!.toSet()
        PartidaSimulada(context).anexar()
        assertThat(PortaoDaPartida.aberto).isTrue()
        assertThat(pastas.trabalho.parentFile!!.list()!!.toSet()).isEqualTo(antes)
    }

    @Test
    fun `pronto termina aplicado, e o portao so abre depois da conferencia`() {
        val c = cenario().comPacote(PRONTO)
        val abertoDuranteAConferencia = mutableListOf<Boolean>()

        PartidaSimulada(context, aoConsultarBanco = { abertoDuranteAConferencia += PortaoDaPartida.aberto }).anexar()

        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Aberto)
        assertThat(c.estadoNoDisco()).isEqualTo(APLICADO.pasta)
        assertThat(BancosReais.empregos(pastas.banco)).containsExactly("Do backup")
        assertThat(BancosReais.empregos(File(pastas.antigo(APLICADO), "banco/meuponto.db"))).containsExactly("Atual")
        assertThat(abertoDuranteAConferencia).isNotEmpty()
        assertThat(abertoDuranteAConferencia).doesNotContain(true)
    }

    @Test
    fun `preparando abre com os dados antigos`() {
        val c = cenario().comPacote(PREPARANDO)
        val antes = c.retrato()
        PartidaSimulada(context).anexar()
        assertThat(PortaoDaPartida.aberto).isTrue()
        assertThat(c.retrato()).isEqualTo(antes)
    }

    @Test
    fun `banco novo que nao abre fecha o portao e mantem o antigo`() {
        val c = cenario(estragarNovo = BancosReais::esquemaComLixo).comPacote(PRONTO)
        PartidaSimulada(context).anexar()
        assertThat(motivoDaParada()).isEqualTo(MotivoParada.BANCO_NAO_PASSOU)
        assertThat(c.estadoNoDisco()).isEqualTo(CONFERINDO.pasta)
        assertThat(BancosReais.empregos(File(pastas.antigo(CONFERINDO), "banco/meuponto.db"))).containsExactly("Atual")
    }

    @Test
    fun `aplicando impossivel fecha, e com o portao fechado nada do app roda`() {
        val c = cenario().comPacote(APLICANDO)
        check(pastas.lista(APLICANDO).delete())
        val antes = c.retrato()

        val partida = PartidaSimulada(context).anexar()
        assertThat(motivoDaParada()).isEqualTo(MotivoParada.LISTA_ILEGIVEL)
        partida.app.onCreate()

        assertWithMessage("super.onCreate() injetaria").that(partida.injetou()).isFalse()
        assertThat(c.retrato()).isEqualTo(antes)
    }

    @Test
    fun `aparelho ainda bloqueado espera o desbloqueio sem olhar o disco`() {
        val c = cenario().comPacote(PRONTO)
        val antes = c.retrato()
        shadowOf(context.getSystemService(UserManager::class.java)).setUserUnlocked(false)

        val partida = PartidaSimulada(context, semBackup = { error("os arquivos não estão acessíveis") }).anexar()
        partida.app.onCreate()

        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Fechado(MotivoDoPortao.AguardandoDesbloqueio))
        assertThat(partida.injetou()).isFalse()
        assertThat(c.retrato()).isEqualTo(antes)
    }

    @Test
    fun `erro inesperado sem a pasta de trabalho abre o app`() {
        // `getDatabasePath` falha antes de qualquer decisão; o caminho da pasta de trabalho não depende dele.
        for (erro in listOf(IllegalStateException("mensagem"), OutOfMemoryError("mensagem"))) {
            ShadowLog.clear()
            PartidaSimulada(context, aoConsultarBanco = { throw erro }).anexar()
            assertWithMessage("$erro").that(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Aberto)
            assertWithMessage("$erro").that(pastas.trabalho.exists()).isFalse()
            // O app abre, mas o erro não some: fica no log, pelo tipo e sem a mensagem dele.
            val registro = ShadowLog.getLogsForTag(TAG_DA_PARTIDA).single()
            assertThat(registro.type).isEqualTo(Log.WARN)
            assertThat(registro.msg).contains(erro.javaClass.simpleName)
            assertThat(registro.msg).doesNotContain("mensagem")
        }
    }

    @Test
    fun `erro inesperado com a pasta de trabalho, vazia ou com pacote, fecha o portao`() {
        check(pastas.trabalho.mkdirs())
        for (preparar in listOf({}, { cenario().comPacote(PRONTO); Unit })) {
            preparar()
            val antes = retratoDe(pastas.trabalho)
            val partida = PartidaSimulada(context, aoConsultarBanco = { error("x") }).anexar()
            partida.app.onCreate()
            assertThat(motivoDaParada()).isEqualTo(MotivoParada.ERRO_INESPERADO)
            assertThat(partida.injetou()).isFalse()
            assertThat(retratoDe(pastas.trabalho)).isEqualTo(antes)
        }
    }

    /** Sem saber se o aparelho foi desbloqueado, não achar a pasta não prova que ela não existe. */
    @Test
    fun `erro ao consultar o desbloqueio fecha o portao mesmo sem a pasta`() {
        PartidaSimulada(context, aoConsultarServico = { error("x") }).anexar()
        assertThat(motivoDaParada()).isEqualTo(MotivoParada.ERRO_INESPERADO)

        // Só a primeira consulta falha, e a segunda diz que o aparelho continua bloqueado.
        shadowOf(context.getSystemService(UserManager::class.java)).setUserUnlocked(false)
        var consultas = 0
        PartidaSimulada(context, aoConsultarServico = { check(consultas++ > 0) }).anexar()
        assertThat(consultas).isEqualTo(2)
        assertThat(motivoDaParada()).isEqualTo(MotivoParada.ERRO_INESPERADO)
    }

    @Test
    fun `erro inesperado sem como chegar a pasta, inclusive falta de memoria, fecha o portao e nao derruba o processo`() {
        // Aqui a falha é no próprio caminho da pasta de trabalho, e continua na segunda consulta: não dá para saber se ela existe.
        for (erro in listOf(IllegalStateException("x"), OutOfMemoryError("x"))) {
            val partida = PartidaSimulada(context, semBackup = { throw erro }).anexar()
            partida.app.onCreate()
            assertWithMessage("$erro").that(motivoDaParada()).isEqualTo(MotivoParada.ERRO_INESPERADO)
            assertWithMessage("$erro").that(partida.injetou()).isFalse()
        }
    }
}
