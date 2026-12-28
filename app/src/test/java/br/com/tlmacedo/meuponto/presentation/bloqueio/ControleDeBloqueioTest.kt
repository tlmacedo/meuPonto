package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.TempoParaBloquear
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.util.RelogioMonotonico
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio.ABERTO
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio.BLOQUEADO
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio.CARREGANDO
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Estado do bloqueio no processo (C-100): quem tranca, quem abre e o que nunca abre sozinho. */
@OptIn(ExperimentalCoroutinesApi::class)
class ControleDeBloqueioTest {

    private val configuracao = MutableStateFlow(ConfiguracaoBloqueio())
    private var agora = 1_000L
    private var temCredencial = true
    private var semBloqueioDeTela = false

    private val preferencias = mockk<PreferenciasRepository> {
        every { observarConfiguracaoBloqueio() } returns configuracao
        coEvery { definirBloqueioPorBiometria(false) } answers {
            configuracao.update { it.copy(biometria = false, automatico = false) }
        }
        coEvery { definirAvisoBloqueioDesligadoPendente(any()) } answers {}
    }

    private val autenticador = object : AutenticadorDoAparelho {
        override fun temCredencial() = this@ControleDeBloqueioTest.temCredencial
        override fun semBloqueioDeTela() = this@ControleDeBloqueioTest.semBloqueioDeTela
        override fun registrar(
            activity: FragmentActivity,
            aoTerminar: (ResultadoAutenticacao) -> Unit,
        ) = error("o controle não abre a janela do Android")
    }

    private fun TestScope.controle() = ControleDeBloqueio(
        preferencias, autenticador, RelogioMonotonico { agora }, backgroundScope
    )

    private fun ligar(
        automatico: Boolean = true,
        tempo: TempoParaBloquear = TempoParaBloquear.UM_MINUTO,
    ) {
        configuracao.value = ConfiguracaoBloqueio(true, automatico, tempo)
    }

    /** Controle já iniciado e desbloqueado, com o coletor da configuração rodando. */
    private suspend fun TestScope.controleAberto(): ControleDeBloqueio {
        val controle = controle()
        controle.iniciar()
        runCurrent()
        controle.confirmarDesbloqueio()
        assertThat(controle.estado.value).isEqualTo(ABERTO)
        return controle
    }

    private fun ControleDeBloqueio.sairEVoltar(fora: Long) {
        aoIrParaSegundoPlano()
        agora += fora
        aoVoltarAoPrimeiroPlano()
    }

    @Test
    fun comecaCarregando() = runTest {
        val controle = controle()
        assertThat(controle.estado.value).isEqualTo(CARREGANDO)

        controle.sairEVoltar(3_600_000)
        controle.confirmarDesbloqueio()

        assertThat(controle.estado.value).isEqualTo(CARREGANDO)
    }

