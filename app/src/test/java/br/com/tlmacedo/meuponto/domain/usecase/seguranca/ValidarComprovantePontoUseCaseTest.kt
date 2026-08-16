package br.com.tlmacedo.meuponto.domain.usecase.seguranca

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ValidarComprovantePontoUseCaseTest {

    private val useCase = ValidarComprovantePontoUseCase()

    private fun criarContexto(cnpjEmpresa: String? = "12345678000199"): ContextoJornadaDia {
        val emprego = Emprego(id = 1, nome = "Empresa Teste", cnpj = cnpjEmpresa)
        return ContextoJornadaDia(
            empregoId = 1,
            data = LocalDate.of(2026, 8, 1),
            diaSemana = DiaSemana.SEGUNDA,
            emprego = emprego,
            configuracaoEmprego = ConfiguracaoEmprego(empregoId = 1),
            versaoJornada = VersaoJornada(empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1)),
            horarioDiaSemana = null,
            jornadaDoDiaMinutos = 480,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = 60,
            toleranciaVoltaIntervaloMinutos = 5,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = 600,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = false,
            toleranciaAplicadaPrimeiroIntervalo = true,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = null,
            voltaIntervaloIdeal = null,
            saidaIdeal = LocalTime.of(17, 0)
        )
    }

    private fun criarPonto(hora: LocalTime) = Ponto(
        id = 1,
        empregoId = 1,
        dataHora = LocalDateTime.of(2026, 8, 1, hora.hour, hora.minute),
        horaConsiderada = hora
    )

    @Test
    fun `invoke deve retornar DUPLICADO quando OCR sinaliza NSR ja usado`() {
        val resultado = useCase(
            ponto = criarPonto(LocalTime.of(8, 0)),
            ocrResult = PontoOcrResult(isDuplicado = true),
            contexto = criarContexto()
        )

        assertThat(resultado.status).isEqualTo(ValidarComprovantePontoUseCase.StatusValidacao.DUPLICADO)
    }

    @Test
    fun `invoke deve retornar DIVERGENTE quando CNPJ do comprovante nao bate com o da empresa`() {
        val resultado = useCase(
            ponto = criarPonto(LocalTime.of(8, 0)),
            ocrResult = PontoOcrResult(cnpj = "00000000000000", nsr = "123"),
            contexto = criarContexto(cnpjEmpresa = "12345678000199")
        )

        assertThat(resultado.status).isEqualTo(ValidarComprovantePontoUseCase.StatusValidacao.DIVERGENTE)
        assertThat(resultado.divergencias).isNotEmpty()
    }

    @Test
    fun `invoke deve retornar DIVERGENTE quando hora do comprovante diverge mais de 2 minutos`() {
        val resultado = useCase(
            ponto = criarPonto(LocalTime.of(8, 0)),
            ocrResult = PontoOcrResult(hora = LocalTime.of(8, 10), nsr = "123"),
            contexto = criarContexto()
        )

        assertThat(resultado.status).isEqualTo(ValidarComprovantePontoUseCase.StatusValidacao.DIVERGENTE)
    }

    @Test
    fun `invoke deve retornar OCR_INCONCLUSIVO quando nsr nao foi extraido`() {
        val resultado = useCase(
            ponto = criarPonto(LocalTime.of(8, 0)),
            ocrResult = PontoOcrResult(hora = LocalTime.of(8, 0), nsr = null),
            contexto = criarContexto()
        )

        assertThat(resultado.status).isEqualTo(ValidarComprovantePontoUseCase.StatusValidacao.OCR_INCONCLUSIVO)
    }

    @Test
    fun `invoke deve retornar VALIDADO quando tudo confere`() {
        val resultado = useCase(
            ponto = criarPonto(LocalTime.of(8, 0)),
            ocrResult = PontoOcrResult(
                cnpj = "12345678000199",
                hora = LocalTime.of(8, 1),
                nsr = "123"
            ),
            contexto = criarContexto(cnpjEmpresa = "12345678000199")
        )

        assertThat(resultado.status).isEqualTo(ValidarComprovantePontoUseCase.StatusValidacao.VALIDADO)
        assertThat(resultado.divergencias).isEmpty()
    }
}
