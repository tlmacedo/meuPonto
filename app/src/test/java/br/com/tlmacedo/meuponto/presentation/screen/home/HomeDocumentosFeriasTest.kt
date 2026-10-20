package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class HomeDocumentosFeriasTest {

    private fun ausencia(id: Long, tipo: TipoAusencia) = Ausencia(
        id = id, empregoId = 1, tipo = tipo, dataInicio = LocalDate.of(2026, 10, 19)
    )

    @Test
    fun `idsDasFerias pega so ferias com id valido e sem repeticao`() {
        val lista = listOf(
            ausencia(3, TipoAusencia.Ferias),
            ausencia(1, TipoAusencia.Folga),
            ausencia(3, TipoAusencia.Ferias),
            ausencia(0, TipoAusencia.Ferias),
            ausencia(2, TipoAusencia.Ferias)
        )
        assertThat(idsDasFerias(lista)).containsExactly(2L, 3L).inOrder()
    }

    @Test
    fun `contagem so consulta o repositorio quando ha ferias no dia`() = runTest {
        val obter = mockk<ObterDocumentosFeriasUseCase>()

        val resultado = flowOf(listOf(ausencia(1, TipoAusencia.Folga)))
            .contagemDocumentosFerias(obter)
            .first()

        assertThat(resultado).isEmpty()
        verify(exactly = 0) { obter.observarContagem(any()) }
    }

    @Test
    fun `contagem acompanha os ids das ferias do dia`() = runTest {
        val obter = mockk<ObterDocumentosFeriasUseCase>()
        every { obter.observarContagem(listOf(5L)) } returns flowOf(mapOf(5L to 2))

        val resultado = flowOf(listOf(ausencia(5, TipoAusencia.Ferias), ausencia(6, TipoAusencia.Folga)))
            .contagemDocumentosFerias(obter)
            .toList()

        assertThat(resultado).containsExactly(mapOf(5L to 2))
    }

    @Test
    fun `mesma lista de ferias nao reinicia a observacao`() = runTest {
        val obter = mockk<ObterDocumentosFeriasUseCase>()
        every { obter.observarContagem(listOf(5L)) } returns MutableStateFlow(mapOf(5L to 1))
        val ferias = ausencia(5, TipoAusencia.Ferias)

        flowOf(listOf(ferias), listOf(ferias, ausencia(6, TipoAusencia.Folga)))
            .contagemDocumentosFerias(obter)
            .first()

        verify(exactly = 1) { obter.observarContagem(listOf(5L)) }
    }
}
