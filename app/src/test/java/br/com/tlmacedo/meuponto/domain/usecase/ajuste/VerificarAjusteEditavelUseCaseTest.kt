package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ConciliarExcedenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DecisaoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.FakeContextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ReverterConciliacaoUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VerificarAjusteEditavelUseCaseTest {
    private val dia = LocalDate.of(2026, 10, 15)
    private val repo = FakeConciliacaoRepository()
    private val ctx = FakeContextoConciliacao()
    private val conciliar = ConciliarExcedenteUseCase(repo, ctx)
    private val verificar = VerificarAjusteEditavelUseCase(repo)
    private val excluir = ExcluirAjusteUseCase(repo.ajustes, verificar)

    private suspend fun restituir(min: Int): AjusteSaldo {
        ctx.dia(dia, 0, 200)
        val decisao = DecisaoConciliacao(CategoriaHora.DIURNA, TipoMovimentoConciliacao.RESTITUIDO, min, "j")
        conciliar.aplicar(conciliar.previa(1L, dia, listOf(decisao)).getOrThrow()).getOrThrow()
        return repo.ajustes.ajustes.first { it.tipo == TipoAjusteSaldo.CONCILIACAO_EXCEDENTE }
    }

    @Test fun ajuste_manual_e_sempre_editavel() = runTest {
        val manual = AjusteSaldo(id = 7, empregoId = 1, data = dia, minutos = 10, justificativa = "x")
        assertTrue(verificar(manual).isSuccess)
    }

    @Test fun ajuste_de_conciliacao_com_movimento_ativo_e_bloqueado() = runTest {
        val ajuste = restituir(50)
        val r = verificar(ajuste)
        assertTrue(r.isFailure)
        assertEquals(
            TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto(),
            (r.exceptionOrNull() as FalhaDominio).texto
        )
    }

    @Test fun excluir_ajuste_de_conciliacao_ativo_e_recusado_e_nada_e_apagado() = runTest {
        val ajuste = restituir(50)
        val r = excluir(ajuste.id)
        assertTrue(r is ExcluirAjusteUseCase.Resultado.Erro)
        assertEquals(TextoAjuste.BLOQUEADO_POR_CONCILIACAO, (r as ExcluirAjusteUseCase.Resultado.Erro).texto.chave)
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun ajuste_de_conciliacao_com_movimento_ja_revertido_pode_ser_alterado() = runTest {
        val ajuste = restituir(50)
        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "erro").getOrThrow()
        assertTrue(verificar(ajuste).isSuccess)
        assertTrue(excluir(ajuste.id) is ExcluirAjusteUseCase.Resultado.Sucesso)
    }

    @Test fun ajuste_inverso_da_reversao_nao_tem_movimento_e_pode_ser_excluido() = runTest {
        restituir(50)
        ReverterConciliacaoUseCase(repo)(repo.movimentos.single().id, "erro").getOrThrow()
        val inverso = repo.ajustes.ajustes.last()
        assertTrue(verificar(inverso).isSuccess)
    }

    @Test fun falha_ao_consultar_o_repositorio_bloqueia_com_mensagem_e_nao_libera() = runTest {
        val repoQuebrado = io.mockk.mockk<br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository>()
        io.mockk.coEvery { repoQuebrado.existeMovimentoAtivoDoAjuste(any()) } throws IllegalStateException("SQL interno")
        val guarda = VerificarAjusteEditavelUseCase(repoQuebrado)
        val ajuste = AjusteSaldo(
            id = 3, empregoId = 1, data = dia, minutos = 10, tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE, justificativa = "x"
        )

        val r = guarda(ajuste)

        assertTrue(r.isFailure)
        assertEquals(TextoAjuste.VERIFICACAO_INDISPONIVEL.texto(), (r.exceptionOrNull() as FalhaDominio).texto)
        assertEquals(TextoAjuste.VERIFICACAO_INDISPONIVEL.texto(), guarda.motivoDoBloqueio(ajuste))
        // Excluir também recusa, sem apagar nada.
        val excluirComGuarda = ExcluirAjusteUseCase(repo.ajustes.also { it.ajustes += ajuste }, guarda)
        assertEquals(
            ExcluirAjusteUseCase.Resultado.Erro(TextoAjuste.VERIFICACAO_INDISPONIVEL.texto()),
            excluirComGuarda(ajuste.id)
        )
        assertEquals(1, repo.ajustes.ajustes.size)
    }

    @Test fun motivoDoBloqueio_devolve_nulo_para_editavel_e_a_mensagem_para_bloqueado() = runTest {
        assertEquals(null, verificar.motivoDoBloqueio(AjusteSaldo(id = 7, empregoId = 1, data = dia, minutos = 10, justificativa = "x")))
        assertEquals(TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto(), verificar.motivoDoBloqueio(restituir(50)))
    }
}
