package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.DefinirSaldoInicialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.AtualizarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.CriarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.VersaoJornadaUseCases
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Testes dos campos de horas extras e noturno na edição de versão (CHM-20261130-3F748AF8).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditarVersaoViewModelExtrasTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val versaoRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val horarioRepository = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    private val useCases = mockk<VersaoJornadaUseCases>(relaxed = true)
    private val ajusteRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    private val definirSaldoInicial = mockk<DefinirSaldoInicialUseCase>(relaxed = true)
    private val gerenciarCiclo = mockk<GerenciarCicloBancoHorasUseCase>(relaxed = true)
    private val recalcularTolerancias = mockk<RecalcularToleranciasPontosUseCase>(relaxed = true)

    private fun versao(
        id: Long = 7L,
        modo: ModoLimiteExcedente = ModoLimiteExcedente.GLOBAL,
        inicio: Int = 1320,
        fim: Int = 300,
        horaNoturna: Int = 3150,
        divisor: Int = 200,
        adicionalHe: Int = 50,
        adicionalNoturno: Int = 20
    ) = VersaoJornada(
        id = id,
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        modoLimiteExcedente = modo,
        noturnoInicioMin = inicio,
        noturnoFimMin = fim,
        horaNoturnaSegundos = horaNoturna,
        divisorHoraMensal = divisor,
        adicionalHoraExtraPercentual = adicionalHe,
        adicionalNoturnoPercentual = adicionalNoturno
    )

    private fun criarViewModel(versaoId: Long): EditarVersaoViewModel = EditarVersaoViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(
                MeuPontoDestinations.ARG_EMPREGO_ID to 1L,
                MeuPontoDestinations.ARG_VERSAO_ID to versaoId
            )
        ),
        empregoRepository = empregoRepository,
        versaoJornadaRepository = versaoRepository,
        horarioDiaSemanaRepository = horarioRepository,
        versaoJornadaUseCases = useCases,
        ajusteSaldoRepository = ajusteRepository,
        definirSaldoInicialUseCase = definirSaldoInicial,
        gerenciarCicloBancoHorasUseCase = gerenciarCiclo,
        recalcularToleranciasPontosUseCase = recalcularTolerancias
    )

    private fun viewModelDeVersaoExistente(base: VersaoJornada = versao()): EditarVersaoViewModel {
        coEvery { versaoRepository.buscarPorId(base.id) } returns base
        coEvery { useCases.atualizar(any()) } returns Result.success(base)
        return criarViewModel(base.id)
    }

    @Test
    fun `valores padrao sao GLOBAL 22h 05h 52min30s`() {
        val vm = viewModelDeVersaoExistente()
        val s = vm.uiState.value

        assertEquals(ModoLimiteExcedente.GLOBAL, s.modoLimiteExcedente)
        assertEquals("22:00", formatarHorarioDoDia(s.noturnoInicioMin))
        assertEquals("05:00", formatarHorarioDoDia(s.noturnoFimMin))
        assertEquals("52 min 30 s", formatarDuracaoHoraNoturna(s.horaNoturnaSegundos))
        assertFalse(s.temMudancasExtras)
        assertTrue(s.extrasValidos)
    }

    @Test
    fun `alterarModoLimite atualiza estado e salva`() {
        val vm = viewModelDeVersaoExistente()
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(versao())

        vm.onAction(EditarVersaoAction.AlterarModoLimiteExcedente(ModoLimiteExcedente.POR_CATEGORIA))
        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, vm.uiState.value.modoLimiteExcedente)
        assertTrue(vm.uiState.value.temMudancasExtras)

        vm.onAction(EditarVersaoAction.SalvarExtras)

        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, capturado.captured.modoLimiteExcedente)
    }

    @Test
    fun `horaNoturna invalida bloqueia salvar da secao`() {
        val casos = listOf<(EditarVersaoViewModel) -> Unit>(
            // início igual ao fim
            { it.onAction(EditarVersaoAction.AlterarNoturnoInicio(300)) },
            // duração zero
            { it.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(0)) },
            // duração negativa
            { it.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(-5)) },
            // duração acima de 60 min
            { it.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(3601)) },
            // início fora do intervalo
            { it.onAction(EditarVersaoAction.AlterarNoturnoInicio(1440)) },
            // fim fora do intervalo
            { it.onAction(EditarVersaoAction.AlterarNoturnoFim(-1)) }
        )
        casos.forEachIndexed { indice, alterar ->
            val vm = viewModelDeVersaoExistente()
            alterar(vm)

            val s = vm.uiState.value
            assertFalse("caso $indice deveria ser inválido", s.extrasValidos)
            assertTrue(
                "caso $indice deveria ter mensagem de erro",
                s.erroNoturnoInicio != null || s.erroNoturnoFim != null || s.erroHoraNoturna != null
            )

            // a validação bloqueia só a ação da própria seção
            vm.onAction(EditarVersaoAction.SalvarExtras)
        }
        coVerify(exactly = 0) { useCases.atualizar(any()) }
        coVerify(exactly = 0) { useCases.criar(any()) }
    }

    @Test
    fun `fim igual ao inicio mostra erro no campo fim e duracao limite 1 a 3600 e valida`() {
        val vm = viewModelDeVersaoExistente()
        vm.onAction(EditarVersaoAction.AlterarNoturnoInicio(300))
        assertNull(vm.uiState.value.erroNoturnoInicio)
        assertNotNull(vm.uiState.value.erroNoturnoFim)

        vm.onAction(EditarVersaoAction.AlterarNoturnoInicio(1320))
        vm.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(1))
        assertTrue(vm.uiState.value.extrasValidos)
        vm.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(3600))
        assertTrue(vm.uiState.value.extrasValidos)
    }

    @Test
    fun `criar nova versao carrega campos da versao base`() {
        val base = versao(
            modo = ModoLimiteExcedente.POR_CATEGORIA,
            inicio = 1260,
            fim = 360,
            horaNoturna = 3600
        )
        coEvery { versaoRepository.buscarVigente(1L) } returns base
        coEvery { useCases.criar(any()) } returns Result.success(base)
        val capturado = slot<CriarVersaoJornadaUseCase.Params>()
        coEvery { useCases.criar(capture(capturado)) } returns Result.success(base)

        val vm = criarViewModel(versaoId = -1L)
        val s = vm.uiState.value
        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, s.modoLimiteExcedente)
        assertEquals(1260, s.noturnoInicioMin)

        vm.onAction(EditarVersaoAction.Salvar)

        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, capturado.captured.modoLimiteExcedente)
        assertEquals(1260, capturado.captured.noturnoInicioMin)
        assertEquals(360, capturado.captured.noturnoFimMin)
        assertEquals(3600, capturado.captured.horaNoturnaSegundos)
    }

    @Test
    fun `editar versao existente preserva campos nao alterados`() {
        val base = versao(
            modo = ModoLimiteExcedente.POR_CATEGORIA,
            inicio = 1260,
            fim = 360,
            horaNoturna = 3600
        )
        val vm = viewModelDeVersaoExistente(base)
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(base)

        // altera só o fim; as demais ficam como carregadas
        vm.onAction(EditarVersaoAction.AlterarNoturnoFim(400))
        vm.onAction(EditarVersaoAction.SalvarExtras)

        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, capturado.captured.modoLimiteExcedente)
        assertEquals(1260, capturado.captured.noturnoInicioMin)
        assertEquals(400, capturado.captured.noturnoFimMin)
        assertEquals(3600, capturado.captured.horaNoturnaSegundos)
    }

    @Test
    fun `salvar outra secao nao altera os campos extras (nulos mantem o valor persistido)`() {
        val base = versao(modo = ModoLimiteExcedente.POR_CATEGORIA)
        val vm = viewModelDeVersaoExistente(base)
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(base)

        vm.onAction(EditarVersaoAction.AlterarModoLimiteExcedente(ModoLimiteExcedente.GLOBAL))
        vm.onAction(EditarVersaoAction.SalvarValidacao)

        assertNull(capturado.captured.modoLimiteExcedente)
    }

    @Test
    fun `podeSalvar nao depende de extras invalidos`() {
        val vm = viewModelDeVersaoExistente()
        vm.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(0))

        assertFalse(vm.uiState.value.extrasValidos)
        assertTrue(vm.uiState.value.podeSalvar)
    }

    @Test
    fun `salvar global com extras invalidos preserva valores armazenados`() {
        val base = versao(modo = ModoLimiteExcedente.POR_CATEGORIA)
        val vm = viewModelDeVersaoExistente(base)
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(base)

        vm.onAction(EditarVersaoAction.AlterarNoturnoInicio(300)) // igual ao fim: inválido
        vm.onAction(EditarVersaoAction.Salvar)

        assertNull(capturado.captured.modoLimiteExcedente)
        assertNull(capturado.captured.noturnoInicioMin)
        assertNull(capturado.captured.noturnoFimMin)
        assertNull(capturado.captured.horaNoturnaSegundos)
    }

    @Test
    fun `criar com extras invalidos usa valores da base`() {
        val base = versao(modo = ModoLimiteExcedente.POR_CATEGORIA, inicio = 1260, fim = 360, horaNoturna = 3600)
        coEvery { versaoRepository.buscarVigente(1L) } returns base
        val capturado = slot<CriarVersaoJornadaUseCase.Params>()
        coEvery { useCases.criar(capture(capturado)) } returns Result.success(base)

        val vm = criarViewModel(versaoId = -1L)
        vm.onAction(EditarVersaoAction.AlterarHoraNoturnaSegundos(0))
        vm.onAction(EditarVersaoAction.Salvar)

        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, capturado.captured.modoLimiteExcedente)
        assertEquals(1260, capturado.captured.noturnoInicioMin)
        assertEquals(360, capturado.captured.noturnoFimMin)
        assertEquals(3600, capturado.captured.horaNoturnaSegundos)
    }

    @Test
    fun `base lancando excecao ainda carrega saldo inicial e mantem padroes`() {
        coEvery { versaoRepository.buscarVigente(1L) } throws RuntimeException("falha")
        val vm = criarViewModel(versaoId = -1L)

        assertEquals(ModoLimiteExcedente.GLOBAL, vm.uiState.value.modoLimiteExcedente)
        assertEquals(1320, vm.uiState.value.noturnoInicioMin)
        io.mockk.coVerify { ajusteRepository.buscarPorEmprego(1L) }
    }

    @Test
    fun `sem versao vigente usa a de inicio mais recente`() {
        val antiga = versao(id = 1L, modo = ModoLimiteExcedente.GLOBAL, inicio = 1000)
            .copy(dataInicio = LocalDate.of(2025, 1, 1))
        val recente = versao(id = 2L, modo = ModoLimiteExcedente.POR_CATEGORIA, inicio = 1260)
            .copy(dataInicio = LocalDate.of(2026, 1, 1))
        coEvery { versaoRepository.buscarVigente(1L) } returns null
        coEvery { versaoRepository.buscarPorEmprego(1L) } returns listOf(antiga, recente)

        val vm = criarViewModel(versaoId = -1L)

        assertEquals(ModoLimiteExcedente.POR_CATEGORIA, vm.uiState.value.modoLimiteExcedente)
        assertEquals(1260, vm.uiState.value.noturnoInicioMin)
    }

    @Test
    fun `nova versao sem nenhuma base mantem padroes`() {
        coEvery { versaoRepository.buscarVigente(1L) } returns null
        coEvery { versaoRepository.buscarPorEmprego(1L) } returns emptyList()

        val vm = criarViewModel(versaoId = -1L)
        val s = vm.uiState.value

        assertEquals(ModoLimiteExcedente.GLOBAL, s.modoLimiteExcedente)
        assertEquals(1320, s.noturnoInicioMin)
        assertEquals(300, s.noturnoFimMin)
        assertEquals(3150, s.horaNoturnaSegundos)
    }

    @Test
    fun `divisor e adicionais tem padrao 200 50 e 20 e validos`() {
        val s = viewModelDeVersaoExistente().uiState.value

        assertEquals(200, s.divisorHoraMensal)
        assertEquals(50, s.adicionalHoraExtraPercentual)
        assertEquals(20, s.adicionalNoturnoPercentual)
        assertFalse(s.temMudancasExtras)
        assertTrue(s.extrasValidos)
    }

    @Test
    fun `divisor e adicionais invalidos bloqueiam so a secao`() {
        val casos = listOf<EditarVersaoAction>(
            EditarVersaoAction.AlterarDivisorHoraMensal(""),
            EditarVersaoAction.AlterarDivisorHoraMensal("0"),
            EditarVersaoAction.AlterarDivisorHoraMensal("401"),
            EditarVersaoAction.AlterarAdicionalHoraExtra(""),
            EditarVersaoAction.AlterarAdicionalHoraExtra("301"),
            EditarVersaoAction.AlterarAdicionalNoturno(""),
            EditarVersaoAction.AlterarAdicionalNoturno("301")
        )
        casos.forEachIndexed { indice, acao ->
            val vm = viewModelDeVersaoExistente()
            vm.onAction(acao)
            val s = vm.uiState.value
            assertFalse("caso $indice deveria ser inválido", s.extrasValidos)
            assertTrue(
                "caso $indice deveria ter erro",
                s.erroDivisorHoraMensal != null || s.erroAdicionalHoraExtra != null || s.erroAdicionalNoturno != null
            )
            assertTrue(s.podeSalvar)
            vm.onAction(EditarVersaoAction.SalvarExtras)
        }
        coVerify(exactly = 0) { useCases.atualizar(any()) }
    }

    @Test
    fun `limites do divisor 1 a 400 e adicionais 0 a 300 sao validos e texto nao numerico e filtrado`() {
        val vm = viewModelDeVersaoExistente()
        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("1"))
        vm.onAction(EditarVersaoAction.AlterarAdicionalHoraExtra("0"))
        vm.onAction(EditarVersaoAction.AlterarAdicionalNoturno("300"))
        assertTrue(vm.uiState.value.extrasValidos)
        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("4a0-0"))
        assertEquals(400, vm.uiState.value.divisorHoraMensal)
        assertTrue(vm.uiState.value.extrasValidos)
    }

    @Test
    fun `salvar extras envia divisor e adicionais alterados`() {
        val vm = viewModelDeVersaoExistente()
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(versao())

        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("220"))
        vm.onAction(EditarVersaoAction.AlterarAdicionalHoraExtra("60"))
        vm.onAction(EditarVersaoAction.AlterarAdicionalNoturno("25"))
        assertTrue(vm.uiState.value.temMudancasExtras)
        vm.onAction(EditarVersaoAction.SalvarExtras)

        assertEquals(220, capturado.captured.divisorHoraMensal)
        assertEquals(60, capturado.captured.adicionalHoraExtraPercentual)
        assertEquals(25, capturado.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `salvar outra secao ou global com divisor invalido envia nulo e preserva armazenado`() {
        val base = versao(divisor = 180)
        val vm = viewModelDeVersaoExistente(base)
        val capturado = slot<AtualizarVersaoJornadaUseCase.Params>()
        coEvery { useCases.atualizar(capture(capturado)) } returns Result.success(base)

        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("0"))
        vm.onAction(EditarVersaoAction.Salvar)

        assertNull(capturado.captured.divisorHoraMensal)
        assertNull(capturado.captured.adicionalHoraExtraPercentual)
        assertNull(capturado.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `nova versao herda divisor e adicionais da base e cria com eles`() {
        val base = versao(divisor = 180, adicionalHe = 100, adicionalNoturno = 30)
        coEvery { versaoRepository.buscarVigente(1L) } returns base
        val capturado = slot<CriarVersaoJornadaUseCase.Params>()
        coEvery { useCases.criar(capture(capturado)) } returns Result.success(base)

        val vm = criarViewModel(versaoId = -1L)
        assertEquals(180, vm.uiState.value.divisorHoraMensal)
        vm.onAction(EditarVersaoAction.Salvar)

        assertEquals(180, capturado.captured.divisorHoraMensal)
        assertEquals(100, capturado.captured.adicionalHoraExtraPercentual)
        assertEquals(30, capturado.captured.adicionalNoturnoPercentual)
    }

    @Test
    fun `criar com divisor invalido usa os valores da base`() {
        val base = versao(divisor = 180, adicionalHe = 100, adicionalNoturno = 30)
        coEvery { versaoRepository.buscarVigente(1L) } returns base
        val capturado = slot<CriarVersaoJornadaUseCase.Params>()
        coEvery { useCases.criar(capture(capturado)) } returns Result.success(base)

        val vm = criarViewModel(versaoId = -1L)
        vm.onAction(EditarVersaoAction.AlterarDivisorHoraMensal("999"))
        vm.onAction(EditarVersaoAction.Salvar)

        assertEquals(180, capturado.captured.divisorHoraMensal)
        assertEquals(100, capturado.captured.adicionalHoraExtraPercentual)
        assertEquals(30, capturado.captured.adicionalNoturnoPercentual)
    }
}
