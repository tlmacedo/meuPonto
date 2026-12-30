package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import io.mockk.every
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.AjustarFaltasCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DefinirDiasVendidosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DescansoOuFeriadoProvider
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegistrarFeriasNoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoRegistroFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoVenda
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
class CicloFeriasViewModelTest {

    private val context = mockk<Context> { every { resources } returns recursosDeArquivo() }


    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val obterCiclos = mockk<ObterCiclosFeriasUseCase>()
    private val registrar = mockk<RegistrarFeriasNoCicloUseCase>()
    private val definirVenda = mockk<DefinirDiasVendidosUseCase>()
    private val ajustarFaltas = mockk<AjustarFaltasCicloUseCase>()
    private val descanso = mockk<DescansoOuFeriadoProvider>()

    private val inicio = LocalDate.of(2024, 3, 1)
    private val cicloFerias = CicloFerias(
        id = 1, empregoId = 7, numero = 1, inicioAquisitivo = inicio,
        fimAquisitivo = inicio.plusYears(1).minusDays(1), fimConcessivo = inicio.plusYears(2).minusDays(1)
    )
    private val comSaldo = CicloComSaldo(cicloFerias, SaldoCiclo(30, 0, 0, 0, 0), EstadoCiclo.DISPONIVEL, emptyList<Ausencia>())

    init {
        coEvery { obterCiclos(7L, any()) } returns
            VisaoFerias(7, inicio, ConfiguracaoFerias(7), listOf(comSaldo), emptyList())
        coEvery { descanso.para(7L, any()) } returns { false }
    }

    private fun criar(arg: Any? = inicio.toString()) = CicloFeriasViewModel(
        context,
        resolvedorDeTeste(),
        SavedStateHandle(
            mapOf(MeuPontoDestinations.ARG_EMPREGO_ID to 7L, MeuPontoDestinations.ARG_CICLO_INICIO to arg)
        ),
        obterCiclos, registrar, definirVenda, ajustarFaltas, descanso
    )

    private fun recusa(texto: TextoDominio) = ResultadoValidacaoFerias(CodigoValidacaoFerias.MAXIMO_PERIODOS, texto)

    private val ausenciaFerias = Ausencia(
        empregoId = 7, tipo = TipoAusencia.Ferias,
        dataInicio = LocalDate.of(2026, 1, 5), dataFim = LocalDate.of(2026, 1, 19)
    )

    @Test
    fun `recarregar carrega o ciclo cujo inicio bate com o argumento`() {
        val estado = criar().uiState.value
        assertFalse(estado.carregando)
        assertEquals(cicloFerias, estado.ciclo?.ciclo)
        assertNull(estado.erro)
    }

    @Test
    fun `descanso calculado pelo caso de uso chega intacto ao estado, e a falta dele tambem`() {
        val descansoCiclo = br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo(
            listOf(
                br.com.tlmacedo.meuponto.domain.usecase.ferias.CalcularDescansoFerias.calcular(
                    LocalDate.of(2026, 3, 4), LocalDate.of(2026, 3, 4)
                ) { null }
            )
        )
        coEvery { obterCiclos(7L, any()) } returns
            VisaoFerias(7, inicio, ConfiguracaoFerias(7), listOf(comSaldo.copy(descanso = descansoCiclo)), emptyList())
        assertEquals(descansoCiclo, criar().uiState.value.ciclo?.descanso)

        coEvery { obterCiclos(7L, any()) } returns
            VisaoFerias(7, inicio, ConfiguracaoFerias(7), listOf(comSaldo), emptyList())
        assertNull(criar().uiState.value.ciclo?.descanso)
    }

    @Test
    fun `ciclo nao encontrado deixa ciclo nulo sem crash`() {
        val estado = criar("1999-01-01").uiState.value
        assertNull(estado.ciclo)
        assertFalse(estado.carregando)
    }

    @Test
    fun `argumento de data invalido vira estado de erro sem crash`() {
        listOf("lixo", "", null).forEach { arg ->
            val estado = criar(arg).uiState.value
            assertNull(estado.ciclo)
            assertFalse(estado.carregando)
            assertNotNull(estado.erro)
        }
    }

    @Test
    fun `falha ao carregar vira erro sem crash`() {
        coEvery { obterCiclos(7L, any()) } throws IllegalStateException("boom")
        val estado = criar().uiState.value
        assertNotNull(estado.erro)
        assertFalse(estado.carregando)
    }

