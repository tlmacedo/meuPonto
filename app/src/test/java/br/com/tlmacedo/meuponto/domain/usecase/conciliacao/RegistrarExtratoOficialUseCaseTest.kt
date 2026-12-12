package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RegistrarExtratoOficialUseCaseTest {
    private val dia = LocalDate.of(2026, 10, 15)
    private val repo = FakeConciliacaoRepository()
    private val useCase = RegistrarExtratoOficialUseCase(repo)

    @Test fun grava_lote_e_devolve_quantidade() = runTest {
        val r = useCase(listOf(extrato(dia, credito = 105, codigo = "A"), extrato(dia, credito = 111, codigo = "B")))
        assertEquals(2, r.getOrThrow())
        assertEquals(2, repo.extrato.size)
    }

    @Test fun extrato_vazio_devolve_zero_sem_gravar() = runTest {
        assertEquals(0, useCase(emptyList()).getOrThrow())
        assertTrue(repo.extrato.isEmpty())
    }

    @Test fun minutos_negativos_falham_e_nao_gravam_nada() = runTest {
        val r = useCase(listOf(extrato(dia, credito = 10), extrato(dia, credito = -1, codigo = "B")))
        assertTrue(r.isFailure)
        assertTrue(repo.extrato.isEmpty())
    }

    @Test fun codigo_ou_descricao_vazios_falham() = runTest {
        assertTrue(useCase(listOf(extrato(dia, credito = 1, codigo = " "))).isFailure)
        assertTrue(useCase(listOf(extrato(dia, credito = 1).copy(descricao = ""))).isFailure)
    }

    @Test fun reimportar_o_mesmo_extrato_nao_duplica_e_devolve_zero() = runTest {
        val lote = listOf(extrato(dia, credito = 105, codigo = "A"), extrato(dia, credito = 111, codigo = "B"))
        assertEquals(2, useCase(lote).getOrThrow())
        assertEquals(0, useCase(lote).getOrThrow())
        assertEquals(2, repo.extrato.size)
        assertEquals(216, repo.extrato.sumOf { it.minutosCredito - it.minutosDebito })
    }

    @Test fun reimportacao_parcial_grava_so_o_evento_novo() = runTest {
        useCase(listOf(extrato(dia, credito = 105, codigo = "A"))).getOrThrow()
        val r = useCase(listOf(extrato(dia, credito = 105, codigo = "A"), extrato(dia, credito = 111, codigo = "B")))
        assertEquals(1, r.getOrThrow())
        assertEquals(2, repo.extrato.size)
    }

    @Test fun evento_com_minutos_diferentes_nao_e_duplicata() = runTest {
        useCase(listOf(extrato(dia, credito = 105, codigo = "A"))).getOrThrow()
        assertEquals(1, useCase(listOf(extrato(dia, credito = 106, codigo = "A"))).getOrThrow())
    }

    @Test fun duas_linhas_identicas_legitimas_no_mesmo_lote_sao_mantidas() = runTest {
        val r = useCase(listOf(extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 30, codigo = "A")))
        assertEquals(2, r.getOrThrow())
        assertEquals(60, repo.extrato.sumOf { it.minutosCredito })
    }

    @Test fun reimportar_lote_com_linhas_identicas_nao_duplica() = runTest {
        val lote = listOf(extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 30, codigo = "A"))
        useCase(lote).getOrThrow()
        assertEquals(0, useCase(lote).getOrThrow())
        assertEquals(2, repo.extrato.size)
    }

    @Test fun arquivo_parcial_importado_depois_do_total_nao_duplica() = runTest {
        useCase(listOf(extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 5, codigo = "B"))).getOrThrow()
        assertEquals(0, useCase(listOf(extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 5, codigo = "B"))).getOrThrow())
        assertEquals(3, repo.extrato.size)
    }

    @Test fun lote_com_mais_ocorrencias_que_o_gravado_insere_so_a_diferenca() = runTest {
        useCase(listOf(extrato(dia, credito = 30, codigo = "A"))).getOrThrow()
        val r = useCase(listOf(extrato(dia, credito = 30, codigo = "A"), extrato(dia, credito = 30, codigo = "A")))
        assertEquals(1, r.getOrThrow())
        assertEquals(2, repo.extrato.size)
    }
}
