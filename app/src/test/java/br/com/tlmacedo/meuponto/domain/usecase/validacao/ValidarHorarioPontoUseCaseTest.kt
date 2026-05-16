package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ValidarHorarioPontoUseCaseTest {

    private val useCase = ValidarHorarioPontoUseCase()
    private val data = LocalDate.of(2026, 5, 5)
    private val agora = LocalDateTime.of(data, LocalTime.of(9, 0))

    private fun ponto(hora: LocalDateTime): Ponto = Ponto(
        empregoId = 1L,
        dataHora = hora,
        horaConsiderada = hora.toLocalTime()
    )

    private fun horario(
        entrada: LocalTime = LocalTime.of(8, 0),
        saida: LocalTime = LocalTime.of(17, 0)
    ) = HorarioDiaSemana(
        empregoId = 1L,
        diaSemana = DiaSemana.SEGUNDA,
        entradaIdeal = entrada,
        saidaIdeal = saida
    )

    @Test
    fun `deve ser valido quando ponto e no presente dentro da tolerancia`() {
        val p = ponto(agora.minusMinutes(30))
        val resultado = useCase(p, dataHoraAtual = agora)
        assertTrue(resultado.isValido)
        assertFalse(resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.REGISTRO_NO_FUTURO })
    }

    @Test
    fun `deve detectar REGISTRO_NO_FUTURO quando ponto e mais de 5 minutos no futuro`() {
        val p = ponto(agora.plusMinutes(10))
        val resultado = useCase(p, dataHoraAtual = agora)
        assertTrue(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.REGISTRO_NO_FUTURO }
        )
    }

    @Test
    fun `nao deve detectar REGISTRO_NO_FUTURO quando ponto e exatamente 5 minutos adiante`() {
        val p = ponto(agora.plusMinutes(5))
        val resultado = useCase(p, dataHoraAtual = agora)
        assertFalse(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.REGISTRO_NO_FUTURO }
        )
    }

    @Test
    fun `deve detectar REGISTRO_RETROATIVO quando ponto tem mais de 7 dias`() {
        val pontoAntigo = ponto(agora.minusDays(8))
        val resultado = useCase(pontoAntigo, dataHoraAtual = agora)
        assertTrue(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.REGISTRO_RETROATIVO }
        )
    }

    @Test
    fun `nao deve detectar REGISTRO_RETROATIVO para ponto de 7 dias atras ou menos`() {
        val p = ponto(agora.minusDays(7))
        val resultado = useCase(p, dataHoraAtual = agora)
        assertFalse(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.REGISTRO_RETROATIVO }
        )
    }

    @Test
    fun `deve detectar FORA_HORARIO_ESPERADO quando diferenca excede 60 minutos`() {
        val entradaIdeal = LocalTime.of(8, 0)
        val p = ponto(LocalDateTime.of(data, LocalTime.of(10, 5)))
        val resultado = useCase(p, horarioEsperado = horario(entrada = entradaIdeal), dataHoraAtual = agora.plusHours(3))
        assertTrue(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.FORA_HORARIO_ESPERADO }
        )
    }

    @Test
    fun `nao deve detectar FORA_HORARIO_ESPERADO quando diferenca e menor ou igual a 60 minutos`() {
        val entradaIdeal = LocalTime.of(8, 0)
        val p = ponto(LocalDateTime.of(data, LocalTime.of(8, 45)))
        val resultado = useCase(p, horarioEsperado = horario(entrada = entradaIdeal), dataHoraAtual = agora)
        assertFalse(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.FORA_HORARIO_ESPERADO }
        )
    }

    @Test
    fun `nao deve validar horario esperado quando horarioEsperado e null`() {
        val p = ponto(LocalDateTime.of(data, LocalTime.of(10, 5)))
        val resultado = useCase(p, horarioEsperado = null, dataHoraAtual = agora)
        assertFalse(
            resultado.inconsistencias.any { it.inconsistencia == Inconsistencia.FORA_HORARIO_ESPERADO }
        )
    }

    // ── validarIntervalo ───────────────────────────────────────────────────

    @Test
    fun `validarIntervalo deve detectar INTERVALO_ALMOCO_INSUFICIENTE quando intervalo e curto`() {
        val horario = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.SEGUNDA,
            intervaloMinimoMinutos = 60
        )
        val saida = ponto(LocalDateTime.of(data, LocalTime.of(12, 0)))
        val volta = ponto(LocalDateTime.of(data, LocalTime.of(12, 30)))

        val inconsistencias = useCase.validarIntervalo(saida, volta, horario)
        assertTrue(inconsistencias.any { it.inconsistencia == Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE })
    }

    @Test
    fun `validarIntervalo deve retornar vazio quando intervalo e suficiente`() {
        val horario = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.SEGUNDA,
            intervaloMinimoMinutos = 60,
            toleranciaIntervaloMaisMinutos = 0
        )
        val saida = ponto(LocalDateTime.of(data, LocalTime.of(12, 0)))
        val volta = ponto(LocalDateTime.of(data, LocalTime.of(13, 0)))

        val inconsistencias = useCase.validarIntervalo(saida, volta, horario)
        assertFalse(inconsistencias.any { it.inconsistencia == Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE })
    }

    @Test
    fun `validarIntervalo deve detectar INTERVALO_MUITO_LONGO quando tolerancia e configurada`() {
        val horario = HorarioDiaSemana(
            empregoId = 1L,
            diaSemana = DiaSemana.SEGUNDA,
            intervaloMinimoMinutos = 60,
            toleranciaIntervaloMaisMinutos = 30
        )
        val saida = ponto(LocalDateTime.of(data, LocalTime.of(12, 0)))
        val volta = ponto(LocalDateTime.of(data, LocalTime.of(14, 0)))

        val inconsistencias = useCase.validarIntervalo(saida, volta, horario)
        assertTrue(inconsistencias.any { it.inconsistencia == Inconsistencia.INTERVALO_MUITO_LONGO })
    }

    // ── validarIntervaloInterjornada ───────────────────────────────────────

    @Test
    fun `validarIntervaloInterjornada deve retornar inconsistencia quando intervalo e insuficiente`() {
        val versao = VersaoJornada(
            empregoId = 1L,
            dataInicio = LocalDate.of(2026, 1, 1),
            intervaloMinimoInterjornadaMinutos = 660
        )
        val ultimaSaida = ponto(LocalDateTime.of(data.minusDays(1), LocalTime.of(22, 0)))
        val primeiraEntrada = ponto(LocalDateTime.of(data, LocalTime.of(6, 0)))

        val inconsistencia = useCase.validarIntervaloInterjornada(ultimaSaida, primeiraEntrada, versao)
        assertNotNull(inconsistencia)
        assertTrue(inconsistencia!!.inconsistencia == Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE)
    }

    @Test
    fun `validarIntervaloInterjornada deve retornar null quando intervalo e suficiente`() {
        val versao = VersaoJornada(
            empregoId = 1L,
            dataInicio = LocalDate.of(2026, 1, 1),
            intervaloMinimoInterjornadaMinutos = 660
        )
        val ultimaSaida = ponto(LocalDateTime.of(data.minusDays(1), LocalTime.of(18, 0)))
        val primeiraEntrada = ponto(LocalDateTime.of(data, LocalTime.of(8, 0)))

        val inconsistencia = useCase.validarIntervaloInterjornada(ultimaSaida, primeiraEntrada, versao)
        assertNull(inconsistencia)
    }
}
