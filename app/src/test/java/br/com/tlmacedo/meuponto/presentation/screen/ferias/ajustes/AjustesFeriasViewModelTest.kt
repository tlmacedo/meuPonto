package br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DefinirPontoDeCorteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.IgnorarCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ReativarCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.VisaoFerias
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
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
class AjustesFeriasViewModelTest {

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }


    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val obterCiclos = mockk<ObterCiclosFeriasUseCase>()
    private val definirCorte = mockk<DefinirPontoDeCorteUseCase>()
    private val ignorarCiclo = mockk<IgnorarCicloUseCase>()
    private val reativarCiclo = mockk<ReativarCicloUseCase>()

    // Admissão do usuário real: 10/11/2021 -> ciclos 1 a 5 (hoje = out/2026).
    private val admissao = LocalDate.of(2021, 11, 10)

    private fun criar() = AjustesFeriasViewModel(
        context,
        resolvedorDeTeste(context),
        SavedStateHandle(mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 7L)),
        obterCiclos, definirCorte, ignorarCiclo, reativarCiclo
    )

    private fun ciclo(
        numero: Int,
        ignorado: Boolean = false,
        porCorte: Boolean = false
    ): CicloComSaldo {
        val inicio = admissao.plusYears(numero - 1L)
        return CicloComSaldo(
            ciclo = CicloFerias(
                id = numero.toLong(), empregoId = 7, numero = numero,
                inicioAquisitivo = inicio, fimAquisitivo = inicio.plusYears(1).minusDays(1),
                fimConcessivo = inicio.plusYears(2).minusDays(1),
                ignorado = ignorado, ignoradoPorCorte = porCorte
            ),
            saldo = SaldoCiclo(30, 0, 0, 0, 0),
            estado = if (ignorado || porCorte) EstadoCiclo.IGNORADO else EstadoCiclo.DISPONIVEL,
            ferias = emptyList<Ausencia>()
        )
    }

    private fun visao(corte: LocalDate?, ciclos: List<CicloComSaldo>) =
        VisaoFerias(7, admissao, ConfiguracaoFerias(7, controlarAPartirDe = corte), ciclos, emptyList())

    private val todos = (1..5).map { ciclo(it) }

    private fun semCorte() {
        coEvery { obterCiclos(7L, any()) } returns visao(null, todos)
    }

    @Test
    fun `lista todos os ciclos do mais antigo ao mais recente com o estado de cada um`() {
        val c1 = ciclo(1, porCorte = true)
        val c2 = ciclo(2, ignorado = true)
        val c3 = ciclo(3)
        coEvery { obterCiclos(7L, any()) } returns visao(admissao.plusYears(1), listOf(c3, c1, c2))
        val estado = criar().uiState.value
        assertFalse(estado.carregando)
        assertEquals(listOf(1, 2, 3), estado.ciclos.map { it.ciclo.numero })
        assertEquals(admissao.plusYears(1), estado.controlarAPartirDe)
        assertTrue(estado.ciclos[0].ciclo.ignoradoPorCorte)
        assertTrue(estado.ciclos[1].ciclo.ignorado)
        assertFalse(estado.ciclos[2].ciclo.estaIgnorado)
    }

    @Test
    fun `ignorado por corte nao oferece reativar e ignorado manual oferece`() {
        coEvery { obterCiclos(7L, any()) } returns
            visao(admissao.plusYears(2), listOf(ciclo(1, porCorte = true), ciclo(2, ignorado = true, porCorte = true), ciclo(3, ignorado = true), ciclo(4)))
        val ciclos = criar().uiState.value.ciclos
        assertFalse(ciclos[0].podeReativar)
        assertFalse(ciclos[1].podeReativar)
        assertTrue(ciclos[2].podeReativar)
        assertFalse(ciclos[3].podeReativar)
        assertTrue(ciclos[0].ignoradoPorCorte)
        assertTrue(ciclos[1].ignoradoPorCorte)
    }

    @Test
    fun `definir corte no ciclo 4 salva a data e recarrega`() {
        semCorte()
        coEvery { definirCorte(7L, any()) } returns Unit
        val vm = criar()
        val corte = admissao.plusYears(3)
        coEvery { obterCiclos(7L, any()) } returns
            visao(corte, listOf(ciclo(1, porCorte = true), ciclo(2, porCorte = true), ciclo(3, porCorte = true), ciclo(4), ciclo(5)))
        vm.definirCorte(corte)
        coVerify(exactly = 1) { definirCorte(7L, corte) }
        val estado = vm.uiState.value
        assertEquals(corte, estado.controlarAPartirDe)
        assertEquals(3, estado.ciclos.count { it.ciclo.ignoradoPorCorte })
        assertFalse(estado.salvando)
        assertNull(estado.mensagem)
    }

    @Test
    fun `definir corte nulo remove o corte`() {
        semCorte()
        coEvery { definirCorte(7L, null) } returns Unit
        val vm = criar()
        vm.definirCorte(null)
        coVerify(exactly = 1) { definirCorte(7L, null) }
        assertNull(vm.uiState.value.controlarAPartirDe)
    }

    @Test
    fun `falha ao definir corte mostra mensagem na secao do corte e nao quebra`() {
        semCorte()
        coEvery { definirCorte(7L, any()) } throws IllegalStateException("banco")
        val vm = criar()
        vm.definirCorte(admissao)
        val estado = vm.uiState.value
        assertEquals(OrigemMensagemAjustes.CORTE, estado.origemMensagem)
        assertNotNull(estado.mensagem)
        assertFalse(estado.salvando)
    }

    @Test
    fun `ignorar chama o caso de uso com o motivo e recarrega`() {
        semCorte()
        val alvo = todos[0]
        coEvery { ignorarCiclo(alvo.ciclo, "quitado fora do app") } returns Result.success(alvo.ciclo.copy(ignorado = true))
        val vm = criar()
        coEvery { obterCiclos(7L, any()) } returns visao(null, listOf(ciclo(1, ignorado = true)) + todos.drop(1))
        vm.ignorar(alvo, "quitado fora do app")
        coVerify(exactly = 1) { ignorarCiclo(alvo.ciclo, "quitado fora do app") }
        assertTrue(vm.uiState.value.ciclos[0].ciclo.ignorado)
        assertFalse(vm.uiState.value.salvando)
    }

    @Test
    fun `falha ao ignorar mostra a mensagem do caso de uso na secao dos ciclos`() {
        semCorte()
        val alvo = todos[0]
        coEvery { ignorarCiclo(alvo.ciclo, null) } returns Result.failure(IllegalStateException("Ciclo removido."))
        val vm = criar()
        vm.ignorar(alvo, null)
        val estado = vm.uiState.value
        assertEquals("Ciclo removido.", estado.mensagem)
        assertEquals(OrigemMensagemAjustes.CICLOS, estado.origemMensagem)
        assertFalse(estado.salvando)
    }

    @Test
    fun `reativar chama o caso de uso e recarrega`() {
        coEvery { obterCiclos(7L, any()) } returns visao(null, listOf(ciclo(1, ignorado = true)) + todos.drop(1))
        val alvo = ciclo(1, ignorado = true)
        coEvery { reativarCiclo(alvo.ciclo) } returns Result.success(alvo.ciclo.copy(ignorado = false))
        val vm = criar()
        coEvery { obterCiclos(7L, any()) } returns visao(null, todos)
        vm.reativar(vm.uiState.value.ciclos[0])
        coVerify(exactly = 1) { reativarCiclo(alvo.ciclo) }
        assertFalse(vm.uiState.value.ciclos[0].ciclo.ignorado)
    }

    @Test
    fun `reativar ciclo ignorado por corte e recusado sem chamar o caso de uso`() {
        coEvery { obterCiclos(7L, any()) } returns visao(admissao.plusYears(1), listOf(ciclo(1, porCorte = true), ciclo(2)))
        val vm = criar()
        vm.reativar(vm.uiState.value.ciclos[0])
        coVerify(exactly = 0) { reativarCiclo(any()) }
        assertEquals(OrigemMensagemAjustes.CICLOS, vm.uiState.value.origemMensagem)
    }

    @Test
    fun `sucesso emite mensagem de confirmacao`() = kotlinx.coroutines.test.runTest {
        semCorte()
        coEvery { definirCorte(7L, any()) } returns Unit
        val vm = criar()
        vm.eventos.test {
            vm.definirCorte(null)
            assertTrue(awaitItem() is AjustesFeriasEvento.Mensagem)
        }
    }

    @Test
    fun `falha ao carregar vira erro sem crash`() {
        coEvery { obterCiclos(7L, any()) } throws RuntimeException("boom")
        val estado = criar().uiState.value
        assertFalse(estado.carregando)
        assertNotNull(estado.erro)
    }

    @Test
    fun `toque durante envio em andamento e ignorado`() {
        semCorte()
        coEvery { definirCorte(7L, any()) } coAnswers { kotlinx.coroutines.awaitCancellation() }
        val vm = criar()
        vm.definirCorte(admissao)
        assertTrue(vm.uiState.value.salvando)
        vm.definirCorte(null)
        coVerify(exactly = 0) { definirCorte(7L, null) }
    }
}
