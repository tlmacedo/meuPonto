package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Regra única do ponto/marca de pendência (decisão do dono, Task 11b fix round 2): acende para saldo
 * negativo, falta ou divergência de integridade (pendenciaDia acima de INFO); dia futuro, dia ok e
 * pendência só informativa não acendem. Grade, lista e painel usam a mesma função.
 */
@RunWith(Parameterized::class)
class HistoryMarcaPendenciaTest(
    private val caso: String,
    private val dia: InfoDiaHistorico,
    private val esperado: Boolean
) {

    @Test
    fun `marca de pendencia`() {
        assertEquals(caso, esperado, dia.temMarcaDePendencia())
    }

    companion object {
        private val PASSADO: LocalDate = LocalDate.now().minusDays(10)
        private val FUTURO: LocalDate = LocalDate.now().plusDays(10)

        private fun ponto(data: LocalDate, hora: LocalTime) =
            Ponto(empregoId = 1L, dataHora = LocalDateTime.of(data, hora), horaConsiderada = hora)

        /** Dia com 4 pontos e saldo [saldo] (minutos); a saída acompanha o saldo, como no ResumoDia legado. */
        private fun diaComPontos(saldo: Int, data: LocalDate = PASSADO, pendencia: PendenciaDia? = null): InfoDiaHistorico {
            val horas = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0), LocalTime.of(17, 0).plusMinutes(saldo.toLong()))
            val completo = ResumoDiaCompleto(
                data = data,
                resumoDia = ResumoDia(
                    data = data, entrada = horas[0], saidaAlmoco = horas[1], voltaAlmoco = horas[2], saida = horas[3],
                    jornadaPrevistaMinutos = 480
                ),
                pontos = horas.map { ponto(data, it) },
                jornadaConsideradaMinutosCalculada = 480,
                saldoDiaMinutosCalculado = saldo
            )
            return InfoDiaHistorico(resumoCompleto = completo, pendenciaDia = pendencia)
        }

        private fun pendencia(tipo: Inconsistencia, data: LocalDate = PASSADO) = PendenciaDia(
            data = data,
            inconsistencias = listOf(InconsistenciaDetectada(tipo)),
            quantidadePontos = 4
        )

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun casos(): List<Array<Any>> = buildList {
            add(arrayOf("saldo negativo", diaComPontos(saldo = -30), true))
            add(
                arrayOf(
                    "falta",
                    InfoDiaHistorico(
                        resumoDia = ResumoDia(data = PASSADO, jornadaPrevistaMinutos = 480, tipoAusencia = TipoAusencia.Falta.Injustificada)
                    ),
                    true
                )
            )
            listOf(
                Inconsistencia.JORNADA_EXCEDIDA_10H,
                Inconsistencia.COMPROVANTE_AUSENTE,
                Inconsistencia.FORA_DO_GEOFENCING,
                Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE,
                Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE,
                Inconsistencia.REGISTROS_IMPARES_PASSADO
            ).forEach { tipo ->
                add(arrayOf("saldo positivo com $tipo", diaComPontos(saldo = 30, pendencia = pendencia(tipo)), true))
            }
            val soInfo = Inconsistencia.entries.firstOrNull { it.isInfo }
            if (soInfo != null) {
                add(arrayOf("pendência só INFO ($soInfo)", diaComPontos(saldo = 0, pendencia = pendencia(soInfo)), false))
            }
            add(
                arrayOf(
                    "pendência justificada (INFO)",
                    diaComPontos(saldo = 0, pendencia = pendencia(Inconsistencia.COMPROVANTE_AUSENTE).copy(temJustificativa = true)),
                    false
                )
            )
            add(
                arrayOf(
                    "dia futuro",
                    diaComPontos(saldo = -480, data = FUTURO, pendencia = pendencia(Inconsistencia.COMPROVANTE_AUSENTE, FUTURO)),
                    false
                )
            )
            add(arrayOf("dia ok", diaComPontos(saldo = 0), false))
        }
    }
}
