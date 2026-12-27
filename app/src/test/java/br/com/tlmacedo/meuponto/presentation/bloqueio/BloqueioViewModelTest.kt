package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.fragment.app.FragmentActivity
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.util.RelogioMonotonico
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio.ABERTO
import br.com.tlmacedo.meuponto.presentation.bloqueio.EstadoBloqueio.BLOQUEADO
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Quando a tela de bloqueio pede a confirmação e o que cada resposta faz (C-100). A recriação da Activity
 * (girar a tela, tema) mantém o mesmo ViewModel: o que ele não pede duas vezes, a tela nova não pede.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BloqueioViewModelTest {

    private var semBloqueioDeTela = false
    private var pedidos = 0
    private val pedir = { pedidos++; Unit }

    private val preferencias = mockk<PreferenciasRepository> {
        every { observarConfiguracaoBloqueio() } returns MutableStateFlow(ConfiguracaoBloqueio(biometria = true))
        every { observarTema() } returns flowOf("system")
        every { observarCorDinamica() } returns flowOf(false)
        coEvery { definirBloqueioPorBiometria(false) } answers {}
        coEvery { definirAvisoBloqueioDesligadoPendente(any()) } answers {}
    }

    private val autenticador = object : AutenticadorDoAparelho {
        override fun temCredencial() = true
        override fun semBloqueioDeTela() = this@BloqueioViewModelTest.semBloqueioDeTela
        override fun registrar(
            activity: FragmentActivity,
            aoTerminar: (ResultadoAutenticacao) -> Unit,
        ) = error("o ViewModel não fala com a Activity")
    }

    private val controle by lazy {
        ControleDeBloqueio(
            preferencias, autenticador, RelogioMonotonico { 0L }, CoroutineScope(UnconfinedTestDispatcher())
        )
    }

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun encerrar() = Dispatchers.resetMain()

    private fun viewModel() = BloqueioViewModel(controle, preferencias)

    @Test
    fun iniciaOControleSozinho() {
        // Processo restaurado direto na tela de bloqueio: não há MainActivity para chamar iniciar().
        assertThat(viewModel().estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun pedeSozinhoUmaUnicaVez() {
        val viewModel = viewModel()

        viewModel.aoFicarPronta(pedir)
        viewModel.aoFicarPronta(pedir)

        assertThat(pedidos).isEqualTo(1)
    }

    @Test
    fun botaoPedeSempreMesmoComPedidoSemResposta() {
        val viewModel = viewModel()
        viewModel.aoFicarPronta(pedir)

        viewModel.pedirConfirmacao(pedir)
        viewModel.pedirConfirmacao(pedir)

        assertThat(pedidos).isEqualTo(3)
    }

    @Test
    fun canceladoMostraErroEContinuaBloqueado() {
        val viewModel = viewModel()
        assertThat(viewModel.erro.value).isFalse()

        viewModel.aoTerminar(ResultadoAutenticacao.CANCELADO)

        assertThat(viewModel.erro.value).isTrue()
        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun falhaMostraErro() {
        val viewModel = viewModel()

        viewModel.aoTerminar(ResultadoAutenticacao.FALHOU)

        assertThat(viewModel.erro.value).isTrue()
        assertThat(controle.estado.value).isEqualTo(BLOQUEADO)
    }

    @Test
    fun confirmadoAbre() {
        val viewModel = viewModel()

        viewModel.aoTerminar(ResultadoAutenticacao.CONFIRMADO)

        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }

    @Test
    fun semBloqueioDeTelaLiberaSemPedir() {
        val viewModel = viewModel()
        semBloqueioDeTela = true

        viewModel.aoFicarPronta(pedir)

        assertThat(pedidos).isEqualTo(0)
        assertThat(controle.estado.value).isEqualTo(ABERTO)
    }
}
