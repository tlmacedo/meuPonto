package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SugerirJustificativaUseCaseTest {

    private val useCase = SugerirJustificativaUseCase()

    @Test
    fun `deve sempre incluir SUGESTAO_OUTRO como ultima sugestao`() {
        val sugestoes = useCase(listOf(Inconsistencia.SALDO_NEGATIVO))
        assertEquals(SugerirJustificativaUseCase.SUGESTAO_OUTRO, sugestoes.last())
    }

    @Test
    fun `deve retornar sugestao padrao quando lista e vazia`() {
        val sugestoes = useCase(emptyList())
        assertTrue(sugestoes.size >= 2)
        assertEquals(SugerirJustificativaUseCase.SUGESTAO_OUTRO, sugestoes.last())
    }

    @Test
    fun `deve retornar sugestoes para ENTRADA_SEM_SAIDA_PASSADO`() {
        val sugestoes = useCase(listOf(Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO))
        assertTrue(sugestoes.any { it.contains("Esquecimento") || it.contains("emergência") || it.contains("Falha") })
        assertTrue(sugestoes.contains(SugerirJustificativaUseCase.SUGESTAO_OUTRO))
    }

    @Test
    fun `deve retornar sugestoes para SALDO_NEGATIVO`() {
        val sugestoes = useCase(listOf(Inconsistencia.SALDO_NEGATIVO))
        assertTrue(sugestoes.any { it.isNotBlank() })
        assertFalse(sugestoes.isEmpty())
    }

    @Test
    fun `deve retornar sugestoes para JORNADA_EXCEDIDA_10H`() {
        val sugestoes = useCase(listOf(Inconsistencia.JORNADA_EXCEDIDA_10H))
        assertTrue(sugestoes.any { it.contains("extra") || it.contains("projeto") || it.contains("Plantão") })
    }

    @Test
    fun `deve combinar sugestoes de multiplas inconsistencias sem duplicatas`() {
        val inconsistencias = listOf(
            Inconsistencia.SALDO_NEGATIVO,
            Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
        )
        val sugestoes = useCase(inconsistencias)
        // LinkedSetOf garante sem duplicatas
        val unicos = sugestoes.toSet()
        assertEquals(unicos.size, sugestoes.size)
    }

    @Test
    fun `deve retornar sugestoes para REGISTRO_RETROATIVO`() {
        val sugestoes = useCase(listOf(Inconsistencia.REGISTRO_RETROATIVO))
        assertTrue(sugestoes.any { it.contains("retroativo") || it.contains("esquecido") || it.contains("Registro") })
    }

    @Test
    fun `deve retornar sugestoes para DESCANSO_INTERJORNADA_INSUFICIENTE`() {
        val sugestoes = useCase(listOf(Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE))
        assertTrue(sugestoes.any { it.contains("emergencial") || it.contains("turno") || it.contains("especial") })
    }

    @Test
    fun `deve retornar sugestoes para FORA_DO_GEOFENCING`() {
        val sugestoes = useCase(listOf(Inconsistencia.FORA_DO_GEOFENCING))
        assertTrue(sugestoes.any { it.contains("externo") || it.contains("cliente") || it.contains("unidades") })
    }

    @Test
    fun `deve retornar sugestoes para TRABALHO_EM_DIA_ESPECIAL`() {
        val sugestoes = useCase(listOf(Inconsistencia.TRABALHO_EM_DIA_ESPECIAL))
        assertTrue(sugestoes.any { it.contains("feriado") || it.contains("folga") || it.contains("Compensação") })
    }
}
