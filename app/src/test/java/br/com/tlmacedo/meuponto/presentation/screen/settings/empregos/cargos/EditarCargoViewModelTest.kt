package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
@OptIn(ExperimentalCoroutinesApi::class)
class EditarCargoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val empregoRepository = mockk<EmpregoRepository>()
    private val historicoRepository = mockk<HistoricoCargoRepository>(relaxed = true)
    private lateinit var viewModel: EditarCargoViewModel

    private val hoje = LocalDate.now()

    @Before
    fun setUp() {
        coEvery { empregoRepository.buscarPorId(1L) } returns null
        coEvery { historicoRepository.salvar(any()) } returns 10L
        viewModel = EditarCargoViewModel(
            context = RuntimeEnvironment.getApplication(),
            textos = resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            savedStateHandle = SavedStateHandle(
                mapOf(
                    MeuPontoDestinations.ARG_EMPREGO_ID to 1L,
                    MeuPontoDestinations.ARG_CARGO_ID to -1L
                )
            ),
            empregoRepository = empregoRepository,
            historicoCargoRepository = historicoRepository
        )
        // Salário inicial R$ 5.000,00 em todos os testes
        viewModel.onAction(EditarCargoAction.AlterarSalarioInicial(500000L))
    }

    private val estado get() = viewModel.uiState.value

    private fun adicionar(tipo: TipoAjusteSalarial = TipoAjusteSalarial.AUMENTO) =
        viewModel.onAction(EditarCargoAction.AdicionarAjuste(tipo))

    @Test
    fun `percentual calcula o valor e valor calcula o percentual`() {
        adicionar()

        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 10.0))
        assertEquals(550000L, estado.ajustes[0].valorCentavos)
        assertEquals(5000.0, estado.ajustes[0].baseVigente, 0.0)

        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(0, 577500L))
        assertEquals(15.5, estado.ajustes[0].percentual!!, 1e-6)
        assertNull(estado.ajustes[0].divergencia)
    }

    @Test
    fun `editar o primeiro ajuste faz o seguinte divergir sem erro`() {
        adicionar()
        adicionar()
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 5.0))      // 5.250,00
        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(1, 577500L))       // 10% sobre 5.250
        assertEquals(0, estado.totalDivergencias)

        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 8.0))      // 5.400,00

        assertEquals(540000L, estado.ajustes[0].valorCentavos)
        assertEquals(577500L, estado.ajustes[1].valorCentavos) // valor do seguinte intacto
        assertNull(estado.ajustes[0].divergencia)
        val divergencia = estado.ajustes[1].divergencia
        assertNotNull(divergencia)
        assertEquals(5940.0, divergencia!!.esperado, 0.0)
        assertEquals(5775.0, divergencia.gravado, 0.0)
        assertEquals(1, estado.totalDivergencias)
    }

    @Test
    fun `apagar ajuste intermediario gera alerta nos seguintes`() {
        adicionar()
        adicionar()
        adicionar()
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 10.0))     // 5.500
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(1, 10.0))     // 6.050
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(2, 10.0))     // 6.655
        assertEquals(0, estado.totalDivergencias)

        viewModel.onAction(EditarCargoAction.RemoverAjuste(1))

        assertEquals(2, estado.ajustes.size)
        // O antigo terceiro agora parte de 5.500 e esperaria 6.050, mas guarda 6.655
        assertEquals(1, estado.totalDivergencias)
        assertEquals(6050.0, estado.ajustes[1].divergencia!!.esperado, 0.0)
    }

    @Test
    fun `alterar o salario inicial depois mantem valores e recalcula divergencias`() {
        adicionar()
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 10.0))     // 5.500
        assertEquals(0, estado.totalDivergencias)

        viewModel.onAction(EditarCargoAction.AlterarSalarioInicial(600000L))       // 6.000

        assertEquals(550000L, estado.ajustes[0].valorCentavos)
        assertEquals(10.0, estado.ajustes[0].percentual!!, 0.0)
        assertEquals(6000.0, estado.ajustes[0].baseVigente, 0.0)
        assertEquals(1, estado.totalDivergencias)
    }

    @Test
    fun `premiacao nao tem percentual e nao entra na base do ajuste seguinte`() {
        adicionar(TipoAjusteSalarial.PREMIACAO)
        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(0, 100000L))
        assertNull(estado.ajustes[0].percentual)

        adicionar(TipoAjusteSalarial.AUMENTO)
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(1, 10.0))

        assertEquals(5000.0, estado.ajustes[1].baseVigente, 0.0)
        assertEquals(550000L, estado.ajustes[1].valorCentavos)
        assertEquals(0, estado.totalDivergencias)
    }

    @Test
    fun `mudar a data mantem o valor e recalcula o percentual`() {
        adicionar()
        adicionar()
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 5.0))      // 5.250
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(1, 10.0))     // 5.775

        // O segundo passa a ser o primeiro cronologicamente
        viewModel.onAction(EditarCargoAction.AlterarDataAjuste(1, hoje.minusDays(1)))

        assertEquals(577500L, estado.ajustes[1].valorCentavos)
        assertEquals(5000.0, estado.ajustes[1].baseVigente, 0.0)
        assertEquals(15.5, estado.ajustes[1].percentual!!, 1e-6)
        assertNull(estado.ajustes[1].divergencia)
        assertNotNull(estado.ajustes[0].divergencia) // agora parte de 5.775 e guarda 5.250
    }

    @Test
    fun `mudar o tipo para premiacao limpa o percentual`() {
        adicionar()
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 10.0))

        viewModel.onAction(EditarCargoAction.AlterarTipoAjuste(0, TipoAjusteSalarial.PREMIACAO))

        assertEquals(TipoAjusteSalarial.PREMIACAO, estado.ajustes[0].tipo)
        assertNull(estado.ajustes[0].percentual)
        assertEquals(550000L, estado.ajustes[0].valorCentavos)
    }

    @Test
    fun `ajuste com valor vazio ou zero deixa o formulario invalido`() {
        viewModel.onAction(EditarCargoAction.AlterarFuncao("Analista"))
        assertTrue(estado.formularioValido)

        adicionar()
        assertFalse("valor vazio", estado.formularioValido)

        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(0, 0L))
        assertFalse("valor zero", estado.formularioValido)

        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(0, 550000L))
        assertTrue(estado.formularioValido)
    }

    @Test
    fun `salvar grava tipo percentual e valor do ajuste`() {
        viewModel.onAction(EditarCargoAction.AlterarFuncao("Analista"))
        adicionar(TipoAjusteSalarial.DISSIDIO)
        viewModel.onAction(EditarCargoAction.AlterarPercentualAjuste(0, 10.0))

        viewModel.onAction(EditarCargoAction.Salvar)

        coVerify {
            historicoRepository.salvarAjuste(
                match<AjusteSalarial> {
                    it.historicoCargoId == 10L &&
                        it.tipo == TipoAjusteSalarial.DISSIDIO &&
                        it.percentual == 10.0 &&
                        it.novoSalario == 5500.0
                }
            )
        }
    }

    @Test
    fun `salvar com ajuste de valor vazio ou zero nao grava nada`() {
        viewModel.onAction(EditarCargoAction.AlterarFuncao("Analista"))
        adicionar()

        // Valor vazio (null)
        viewModel.onAction(EditarCargoAction.Salvar)
        // Valor zero
        viewModel.onAction(EditarCargoAction.AlterarValorAjuste(0, 0L))
        viewModel.onAction(EditarCargoAction.Salvar)

        coVerify(exactly = 0) { historicoRepository.salvar(any()) }
        coVerify(exactly = 0) { historicoRepository.salvarAjuste(any()) }
    }

    // ── Modo edição ─────────────────────────────────────────────────

    private val ajusteExistente1 = AjusteSalarial(
        id = 1L,
        historicoCargoId = 5L,
        dataAjuste = LocalDate.of(2021, 1, 1),
        novoSalario = 5500.0,
        observacao = "Acordo coletivo",
        tipo = TipoAjusteSalarial.DISSIDIO,
        percentual = 10.0
    )

    private val ajusteExistente2 = AjusteSalarial(
        id = 2L,
        historicoCargoId = 5L,
        dataAjuste = LocalDate.of(2022, 1, 1),
        novoSalario = 6050.0,
        observacao = null,
        tipo = TipoAjusteSalarial.AUMENTO,
        percentual = 10.0
    )

    private fun viewModelEdicao(): EditarCargoViewModel {
        coEvery { historicoRepository.buscarPorId(5L) } returns HistoricoCargo(
            id = 5L,
            empregoId = 1L,
            funcao = "Analista",
            salarioInicial = 5000.0,
            dataInicio = LocalDate.of(2020, 1, 1)
        )
        coEvery { historicoRepository.listarAjustes(5L) } returns
            flowOf(listOf(ajusteExistente1, ajusteExistente2))
        return EditarCargoViewModel(
            context = RuntimeEnvironment.getApplication(),
            textos = resolvedorDeTeste(RuntimeEnvironment.getApplication()),
            savedStateHandle = SavedStateHandle(
                mapOf(
                    MeuPontoDestinations.ARG_EMPREGO_ID to 1L,
                    MeuPontoDestinations.ARG_CARGO_ID to 5L
                )
            ),
            empregoRepository = empregoRepository,
            historicoCargoRepository = historicoRepository
        )
    }

    @Test
    fun `edicao preserva id tipo percentual e observacao ao salvar`() {
        val vm = viewModelEdicao()
        assertEquals(2, vm.uiState.value.ajustes.size)
        assertEquals(0, vm.uiState.value.totalDivergencias)

        // Só o ajuste mexido é regravado (os inalterados não); a mudança de data não pode perder o resto.
        vm.onAction(EditarCargoAction.AlterarDataAjuste(0, LocalDate.of(2021, 2, 1)))
        vm.onAction(EditarCargoAction.Salvar)

        coVerify {
            historicoRepository.salvarAjuste(
                match<AjusteSalarial> {
                    it.id == 1L &&
                        it.historicoCargoId == 5L &&
                        it.tipo == TipoAjusteSalarial.DISSIDIO &&
                        it.percentual == 10.0 &&
                        it.observacao == "Acordo coletivo" &&
                        it.novoSalario == 5500.0
                }
            )
        }
    }

    @Test
    fun `edicao exclui apenas o ajuste removido`() {
        val vm = viewModelEdicao()

        vm.onAction(EditarCargoAction.RemoverAjuste(1)) // remove o id 2
        vm.onAction(EditarCargoAction.Salvar)

        coVerify(exactly = 1) { historicoRepository.excluirAjuste(match<AjusteSalarial> { it.id == 2L }) }
        coVerify(exactly = 0) { historicoRepository.excluirAjuste(match<AjusteSalarial> { it.id == 1L }) }
    }
}
