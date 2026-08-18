package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes de regressão para RegistrarPontoUseCase.
 *
 * Fase 1.4:
 * comentário obrigatório para hora extra precisa ser validado no domínio,
 * não apenas na HomeViewModel/UI.
 */
class RegistrarPontoUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
    private lateinit var versaoJornadaRepository: VersaoJornadaRepository
    private lateinit var calcularHoraConsideradaUseCase: CalcularHoraConsideradaUseCase
    private lateinit var recalcularPontosDiaUseCase: RecalcularPontosDiaUseCase

    private lateinit var useCase: RegistrarPontoUseCase

    private val empregoId = 1L
    private val data = LocalDate.of(2026, 5, 5)

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        preferenciasRepository = mockk(relaxed = true)
        configuracaoEmpregoRepository = mockk(relaxed = true)
        versaoJornadaRepository = mockk(relaxed = true)
        calcularHoraConsideradaUseCase = mockk()
        recalcularPontosDiaUseCase = mockk(relaxed = true)

        useCase = RegistrarPontoUseCase(
            pontoRepository = pontoRepository,
            preferenciasRepository = preferenciasRepository,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository,
            versaoJornadaRepository = versaoJornadaRepository,
            calcularHoraConsideradaUseCase = calcularHoraConsideradaUseCase,
            recalcularPontosDiaUseCase = recalcularPontosDiaUseCase
        )

        coEvery {
            preferenciasRepository.obterEmpregoAtivoId()
        } returns empregoId

        coEvery {
            versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
        } returns versao(jornadaMinutos = 480)

        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId,
                dataHora = any(),
                indicePonto = any(),
                dataCompetencia = any()
            )
        } answers {
            val dataHora = arg<LocalDateTime>(1)
            dataHora.toLocalTime()
        }

        coEvery {
            pontoRepository.inserir(any())
        } returns 99L

        coEvery {
            pontoRepository.buscarPorId(99L)
        } answers {
            firstArg<Long>()
            Ponto(
                id = 99L,
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                horaConsiderada = LocalTime.of(8, 0)
            )
        }
    }

    @Test
    fun `deve bloquear hora extra acima do limite quando comentario obrigatorio estiver ativo e observacao vazia`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 30
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(18, 0),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Validacao)
        val validacao = resultado as RegistrarPontoUseCase.Resultado.Validacao
        assertTrue(validacao.erros.first().contains("observação", ignoreCase = true))

        coVerify(exactly = 0) {
            pontoRepository.inserir(any())
        }
    }

    @Test
    fun `deve permitir hora extra acima do limite quando comentario for informado`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 30
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(18, 0),
                observacao = "Atendimento excepcional ao cliente"
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) {
            pontoRepository.inserir(match { it.observacao == "Atendimento excepcional ao cliente" })
        }
    }

    @Test
    fun `deve permitir hora extra abaixo ou igual ao limite sem comentario`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 30
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        // Total trabalhado: 08-12 = 240min, 13-17:30 = 270min.
        // Total: 510min. Hora extra: 30min.
        // Como a regra é > limite, exatamente 30min ainda não bloqueia.
        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(17, 30),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) {
            pontoRepository.inserir(any())
        }
    }

    @Test
    fun `deve bloquear hora extra acima do limite quando comentario obrigatorio estiver ativo`() =
        runTest {
            configurarComentarioObrigatorio(
                obrigatorio = true,
                limiteMinutos = 30
            )

            coEvery {
                pontoRepository.buscarPorEmpregoEData(empregoId, data)
            } returns listOf(
                ponto("08:00"),
                ponto("12:00"),
                ponto("13:00")
            )

            // Total trabalhado: 08-12 = 240min, 13-17:31 = 271min.
            // Total: 511min. Hora extra: 31min. Como passou do limite de 30, bloqueia.
            val resultado = useCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = empregoId,
                    dataHora = data.atTime(17, 31),
                    observacao = null
                )
            )

            assertTrue(resultado is RegistrarPontoUseCase.Resultado.Validacao)
            val validacao = resultado as RegistrarPontoUseCase.Resultado.Validacao
            assertTrue(validacao.erros.first().contains("observação", ignoreCase = true))

            coVerify(exactly = 0) {
                pontoRepository.inserir(any())
            }
        }

    @Test
    fun `deve bloquear quando debito de saldo ultrapassar 3x o limite configurado`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 20
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        // Jornada prevista: 480min. Trabalhado: 08-12 (240min) + 13-15:40 (160min) = 400min.
        // Débito: 80min, que ultrapassa 3x o limite de 20min (60min) -> bloqueia.
        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(15, 40),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Validacao)
        val validacao = resultado as RegistrarPontoUseCase.Resultado.Validacao
        assertTrue(validacao.erros.first().contains("débito", ignoreCase = true))

        coVerify(exactly = 0) {
            pontoRepository.inserir(any())
        }
    }

    @Test
    fun `nao deve bloquear quando debito de saldo estiver exatamente no limiar de 3x o limite`() =
        runTest {
            configurarComentarioObrigatorio(
                obrigatorio = true,
                limiteMinutos = 20
            )

            coEvery {
                pontoRepository.buscarPorEmpregoEData(empregoId, data)
            } returns listOf(
                ponto("08:00"),
                ponto("12:00"),
                ponto("13:00")
            )

            // Jornada prevista: 480min. Trabalhado: 08-12 (240min) + 13-16:00 (180min) = 420min.
            // Débito: exatamente 60min (3x o limite de 20min) -> não bloqueia (regra é estritamente maior).
            val resultado = useCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = empregoId,
                    dataHora = data.atTime(16, 0),
                    observacao = null
                )
            )

            assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
            coVerify(exactly = 1) {
                pontoRepository.inserir(any())
            }
        }

    @Test
    fun `com limite zero qualquer debito de saldo deve exigir comentario`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 0
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        // Jornada prevista: 480min. Trabalhado: 08-12 (240min) + 13-16:50 (230min) = 470min.
        // Débito: 10min. Com limite = 0, qualquer débito exige comentário.
        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(16, 50),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Validacao)
        val validacao = resultado as RegistrarPontoUseCase.Resultado.Validacao
        assertTrue(validacao.erros.first().contains("débito", ignoreCase = true))

        coVerify(exactly = 0) {
            pontoRepository.inserir(any())
        }
    }

    @Test
    fun `deve considerar acrescimo da versao antes de exigir comentario por hora extra`() =
        runTest {
            configurarComentarioObrigatorio(
                obrigatorio = true,
                limiteMinutos = 20
            )

            coEvery {
                versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
            } returns versao(
                jornadaMinutos = 480,
                acrescimoMinutos = 12
            )

            coEvery {
                pontoRepository.buscarPorEmpregoEData(empregoId, data)
            } returns listOf(
                ponto("08:00"),
                ponto("12:00"),
                ponto("13:00")
            )

            // Total trabalhado: 512min.
            // Carga base: 480min, acréscimo: 12min, jornada efetiva: 492min.
            // Hora extra efetiva: 20min. Como a regra é > limite, não bloqueia.
            val resultadoIgualAoLimite = useCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = empregoId,
                    dataHora = data.atTime(17, 32),
                    observacao = null
                )
            )

            assertTrue(resultadoIgualAoLimite is RegistrarPontoUseCase.Resultado.Sucesso)

            coEvery {
                pontoRepository.buscarPorEmpregoEData(empregoId, data)
            } returns listOf(
                ponto("08:00"),
                ponto("12:00"),
                ponto("13:00")
            )

            // Total trabalhado: 513min.
            // Hora extra efetiva: 21min. Como passou do limite de 20, bloqueia.
            val resultadoAcimaDoLimite = useCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = empregoId,
                    dataHora = data.atTime(17, 33),
                    observacao = null
                )
            )

            assertTrue(resultadoAcimaDoLimite is RegistrarPontoUseCase.Resultado.Validacao)
        }

    @Test
    fun `deve permitir hora extra sem comentario quando regra estiver desativada`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = false,
            limiteMinutos = 0
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00"),
            ponto("13:00")
        )

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(18, 0),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
    }

    @Test
    fun `nao deve exigir comentario ao registrar entrada de turno ainda em andamento`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = true,
            limiteMinutos = 0
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns emptyList()

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                observacao = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
    }

    @Test
    fun `deve usar emprego ativo quando empregoId nao for informado`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = false,
            limiteMinutos = 0
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns emptyList()

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                dataHora = data.atTime(8, 0)
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)

        coVerify {
            preferenciasRepository.obterEmpregoAtivoId()
        }
    }

    @Test
    fun `deve recalcular o dia apos inserir ponto com tolerancia aplicada`() = runTest {
        configurarComentarioObrigatorio(
            obrigatorio = false,
            limiteMinutos = 0
        )

        val dataHora = data.atTime(13, 5)
        val pontoPersistido = Ponto(
            id = 99L,
            empregoId = empregoId,
            dataHora = dataHora,
            horaConsiderada = LocalTime.of(13, 0)
        )

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns listOf(
            ponto("08:00"),
            ponto("12:00")
        )

        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId,
                dataHora = dataHora,
                indicePonto = 2,
                dataCompetencia = data
            )
        } returns LocalTime.of(13, 0)

        coEvery { pontoRepository.buscarPorId(99L) } returns pontoPersistido

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = dataHora
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
        assertTrue((resultado as RegistrarPontoUseCase.Resultado.Sucesso).ponto.temAjusteTolerancia)

        coVerify(exactly = 1) {
            recalcularPontosDiaUseCase(empregoId = empregoId, data = data)
        }
    }


    @Test
    fun `deve registrar ponto no emprego selecionado quando existem multiplos empregos ativos`() = runTest {
        val empregoSelecionadoId = 2L
        val dataHora = data.atTime(9, 0)

        coEvery {
            preferenciasRepository.obterEmpregoAtivoId()
        } returns empregoSelecionadoId

        coEvery {
            configuracaoEmpregoRepository.buscarPorEmpregoId(empregoSelecionadoId)
        } returns ConfiguracaoEmprego(
            empregoId = empregoSelecionadoId,
            comentarioHabilitado = true,
            comentarioObrigatorioHoraExtra = false,
            limiteHoraExtraSemComentario = 0
        )

        coEvery {
            versaoJornadaRepository.buscarPorEmpregoEData(empregoSelecionadoId, data)
        } returns versao(jornadaMinutos = 480)

        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoSelecionadoId, data)
        } returns emptyList()

        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoSelecionadoId,
                dataHora = dataHora,
                indicePonto = any(),
                dataCompetencia = any()
            )
        } returns LocalTime.of(9, 0)

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                dataHora = dataHora
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)

        coVerify(exactly = 1) {
            pontoRepository.inserir(match { ponto ->
                ponto.empregoId == empregoSelecionadoId &&
                        ponto.dataHora == dataHora &&
                        ponto.horaConsiderada == LocalTime.of(9, 0)
            })
        }

        coVerify(exactly = 0) {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        }
    }


    @Test
    fun `nao deve exigir nsr quando nsr estiver habilitado mas nao obrigatorio`() = runTest {
        coEvery {
            configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        } returns ConfiguracaoEmprego(
            empregoId = empregoId,
            habilitarNsr = true,
            nsrObrigatorio = false
        )
        coEvery {
            pontoRepository.buscarPorEmpregoEData(empregoId, data)
        } returns emptyList()

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                nsr = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
    }

    @Test
    fun `deve exigir nsr quando nsr estiver habilitado e obrigatorio`() = runTest {
        coEvery {
            configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        } returns ConfiguracaoEmprego(
            empregoId = empregoId,
            habilitarNsr = true,
            nsrObrigatorio = true
        )

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                nsr = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.NsrObrigatorio)
        coVerify(exactly = 0) {
            pontoRepository.inserir(any())
        }
    }

    @Test
    fun `nao deve exigir localizacao quando localizacao estiver habilitada mas nao obrigatoria`() =
        runTest {
            coEvery {
                configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            } returns ConfiguracaoEmprego(
                empregoId = empregoId,
                habilitarLocalizacao = true,
                localizacaoObrigatoria = false
            )
            coEvery {
                pontoRepository.buscarPorEmpregoEData(empregoId, data)
            } returns emptyList()

            val resultado = useCase(
                RegistrarPontoUseCase.Parametros(
                    empregoId = empregoId,
                    dataHora = data.atTime(8, 0),
                    latitude = null,
                    longitude = null
                )
            )

            assertTrue(resultado is RegistrarPontoUseCase.Resultado.Sucesso)
        }

    @Test
    fun `deve exigir localizacao quando localizacao estiver habilitada e obrigatoria`() = runTest {
        coEvery {
            configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        } returns ConfiguracaoEmprego(
            empregoId = empregoId,
            habilitarLocalizacao = true,
            localizacaoObrigatoria = true
        )

        val resultado = useCase(
            RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = data.atTime(8, 0),
                latitude = null,
                longitude = null
            )
        )

        assertTrue(resultado is RegistrarPontoUseCase.Resultado.LocalizacaoObrigatoria)
        coVerify(exactly = 0) {
            pontoRepository.inserir(any())
        }
    }

    private fun configurarComentarioObrigatorio(
        obrigatorio: Boolean,
        limiteMinutos: Int
    ) {
        coEvery {
            configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
        } returns ConfiguracaoEmprego(
            empregoId = empregoId,
            comentarioHabilitado = true,
            comentarioObrigatorioHoraExtra = obrigatorio,
            limiteHoraExtraSemComentario = limiteMinutos
        )
    }

    private fun versao(
        jornadaMinutos: Int,
        acrescimoMinutos: Int = 0
    ): VersaoJornada {
        return VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = data.minusDays(30),
            cargaHorariaDiariaMinutos = jornadaMinutos,
            acrescimoMinutosDiasPontes = acrescimoMinutos
        )
    }

    private fun ponto(hora: String): Ponto {
        val localTime = LocalTime.parse(hora)
        return Ponto(
            empregoId = empregoId,
            dataHora = data.atTime(localTime),
            horaConsiderada = localTime
        )
    }
}
