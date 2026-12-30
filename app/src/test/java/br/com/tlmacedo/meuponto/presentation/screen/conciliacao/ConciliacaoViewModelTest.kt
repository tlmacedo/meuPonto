package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import br.com.tlmacedo.meuponto.presentation.screen.home.recursosDeArquivo
import br.com.tlmacedo.meuponto.R
import app.cash.turbine.test
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.CalcularDivergenciaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ListarDiasParaConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.RegistrarExtratoOficialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ConciliacaoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fuso = ZoneId.of("America/Boa_Vista")
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao(banco = 331)
    private val obterEmprego = mockk<ObterEmpregoAtivoUseCase>()
    private val emprego = mockk<Emprego>(relaxed = true) { every { id } returns 1L }

    private fun d(dia: Int, mes: Int = 10) = LocalDate.of(2026, mes, dia)

    @Before
    fun setup() {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        // 15/10 do chamado: app creditou 01h48, a empresa 03h36; retido de 03h33.
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 213)
    }

    private fun criar(
        hoje: LocalDate = d(20),
        listar: ListarDiasParaConciliacaoUseCase =
            ListarDiasParaConciliacaoUseCase(repo, CalcularDivergenciaDiaUseCase(repo, ctx), mainDispatcherRule.testDispatcher)
    ) = ConciliacaoViewModel(
        contextoDeTeste(), resolvedorDeTeste(), obterEmprego, listar, repo, RegistrarExtratoOficialUseCase(repo),
        CalcularDivergenciaDiaUseCase(repo, ctx), ConciliarExcedenteUseCase(repo, ctx),
        ReverterConciliacaoUseCase(repo), simuladorDeTeste(), Clock.fixed(hoje.atStartOfDay(fuso).toInstant(), fuso)
    )

    private fun ConciliacaoViewModel.evento(codigo: String, credito: String = "", debito: String = "") =
        onAction(ConciliacaoAction.AdicionarEvento(EventoExtratoForm(codigo = codigo, descricao = "Evento $codigo", credito = credito, debito = debito)))

    private fun ConciliacaoViewModel.decisao(minutos: String, justificativa: String = "Folha de outubro") =
        onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(minutos = minutos, justificativa = justificativa)))

    /** Abre o dia 15/10 e registra o extrato 105 + 111 = 216 min. */
    private fun ConciliacaoViewModel.abrirQuinzeComExtrato() {
        onAction(ConciliacaoAction.AbrirDia(d(15)))
        evento("1", credito = "01:45")
        evento("2", credito = "01:51")
        onAction(ConciliacaoAction.RegistrarExtrato)
    }

    @Test
    fun `lista somente dias com retido ou divergencia`() = runTest {
        ctx.dia(d(14), saldoDiaMinutos = 490, retidoMinutos = 0)
        ctx.dia(d(16), saldoDiaMinutos = -79, retidoMinutos = 0)
        repo.extrato += br.com.tlmacedo.meuponto.domain.usecase.conciliacao.extrato(d(16), debito = 100)

        val vm = criar()

        val s = vm.uiState.value
        assertEquals(YearMonth.of(2026, 10), s.mes)
        assertFalse(s.carregandoLista)
        assertEquals(listOf(d(15), d(16)), s.dias.map { it.data })
        assertFalse(s.listaVazia)
    }

    @Test
    fun `mes sem dias relevantes fica vazio e nao e erro`() = runTest {
        val vm = criar(hoje = d(20, 9)) // setembro, sem nada

        assertTrue(vm.uiState.value.listaVazia)
        assertNull(vm.uiState.value.mensagemErro)
    }

    @Test
    fun `informar eventos mostra app x oficial x diferenca`() = runTest {
        val vm = criar()

        vm.abrirQuinzeComExtrato()

        val s = vm.uiState.value
        assertEquals(d(15), s.diaSelecionado)
        val div = s.divergencia!!
        assertEquals(108, div.appMin)
        assertEquals(216, div.oficialMin)
        assertEquals(108, div.diferencaMin)
        assertEquals(213, div.retidoPendenteMin)
        assertEquals(2, s.extratoRegistrado.size)
        assertTrue(s.eventosForm.isEmpty())
        assertNull(s.mensagemErro)
        assertTrue(vm.uiState.value.dias.first { it.data == d(15) }.temExtrato) // lista recarregada
    }

    @Test
    fun `evento com horario invalido vira mensagem e nao grava`() = runTest {
        val vm = criar()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        vm.evento("1", credito = "abc")

        vm.onAction(ConciliacaoAction.RegistrarExtrato)

        assertTrue(vm.uiState.value.mensagemErro!!.contains("HH:mm"))
        assertTrue(repo.extrato.isEmpty())
    }

    @Test
    fun `aplicar exige previa confirmada`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:48")

        // 1) sem prévia: recusado e nada gravado
        vm.onAction(ConciliacaoAction.Aplicar)
        assertEquals("Gere a prévia antes de aplicar.", vm.uiState.value.mensagemErro)
        assertTrue(repo.movimentos.isEmpty())

        // 2) com prévia: mostra banco antes -> depois
        vm.onAction(ConciliacaoAction.LimparErro)
        vm.onAction(ConciliacaoAction.GerarPrevia)
        val previa = vm.uiState.value.previa!!
        assertEquals(331, previa.bancoAntesMin)
        assertEquals(331 + 108, previa.bancoDepoisMin)
        assertTrue(vm.uiState.value.podeAplicar)

        // 3) alterar a decisão depois da prévia invalida a prévia
        vm.onAction(ConciliacaoAction.EditarDecisao(vm.uiState.value.decisoesForm.single().copy(minutos = "01:00")))
        assertNull(vm.uiState.value.previa)
        vm.onAction(ConciliacaoAction.Aplicar)
        assertEquals("Gere a prévia antes de aplicar.", vm.uiState.value.mensagemErro)
        assertTrue(repo.movimentos.isEmpty())

        // 4) prévia nova e aplicar
        vm.onAction(ConciliacaoAction.LimparErro)
        vm.onAction(ConciliacaoAction.GerarPrevia)
        vm.onAction(ConciliacaoAction.Aplicar)
        assertEquals(1, repo.movimentos.size)
        assertEquals(60, repo.movimentos.single().minutos)
        assertNull(vm.uiState.value.mensagemErro)
        assertNull(vm.uiState.value.previa)
        assertTrue(vm.uiState.value.decisoesForm.isEmpty())
        assertEquals(1, vm.uiState.value.movimentosAtivos.size)
    }

    @Test
    fun `erro de dominio vira mensagem`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("04:00") // 240 min > 213 pendentes

        vm.onAction(ConciliacaoAction.GerarPrevia)

        val s = vm.uiState.value
        assertTrue(s.mensagemErro!!.contains("maior que o excedente pendente"))
        assertNull(s.previa)
        assertFalse(s.ocupado)
    }

    @Test
    fun `decisao invalida vira mensagem sem crash`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()

        vm.decisao("00:00")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.mensagemErro!!.contains("maiores que zero"))

        vm.onAction(ConciliacaoAction.LimparErro)
        vm.onAction(ConciliacaoAction.EditarDecisao(vm.uiState.value.decisoesForm.single().copy(minutos = "01:00", justificativa = " ")))
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.mensagemErro!!.contains("justificativa"))

        vm.onAction(ConciliacaoAction.LimparErro)
        vm.onAction(ConciliacaoAction.EditarDecisao(vm.uiState.value.decisoesForm.single().copy(justificativa = "ok", competencia = "2026|10")))
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.mensagemErro!!.contains("competência"))

        vm.onAction(ConciliacaoAction.LimparErro)
        vm.onAction(ConciliacaoAction.EditarDecisao(vm.uiState.value.decisoesForm.single().copy(competencia = "", minutos = "xx")))
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.mensagemErro!!.contains("HH:mm"))
        assertNull(vm.uiState.value.previa)
    }

    @Test
    fun `tolerancia revertida fora da categoria de tolerancia vira mensagem`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.onAction(ConciliacaoAction.AdicionarDecisao(DecisaoForm(
            categoria = CategoriaHora.DIURNA, tipo = TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA,
            minutos = "00:10", justificativa = "x"
        )))

        vm.onAction(ConciliacaoAction.GerarPrevia)

        assertTrue(vm.uiState.value.mensagemErro!!.contains("tolerância"))
    }

    @Test
    fun `reaplicar mesma decisao nao duplica`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:48")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        vm.onAction(ConciliacaoAction.Aplicar)
        assertEquals(1, repo.movimentos.size)
        assertEquals(1, repo.ajustes.ajustes.size)

        // mesma decisão de novo: a prévia reconhece que já está aplicada e Aplicar não grava nada
        vm.decisao("01:48")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.previa!!.jaAplicado)
        assertFalse(vm.uiState.value.podeAplicar)
        vm.onAction(ConciliacaoAction.Aplicar)

        assertEquals(1, repo.movimentos.size)
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test
    fun `navegar mes`() = runTest {
        val listar = mockk<ListarDiasParaConciliacaoUseCase>()
        coEvery { listar(1L, any(), any()) } returns Result.success(emptyList())
        val vm = criar(hoje = d(20), listar = listar)
        // mês corrente: o fim é limitado a hoje e não há mês seguinte
        coVerify { listar(1L, d(1), d(20)) }
        assertFalse(vm.uiState.value.podeAvancarMes)

        vm.onAction(ConciliacaoAction.MesProximo)
        assertEquals(YearMonth.of(2026, 10), vm.uiState.value.mes)

        vm.onAction(ConciliacaoAction.MesAnterior)
        assertEquals(YearMonth.of(2026, 9), vm.uiState.value.mes)
        assertTrue(vm.uiState.value.podeAvancarMes)
        coVerify { listar(1L, d(1, 9), d(30, 9)) }

        vm.onAction(ConciliacaoAction.MesProximo)
        assertEquals(YearMonth.of(2026, 10), vm.uiState.value.mes)
    }

    @Test
    fun `falha ao listar dias vira mensagem`() = runTest {
        val listar = mockk<ListarDiasParaConciliacaoUseCase>()
        coEvery { listar(any(), any(), any()) } returns Result.failure(Exception("Não foi possível listar os dias para conciliação."))

        val vm = criar(listar = listar)

        assertEquals("Não foi possível listar os dias para conciliação. ${recursosDeArquivo().getString(R.string.conc_acao_lista)}", vm.uiState.value.erroLista)
        assertNull(vm.uiState.value.mensagemErro)
        assertFalse(vm.uiState.value.carregandoLista)
        assertFalse(vm.uiState.value.listaVazia)
    }

    @Test
    fun `reverter movimento`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:48")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        vm.onAction(ConciliacaoAction.Aplicar)
        val id = repo.movimentos.single().id

        vm.onAction(ConciliacaoAction.ReverterMovimento(id, " "))
        assertEquals("Informe a justificativa da reversão.", vm.uiState.value.mensagemErro)
        assertNull(repo.movimentos.single().revertidoEm)

        vm.onAction(ConciliacaoAction.LimparErro)
        vm.eventos.test {
            vm.onAction(ConciliacaoAction.ReverterMovimento(id, "Lançado por engano"))
            assertEquals(ConciliacaoEvent.MostrarMensagem("Conciliação revertida."), awaitItem())
        }
        assertNotNull(repo.movimentos.single().revertidoEm)
        assertEquals(2, repo.ajustes.ajustes.size) // original + inverso
        assertTrue(vm.uiState.value.movimentosAtivos.isEmpty())
        assertNull(vm.uiState.value.mensagemErro)
    }

    @Test
    fun `voltar para a lista descarta formularios e previa`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:00")
        vm.onAction(ConciliacaoAction.GerarPrevia)

        vm.onAction(ConciliacaoAction.VoltarParaLista)

        val s = vm.uiState.value
        assertNull(s.diaSelecionado)
        assertNull(s.previa)
        assertTrue(s.decisoesForm.isEmpty())
        assertTrue(s.eventosForm.isEmpty())
        assertNull(s.divergencia)
    }

    @Test
    fun `mudar de mes descarta o dia aberto, formularios e previa`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:00")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertNotNull(vm.uiState.value.previa)

        vm.onAction(ConciliacaoAction.MesAnterior)

        val s = vm.uiState.value
        assertEquals(YearMonth.of(2026, 9), s.mes)
        assertNull(s.diaSelecionado)
        assertNull(s.previa)
        assertTrue(s.decisoesForm.isEmpty())
        assertTrue(s.eventosForm.isEmpty())
        assertNull(s.divergencia)
        assertFalse(s.ocupado)
    }

    @Test
    fun `sem emprego cadastrado mostra mensagem`() = runTest {
        coEvery { obterEmprego() } returns ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado

        val vm = criar()

        assertNotNull(vm.uiState.value.erroLista)
        assertFalse(vm.uiState.value.carregandoLista)
    }

    @Test
    fun `recarregar recupera de falha do emprego ativo no inicio`() = runTest {
        coEvery { obterEmprego() } returnsMany listOf(
            ObterEmpregoAtivoUseCase.Resultado.Erro(TextoEmprego.OBTER_ATIVO_FALHOU.texto("banco fechado")),
            ObterEmpregoAtivoUseCase.Resultado.Sucesso(emprego)
        )
        val vm = criar()
        assertEquals("Erro ao obter emprego ativo: banco fechado ${recursosDeArquivo().getString(R.string.conc_acao_lista)}", vm.uiState.value.erroLista)

        vm.onAction(ConciliacaoAction.Recarregar)

        assertNull(vm.uiState.value.erroLista)
        assertEquals(listOf(d(15)), vm.uiState.value.dias.map { it.data })
    }

    @Test
    fun `recarregar a lista nao apaga o erro do dia`() = runTest {
        val vm = criar()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        vm.onAction(ConciliacaoAction.RegistrarExtrato) // sem eventos: erro do dia
        val erroDoDia = vm.uiState.value.mensagemErro
        assertNotNull(erroDoDia)

        vm.onAction(ConciliacaoAction.Recarregar) // ignorado com dia aberto; o fluxo interno também não limpa

        assertEquals(erroDoDia, vm.uiState.value.mensagemErro)
    }

    @Test
    fun `aplicar com falha do dominio descarta a previa e mostra a mensagem`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.decisao("01:48")
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertTrue(vm.uiState.value.podeAplicar)
        ctx.dia(d(15), saldoDiaMinutos = 108, retidoMinutos = 30) // ponto editado depois da prévia

        vm.onAction(ConciliacaoAction.Aplicar)

        val s = vm.uiState.value
        assertTrue(s.mensagemErro!!.contains("excedente pendente"))
        assertNull(s.previa)
        assertFalse(s.ocupado)
        assertTrue(repo.movimentos.isEmpty())
    }

    @Test
    fun `registrar o mesmo extrato de novo avisa que nada novo foi gravado`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()
        vm.eventos.test {
            vm.evento("1", credito = "01:45")
            vm.evento("2", credito = "01:51")
            vm.onAction(ConciliacaoAction.RegistrarExtrato)
            assertEquals(
                ConciliacaoEvent.MostrarMensagem("Esse extrato já estava registrado; nada novo foi gravado."), awaitItem()
            )
        }
        assertEquals(2, repo.extrato.size)
        assertEquals(216, vm.uiState.value.divergencia!!.oficialMin)
    }

    @Test
    fun `evento acima de 24h e recusado e saldo oficial grande e aceito`() = runTest {
        val vm = criar()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        vm.evento("1", credito = "25:00")
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        assertTrue(vm.uiState.value.mensagemErro!!.contains("24:00"))
        assertTrue(repo.extrato.isEmpty())

        vm.onAction(ConciliacaoAction.LimparErro)
        val e = vm.uiState.value.eventosForm.single()
        vm.onAction(ConciliacaoAction.EditarEvento(e.copy(credito = "24:00", saldoOficial = "-120:30")))
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        assertNull(vm.uiState.value.mensagemErro)
        assertEquals(-(120 * 60 + 30), repo.extrato.single().saldoOficialMin)
    }

    @Test
    fun `abrir dia futuro e recusado`() = runTest {
        val vm = criar(hoje = d(20))

        vm.onAction(ConciliacaoAction.AbrirDia(d(21)))

        assertNull(vm.uiState.value.diaSelecionado)
        assertNotNull(vm.uiState.value.mensagemErro)
    }

    @Test
    fun `texto de minutos`() {
        assertEquals(105, TextoMinutos.analisar("01:45"))
        assertEquals(105, TextoMinutos.analisar("1:45"))
        assertNull(TextoMinutos.analisar("1:5"))
        assertNull(TextoMinutos.analisar("abc"))
        assertNull(TextoMinutos.analisar(""))
        assertNull(TextoMinutos.analisar("+1:00"))
        assertNull(TextoMinutos.analisar("-1:00"))
        assertEquals(-60, TextoMinutos.analisar("-1:00", permitirNegativo = true))
        assertNull(TextoMinutos.analisar("1:60"))
        assertEquals(1500, TextoMinutos.analisar("25:00")) // o teto de 24:00 é da ViewModel, não do parser
    }

    @Test
    fun `sugestao do dia 15 restitui a diferenca e do dia 16 reverte a tolerancia`() = runTest {
        ctx.dia(d(16), saldoDiaMinutos = 100, retidoMinutos = 0)
        val vm = criar()
        vm.abrirQuinzeComExtrato()

        val s15 = vm.uiState.value.sugestaoDecisao!!
        assertEquals(TipoMovimentoConciliacao.RESTITUIDO, s15.tipo)
        assertEquals(CategoriaHora.DIURNA, s15.categoria)
        assertEquals("01:48", s15.minutos)
        assertEquals("Diferença entre o extrato oficial e o app em 15/10", s15.justificativa)
        assertTrue(repo.movimentos.isEmpty()) // sugerir não grava

        vm.onAction(ConciliacaoAction.UsarSugestao)
        assertEquals(1, vm.uiState.value.decisoesForm.size)
        vm.onAction(ConciliacaoAction.GerarPrevia)
        assertEquals(331 + 108, vm.uiState.value.previa!!.bancoDepoisMin)

        vm.onAction(ConciliacaoAction.VoltarParaLista)
        vm.onAction(ConciliacaoAction.AbrirDia(d(16)))
        vm.evento("9", credito = "01:30") // oficial 90 x app 100: diferença -10
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        val s16 = vm.uiState.value.sugestaoDecisao!!
        assertEquals(TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA, s16.tipo)
        assertEquals(CategoriaHora.TOLERANCIA, s16.categoria)
        assertEquals("00:10", s16.minutos)
    }

    @Test
    fun `sem diferenca ou sem extrato nao ha sugestao`() = runTest {
        val vm = criar()
        vm.onAction(ConciliacaoAction.AbrirDia(d(15)))
        assertNull(vm.uiState.value.sugestaoDecisao) // sem extrato
        vm.evento("1", credito = "01:48")
        vm.onAction(ConciliacaoAction.RegistrarExtrato)
        assertNull(vm.uiState.value.sugestaoDecisao) // 108 x 108
    }

    @Test
    fun `tocar duas vezes em Usar sugestao nao repete a linha`() = runTest {
        val vm = criar()
        vm.abrirQuinzeComExtrato()

        vm.onAction(ConciliacaoAction.UsarSugestao)
        vm.onAction(ConciliacaoAction.UsarSugestao)

        assertEquals(1, vm.uiState.value.decisoesForm.size)
    }
}
