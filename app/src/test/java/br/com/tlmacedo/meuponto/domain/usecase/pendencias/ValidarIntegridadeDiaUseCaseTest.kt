package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.model.pendencias.ContextoDiaSemRegistro
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste

/**
 * Testes de regressão das regras de inconsistência/status do dia.
 *
 * Fase 1.4:
 * - Classificação deve respeitar BLOQUEANTE, PENDENTE_JUSTIFICATIVA e INFO.
 * - Dia atual em andamento não deve gerar falso problema por quantidade ímpar.
 * - Jornada planejada menor que 8h usa intervalo mínimo aplicável de 15min.
 */
class ValidarIntegridadeDiaUseCaseTest {

    private lateinit var obterResumoDia: ObterResumoDiaCompletoUseCase
    private lateinit var configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
    private lateinit var pontoRepository: PontoRepository
    private lateinit var justificativaDiaRepository: JustificativaDiaRepository
    private lateinit var useCase: ValidarIntegridadeDiaUseCase

    private val empregoId = 1L
    private val dataPassada = LocalDate.now().minusDays(1)

    // Textos reais em pt-BR: os detalhes das pendências são conferidos com a frase inteira.
    private val textos = resolvedorDeTeste()
    private fun frase(detalhe: TextoDominio?): String? = detalhe?.let(textos::de)

    @Before
    fun setup() {
        obterResumoDia = mockk()
        configuracaoEmpregoRepository = mockk()
        pontoRepository = mockk()
        justificativaDiaRepository = mockk()

        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns null
        coEvery { pontoRepository.buscarPorEmpregoEData(any(), any()) } returns emptyList()
        coEvery { pontoRepository.buscarPrimeiraData(any()) } returns null
        coEvery { justificativaDiaRepository.buscar(any(), any()) } returns null

        useCase = ValidarIntegridadeDiaUseCase(
            obterResumoDia = obterResumoDia,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository,
            pontoRepository = pontoRepository,
            calcularPrevisaoPontosUseCase = CalcularPrevisaoPontosUseCase(),
            justificativaDiaRepository = justificativaDiaRepository
        )
    }

    @Test
    fun `dia passado com quantidade impar deve ser bloqueante`() = runTest {
        val pontos = listOf(
            ponto(dataPassada, "08:00"),
            ponto(dataPassada, "12:00"),
            ponto(dataPassada, "13:00")
        )

        coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
            data = dataPassada,
            pontos = pontos,
            jornadaMinutos = 480,
            saldoMinutos = -240
        )

        val resultado = useCase(empregoId, dataPassada)