    @Test
    fun biometriaDesligadaAbre() = runTest {
        val controle = controle()
        controle.iniciar()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun biometriaLigadaBloqueia() = runTest {
        ligar(automatico = false)
        val controle = controle()
        controle.iniciar()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun semCredencialAbreDesligaEAvisa() = runTest {
        ligar()
        semBloqueioDeTela = true
        val controle = controle()
        controle.iniciar()
        runCurrent()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
        assertThat(configuracao.value.biometria).isFalse()
        assertThat(configuracao.value.automatico).isFalse()
        // O aviso vem antes: se o processo morrer no meio, a abertura seguinte refaz os dois.
        coVerifyOrder {
            preferencias.definirAvisoBloqueioDesligadoPendente(true)
            preferencias.definirBloqueioPorBiometria(false)
        }
    }

    @Test
    fun falhaAoGravarSemCredencialAindaAbre() = runTest {
        ligar()
        semBloqueioDeTela = true
        coEvery { preferencias.definirBloqueioPorBiometria(false) } throws IOException("disco cheio")
        val controle = controle()
        controle.iniciar()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun falhaDeLeituraMantemCarregandoETentaDeNovo() = runTest {
        var leituras = 0
        every { preferencias.observarConfiguracaoBloqueio() } returns flow {
            if (leituras++ == 0) throw IOException("leitura")
            emit(ConfiguracaoBloqueio(biometria = true))
        }
        val controle = controle()
        backgroundScope.launch { controle.iniciar() }
        runCurrent()
        assertThat(controle.estado.value).isEqualTo(CARREGANDO)

        advanceTimeBy(600)
        runCurrent()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun confirmarAbre() = runTest {
        ligar()
        val controle = controle()
        controle.iniciar()

        controle.confirmarDesbloqueio()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun intentNovoNaoAbreOApp() = runTest {
        ligar()
        val controle = controle()
        controle.iniciar()

        controle.iniciar()
        controle.aoVoltarAoPrimeiroPlano()
        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(0)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun iniciarRepetidoNaoBloqueiaDeNovo() = runTest {
        ligar()
        val controle = controleAberto()

        controle.iniciar()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun sairBloqueadoNaoRenovaOTempo() = runTest {
        ligar()
        val controle = controleAberto()
        controle.aoIrParaSegundoPlano()
        agora += 70_000
        controle.aoVoltarAoPrimeiroPlano()

        controle.sairEVoltar(1)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun voltarDepoisDoTempoBloqueia() = runTest {
        ligar()
        val controle = controleAberto()

        controle.sairEVoltar(60_000)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun voltarAntesDoTempoNaoBloqueia() = runTest {
        ligar()
        val controle = controleAberto()

        controle.sairEVoltar(59_999)
        controle.sairEVoltar(59_999)

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun voltarSemSaidaRegistradaNaoBloqueia() = runTest {
        // Em Android antigo a tela de senha para o app: a confirmação pode chegar antes do ON_START.
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controle()
        controle.iniciar()
        runCurrent()
        controle.aoIrParaSegundoPlano()
        controle.confirmarDesbloqueio()

        controle.aoVoltarAoPrimeiroPlano()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun saidaEsperandoResultadoEConsumidaUmaVez() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(10_000)
        assertThat(controle.estado.value).isEqualTo(ABERTO)

        controle.sairEVoltar(10_000)
        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun voltarMudaOEstadoNaPropriaChamada() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()
        controle.aoIrParaSegundoPlano()

        controle.aoVoltarAoPrimeiroPlano()

        // Sem avançar o despachante de teste.
        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun desligarABiometriaBloqueadoNaoAbreSozinho() = runTest {
        ligar()
        val controle = controle()
        controle.iniciar()
        runCurrent()

        configuracao.value = ConfiguracaoBloqueio()
        runCurrent()
        controle.sairEVoltar(0)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
        controle.confirmarDesbloqueio()
        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun desligarABiometriaAbertoDeixaDeBloquearNasVoltas() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        configuracao.value = ConfiguracaoBloqueio()
        runCurrent()
        controle.sairEVoltar(3_600_000)

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun ligarComOAppAbertoPassaAValerNaVolta() = runTest {
        val controle = controle()
        controle.iniciar()
        runCurrent()

        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        runCurrent()
        assertThat(controle.estado.value).isEqualTo(ABERTO)
        controle.sairEVoltar(0)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
        coVerify(exactly = 0) { preferencias.definirBloqueioPorBiometria(any()) }
    }

    @Test
    fun sensorIndisponivelComBloqueioDeTelaContinuaBloqueando() = runTest {
        // Resposta indeterminada do sensor não desliga o bloqueio: só a ausência confirmada desliga.
        ligar()
        temCredencial = false
        val controle = controle()

        controle.iniciar()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
        coVerify(exactly = 0) { preferencias.definirBloqueioPorBiometria(any()) }
    }

    @Test
    fun telaApagadaForaDoAppTiraATolerancia() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.aoIrParaSegundoPlano()
        agora += 20_000
        controle.aoApagarATela()
        agora += 20_000
        controle.aoVoltarAoPrimeiroPlano()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun telaApagadaNaoBloqueiaAntesDoTempoEscolhido() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.aoIrParaSegundoPlano()
        controle.aoApagarATela()
        agora += 30_000
        controle.aoVoltarAoPrimeiroPlano()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun telaApagadaAntesDeOProcessoPararTiraAMarca() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.aoApagarATela()
        controle.sairEVoltar(5_000)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun telaApagadaSemSaidaMarcadaNaoMudaNada() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.aoApagarATela()
        assertThat(controle.estado.value).isEqualTo(ABERTO)

        controle.aoIrParaSegundoPlano()
        controle.aoApagarATela()
        agora += 30_000
        controle.aoVoltarAoPrimeiroPlano()
        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun telaApagadaNaoAfetaASaidaMarcadaSeguinte() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.aoApagarATela()
        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(10_000)

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun avisoDeTelaApagadaAtrasadoBloqueiaAVoltaTolerada() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(40_000)
        assertThat(controle.estado.value).isEqualTo(ABERTO)

        agora += 500
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun avisoAtrasadoRespeitaOTempoEscolhido() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(30_000)
        agora += 500
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun telaApagadaBemDepoisDaVoltaNaoBloqueia() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(40_000)
        agora += 2_001
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun avisoAtrasadoNaoVoltaAValerDepoisDeOutraSaida() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(90_000)
        controle.sairEVoltar(100)
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun avisoAtrasadoNaoBloqueiaSemBloqueioDeTela() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(40_000)
        semBloqueioDeTela = true
        agora += 500
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun telaApagadaNaSaidaSeguinteNaoReavaliaAVoltaAnterior() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(90_000)
        controle.aoIrParaSegundoPlano()
        agora += 500
        controle.aoApagarATela()
        agora += 5_000
        controle.aoVoltarAoPrimeiroPlano()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    /** A ausência conta até a volta, não até a hora em que o aviso chegou. */
    @Test
    fun avisoAtrasadoMedeAAusenciaAteAVolta() = runTest {
        ligar(tempo = TempoParaBloquear.UM_MINUTO)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(59_000)
        agora += 1_500
        controle.aoApagarATela()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun marcaCanceladaNaoValeParaASaidaSeguinte() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.cancelarMarcaDeSaida()
        controle.sairEVoltar(1_000)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun marcaVelhaNaoValeParaSaidaPosterior() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        agora += 10_001
        controle.sairEVoltar(1_000)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun bloqueioDeTelaRemovidoComOAppVivoAbreEDesliga() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()
        controle.sairEVoltar(1_000)
        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)

        semBloqueioDeTela = true
        controle.aoVoltarAoPrimeiroPlano()
        runCurrent()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
        coVerify { preferencias.definirBloqueioPorBiometria(false) }
    }

    @Test
    fun liberarSemBloqueioDeTelaAbreDesligaEDevolveVerdadeiro() = runTest {
        ligar()
        val controle = controle()
        controle.iniciar()
        runCurrent()
        semBloqueioDeTela = true

        assertThat(controle.liberarSeSemBloqueioDeTela()).isTrue()
        runCurrent()

        assertThat(controle.estado.value).isEqualTo(ABERTO)
        coVerify { preferencias.definirAvisoBloqueioDesligadoPendente(true) }
        coVerify { preferencias.definirBloqueioPorBiometria(false) }
    }

    @Test
    fun liberarComBloqueioDeTelaNaoMudaNada() = runTest {
        ligar()
        val controle = controle()
        controle.iniciar()
        runCurrent()

        assertThat(controle.liberarSeSemBloqueioDeTela()).isFalse()

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
        coVerify(exactly = 0) { preferencias.definirBloqueioPorBiometria(any()) }
    }

    @Test
    fun liberarCarregandoNaoDecideNada() = runTest {
        ligar()
        semBloqueioDeTela = true
        val controle = controle()

        assertThat(controle.liberarSeSemBloqueioDeTela()).isFalse()

        assertThat(controle.estado.value).isEqualTo(CARREGANDO)
        coVerify(exactly = 0) { preferencias.definirBloqueioPorBiometria(any()) }
    }

    @Test
    fun automaticoDesligadoNaoBloqueiaAoVoltar() = runTest {
        ligar(automatico = false, tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.sairEVoltar(3_600_000)

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun imediatamenteBloqueiaACadaVolta() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        repeat(2) {
            controle.sairEVoltar(0)
            assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
            controle.confirmarDesbloqueio()
        }
    }

    @Test
    fun marcacaoNaoValeParaASaidaSeguinte() = runTest {
        ligar(tempo = TempoParaBloquear.IMEDIATAMENTE)
        val controle = controleAberto()

        controle.marcarSaidaEsperandoResultado()
        controle.sairEVoltar(0)
        // Ainda dentro da validade da marca: quem a gasta é a primeira saída, não o relógio.
        controle.sairEVoltar(0)

        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }
}
