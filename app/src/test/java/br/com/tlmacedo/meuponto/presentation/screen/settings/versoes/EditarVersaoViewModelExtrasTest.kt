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
        horaNoturna: Int = 3150
    ) = VersaoJornada(
        id = id,
        empregoId = 1L,
        dataInicio = LocalDate.of(2026, 1, 1),
        modoLimiteExcedente = modo,
        noturnoInicioMin = inicio,
        noturnoFimMin = fim,
        horaNoturnaSegundos = horaNoturna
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
    fun `horaNoturna invalida bloqueia salvar`() {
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
            assertFalse("caso $indice não deveria permitir salvar", s.podeSalvar)
            assertTrue(
                "caso $indice deveria ter mensagem de erro",
                s.erroNoturnoInicio != null || s.erroNoturnoFim != null || s.erroHoraNoturna != null
            )

            vm.onAction(EditarVersaoAction.SalvarExtras)
            vm.onAction(EditarVersaoAction.Salvar)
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
}