    @Test
    fun `salvarPeriodo com sucesso recarrega e emite mensagem`() = kotlinx.coroutines.test.runTest {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Sucesso(ausenciaFerias, cicloFerias)
        val vm = criar()
        vm.eventos.test {
            vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
            assertEquals(CicloFeriasEvento.Mensagem("Período salvo"), awaitItem())
        }
        coVerify(exactly = 2) { obterCiclos(7L, any()) }
        assertNull(vm.uiState.value.mensagemValidacao)
        assertFalse(vm.uiState.value.salvando)
    }

    @Test
    fun `salvarPeriodo recusado mostra mensagem sem recarregar nem emitir sucesso`() = kotlinx.coroutines.test.runTest {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Recusado(recusa(TextoFerias.MAXIMO_PERIODOS.texto(3)))
        val vm = criar()
        vm.eventos.test {
            vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
            expectNoEvents()
        }
        assertEquals("As férias podem ser divididas em no máximo 3 períodos.", vm.uiState.value.mensagemValidacao)
        assertFalse(vm.uiState.value.salvando)
        coVerify(exactly = 1) { obterCiclos(7L, any()) }
    }

    @Test
    fun `inicio proximo de descanso pede confirmacao e grava so ao confirmar`() {
        val aviso = ResultadoValidacaoFerias(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO, TextoFerias.INICIO_PROXIMO_DESCANSO.texto())
        coEvery { registrar(any(), any(), any(), any(), any(), any(), any(), false) } returns
            ResultadoRegistroFerias.ConfirmarInicioProximoDescanso(aviso)
        coEvery { registrar(any(), any(), any(), any(), any(), any(), any(), true) } returns
            ResultadoRegistroFerias.Sucesso(ausenciaFerias, cicloFerias)
        val vm = criar()
        val quinta = LocalDate.of(2026, 11, 12)

        vm.salvarPeriodo(quinta, quinta.plusDays(19))
        val pendente = vm.uiState.value.confirmacaoPeriodo
        assertEquals(PeriodoPendente(quinta, quinta.plusDays(19)), pendente)
        assertFalse(vm.uiState.value.salvando)
        assertNull(vm.uiState.value.mensagemValidacao)
        coVerify(exactly = 0) { registrar(any(), any(), any(), any(), any(), any(), any(), true) }

        vm.confirmarPeriodo()
        coVerify(exactly = 1) { registrar(any(), quinta, quinta.plusDays(19), any(), any(), any(), any(), true) }
        assertNull(vm.uiState.value.confirmacaoPeriodo)
        coVerify(exactly = 2) { obterCiclos(7L, any()) }
    }

