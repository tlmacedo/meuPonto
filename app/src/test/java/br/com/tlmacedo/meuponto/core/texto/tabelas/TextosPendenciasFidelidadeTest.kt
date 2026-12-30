package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.SugerirJustificativaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.TextoPendencias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheDescansoEntreDias
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheDistanciaDoLocal
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheExcedenteNaoContabilizado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheIntervaloRealizado
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheJornadaExcedida
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.detalheTurnoExcedido
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos das pendências (C-88): cada frase resolvida é igual, caractere a caractere, ao literal
 * que estava no domínio antes da migração (copiado de `tools/check_textos.sh --listar`). São 58 literais: 2 erros,
 * 6 detalhes e 50 sugestões; o comentário de cada asserção diz o arquivo e a linha de origem.
 *
 * As sugestões são geradas pelo próprio caso de uso, um ramo por vez, para conferir também a ligação da chave
 * com a inconsistência (qual pendência leva a qual sugestão, e em que ordem).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosPendenciasFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosPendencias))
    private val sugerir = SugerirJustificativaUseCase()

    private fun frase(texto: TextoDominio): String = textos.de(texto)

    /** Sugestões de uma inconsistência, sem a última ("Outro motivo"), que tem asserção própria. */
    private fun sugeridas(inconsistencia: Inconsistencia): List<String> =
        sugerir(listOf(inconsistencia)).map(::frase).dropLast(1)

    @Test
    fun `erros ao justificar`() {
        // ResolverDiasEmLoteUseCase.kt:116
        assertEquals("Informe o motivo para justificar os dias.", frase(TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto()))
        // ResolverInconsistenciaUseCase.kt:60
        assertEquals(
            "Não foi possível salvar a justificativa. Tente de novo.",
            frase(TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto())
        )
    }

    @Test
    fun `detalhes das pendencias do dia`() {
        // ValidarIntegridadeDiaUseCase.kt:171 — turno de 425min, máximo de 360min
        assertEquals("Turno de 7h 5min | Máximo: 6h 0min", frase(detalheTurnoExcedido(425, 360)))
        // ValidarIntegridadeDiaUseCase.kt:190 — total de 1035min, máximo de 600min
        val jornada = detalheJornadaExcedida(1035, 600)
        assertEquals("Total: 17h 15min | Máximo: 10h 0min", frase(jornada))
        // ValidarIntegridadeDiaUseCase.kt:196 — a frase da linha 190 seguida do excedente de 435min
        assertEquals(
            "Total: 17h 15min | Máximo: 10h 0min | Excedente não contabilizado no banco de horas: 7h 15min (a pagar em folha)",
            frase(detalheExcedenteNaoContabilizado(jornada, 435))
        )
        // ValidarIntegridadeDiaUseCase.kt:220 — descanso de 570min (Long, como sai de Duration), mínimo de 660min
        assertEquals("Intervalo de 9h 30min entre dias | Mínimo: 11h 0min", frase(detalheDescansoEntreDias(570L, 660)))
        // ValidarIntegridadeDiaUseCase.kt:316 — sem separador de milhar, como o número saía antes
        assertEquals("12345m do local", frase(detalheDistanciaDoLocal(12345)))
        // ValidarIntegridadeDiaUseCase.kt:541
        assertEquals("Realizado: 50min | Mínimo: 60min", frase(detalheIntervaloRealizado(50, 60)))
    }

    @Test
    fun `descanso negativo entre dias sai com o sinal, como antes`() {
        // Batida do dia anterior depois da primeira de hoje: -90min dava "-1h -30min" na frase montada à mão.
        assertEquals("Intervalo de -1h -30min entre dias | Mínimo: 11h 0min", frase(detalheDescansoEntreDias(-90L, 660)))
    }

    @Test
    fun `sugestao sem inconsistencia e a ultima da lista`() {
        // SugerirJustificativaUseCase.kt:23 e 144
        assertEquals(listOf("Correção manual de registro", "Outro motivo"), sugerir(emptyList()).map(::frase))
    }

    @Test
    fun `sugestoes de cada inconsistencia`() {
        // SugerirJustificativaUseCase.kt:33–35
        assertEquals(
            listOf("Esquecimento de registro", "Saída antecipada por emergência", "Falha técnica no dispositivo"),
            sugeridas(Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO)
        )
        // SugerirJustificativaUseCase.kt:39–41
        assertEquals(
            listOf("Intervalo reduzido por demanda operacional", "Retorno antecipado para reunião", "Necessidade urgente de atendimento"),
            sugeridas(Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE)
        )
        // SugerirJustificativaUseCase.kt:45–47
        assertEquals(
            listOf("Finalização de tarefa crítica", "Cobertura de escala", "Atraso em intervalo por demanda"),
            sugeridas(Inconsistencia.TURNO_EXCEDIDO_6H)
        )
        // SugerirJustificativaUseCase.kt:51–53
        assertEquals(
            listOf("Trabalho extra autorizado", "Demanda excepcional de projeto", "Plantão estendido"),
            sugeridas(Inconsistencia.JORNADA_EXCEDIDA_10H)
        )
        // SugerirJustificativaUseCase.kt:57–59
        assertEquals(
            listOf("Convocação emergencial", "Troca de turno autorizada", "Escala especial de trabalho"),
            sugeridas(Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE)
        )
        // SugerirJustificativaUseCase.kt:63–65
        assertEquals(
            listOf("Extravio de comprovante físico", "Problema na câmera do dispositivo", "Comprovante em posse da gerência"),
            sugeridas(Inconsistencia.COMPROVANTE_AUSENTE)
        )
        // SugerirJustificativaUseCase.kt:69–71
        assertEquals(
            listOf("Trabalho externo autorizado", "Visita a cliente/parceiro", "Deslocamento entre unidades"),
            sugeridas(Inconsistencia.FORA_DO_GEOFENCING)
        )
        // SugerirJustificativaUseCase.kt:75–77
        assertEquals(
            listOf("Trabalho em feriado autorizado", "Escala de folga alterada", "Compensação de horas"),
            sugeridas(Inconsistencia.TRABALHO_EM_DIA_ESPECIAL)
        )
        // SugerirJustificativaUseCase.kt:81–83
        assertEquals(
            listOf("Atraso compensado em outro dia", "Saída antecipada autorizada", "Problema pessoal"),
            sugeridas(Inconsistencia.SALDO_NEGATIVO)
        )
        // SugerirJustificativaUseCase.kt:87–89
        assertEquals(
            listOf("Liberação antecipada pela chefia", "Compensação de banco de horas", "Falta parcial justificada"),
            sugeridas(Inconsistencia.JORNADA_REDUZIDA)
        )
        // SugerirJustificativaUseCase.kt:93–95
        assertEquals(
            listOf("Correção de erro de digitação", "Ajuste conforme comprovante", "Correção manual de horário"),
            sugeridas(Inconsistencia.REGISTRO_EDITADO)
        )
        // SugerirJustificativaUseCase.kt:99–100
        assertEquals(
            listOf("Registro de ponto esquecido", "Ajuste retroativo autorizado"),
            sugeridas(Inconsistencia.REGISTRO_RETROATIVO)
        )
        // SugerirJustificativaUseCase.kt:104
        assertEquals(
            listOf("Correção de fuso horário/data do aparelho"),
            sugeridas(Inconsistencia.REGISTRO_NO_FUTURO)
        )
        // SugerirJustificativaUseCase.kt:112–114
        assertEquals(
            listOf("Erro de registro corrigido manualmente", "Falha no sistema de ponto", "Ajuste autorizado pelo gestor"),
            sugeridas(Inconsistencia.REGISTROS_IMPARES)
        )
        // SugerirJustificativaUseCase.kt:119–121
        assertEquals(
            listOf("Necessidade de serviço", "Escala de trabalho alterada", "Retorno antecipado autorizado"),
            sugeridas(Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE)
        )
        // SugerirJustificativaUseCase.kt:125–127
        assertEquals(
            listOf("Demanda excessiva de trabalho", "Finalização de tarefa urgente", "Hora extra autorizada"),
            sugeridas(Inconsistencia.JORNADA_EXCEDIDA)
        )
        // SugerirJustificativaUseCase.kt:137–139
        assertEquals(
            listOf("Ajuste de registro para conformidade", "Correção manual", "Informação adicional anexada"),
            sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA)
        )
    }

    @Test
    fun `inconsistencias que dividem as mesmas sugestoes`() {
        assertEquals(sugeridas(Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO), sugeridas(Inconsistencia.REGISTROS_IMPARES_PASSADO))
        assertEquals(sugeridas(Inconsistencia.REGISTROS_IMPARES), sugeridas(Inconsistencia.SAIDA_SEM_ENTRADA))
        assertEquals(sugeridas(Inconsistencia.REGISTROS_IMPARES), sugeridas(Inconsistencia.ENTRADA_DUPLICADA))
        assertEquals(sugeridas(Inconsistencia.REGISTROS_IMPARES), sugeridas(Inconsistencia.SAIDA_DUPLICADA))
        assertEquals(sugeridas(Inconsistencia.REGISTROS_IMPARES), sugeridas(Inconsistencia.ENTRADA_SEM_SAIDA))
        assertEquals(sugeridas(Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE), sugeridas(Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.FORA_AREA_PERMITIDA))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.FORA_HORARIO_ESPERADO))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.INTERVALO_MUITO_CURTO))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.INTERVALO_MUITO_LONGO))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.REGISTRO_MUITO_ANTIGO))
        assertEquals(sugeridas(Inconsistencia.FALTA_SEM_JUSTIFICATIVA), sugeridas(Inconsistencia.LOCALIZACAO_NAO_CAPTURADA))
        // Toda inconsistência passou por uma asserção: constante nova obriga a decidir as sugestões dela.
        assertEquals(29, Inconsistencia.entries.size)
    }

    @Test
    fun `toda sugestao termina com Outro motivo e a tabela cobre as 58 chaves`() {
        Inconsistencia.entries.forEach { assertEquals("Outro motivo", sugerir(listOf(it)).map(::frase).last()) }
        assertEquals(58, TextoPendencias.entries.size)
        assertEquals(58, TextoPendencias.entries.map { frase(it.texto(1, 2, 3, 4)) }.toSet().size)
    }
}
