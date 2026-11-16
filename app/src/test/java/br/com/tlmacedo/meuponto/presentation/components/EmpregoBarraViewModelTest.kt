package br.com.tlmacedo.meuponto.presentation.components

import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmpregoBarraViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun emprego(logo: String?, nome: String, apelido: String?) = mockk<Emprego>(relaxed = true) {
        every { this@mockk.logo } returns logo
        every { this@mockk.nome } returns nome
        every { this@mockk.apelido } returns apelido
    }

    private fun viewModel(fluxo: MutableStateFlow<Emprego?>): EmpregoBarraViewModel {
        val useCase = mockk<ObterEmpregoAtivoUseCase> { every { observar() } returns fluxo }
        return EmpregoBarraViewModel(useCase)
    }

    @Test
    fun `expoe logo e apelido do emprego ativo`() = runTest {
        val vm = viewModel(MutableStateFlow(emprego("emprego_1/logo.png", "Sidia Instituto", "SIDIA")))

        vm.estado.test {
            var item = awaitItem()
            if (item == EmpregoBarra()) item = awaitItem()
            assertEquals(EmpregoBarra(logo = "emprego_1/logo.png", nome = "SIDIA"), item)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sem apelido usa o nome e sem logo fica nulo`() = runTest {
        val vm = viewModel(MutableStateFlow(emprego(null, "Sidia Instituto", null)))

        vm.estado.test {
            var item = awaitItem()
            if (item == EmpregoBarra()) item = awaitItem()
            assertNull(item.logo)
            assertEquals("Sidia Instituto", item.nome)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sem emprego ativo devolve barra vazia`() = runTest {
        val vm = viewModel(MutableStateFlow(null))

        vm.estado.test {
            assertEquals(EmpregoBarra(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `acompanha a troca de emprego ativo`() = runTest {
        val fluxo = MutableStateFlow<Emprego?>(emprego("a.png", "A", null))
        val vm = viewModel(fluxo)

        vm.estado.test {
            var item = awaitItem()
            if (item == EmpregoBarra()) item = awaitItem()
            assertEquals("a.png", item.logo)
            fluxo.value = emprego("b.png", "B", null)
            assertEquals(EmpregoBarra(logo = "b.png", nome = "B"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