    @Test
    fun `cancelar a confirmacao do periodo nao grava`() {
        val aviso = ResultadoValidacaoFerias(CodigoValidacaoFerias.INICIO_PROXIMO_DESCANSO, TextoFerias.INICIO_PROXIMO_DESCANSO.texto())
        coEvery { registrar(any(), any(), any(), any(), any(), any(), any(), false) } returns
            ResultadoRegistroFerias.ConfirmarInicioProximoDescanso(aviso)
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 11, 12), LocalDate.of(2026, 12, 1))
        vm.cancelarConfirmacaoPeriodo()
        assertNull(vm.uiState.value.confirmacaoPeriodo)
        coVerify(exactly = 0) { registrar(any(), any(), any(), any(), any(), any(), any(), true) }
    }

    @Test
    fun `salvarPeriodo com erro mostra a mensagem do erro`() {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Erro(TextoFerias.FALHA_REGISTRAR.texto("banco fechado"))
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
        assertEquals("Não foi possível registrar as férias: banco fechado", vm.uiState.value.mensagemValidacao)
    }

    @Test
    fun `salvarPeriodo com erro da criacao da ausencia mostra a frase do erro`() {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Erro(TextoAusencia.SOBREPOSICAO.texto())
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
        assertEquals("Já existe uma ausência registrada neste período", vm.uiState.value.mensagemValidacao)
        assertEquals(OrigemMensagem.PERIODO, vm.uiState.value.origemMensagem)
    }

    @Test
    fun `atualizarVenda com aviso mantem aviso e recarrega`() {
        val aviso = ResultadoValidacaoFerias(CodigoValidacaoFerias.VENDA_FORA_DO_PRAZO, TextoFerias.VENDA_FORA_DO_PRAZO.texto(15L))
        coEvery { definirVenda(any(), 10, any(), any()) } returns ResultadoVenda.Aviso(cicloFerias, aviso)
        val vm = criar()
        vm.atualizarVenda(10, null)
        assertEquals(
            "O pedido de venda deveria ser feito até 15 dias antes do fim do período aquisitivo; a venda passa a depender de acordo com a empresa.",
            vm.uiState.value.avisoVenda
        )
        assertNull(vm.uiState.value.mensagemValidacao)
        coVerify(exactly = 2) { obterCiclos(7L, any()) }
    }

    @Test
    fun `atualizarVenda recusado define mensagem de validacao`() {
        coEvery { definirVenda(any(), 11, any(), any()) } returns
            ResultadoVenda.Recusado(recusa(TextoFerias.VENDA_EXCEDE_LIMITE.texto(10, 30)))
        val vm = criar()
        vm.atualizarVenda(11, null)
        assertEquals("Você pode vender de 0 a 10 dias (1/3 de 30).", vm.uiState.value.mensagemValidacao)
    }

    @Test
    fun `atualizarVenda com erro mostra a mensagem`() {
        coEvery { definirVenda(any(), 5, any(), any()) } returns ResultadoVenda.Erro(TextoFerias.CICLO_INEXISTENTE.texto())
        val vm = criar()
        vm.atualizarVenda(5, null)
        assertEquals(
            "Este ciclo não existe mais (os dados podem ter sido restaurados). Atualize a tela e tente novamente.",
            vm.uiState.value.mensagemValidacao
        )
    }

    @Test
    fun `cinco dias e depois quatorze passam sem mensagem de validacao`() {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Sucesso(ausenciaFerias, cicloFerias)
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 9))
        assertNull(vm.uiState.value.mensagemValidacao)
        vm.salvarPeriodo(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 15))
        assertNull(vm.uiState.value.mensagemValidacao)
        coVerify(exactly = 2) { registrar(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `ajustarFaltas com falha mostra a mensagem e com sucesso recarrega`() {
        coEvery { ajustarFaltas(any(), 3) } returns Result.failure(IllegalStateException("Sem ciclo"))
        coEvery { ajustarFaltas(any(), null) } returns Result.success(cicloFerias)
        val vm = criar()
        vm.ajustarFaltas(3)
        assertEquals("Sem ciclo", vm.uiState.value.mensagemValidacao)
        vm.ajustarFaltas(null)
        assertNull(vm.uiState.value.mensagemValidacao)
        coVerify(exactly = 2) { obterCiclos(7L, any()) }
    }

    @Test
    fun `recusa de periodo registra origem PERIODO`() {
        coEvery { registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRegistroFerias.Recusado(recusa(TextoFerias.MAXIMO_PERIODOS.texto(3)))
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
        assertEquals(OrigemMensagem.PERIODO, vm.uiState.value.origemMensagem)
    }

    @Test
    fun `recusa de venda registra origem VENDA e libera os controles`() {
        coEvery { definirVenda(any(), 11, any(), any()) } returns ResultadoVenda.Recusado(recusa(TextoFerias.VENDA_EXCEDE_LIMITE.texto(10, 30)))
        val vm = criar()
        vm.atualizarVenda(11, null)
        assertEquals(OrigemMensagem.VENDA, vm.uiState.value.origemMensagem)
        assertFalse(vm.uiState.value.salvandoVenda)
    }

    @Test
    fun `falha ao ajustar faltas registra origem FALTAS`() {
        coEvery { ajustarFaltas(any(), 3) } returns Result.failure(IllegalStateException("Sem ciclo"))
        val vm = criar()
        vm.ajustarFaltas(3)
        assertEquals(OrigemMensagem.FALTAS, vm.uiState.value.origemMensagem)
    }

    @Test
    fun `recarregar limpa mensagem antiga`() {
        coEvery { definirVenda(any(), 11, any(), any()) } returns ResultadoVenda.Recusado(recusa(TextoFerias.VENDA_EXCEDE_LIMITE.texto(10, 30)))
        val vm = criar()
        vm.atualizarVenda(11, null)
        vm.recarregar()
        assertNull(vm.uiState.value.mensagemValidacao)
        assertNull(vm.uiState.value.origemMensagem)
    }

    @Test
    fun `venda em andamento ignora novo toque ate terminar`() {
        val portao = kotlinx.coroutines.CompletableDeferred<ResultadoVenda>()
        coEvery { definirVenda(any(), any(), any(), any()) } coAnswers { portao.await() }
        val vm = criar()
        vm.atualizarVenda(5, null)
        assertTrue(vm.uiState.value.salvandoVenda)
        vm.atualizarVenda(6, null)
        coVerify(exactly = 1) { definirVenda(any(), any(), any(), any()) }
        portao.complete(ResultadoVenda.Sucesso(cicloFerias))
        assertFalse(vm.uiState.value.salvandoVenda)
    }

    @Test
    fun `diminuir venda acima do alvo desce direto ao alvo`() {
        assertEquals(6, diasVendidosAoDiminuir(vendidos = 10, alvoMaximo = 6))
        assertEquals(5, diasVendidosAoDiminuir(vendidos = 6, alvoMaximo = 6))
        assertEquals(0, diasVendidosAoDiminuir(vendidos = 0, alvoMaximo = 6))
    }

    @Test
    fun `alvo da venda ajustada cabe no direito e no limite`() {
        // 20 gozados, 10 vendidos, direito 24 (limite 8): alvo 4.
        assertEquals(4, SaldoCiclo(24, 6, 20, 0, 10).alvoVendaAjustada)
        // Gozados + marcados acima do direito: alvo 0.
        assertEquals(0, SaldoCiclo(24, 6, 20, 6, 3).alvoVendaAjustada)
        // Sem gozo: alvo limitado a 1/3.
        assertEquals(8, SaldoCiclo(24, 6, 0, 0, 10).alvoVendaAjustada)
        // Estado consistente: "−" desce um dia.
        val consistente = SaldoCiclo(30, 0, 20, 0, 10)
        assertEquals(9, diasVendidosAoDiminuir(10, consistente.alvoVendaAjustada))
    }

    @Test
    fun `detecta estado inconsistente quando consumidos passam do direito`() {
        val inconsistente = comSaldo.copy(saldo = SaldoCiclo(18, 15, 0, 0, 10))
        assertTrue(inconsistente.vendaInconsistente)
        assertFalse(comSaldo.vendaInconsistente)
    }

    @Test
    fun `salvarPeriodo em andamento ignora novo envio`() {
        val portao = kotlinx.coroutines.CompletableDeferred<ResultadoRegistroFerias>()
        coEvery { registrar(any(), any(), any(), any(), any(), any(), any(), any()) } coAnswers { portao.await() }
        val vm = criar()
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
        vm.salvarPeriodo(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19))
        coVerify(exactly = 1) { registrar(any(), any(), any(), any(), any(), any(), any(), any()) }
        portao.complete(ResultadoRegistroFerias.Sucesso(ausenciaFerias, cicloFerias))
    }

    @Test
    fun `ajustarFaltas em andamento ignora novo envio`() {
        val portao = kotlinx.coroutines.CompletableDeferred<Result<CicloFerias>>()
        coEvery { ajustarFaltas(any(), any()) } coAnswers { portao.await() }
        val vm = criar()
        vm.ajustarFaltas(3)
        assertTrue(vm.uiState.value.salvandoFaltas)
        vm.ajustarFaltas(4)
        coVerify(exactly = 1) { ajustarFaltas(any(), any()) }
        portao.complete(Result.success(cicloFerias))
        assertFalse(vm.uiState.value.salvandoFaltas)
    }

    @Test
    fun `ajustarFaltas em ciclo ignorado nao chama o caso de uso`() {
        val ignorado = comSaldo.copy(ciclo = cicloFerias.copy(ignorado = true), estado = EstadoCiclo.IGNORADO)
        coEvery { obterCiclos(7L, any()) } returns
            VisaoFerias(7, inicio, ConfiguracaoFerias(7), listOf(ignorado), emptyList())
        val vm = criar()
        vm.ajustarFaltas(3)
        coVerify(exactly = 0) { ajustarFaltas(any(), any()) }
    }

    @Test
    fun `abrirFaltas e fecharFaltas alternam o estado da folha`() {
        val vm = criar()
        assertFalse(vm.uiState.value.mostrarFaltas)
        vm.abrirFaltas()
        assertTrue(vm.uiState.value.mostrarFaltas)
        vm.fecharFaltas()
        assertFalse(vm.uiState.value.mostrarFaltas)
    }

    @Test
    fun `recarregar nao fecha a folha de faltas aberta`() {
        val vm = criar()
        vm.abrirFaltas()
        vm.recarregar()
        assertTrue(vm.uiState.value.mostrarFaltas)
    }
}
