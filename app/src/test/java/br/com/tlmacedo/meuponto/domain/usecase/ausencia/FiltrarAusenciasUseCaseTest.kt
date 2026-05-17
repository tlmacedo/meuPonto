package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.FiltrarAusenciasUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class FiltrarAusenciasUseCaseTest {

    private lateinit var useCase: FiltrarAusenciasUseCase

    private val ausencias = listOf(
        criarAusencia(1, TipoAusencia.Ferias, 2024, 1, 10, 2024, 1, 20),
        criarAusencia(2, TipoAusencia.Atestado, 2024, 3, 5, 2024, 3, 7),
        criarAusencia(3, TipoAusencia.Ferias, 2023, 11, 1, 2023, 11, 15),
        criarAusencia(4, TipoAusencia.DayOff, 2024, 6, 20, 2024, 6, 20),
        criarAusencia(5, TipoAusencia.Falta.Justificada, 2023, 8, 10, 2023, 8, 10)
    )

    @Before
    fun setup() {
        useCase = FiltrarAusenciasUseCase()
    }

    @Test
    fun `deve retornar todas ausencias quando filtros estiverem vazios`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = emptySet(),
            anoSelecionado = null
        )

        assertEquals(5, resultado.size)
    }

    @Test
    fun `deve filtrar por tipo`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = setOf(TipoAusencia.Ferias),
            anoSelecionado = null
        )

        assertEquals(2, resultado.size)
        assertTrue(resultado.all { it.tipo == TipoAusencia.Ferias })
    }

    @Test
    fun `deve filtrar por multiplos tipos`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = setOf(TipoAusencia.Ferias, TipoAusencia.Atestado),
            anoSelecionado = null
        )

        assertEquals(3, resultado.size)
        assertTrue(resultado.all { it.tipo == TipoAusencia.Ferias || it.tipo == TipoAusencia.Atestado })
    }

    @Test
    fun `deve filtrar por ano`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = emptySet(),
            anoSelecionado = 2024
        )

        assertEquals(3, resultado.size)
        assertTrue(resultado.all { it.dataInicio.year == 2024 || it.dataFim.year == 2024 })
    }

    @Test
    fun `deve filtrar por tipo e ano combinados`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = setOf(TipoAusencia.Ferias),
            anoSelecionado = 2024
        )

        assertEquals(1, resultado.size)
        assertEquals(1L, resultado.first().id)
    }

    @Test
    fun `deve retornar lista vazia quando nao houver correspondencia`() {
        val resultado = useCase(
            ausencias = ausencias,
            tiposSelecionados = setOf(TipoAusencia.Folga),
            anoSelecionado = 2022
        )

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `deve incluir ausencia que comeca em um ano e termina em outro`() {
        val ausenciaMultiAno = criarAusencia(10, TipoAusencia.Ferias, 2023, 12, 20, 2024, 1, 5)
        val lista = listOf(ausenciaMultiAno)

        val por2023 = useCase(lista, emptySet(), 2023)
        val por2024 = useCase(lista, emptySet(), 2024)

        assertEquals(1, por2023.size)
        assertEquals(1, por2024.size)
    }

    @Test
    fun `deve retornar lista vazia quando lista de entrada for vazia`() {
        val resultado = useCase(
            ausencias = emptyList(),
            tiposSelecionados = emptySet(),
            anoSelecionado = null
        )

        assertTrue(resultado.isEmpty())
    }

    private fun criarAusencia(
        id: Long,
        tipo: TipoAusencia,
        anoInicio: Int,
        mesInicio: Int,
        diaInicio: Int,
        anoFim: Int,
        mesFim: Int,
        diaFim: Int
    ) = Ausencia(
        id = id,
        empregoId = 1L,
        tipo = tipo,
        dataInicio = LocalDate.of(anoInicio, mesInicio, diaInicio),
        dataFim = LocalDate.of(anoFim, mesFim, diaFim)
    )
}
