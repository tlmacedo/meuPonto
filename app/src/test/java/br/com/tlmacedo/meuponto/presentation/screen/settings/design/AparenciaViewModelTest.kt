package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.content.Context
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AparenciaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recursos = recursosDeArquivo()
    private val context = mockk<Context> {
        every { getString(any()) } answers { recursos.getString(firstArg()) }
        every { getString(any(), *anyVararg()) } answers {
            @Suppress("UNCHECKED_CAST")
            recursos.getString(firstArg(), *(args[1] as Array<Any?>))
        }
    }

    /** O título do estilo é um id de recurso: a mensagem precisa mostrar o nome, não o número. */
    @Test
    fun `mensagem do estilo de turnos mostra o nome do estilo`() = runTest {
        val viewModel = AparenciaViewModel(
            context = context,
            textos = resolvedorDeTeste(context),
            preferenciasRepository = mockk(relaxed = true),
            obterEmpregoAtivoUseCase = mockk(relaxed = true),
            assinaturaRepository = mockk(relaxed = true),
            authRepository = mockk(relaxed = true),
            obterPreferenciasGlobais = mockk(relaxed = true),
            salvarPreferenciasGlobais = mockk(relaxed = true)
        )
        val mensagens = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            val evento = viewModel.eventos.first() as AparenciaEvent.MostrarMensagem
            mensagens += evento.mensagem
        }

        val estilo = EstiloVisualizacaoTurno.BLOCOS
        viewModel.onAction(AparenciaAction.SelecionarEstiloVisualizacaoTurno(estilo.key))
        testScheduler.advanceUntilIdle()

        assertThat(mensagens.single()).contains(recursos.getString(estilo.titulo))
    }
}
