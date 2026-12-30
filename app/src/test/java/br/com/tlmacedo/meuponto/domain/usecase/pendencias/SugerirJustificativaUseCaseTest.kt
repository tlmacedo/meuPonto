package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SugerirJustificativaUseCaseTest {

    private val useCase = SugerirJustificativaUseCase()

    /** Chaves devolvidas; a frase de cada uma é conferida em `TextosPendenciasFidelidadeTest`. */
    private fun chaves(vararg inconsistencias: Inconsistencia): List<ChaveTexto> =
        useCase(inconsistencias.toList()).map { it.chave }

    @Test
    fun `deve sempre incluir SUGESTAO_OUTRO como ultima sugestao`() {
        val sugestoes = chaves(Inconsistencia.SALDO_NEGATIVO)
        assertEquals(TextoPendencias.SUGESTAO_OUTRO_MOTIVO, sugestoes.last())
    }

    @Test
    fun `deve retornar sugestao padrao quando lista e vazia`() {
        val sugestoes = chaves()
        assertEquals(
            listOf(TextoPendencias.SUGESTAO_CORRECAO_MANUAL_DE_REGISTRO, TextoPendencias.SUGESTAO_OUTRO_MOTIVO),
            sugestoes
        )
    }

    @Test
    fun `deve retornar sugestoes para ENTRADA_SEM_SAIDA_PASSADO`() {
        val sugestoes = chaves(Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO)
        assertEquals(
            listOf(
                TextoPendencias.SUGESTAO_ESQUECIMENTO_DE_REGISTRO,
                TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_POR_EMERGENCIA,
                TextoPendencias.SUGESTAO_FALHA_TECNICA_NO_DISPOSITIVO,
                TextoPendencias.SUGESTAO_OUTRO_MOTIVO,
            ),
            sugestoes
        )
    }

    @Test
    fun `deve retornar sugestoes para SALDO_NEGATIVO`() {
        val sugestoes = chaves(Inconsistencia.SALDO_NEGATIVO)
        assertEquals(
            listOf(
                TextoPendencias.SUGESTAO_ATRASO_COMPENSADO_EM_OUTRO_DIA,
                TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_AUTORIZADA,
                TextoPendencias.SUGESTAO_PROBLEMA_PESSOAL,
                TextoPendencias.SUGESTAO_OUTRO_MOTIVO,
            ),
            sugestoes
        )
    }

    @Test
    fun `deve retornar sugestoes para JORNADA_EXCEDIDA_10H`() {
        val sugestoes = chaves(Inconsistencia.JORNADA_EXCEDIDA_10H)
        assertTrue(
            sugestoes.containsAll(
                listOf(
                    TextoPendencias.SUGESTAO_TRABALHO_EXTRA_AUTORIZADO,
                    TextoPendencias.SUGESTAO_DEMANDA_EXCEPCIONAL_DE_PROJETO,
                    TextoPendencias.SUGESTAO_PLANTAO_ESTENDIDO,
                )
            )
        )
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
        val sugestoes = chaves(Inconsistencia.REGISTRO_RETROATIVO)
        assertTrue(
            sugestoes.containsAll(
                listOf(
                    TextoPendencias.SUGESTAO_REGISTRO_DE_PONTO_ESQUECIDO,
                    TextoPendencias.SUGESTAO_AJUSTE_RETROATIVO_AUTORIZADO,
                )
            )
        )
    }

    @Test
    fun `deve retornar sugestoes para DESCANSO_INTERJORNADA_INSUFICIENTE`() {
        val sugestoes = chaves(Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE)
        assertTrue(
            sugestoes.containsAll(
                listOf(
                    TextoPendencias.SUGESTAO_CONVOCACAO_EMERGENCIAL,
                    TextoPendencias.SUGESTAO_TROCA_DE_TURNO_AUTORIZADA,
                    TextoPendencias.SUGESTAO_ESCALA_ESPECIAL_DE_TRABALHO,
                )
            )
        )
    }

    @Test
    fun `deve retornar sugestoes para FORA_DO_GEOFENCING`() {
        val sugestoes = chaves(Inconsistencia.FORA_DO_GEOFENCING)
        assertTrue(
            sugestoes.containsAll(
                listOf(
                    TextoPendencias.SUGESTAO_TRABALHO_EXTERNO_AUTORIZADO,
                    TextoPendencias.SUGESTAO_VISITA_A_CLIENTE,
                    TextoPendencias.SUGESTAO_DESLOCAMENTO_ENTRE_UNIDADES,
                )
            )
        )
    }

    @Test
    fun `deve retornar sugestoes para TRABALHO_EM_DIA_ESPECIAL`() {
        val sugestoes = chaves(Inconsistencia.TRABALHO_EM_DIA_ESPECIAL)
        assertTrue(
            sugestoes.containsAll(
                listOf(
                    TextoPendencias.SUGESTAO_TRABALHO_EM_FERIADO_AUTORIZADO,
                    TextoPendencias.SUGESTAO_ESCALA_DE_FOLGA_ALTERADA,
                    TextoPendencias.SUGESTAO_COMPENSACAO_DE_HORAS,
                )
            )
        )
    }
}