        assertNotNull(resultado)
        assertEquals(StatusDiaPonto.BLOQUEADO, resultado!!.status)
        assertTrue(
            resultado.inconsistencias.any {
                it.inconsistencia == Inconsistencia.REGISTROS_IMPARES_PASSADO
            }
        )
    }

    @Test
    fun `dia atual com quantidade impar deve ser ignorado enquanto jornada esta em andamento`() = runTest {
        val hoje = LocalDate.now()
        val pontos = listOf(
            ponto(hoje, "08:00")
        )

        coEvery { obterResumoDia(empregoId, hoje) } returns resumo(
            data = hoje,
            pontos = pontos,
            jornadaMinutos = 480,
            saldoMinutos = -480
        )

        val resultado = useCase(empregoId, hoje)

        assertNull(
            "Jornada em andamento no dia atual não deve virar pendência/inconsistência.",
            resultado
        )
    }

    @Test
    fun `jornada acima de dez horas deve informar excedente nao contabilizado no banco de horas`() =
        runTest {
            // Trabalhado: 4h (08-12) + 8h (13-21) = 720min. Máximo configurado: 600min.
            // Excedente esperado: 120min (2h) não contabilizado no banco de horas.
            val pontos = listOf(
                ponto(dataPassada, "08:00"),
                ponto(dataPassada, "12:00"),
                ponto(dataPassada, "13:00"),
                ponto(dataPassada, "21:00")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = 120
            )

            val resultado = useCase(empregoId, dataPassada)

            assertNotNull(resultado)
            val inconsistencia = resultado!!.inconsistencias.firstOrNull {
                it.inconsistencia == Inconsistencia.JORNADA_EXCEDIDA_10H
            }
            assertNotNull(
                "Jornada acima do máximo diário deve gerar a pendência informativa.",
                inconsistencia
            )
            assertTrue(
                "Detalhes devem informar o excedente não contabilizado no banco de horas.",
                frase(inconsistencia!!.detalhes)?.contains("Excedente não contabilizado no banco de horas: 2h 0min") == true
            )
        }

    @Test
    fun `jornada acima de dez horas com toggle desativado nao deve mencionar excedente no banco de horas`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "08:00"),
                ponto(dataPassada, "12:00"),
                ponto(dataPassada, "13:00"),
                ponto(dataPassada, "21:00")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = 180,
                excedenteJornadaNaoContabilizaBanco = false
            )

            val resultado = useCase(empregoId, dataPassada)

            assertNotNull(resultado)
            val inconsistencia = resultado!!.inconsistencias.firstOrNull {
                it.inconsistencia == Inconsistencia.JORNADA_EXCEDIDA_10H
            }
            assertNotNull(
                "A pendência de jornada excedida continua sendo gerada independente do toggle.",
                inconsistencia
            )
            assertFalse(
                "Com o toggle desativado, o excedente ESTÁ sendo contabilizado — não deve mencionar o contrário.",
                frase(inconsistencia!!.detalhes)?.contains("Excedente não contabilizado") == true
            )
        }

    @Test
    fun `jornada menor que oito horas com intervalo de quinze minutos nao deve gerar intervalo insuficiente`() = runTest {
        val pontos = listOf(
            ponto(dataPassada, "08:00"),
            ponto(dataPassada, "14:00"),
            ponto(dataPassada, "14:15"),
            ponto(dataPassada, "16:15")
        )

        coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
            data = dataPassada,
            pontos = pontos,
            jornadaMinutos = 465,
            saldoMinutos = 0,
            intervaloPrevistoMinutos = 60,
            toleranciaIntervaloMinutos = 0
        )

        val resultado = useCase(empregoId, dataPassada)

        assertNotNull(resultado)
        assertEquals(StatusDiaPonto.INFO, resultado!!.status)
        assertTrue(
            "Jornada planejada menor que 8h deve ser apenas INFO.",
            resultado.inconsistencias.any {
                it.inconsistencia == Inconsistencia.JORNADA_REDUZIDA
            }
        )
        assertTrue(
            "Intervalo de 15min em jornada menor que 8h não deve ser pendente.",
            resultado.inconsistencias.none {
                it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
            }
        )
    }

    @Test
    fun `jornada de oito horas com intervalo menor que configurado deve ser pendente justificativa`() = runTest {
        val pontos = listOf(
            ponto(dataPassada, "08:00"),
            ponto(dataPassada, "12:00"),
            ponto(dataPassada, "12:30"),
            ponto(dataPassada, "16:30")
        )

        coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
            data = dataPassada,
            pontos = pontos,
            jornadaMinutos = 480,
            saldoMinutos = 0,
            intervaloPrevistoMinutos = 60,
            toleranciaIntervaloMinutos = 0
        )

        val resultado = useCase(empregoId, dataPassada)

        assertNotNull(resultado)
        assertEquals(StatusDiaPonto.PENDENTE_JUSTIFICATIVA, resultado!!.status)
        assertTrue(
            resultado.inconsistencias.any {
                it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
            }
        )
    }


    @Test
    fun `cafe antes do almoco principal nao deve gerar intervalo minimo insuficiente`() = runTest {
        val dataCaso = LocalDate.of(2026, 6, 15)

        val pontos = listOf(
            ponto(dataCaso, "08:03"),
            ponto(dataCaso, "12:01"),
            ponto(dataCaso, "12:18"),
            ponto(dataCaso, "13:31"),
            /*
             * Almoço real 13:31–14:40 = 69min.
             * Com tolerância, a entrada considerada é 14:31,
             * logo o almoço considerado cumpre 60min.
             */
            ponto(
                data = dataCaso,
                hora = "14:40",
                horaConsiderada = "14:31"
            ),
            ponto(dataCaso, "18:06")
        )

        coEvery { obterResumoDia(empregoId, dataCaso) } returns resumo(
            data = dataCaso,
            pontos = pontos,
            jornadaMinutos = 480,
            saldoMinutos = 34,
            intervaloPrevistoMinutos = 60,
            toleranciaIntervaloMinutos = 10
        )

        val resultado = useCase(empregoId, dataCaso)

        assertTrue(
            "Café de 17min antes do almoço principal não pode gerar intervalo mínimo insuficiente.",
            resultado == null ||
                    resultado.inconsistencias.none {
                        it.inconsistencia ==
                                Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
                    }
        )
    }

    /*
     * Pausa fora da janela de ±2h do almoço ideal (12:00): não é eleita almoço
     * principal, mas a pausa de referência já cumpre o mínimo considerado.
     */
    @Test
    fun `pausa fora da janela do almoco com tolerancia aplicada e considerado igual ao minimo nao deve gerar pendencia`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "11:55"),
                ponto(dataPassada, "14:04"),
                // Real 70min; com tolerância a volta considerada é 15:04 (60min).
                ponto(dataPassada, "15:14", horaConsiderada = "15:04"),
                ponto(dataPassada, "19:48", horaConsiderada = "19:38")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 492,
                saldoMinutos = -89,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 10
            )

            val resultado = useCase(empregoId, dataPassada)

            assertTrue(
                "Considerado de 60min com mínimo de 60min não pode gerar pendência.",
                resultado == null ||
                        resultado.inconsistencias.none {
                            it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
                        }
            )
        }

    @Test
    fun `pausa fora da janela do almoco com considerado acima do minimo nao deve gerar pendencia`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "11:55"),
                ponto(dataPassada, "14:04"),
                ponto(dataPassada, "15:14"),
                ponto(dataPassada, "19:48")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 492,
                saldoMinutos = -79,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0
            )

            val resultado = useCase(empregoId, dataPassada)

            assertTrue(
                "Considerado de 70min com mínimo de 60min não pode gerar pendência.",
                resultado == null ||
                        resultado.inconsistencias.none {
                            it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
                        }
            )
        }

    /**
     * C-26 (CHM-20261113-3FC85987): sem almoço principal na janela de ±2h, a pausa de
     * referência era a mais próxima do almoço ideal. Uma pausa curta perto de 12:00 gerava
     * o aviso mesmo havendo outra pausa de 200min (fora da janela) que cumpre o mínimo.
     * Regra do dono: basta existir uma pausa considerada que cumpra o mínimo.
     */
    @Test
    fun `pausa curta perto do almoco nao deve gerar pendencia se outra pausa do dia cumpre o minimo`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "07:00"),
                ponto(dataPassada, "11:55"),
                ponto(dataPassada, "12:10"),
                ponto(dataPassada, "14:10"),
                ponto(dataPassada, "17:30"),
                ponto(dataPassada, "18:30")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = -5,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 0
            )

            val resultado = useCase(empregoId, dataPassada)

            assertTrue(
                "Pausa de 200min com mínimo de 60min não pode gerar pendência: ${resultado?.inconsistencias}",
                resultado == null ||
                        resultado.inconsistencias.none {
                            it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
                        }
            )
        }

    @Test
    fun `pausa fora da janela do almoco abaixo do minimo considerado deve gerar pendencia`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "11:55"),
                ponto(dataPassada, "14:04"),
                ponto(dataPassada, "14:54"),
                ponto(dataPassada, "19:48")
            )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 492,
                saldoMinutos = -39,
                intervaloPrevistoMinutos = 60,
                toleranciaIntervaloMinutos = 10
            )

            val resultado = useCase(empregoId, dataPassada)

            val pendencia = resultado?.inconsistencias?.firstOrNull {
                it.inconsistencia == Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE
            }
            assertNotNull("Pausa de 50min com mínimo de 60min deve gerar pendência.", pendencia)
            assertEquals("Realizado: 50min | Mínimo: 60min", frase(pendencia!!.detalhes))
        }

    @Test
    fun `saldo negativo deve ser apenas informativo quando comentario obrigatorio em hora extra estiver ativo e debito atingir 3x o limite`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "08:00"),
                ponto(dataPassada, "12:00"),
                ponto(dataPassada, "13:00"),
                ponto(dataPassada, "16:30")
            )

            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns
                    ConfiguracaoEmprego(
                        empregoId = empregoId,
                        comentarioObrigatorioHoraExtra = true,
                        limiteHoraExtraSemComentario = 10
                    )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = -30
            )

            val resultado = useCase(empregoId, dataPassada)

            assertNotNull(resultado)
            assertEquals(StatusDiaPonto.INFO, resultado!!.status)
            assertTrue(
                resultado.inconsistencias.any {
                    it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                }
            )
        }

    @Test
    fun `saldo negativo nao deve gerar debito de horas quando comentario obrigatorio em hora extra estiver desativado`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "08:00"),
                ponto(dataPassada, "12:00"),
                ponto(dataPassada, "13:00"),
                ponto(dataPassada, "16:30")
            )

            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns null

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = -30
            )

            val resultado = useCase(empregoId, dataPassada)

            assertTrue(
                "Sem config (ou regra desativada), débito de horas não deve gerar SALDO_NEGATIVO.",
                resultado == null ||
                        resultado.inconsistencias.none {
                            it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                        }
            )
        }

    @Test
    fun `saldo negativo abaixo de 3x o limite nao deve gerar debito de horas`() = runTest {
        val pontos = listOf(
            ponto(dataPassada, "08:00"),
            ponto(dataPassada, "12:00"),
            ponto(dataPassada, "13:00"),
            ponto(dataPassada, "16:30")
        )

        coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns
                ConfiguracaoEmprego(
                    empregoId = empregoId,
                    comentarioObrigatorioHoraExtra = true,
                    limiteHoraExtraSemComentario = 20
                )

        coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
            data = dataPassada,
            pontos = pontos,
            jornadaMinutos = 480,
            saldoMinutos = -30
        )

        val resultado = useCase(empregoId, dataPassada)

        assertTrue(
            "Débito de -30min é menor que 3x o limite de 20min (60min); não deve virar inconsistência.",
            resultado == null ||
                    resultado.inconsistencias.none {
                        it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                    }
        )
    }

    @Test
    fun `com limite zero qualquer debito deve gerar debito de horas quando regra estiver ativa`() =
        runTest {
            val pontos = listOf(
                ponto(dataPassada, "08:00"),
                ponto(dataPassada, "12:00"),
                ponto(dataPassada, "13:00"),
                ponto(dataPassada, "16:30")
            )

            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns
                    ConfiguracaoEmprego(
                        empregoId = empregoId,
                        comentarioObrigatorioHoraExtra = true,
                        limiteHoraExtraSemComentario = 0
                    )

            coEvery { obterResumoDia(empregoId, dataPassada) } returns resumo(
                data = dataPassada,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = -1
            )

            val resultado = useCase(empregoId, dataPassada)

            assertNotNull(resultado)
            assertTrue(
                resultado!!.inconsistencias.any {
                    it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                }
            )
        }

    @Test
    fun `saldo negativo hoje nao deve gerar debito de horas enquanto ainda ha retorno previsto no dia`() =
        runTest {
            val hoje = LocalDate.now()
            // Capturado no início do teste: a jornada e o intervalo mínimo são
            // propositalmente minúsculos (32min / 1min) para que a previsão de
            // retorno fique só ~3min à frente deste instante — o suficiente
            // para a comparação com LocalTime.now() dentro do use case
            // permanecer "ainda não chegou" até a asserção rodar (milissegundos
            // depois), sem arriscar virar a meia-noite e embrulhar o LocalTime.
            val agora = LocalTime.now().truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
            val pontos = listOf(
                pontoEm(hoje, agora.minusMinutes(30)),
                pontoEm(hoje, agora)
            )

            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns
                    ConfiguracaoEmprego(
                        empregoId = empregoId,
                        comentarioObrigatorioHoraExtra = true,
                        limiteHoraExtraSemComentario = 10
                    )

            coEvery { obterResumoDia(empregoId, hoje) } returns resumo(
                data = hoje,
                pontos = pontos,
                jornadaMinutos = 32,
                saldoMinutos = -500,
                intervaloPrevistoMinutos = 1
            )

            val resultado = useCase(empregoId, hoje)

            assertTrue(
                "Ainda há retorno previsto hoje (saiu para o almoço) — não deve gerar Débito de horas ainda.",
                resultado == null ||
                        resultado.inconsistencias.none {
                            it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                        }
            )
        }

    @Test
    fun `saldo negativo hoje deve gerar debito de horas quando o dia ja foi considerado encerrado`() =
        runTest {
            val hoje = LocalDate.now()
            // Intervalo principal (12:00-13:00) já cumpre o mínimo de 60min
            // configurado no helper `resumo`, então após a saída final o app
            // não prevê mais nenhum turno/retorno hoje — independente do
            // horário real em que o teste roda.
            val pontos = listOf(
                pontoEm(hoje, LocalTime.of(8, 0)),
                pontoEm(hoje, LocalTime.of(12, 0)),
                pontoEm(hoje, LocalTime.of(13, 0)),
                pontoEm(hoje, LocalTime.of(15, 0))
            )

            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId) } returns
                    ConfiguracaoEmprego(
                        empregoId = empregoId,
                        comentarioObrigatorioHoraExtra = true,
                        limiteHoraExtraSemComentario = 10
                    )

            coEvery { obterResumoDia(empregoId, hoje) } returns resumo(
                data = hoje,
                pontos = pontos,
                jornadaMinutos = 480,
                saldoMinutos = -120
            )

            val resultado = useCase(empregoId, hoje)

            assertNotNull(resultado)
            assertTrue(
                "Dia já encerrado (sem mais previsão) e débito acima do limiar — deve gerar Débito de horas.",
                resultado!!.inconsistencias.any {
                    it.inconsistencia == Inconsistencia.SALDO_NEGATIVO
                }
            )
        }

    // ---- Dia útil sem registro (PR 2) ----

    private val primeiraBatida = dataPassada.minusDays(10)

    private fun semRegistro(data: LocalDate = dataPassada) =
        resumo(data = data, pontos = emptyList(), jornadaMinutos = 480, saldoMinutos = -480)

    private suspend fun validarSemRegistro(
        resumo: ResumoDiaCompleto,
        primeira: LocalDate? = primeiraBatida,
        justificativa: JustificativaDia? = null
    ) = useCase(
        resumo,
        null,
        emptyList(),
        ContextoDiaSemRegistro(primeiraBatida = primeira, justificativa = justificativa)
    )

    @Test
    fun `dia util passado sem registro depois da primeira batida vira pendente de justificativa`() = runTest {
        val resultado = validarSemRegistro(semRegistro())

        assertNotNull(resultado)
        assertEquals(StatusDiaPonto.PENDENTE_JUSTIFICATIVA, resultado!!.status)
        assertEquals(0, resultado.quantidadePontos)
        assertEquals(dataPassada, resultado.data)
        assertEquals(
            listOf(Inconsistencia.FALTA_SEM_JUSTIFICATIVA),
            resultado.inconsistencias.map { it.inconsistencia }
        )
        assertFalse(resultado.isHoje)
        assertFalse(resultado.temJustificativa)
    }

    @Test
    fun `dia sem registro na data da primeira batida nao gera pendencia`() = runTest {
        assertNull(validarSemRegistro(semRegistro(), primeira = dataPassada))
    }

    @Test
    fun `dia sem registro antes da primeira batida nao gera pendencia`() = runTest {
        assertNull(validarSemRegistro(semRegistro(), primeira = dataPassada.plusDays(3)))
    }

    @Test
    fun `sem nenhuma batida no emprego dia sem registro nao gera pendencia`() = runTest {
        assertNull(validarSemRegistro(semRegistro(), primeira = null))
    }

    @Test
    fun `dia sem registro justificado vira informativo com o motivo`() = runTest {
        val justificativa = JustificativaDia(
            empregoId = empregoId,
            data = dataPassada,
            motivo = "Esqueci de registrar",
            criadoEm = LocalDateTime.now()
        )

        val resultado = validarSemRegistro(semRegistro(), justificativa = justificativa)

        assertNotNull(resultado)
        assertTrue(resultado!!.temJustificativa)
        assertEquals("Esqueci de registrar", resultado.justificativa)
        assertEquals(StatusDiaPonto.INFO, resultado.status)
    }

    @Test
    fun `dia com justificativa guardada que depois ganha ponto nao vira pendencia de dia sem registro`() = runTest {
        // A justificativa continua guardada, mas fica sem efeito: o dia já tem batidas completas.
        val justificativa = JustificativaDia(
            empregoId = empregoId,
            data = dataPassada,
            motivo = "Esqueci de registrar",
            criadoEm = LocalDateTime.now()
        )
        val pontos = listOf(
            ponto(dataPassada, "08:00"),
            ponto(dataPassada, "12:00"),
            ponto(dataPassada, "13:00"),
            ponto(dataPassada, "17:00")
        )

        val resultado = validarSemRegistro(
            resumo(data = dataPassada, pontos = pontos, jornadaMinutos = 480, saldoMinutos = 0),
            justificativa = justificativa
        )

        assertNull(resultado)
    }

    @Test
    fun `dia futuro sem registro nao gera pendencia`() = runTest {
        assertNull(validarSemRegistro(semRegistro(LocalDate.now().plusDays(2))))
    }

    @Test
    fun `hoje sem registro nao gera pendencia`() = runTest {
        assertNull(validarSemRegistro(semRegistro(LocalDate.now())))
    }

    @Test
    fun `feriado sem registro nao gera pendencia`() = runTest {
        val feriado = Feriado(
            nome = "Feriado",
            tipo = TipoFeriado.NACIONAL,
            dataEspecifica = dataPassada
        )
        assertNull(validarSemRegistro(semRegistro().copy(feriadosDoDia = listOf(feriado))))
    }

    @Test
    fun `ferias sem registro nao gera pendencia`() = runTest {
        val ausencia = Ausencia(empregoId = empregoId, tipo = TipoAusencia.Ferias, dataInicio = dataPassada)
        assertNull(
            validarSemRegistro(
                semRegistro().copy(tipoAusencia = TipoAusencia.Ferias, ausencias = listOf(ausencia))
            )
        )
    }

    @Test
    fun `folga na escala sem registro nao gera pendencia`() = runTest {
        val base = semRegistro()
        val folga = base.copy(horarioDiaSemana = base.horarioDiaSemana!!.copy(cargaHorariaMinutos = 0))
        assertNull(validarSemRegistro(folga))
    }

    @Test
    fun `dia com ausencia sem registro nao gera pendencia`() = runTest {
        val ausencia = Ausencia(empregoId = empregoId, tipo = TipoAusencia.Ferias, dataInicio = dataPassada)
        assertNull(validarSemRegistro(semRegistro().copy(ausencias = listOf(ausencia))))
    }

    @Test
    fun `sem contexto o dia sem registro continua sem pendencia`() = runTest {
        assertNull(useCase(semRegistro(), null, emptyList()))
    }

    private fun pontoEm(data: LocalDate, hora: LocalTime): Ponto = Ponto(
        empregoId = empregoId,
        dataHora = LocalDateTime.of(data, hora),
        horaConsiderada = hora
    )

    private fun ponto(
        data: LocalDate,
        hora: String,
        horaConsiderada: String? = null
    ): Ponto {
        val localTime = LocalTime.parse(hora)
        return Ponto(
            empregoId = empregoId,
            dataHora = LocalDateTime.of(data, localTime),
            horaConsiderada = horaConsiderada
                ?.let(LocalTime::parse)
                ?: localTime
        )
    }

    private fun resumo(
        data: LocalDate,
        pontos: List<Ponto>,
        jornadaMinutos: Int,
        saldoMinutos: Int,
        intervaloPrevistoMinutos: Int = 60,
        toleranciaIntervaloMinutos: Int = 0,
        excedenteJornadaNaoContabilizaBanco: Boolean = true,
        toleranciaAplicadaPrimeiroIntervalo: Boolean = true
    ): ResumoDiaCompleto {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = data.minusDays(30),
            cargaHorariaDiariaMinutos = jornadaMinutos,
            intervaloMinimoAlmocoMinutos = intervaloPrevistoMinutos,
            toleranciaRetornoIntervaloMinutos = toleranciaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
        )

        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = empregoId,
            versaoJornadaId = versao.id,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            ativo = true,
            cargaHorariaMinutos = jornadaMinutos,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )

        val contexto = ContextoJornadaDia(
            empregoId = empregoId,
            data = data,
            diaSemana = DiaSemana.fromJavaDayOfWeek(data.dayOfWeek),
            emprego = mockk<Emprego>(relaxed = true),
            configuracaoEmprego = mockk(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horario,
            jornadaDoDiaMinutos = jornadaMinutos,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = intervaloPrevistoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
            toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 0)
        )

        return ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = jornadaMinutos,
                intervaloPrevistoMinutos = intervaloPrevistoMinutos,
                toleranciaIntervaloMinutos = toleranciaIntervaloMinutos
            ),
            pontos = pontos,
            horarioDiaSemana = horario,
            contextoJornadaDia = contexto,
            jornadaConsideradaMinutosCalculada = jornadaMinutos,
            tempoAbonadoMinutosCalculado = 0,
            saldoDiaMinutosCalculado = saldoMinutos
        )
    }
}
