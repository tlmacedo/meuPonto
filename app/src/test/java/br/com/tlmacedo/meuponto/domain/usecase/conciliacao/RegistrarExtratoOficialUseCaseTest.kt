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
}
