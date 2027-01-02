package br.com.tlmacedo.meuponto.presentation.restauracao

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composer
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.PartidaSimulada
import br.com.tlmacedo.meuponto.data.local.restauracao.AvisoDaRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.ConclusaoDaRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.ItemRestaurado
import br.com.tlmacedo.meuponto.data.local.restauracao.MotivoParada
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.ResultadoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.TipoPacote
import br.com.tlmacedo.meuponto.data.local.restauracao.diagnosticoDaRestauracao
import br.com.tlmacedo.meuponto.presentation.MainActivity
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.bloqueio.BloqueioActivity
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio
import br.com.tlmacedo.meuponto.presentation.restauracao.RestauracaoParadaActivity.Companion.EXTRA_DEPOIS_DE_TENTAR
import br.com.tlmacedo.meuponto.presentation.startup.ConditionalSplashUiState
import br.com.tlmacedo.meuponto.presentation.util.encerrarProcesso
import br.com.tlmacedo.meuponto.presentation.util.reiniciarParaAplicar
import br.com.tlmacedo.meuponto.presentation.widget.WidgetConfigActivity
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import java.io.File

/** A tela de parada, o desvio das três telas do app e o reinício (C-122, spec §8.3 e §9, plano Tarefa 4.2). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR-w360dp-h800dp")
class RestauracaoParadaActivityTest {

    @get:Rule(order = 0)
    val temporaria = TemporaryFolder()

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val pastas = PastasRestauracao.de(app)
    private var encerramentos = 0

    @Before
    fun setup() {
        RestauracaoParadaActivity.encerrar = { encerramentos++ }
    }

    @After
    fun desfazer() {
        RestauracaoParadaActivity.encerrar = ::encerrarProcesso
        FirebaseApp.getApps(app).forEach { it.delete() }
        PortaoDaPartida.redefinir()
    }

    private fun parar(motivo: MotivoParada = MotivoParada.BANCO_NAO_PASSOU) = PortaoDaPartida.decidir(
        ResultadoDaPartida.Parada(motivo, EstadoRestauracao.CONFERINDO, ItemRestaurado.BANCO, "abertura e conferência")
    )

    private fun abrirParada(intent: Intent = RestauracaoParadaActivity.intent(app)) =
        Robolectric.buildActivity(RestauracaoParadaActivity::class.java, intent).setup()

    private fun iniciada(): Intent? = shadowOf(app).nextStartedActivity

    private fun textos(vararg esperados: String) = esperados.forEach { composeRule.onNodeWithText(it).assertExists() }

    @Test
    fun `o texto e o mesmo nos oito motivos`() {
        assertThat(MotivoParada.entries).hasSize(8)
        for (motivo in MotivoParada.entries) {
            parar(motivo)
            val tela = abrirParada()
            textos(
                "A restauração não terminou",
                "O app não conseguiu concluir a restauração do backup. Nada foi apagado.",
                "Não desinstale o app nem limpe os dados dele.",
                "O registro automático, os lembretes e o backup automático ficam parados até isso se resolver. " +
                    "Anote seus horários para registrar depois.",
                "Se tentar de novo não resolver, envie o diagnóstico ao suporte."
            )
            composeRule.onNodeWithText(motivo.name, substring = true).assertDoesNotExist()
            composeRule.onNodeWithText(TENTAMOS).assertDoesNotExist()
            tela.close()
        }
    }

    @Test
    fun `com o portao aberto segue para o app`() {
        PortaoDaPartida.decidir(ResultadoDaPartida.Aplicada)
        val tela = abrirParada()
        assertThat(iniciada()?.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(tela.get().isFinishing).isTrue()
    }

    @Test
    fun `tentar de novo reabre o app com o extra e encerra`() {
        parar()
        abrirParada()
        composeRule.onNodeWithText("Tentar de novo").performClick()
        val aberta = iniciada()!!
        assertThat(aberta.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(aberta.flags).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        assertThat(aberta.getBooleanExtra(EXTRA_DEPOIS_DE_TENTAR, false)).isTrue()
        assertThat(encerramentos).isEqualTo(1)
    }

    @Test
    fun `o reinicio sem tentativa nao leva o extra, e encerra mesmo se a tela nao abrir`() {
        app.reiniciarParaAplicar { encerramentos++ }
        assertThat(iniciada()!!.hasExtra(EXTRA_DEPOIS_DE_TENTAR)).isFalse()
        val recusa = object : android.content.ContextWrapper(app) {
            override fun startActivity(intent: Intent?) = throw SecurityException("de teste")
        }
        recusa.reiniciarParaAplicar { encerramentos++ }
        assertThat(encerramentos).isEqualTo(2)
    }

    @Test
    fun `abrir, tentar e enviar o diagnostico nao tocam em nada do disco`() {
        val cenario = CenarioRestauracao(temporaria.root, TipoPacote.COMPLETO, pastas = pastas).montar(EstadoRestauracao.CONFERINDO)
        val antes = cenario.retrato()
        parar()
        abrirParada()
        composeRule.onNodeWithText("Tentar de novo").performClick()
        iniciada()
        composeRule.onNodeWithText("Enviar diagnóstico").performClick()
        val envio = esperarEnvio().getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertThat(envio.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(envio.type).isEqualTo("text/plain")
        assertThat(envio.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.single()).contains("@")
        assertThat(envio.getStringExtra(Intent.EXTRA_TEXT)).isEqualTo(diagnosticoDaRestauracao(app))
        assertThat(cenario.retrato()).isEqualTo(antes)
    }

    /** O texto é montado fora da thread principal. */
    private fun esperarEnvio(): Intent {
        repeat(100) {
            shadowOf(Looper.getMainLooper()).idle()
            iniciada()?.let { return it }
            Thread.sleep(20)
        }
        error("o diagnóstico não foi enviado")
    }

    // ---- as três telas do app, com o Hilt de verdade ----

    /** A [PartidaSimulada.app] no lugar da aplicação do teste, como o sistema faria: é nela que o Hilt procura o grafo. */
    private fun <T : Activity> tela(partida: PartidaSimulada, classe: Class<T>, intent: Intent = Intent(app, classe)): ActivityController<T> {
        val controle = Robolectric.buildActivity(classe, intent)
        ReflectionHelpers.setField(Activity::class.java, controle.get(), "mApplication", partida.app)
        val pacote = ReflectionHelpers.getField<Any>(app.baseContext, "mPackageInfo")
        ReflectionHelpers.setField(pacote, "mApplication", partida.app)
        return controle
    }

    private fun partidaParada(): PartidaSimulada {
        check(pastas.trabalho.mkdirs() && File(pastas.trabalho, "desconhecido").mkdirs())
        return PartidaSimulada(app).anexar().also {
            assertThat(PortaoDaPartida.aberto).isFalse()
            iniciarFirebase()
        }
    }

    /** No aparelho quem faz isto é o provedor do Firebase, em toda partida, antes de qualquer tela. */
    private fun iniciarFirebase() {
        if (FirebaseApp.getApps(app).isNotEmpty()) return
        FirebaseApp.initializeApp(
            app, FirebaseOptions.Builder().setApplicationId("1:1:android:1").setApiKey("teste").setProjectId("teste").build()
        )
    }

    private val telas = listOf(MainActivity::class.java, BloqueioActivity::class.java, WidgetConfigActivity::class.java)

    private fun arquivosDoApp(): Set<String> =
        // Os do Firebase são da inicialização dele, que o teste imita: no aparelho há em toda partida, com ou sem tela.
        File(app.applicationInfo.dataDir).walkTopDown()
            .filterNot { "FirebaseHeartBeat" in it.path || ".com.google.firebase.crashlytics" in it.path }
            .map { it.path }.toSet()

    @Test
    fun `as tres telas abrem a parada, tambem recriadas, sem criar arquivo nem banco`() {
        val partida = partidaParada()
        val antes = arquivosDoApp()
        assertThat(antes).contains(pastas.trabalho.path)
        for (classe in telas) for (estado in listOf(null, Bundle())) {
            val tela = tela(partida, classe).create(estado)
            val nome = "${classe.simpleName} recriada=${estado != null}"
            assertWithMessage(nome).that(tela.get().isFinishing).isTrue()
            assertWithMessage(nome).that(shadowOf(partida.app).nextStartedActivity?.component?.className)
                .isEqualTo(RestauracaoParadaActivity::class.java.name)
            tela.destroy()
        }
        // O que algum `init` tiver lançado em segundo plano.
        Thread.sleep(1_000)
        shadowOf(Looper.getMainLooper()).idle()
        assertThat(arquivosDoApp()).isEqualTo(antes)
        assertThat(pastas.banco.exists()).isFalse()
        assertThat(encerramentos).isEqualTo(0)
    }

    @Test
    fun `esperando o desbloqueio, as tres reiniciam o processo`() {
        val partida = partidaParada()
        PortaoDaPartida.aguardarDesbloqueio()
        for (classe in telas) {
            encerramentos = 0
            tela(partida, classe).create(null)
            assertWithMessage(classe.simpleName).that(encerramentos).isEqualTo(1)
            val aberta = shadowOf(partida.app).nextStartedActivity
            assertWithMessage(classe.simpleName).that(aberta?.component?.className).isEqualTo(MainActivity::class.java.name)
            assertWithMessage(classe.simpleName).that(aberta!!.hasExtra(EXTRA_DEPOIS_DE_TENTAR)).isFalse()
        }
    }

    /** P26: só a abertura que veio do toque leva a frase. Giro e volta pelos recentes guardam o mesmo `Intent`. */
    @Test
    fun `a MainActivity repassa o extra so na abertura que veio do toque`() {
        val partida = partidaParada()
        fun repassou(estado: Bundle?, extra: Boolean = true, flags: Int = 0): Boolean {
            val intent = Intent(app, MainActivity::class.java).putExtra(EXTRA_DEPOIS_DE_TENTAR, extra).setFlags(flags)
            tela(partida, MainActivity::class.java, intent).create(estado)
            return shadowOf(partida.app).nextStartedActivity!!.getBooleanExtra(EXTRA_DEPOIS_DE_TENTAR, false)
        }
        assertThat(repassou(estado = null)).isTrue()
        assertThat(repassou(estado = null, extra = false)).isFalse()
        assertThat(repassou(estado = Bundle())).isFalse()
        assertThat(repassou(estado = null, flags = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).isFalse()
    }

    /** O que a tela guardou é do banco anterior; depois do "Entendi" já é do novo, e girar não perde a navegação. */
    @Test
    fun `a MainActivity so ignora o estado salvo enquanto o aviso de restaurado espera`() {
        val salvo = Bundle()
        Robolectric.buildActivity(ComponentActivity::class.java).create().apply {
            get().savedStateRegistry.registerSavedStateProvider("teste") { Bundle().apply { putInt("rota", 1) } }
        }.start().saveInstanceState(salvo)
        check(salvo.keySet().isNotEmpty())

        fun manteve(resultado: ResultadoDaPartida, aviso: AvisoDaRestauracao?): Boolean {
            val partida = PartidaSimulada(app).anexar()
            iniciarFirebase()
            PortaoDaPartida.decidir(resultado)
            partida.app.conclusaoDaRestauracao = mockk { every { this@mockk.aviso } returns MutableStateFlow(aviso) }
            val tela = tela(partida, MainActivity::class.java).create(salvo.deepCopy())
            return (tela.get().savedStateRegistry.consumeRestoredStateForKey("teste") != null).also { tela.destroy() }
        }
        assertThat(manteve(ResultadoDaPartida.NadaAFazer, aviso = null)).isTrue()
        assertThat(manteve(ResultadoDaPartida.NaoConcluida, AvisoDaRestauracao(concluida = false))).isTrue()
        assertThat(manteve(ResultadoDaPartida.Aplicada, AvisoDaRestauracao(concluida = true))).isFalse()
        assertThat(manteve(ResultadoDaPartida.Aplicada, aviso = null)).isTrue()
    }

    /**
     * A partida inicia a conclusão, e a tela observa o aviso dela. Os outros testes põem a mesma nos dois lados; aqui são as
     * que o Hilt entrega. Uma instância por tela deixaria o aviso para sempre nulo na `MainActivity`.
     */
    @Test
    fun `a conclusao que o Hilt entrega e uma so no processo`() {
        val partida = PartidaSimulada(app).anexar()
        iniciarFirebase()
        PortaoDaPartida.decidir(ResultadoDaPartida.NadaAFazer)
        val entregues = List(2) {
            val tela = tela(partida, MainActivity::class.java).create(null)
            tela.get().conclusaoDaRestauracao.also { tela.destroy() }
        }
        assertThat(entregues[1]).isSameInstanceAs(entregues[0])
    }

    /**
     * A `MainActivity` composta de verdade: sem isto, tirar o aviso dela não faria teste nenhum falhar. Só a navegação, o
     * ViewModel e o bloqueio são trocados, para a Home não abrir banco, rede nem cofre de chaves.
     */
    @Test
    fun `a MainActivity mostra o dialogo enquanto ha aviso, com o app aberto e a abertura terminada`() {
        val partida = PartidaSimulada(app).anexar()
        iniciarFirebase()
        val aviso = MutableStateFlow<AvisoDaRestauracao?>(null)
        val bloqueio = MutableStateFlow(EstadoBloqueio.ABERTO)
        val abertura = MutableStateFlow(ConditionalSplashUiState(finished = true))
        val conclusao = mockk<ConclusaoDaRestauracao> {
            every { this@mockk.aviso } returns aviso
            every { entendi() } answers { aviso.value = null }
        }
        partida.app.conclusaoDaRestauracao = conclusao
        val outroDialogoAberto = mutableListOf<Boolean>()
        mockkStatic(NAVEGACAO)
        try {
            semNavegacao(outroDialogoAberto)
            val controle = tela(partida, MainActivity::class.java)
            controle.get().viewModelStore.put(
                "androidx.lifecycle.ViewModelProvider.DefaultKey:${MainViewModel::class.java.canonicalName}",
                mockk<MainViewModel>(relaxed = true) {
                    every { tema } returns MutableStateFlow("light")
                    every { corDinamica } returns MutableStateFlow(false)
                    every { conditionalSplashState } returns abertura
                    every { perguntaRegistroRapidoWidget } returns MutableStateFlow(null)
                }
            )
            controle.create(null)
            // O Hilt já injetou as de verdade, e nada foi composto ainda.
            controle.get().conclusaoDaRestauracao = conclusao
            controle.get().controleDeBloqueio = mockk(relaxed = true) { every { estado } returns bloqueio }
            controle.start().resume().visible()

            fun exigirDialogo(visivel: Boolean) {
                composeRule.waitForIdle()
                composeRule.onAllNodesWithText("Backup restaurado").assertCountEquals(if (visivel) 1 else 0)
            }
            // O último valor que a navegação recebeu: com o aviso na tela, o diálogo das chaves antigas espera.
            fun exigirNavegacaoAvisada(avisada: Boolean) =
                assertWithMessage("dialogoDaActivityAberto").that(outroDialogoAberto.last()).isEqualTo(avisada)
            exigirDialogo(false)
            exigirNavegacaoAvisada(false)
            aviso.value = AvisoDaRestauracao(concluida = true)
            exigirDialogo(true)
            exigirNavegacaoAvisada(true)
            bloqueio.value = EstadoBloqueio.BLOQUEADO
            exigirDialogo(false)
            bloqueio.value = EstadoBloqueio.ABERTO
            abertura.value = ConditionalSplashUiState()
            exigirDialogo(false)
            abertura.value = ConditionalSplashUiState(finished = true)
            exigirDialogo(true)

            composeRule.onNodeWithText("Entendi").performClick()
            verify(exactly = 1) { conclusao.entendi() }
            exigirDialogo(false)
            exigirNavegacaoAvisada(false)
            controle.close()
        } finally {
            unmockkStatic(NAVEGACAO)
        }
    }

    /** Por reflexão: uma função de tela não pode ser chamada fora da composição, nem dentro de um `every`. */
    private fun semNavegacao(outroDialogoAberto: MutableList<Boolean>) {
        val raiz = Class.forName(NAVEGACAO).declaredMethods.single { it.name == "RootNavGraph" }
        every {
            raiz.invoke(null, any<MainViewModel>(), any<Boolean>(), any<Boolean>(), any<Composer>(), any<Int>(), any<Int>())
        } answers {
            // `RootNavGraph(viewModel, aberto, dialogoDaActivityAberto, …)`.
            outroDialogoAberto += arg<Boolean>(2)
            null
        }
    }

    @Test
    fun `com o extra a tela mostra a frase`() {
        parar()
        abrirParada(RestauracaoParadaActivity.intent(app, depoisDeTentar = true))
        textos(TENTAMOS)
    }

    private companion object {
        const val NAVEGACAO = "br.com.tlmacedo.meuponto.presentation.navigation.RootNavGraphKt"
        const val TENTAMOS = "Tentamos agora e ainda não deu certo."
    }
}
