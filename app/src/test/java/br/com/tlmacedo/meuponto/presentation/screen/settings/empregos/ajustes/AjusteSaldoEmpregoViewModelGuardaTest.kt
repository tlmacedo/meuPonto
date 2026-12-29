package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import androidx.lifecycle.SavedStateHandle
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosAjuste
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ExcluirAjusteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.VerificarAjusteEditavelUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** A guarda de ajuste de conciliação que lança exceção vira bloqueio (nunca liberação nem crash). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class AjusteSaldoEmpregoViewModelGuardaTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val ajusteSaldoRepository = mockk<br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository>(relaxed = true)
    private val conciliacao = mockk<ConciliacaoRepository>()
    private val guarda = VerificarAjusteEditavelUseCase(conciliacao)

    // Sem o argumento de emprego o ViewModel não observa nada (empregoId = -1) e o teste fica isolado.
    private val viewModel = AjusteSaldoEmpregoViewModel(
        context = RuntimeEnvironment.getApplication(),
        textos = ResolvedorTextos(RuntimeEnvironment.getApplication(), setOf(TabelaTextosAjuste)),
        savedStateHandle = SavedStateHandle(),
        empregoRepository = mockk(relaxed = true),
        listarAjustesUseCase = mockk(relaxed = true),
        registrarAjusteUseCase = mockk(relaxed = true),
        excluirAjusteUseCase = ExcluirAjusteUseCase(ajusteSaldoRepository, guarda),
        verificarAjusteEditavel = guarda,
        ajusteSaldoRepository = ajusteSaldoRepository,
    )

    private val ajuste = AjusteSaldo(
        id = 9, empregoId = 1, data = LocalDate.of(2026, 10, 15), minutos = 30,
        tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE, justificativa = "Conciliação"
    )

    @Test
    fun salvar_edicao_com_guarda_que_lanca_mostra_mensagem_e_nao_grava() {
        coEvery { conciliacao.existeMovimentoAtivoDoAjuste(any()) } throws IllegalStateException("SQL interno")

        viewModel.onAction(AjusteSaldoEmpregoAction.EditarAjuste(ajuste))
        viewModel.onAction(AjusteSaldoEmpregoAction.SalvarAjuste)

        assertEquals(
            "Não foi possível verificar se este ajuste pode ser alterado. Tente novamente.",
            viewModel.uiState.value.formErro
        )
        coVerify(exactly = 0) { ajusteSaldoRepository.atualizar(any()) }
    }

    @Test
    fun salvar_edicao_de_ajuste_com_movimento_ativo_mostra_a_mensagem_de_bloqueio() {
        coEvery { conciliacao.existeMovimentoAtivoDoAjuste(9) } returns true

        viewModel.onAction(AjusteSaldoEmpregoAction.EditarAjuste(ajuste))
        viewModel.onAction(AjusteSaldoEmpregoAction.SalvarAjuste)

        assertEquals(
            "Este ajuste vem de uma conciliação de excedente. Reverta a conciliação para desfazê-lo.",
            viewModel.uiState.value.formErro
        )
        coVerify(exactly = 0) { ajusteSaldoRepository.atualizar(any()) }
    }
}
