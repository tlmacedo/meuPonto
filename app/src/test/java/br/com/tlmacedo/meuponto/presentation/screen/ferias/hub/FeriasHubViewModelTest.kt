package br.com.tlmacedo.meuponto.presentation.screen.ferias.hub

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.VisaoFerias
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FeriasHubViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val obterCiclos = mockk<ObterCiclosFeriasUseCase>()

    private fun criar() = FeriasHubViewModel(
        SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 7L)),
        obterCiclos
    )

    private fun ciclo(numero: Int, inicio: LocalDate, estado: EstadoCiclo) = CicloComSaldo(
        ciclo = CicloFerias(
            id = numero.toLong(), empregoId = 7, numero = numero,
            inicioAquisitivo = inicio, fimAquisitivo = inicio.plusYears(1).minusDays(1),
            fimConcessivo = inicio.plusYears(2).minusDays(1)
        ),
        saldo = SaldoCiclo(30, 0, 0, 0, 0),
        estado = estado,
        ferias = emptyList()
    )

    private fun visao(admissao: LocalDate?, ciclos: List<CicloComSaldo> = emptyList()) =
        VisaoFerias(7, admissao, ConfiguracaoFerias(7), ciclos, emptyList())

    @Test
    fun `sem admissao precisa de admissao`() {
        coEvery { obterCiclos(7L, any()) } returns visao(null)
        val estado = criar().uiState.value
        assertFalse(estado.carregando)
        assertTrue(estado.precisaDeAdmissao)
        assertEquals(7L, estado.empregoId)
    }

    @Test
    fun `ignorados separados e ativos do mais recente para o mais antigo`() {
        val c1 = ciclo(1, LocalDate.of(2022, 1, 10), EstadoCiclo.QUITADO)
        val c2 = ciclo(2, LocalDate.of(2023, 1, 10), EstadoCiclo.DISPONIVEL)
        val c3 = ciclo(3, LocalDate.of(2024, 1, 10), EstadoCiclo.EM_AQUISICAO)
        val ig = ciclo(0, LocalDate.of(2021, 1, 10), EstadoCiclo.IGNORADO)
        coEvery { obterCiclos(7L, any()) } returns visao(LocalDate.of(2021, 1, 10), listOf(c1, ig, c3, c2))
        val estado = criar().uiState.value
        assertFalse(estado.precisaDeAdmissao)
        assertEquals(listOf(3, 2, 1), estado.ciclosAtivos.map { it.ciclo.numero })
        assertEquals(listOf(0), estado.ciclosIgnorados.map { it.ciclo.numero })
    }

    @Test
    fun `falha do caso de uso vira erro sem crash`() {
        coEvery { obterCiclos(7L, any()) } throws RuntimeException("boom")
        val estado = criar().uiState.value
        assertFalse(estado.carregando)
        assertNotNull(estado.erro)
    }

    @Test
    fun `recarregar apos erro limpa o erro`() {
        coEvery { obterCiclos(7L, any()) } throws RuntimeException("boom")
        val vm = criar()
        coEvery { obterCiclos(7L, any()) } returns visao(LocalDate.of(2021, 1, 10))
        vm.recarregar()
        assertNull(vm.uiState.value.erro)
    }

    @Test
    fun `alternarIgnorados inverte`() {
        coEvery { obterCiclos(7L, any()) } returns visao(LocalDate.of(2021, 1, 10))
        val vm = criar()
        assertFalse(vm.uiState.value.mostrarIgnorados)
        vm.alternarIgnorados()
        assertTrue(vm.uiState.value.mostrarIgnorados)
        vm.alternarIgnorados()
        assertFalse(vm.uiState.value.mostrarIgnorados)
    }
}
