package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class OrquestrarLembretesDiaUseCaseTest {

    private val data = LocalDate.of(2026, 5, 5)
    private val zone = ZoneId.of("America/Manaus")
    private val clock = Clock.fixed(Instant.parse("2026-05-05T11:00:00Z"), zone)
    private val empregoId = 1L

    private val preferenciasRepository = mockk<PreferenciasRepository>()
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val obterResumoDiaCompleto = mockk<ObterResumoDiaCompletoUseCase>()
    private val alarmScheduler = mockk<LembreteAlarmScheduler>(relaxed = true)
    private val workCanceller = mockk<LembreteWorkCanceller>(relaxed = true)
    private lateinit var notificacaoRepository: FakeNotificacaoDiaRepository
    private lateinit var useCase: OrquestrarLembretesDiaUseCase

    @Before
    fun setup() {
        notificacaoRepository = FakeNotificacaoDiaRepository()
        every { alarmScheduler.podeAgendarExato() } returns true
        coEvery { preferenciasRepository.isNotificacoesHabilitadas() } returns true
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns empregoId
        coEvery { preferenciasRepository.obterApelidoUsuario() } returns "Thiago"
        coEvery { preferenciasRepository.obterTomMensagensNotificacao() } returns TomMensagensNotificacao.MISTURAR
        coEvery { preferenciasRepository.obterConfiguracaoNotificacoes(empregoId) } returns ConfiguracaoNotificacoes(
            horaComecaAtivo = true,
            horaIntervaloAtivo = true,
            horaRetornarAtivo = true,
            retornoAntesMinutos = 10,
            retornoDepoisMinutos = 10,
            horaIrCasaAtivo = true,
            saidaAntesMinutos = 10,
            saidaDepoisMinutos = 10
        )

        useCase = OrquestrarLembretesDiaUseCase(
            preferenciasRepository = preferenciasRepository,
            empregoRepository = empregoRepository,
            obterResumoDiaCompleto = obterResumoDiaCompleto,
            notificacaoDiaRepository = notificacaoRepository,
            alarmScheduler = alarmScheduler,
            lembreteWorkCanceller = workCanceller,
            selecionarMensagem = SelecionarMensagemNotificacaoUseCase(br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensEmbutidoProvider),
            clock = clock
        )
    }

    @Test
    fun `sem pontos agenda inicio no horario exato da jornada`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        val inicio = notificacao(TipoNotificacaoDia.INICIO)
        assertThat(inicio.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(inicio.horario).isEqualTo(data.atTime(8, 0))
        assertThat(inicio.tipoMensagem).isEqualTo(TipoNotificacaoPonto.ENTRADA_NO_HORARIO)
        assertThat(inicio.mensagem).contains("08:00")
    }

    @Test
    fun `entrada com antes no horario e depois gera tipos detalhados distintos`() = runTest {
        coEvery { preferenciasRepository.obterConfiguracaoNotificacoes(empregoId) } returns ConfiguracaoNotificacoes(
            horaComecaAtivo = true,
            entradaAntesMinutos = 10,
            entradaNoHorarioAtivo = true,
            entradaDepoisMinutos = 5,
            horaIntervaloAtivo = false,
            horaRetornarAtivo = false,
            horaIrCasaAtivo = false
        )
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        val inicios = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.INICIO }
        assertThat(inicios.map { it.horario }).containsExactly(
            data.atTime(7, 50),
            data.atTime(8, 0),
            data.atTime(8, 5)
        ).inOrder()
        assertThat(inicios.map { it.tipoMensagem }).containsExactly(
            TipoNotificacaoPonto.ENTRADA_ANTES,
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            TipoNotificacaoPonto.ENTRADA_DEPOIS
        ).inOrder()
    }

    @Test
    fun `entrada as 08h20 agenda intervalo as 12h20 e cancela inicio`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:20"))
        )

        useCase(empregoId = empregoId, data = data)

        val inicio = notificacao(TipoNotificacaoDia.INICIO)
        val intervalo = notificacao(TipoNotificacaoDia.INTERVALO)

        assertThat(inicio.status).isEqualTo(StatusNotificacaoDia.CANCELADA)
        assertThat(intervalo.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(intervalo.horario).isEqualTo(data.atTime(12, 20))
        assertThat(intervalo.tipoMensagem).isEqualTo(TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO)
        assertThat(intervalo.acoes).isNotEmpty()
    }

    @Test
    fun `saida para almoco as 12h30 agenda retornos com offsets`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:20"), ponto("12:30"))
        )

        useCase(empregoId = empregoId, data = data)

        val retornos = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.RETORNO }
        assertThat(retornos).hasSize(3) // -10, 0, +10 (assumindo config padrao do setup)

        println("\n--- Mensagens de Retorno ---")
        retornos.forEach {
            println("Horario: ${it.horario?.toLocalTime()} | Msg: ${it.mensagem}")
        }

        assertThat(retornos.map { it.tipoMensagem }).containsExactly(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS
        ).inOrder()
    }

    @Test
    fun `saida curta fora do horario de almoco agenda retorno da pausa atual`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("09:00"))
        )

        useCase(empregoId = empregoId, data = data)

        val retornos = notificacaoRepository.salvas.filter {
            it.tipo == TipoNotificacaoDia.RETORNO
        }

        assertThat(retornos).hasSize(3)
        assertThat(retornos.map { it.status }).containsExactly(
            StatusNotificacaoDia.AGENDADA,
            StatusNotificacaoDia.AGENDADA,
            StatusNotificacaoDia.AGENDADA
        ).inOrder()
        assertThat(retornos.map { it.horario }).containsExactly(
            data.atTime(9, 50),
            data.atTime(10, 0),
            data.atTime(10, 10)
        ).inOrder()
        assertThat(retornos.map { it.tipoMensagem }).containsExactly(
            TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES,
            TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO,
            TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS
        ).inOrder()
    }

    @Test
    fun `retorno de saida curta mantem almoco e saida final recalculados`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("09:00"), ponto("09:20"))
        )

        useCase(empregoId = empregoId, data = data)

        val intervalo = notificacao(TipoNotificacaoDia.INTERVALO)
        val saida = notificacaoRepository.salvas.first {
            it.tipo == TipoNotificacaoDia.SAIDA &&
                    it.tipoMensagem == TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO
        }

        assertThat(intervalo.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(intervalo.horario).isEqualTo(data.atTime(12, 0))
        assertThat(saida.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(saida.horario).isEqualTo(data.atTime(16, 32))
    }

    @Test
    fun `volta do almoco as 14h00 agenda saidas com offsets`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("12:00"), ponto("13:00"))
        )
        // Jornada de 492 min (8h12). Saida base: 08:00 + 8h12 + 1h = 17:12

        useCase(empregoId = empregoId, data = data)

        val saidas = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.SAIDA }
        assertThat(saidas).hasSize(3)

        println("\n--- Mensagens de Saída ---")
        saidas.forEach {
            println("Horario: ${it.horario?.toLocalTime()} | Msg: ${it.mensagem}")
        }

        // Config setup tem 10 min de antecedência
        assertThat(saidas.map { it.tipoMensagem }).containsExactly(
            TipoNotificacaoPonto.SAIDA_CASA_ANTES,
            TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO,
            TipoNotificacaoPonto.SAIDA_CASA_DEPOIS
        ).inOrder()
    }

    @Test
    fun `volta do almoco dentro da tolerancia usa almoco minimo para saida`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(
                ponto("08:20"),
                ponto("13:00"),
                ponto("14:18", horaConsiderada = "14:00")
            ),
            toleranciaIntervaloMinutos = 20
        )

        useCase(empregoId = empregoId, data = data)

        val saida = notificacao(TipoNotificacaoDia.SAIDA)
        assertThat(saida.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(saida.horario).isEqualTo(data.atTime(17, 22))
    }

    @Test
    fun `retorno usa hora considerada persistida para calcular saida`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(
                ponto("08:00"),
                ponto("12:00"),
                ponto("13:05", horaConsiderada = "13:00")
            ),
            toleranciaIntervaloMinutos = 10
        )

        useCase(empregoId = empregoId, data = data)

        val saida = notificacaoRepository.salvas.first {
            it.tipo == TipoNotificacaoDia.SAIDA &&
                    it.tipoMensagem == TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO
        }
        assertThat(saida.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(saida.horario).isEqualTo(data.atTime(17, 12))
    }

    @Test
    fun `volta do almoco fora da tolerancia usa almoco real para saida`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:30"), ponto("13:00"), ponto("14:30")),
            toleranciaIntervaloMinutos = 20
        )

        useCase(empregoId = empregoId, data = data)

        val saida = notificacao(TipoNotificacaoDia.SAIDA)
        assertThat(saida.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(saida.horario).isEqualTo(data.atTime(18, 2))
    }

    @Test
    fun `dia sem jornada util nao agenda lembretes mesmo com ponto`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00")),
            diaUtil = false
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas).hasSize(TipoNotificacaoDia.entries.size)
        assertThat(notificacaoRepository.salvas.map { it.status }.distinct())
            .containsExactly(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(notificacaoRepository.salvas.map { it.motivo }.distinct())
            .containsExactly("Lembretes bloqueados: folga")
    }

    @Test
    fun `dia com falta injustificada nao agenda lembretes mesmo com jornada normal`() = runTest {
        // CHM-20260602-6826BB56: falta injustificada mantém a jornada cheia
        // (débito integral no banco), então cargaHorariaEfetivaMinutos > 0 e
        // isDiaUtil = true - só o branch explícito de falta injustificada bloqueia.
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = emptyList(),
            tipoAusencia = TipoAusencia.Falta.Injustificada
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas).hasSize(TipoNotificacaoDia.entries.size)
        assertThat(notificacaoRepository.salvas.map { it.status }.distinct())
            .containsExactly(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(notificacaoRepository.salvas.map { it.motivo }.distinct())
            .containsExactly("Lembretes bloqueados: falta injustificada")
    }

    @Test
    fun `dia com compensacao de banco nao agenda lembretes`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = emptyList(),
            tipoAusencia = TipoAusencia.CompensacaoBanco
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas).hasSize(TipoNotificacaoDia.entries.size)
        assertThat(notificacaoRepository.salvas.map { it.status }.distinct())
            .containsExactly(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(notificacaoRepository.salvas.map { it.motivo }.distinct())
            .containsExactly("Lembretes bloqueados: compensação de banco de horas")
    }

    @Test
    fun `dia com atestado nao agenda lembretes`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = emptyList(),
            tipoAusencia = TipoAusencia.Atestado
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.motivo }.distinct())
            .containsExactly("Lembretes bloqueados: ausência por atestado")
    }

    @Test
    fun `saida final cancela lembrete de saida pendente`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:20"), ponto("13:00"), ponto("14:18"), ponto("17:00"))
        )

        useCase(empregoId = empregoId, data = data)

        val saida = notificacao(TipoNotificacaoDia.SAIDA)
        assertThat(saida.status).isEqualTo(StatusNotificacaoDia.CANCELADA)
        assertThat(saida.motivo).isEqualTo("Saída final já registrada")
    }

    @Test
    fun `permissao de alarme exato negada marca agendamentos como indisponiveis`() = runTest {
        every { alarmScheduler.podeAgendarExato() } returns false
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        val inicio = notificacao(TipoNotificacaoDia.INICIO)
        assertThat(inicio.status).isEqualTo(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(inicio.motivo).isEqualTo("Permissão de alarme exato indisponível")
    }

    @Test
    fun `notificacoes globais desligadas deixam tudo indisponivel`() = runTest {
        coEvery { preferenciasRepository.isNotificacoesHabilitadas() } returns false

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas).hasSize(TipoNotificacaoDia.entries.size)
        assertThat(notificacaoRepository.salvas.map { it.motivo }.distinct())
            .containsExactly("Notificações desativadas")
    }

    @Test
    fun `turno maximo com entrada aberta agenda alerta com antecedencia`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"))
        )

        useCase(empregoId = empregoId, data = data)

        val turno = notificacao(TipoNotificacaoDia.TURNO_MAXIMO)
        assertThat(turno.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(turno.horario).isEqualTo(data.atTime(13, 40))
        assertThat(turno.tipoMensagem).isEqualTo(TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO)
    }

    @Test
    fun `turno maximo cancela quando saida acontece antes do alerta`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("13:30"))
        )

        useCase(empregoId = empregoId, data = data)

        val turno = notificacao(TipoNotificacaoDia.TURNO_MAXIMO)
        assertThat(turno.status).isEqualTo(StatusNotificacaoDia.CANCELADA)
        assertThat(turno.motivo).isEqualTo("Turno já encerrado antes do alerta")
    }

    @Test
    fun `jornada maxima com turnos fechados e ultima entrada aberta agenda alerta`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("12:00"), ponto("14:00")),
            jornadaMaximaMinutos = 600
        )

        useCase(empregoId = empregoId, data = data)

        val jornada = notificacao(TipoNotificacaoDia.JORNADA_MAXIMA)
        assertThat(jornada.status).isEqualTo(StatusNotificacaoDia.AGENDADA)
        assertThat(jornada.horario).isEqualTo(data.atTime(19, 40))
        assertThat(jornada.tipoMensagem).isEqualTo(TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA)
    }

    @Test
    fun `jornada maxima cancela quando saida final acontece antes do alerta`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("12:00"), ponto("14:00"), ponto("19:30")),
            jornadaMaximaMinutos = 600
        )

        useCase(empregoId = empregoId, data = data)

        val jornada = notificacao(TipoNotificacaoDia.JORNADA_MAXIMA)
        assertThat(jornada.status).isEqualTo(StatusNotificacaoDia.CANCELADA)
        assertThat(jornada.motivo).isEqualTo("Jornada encerrada antes do alerta")
    }

    @Test
    fun `jornada maxima nao agenda quando trabalho anterior ja alcancou o limite`() = runTest {
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(ponto("08:00"), ponto("18:00"), ponto("18:30")),
            jornadaMaximaMinutos = 600
        )

        useCase(empregoId = empregoId, data = data)

        val jornada = notificacao(TipoNotificacaoDia.JORNADA_MAXIMA)
        assertThat(jornada.status).isEqualTo(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(jornada.motivo).isEqualTo("Jornada máxima já alcançada")
    }

    private fun notificacao(tipo: TipoNotificacaoDia): NotificacaoDia =
        notificacaoRepository.salvas.first { it.tipo == tipo }

    private fun ponto(hora: String, horaConsiderada: String = hora): Ponto {
        val localTime = LocalTime.parse(hora)
        val localTimeConsiderada = LocalTime.parse(horaConsiderada)
        return Ponto(
            empregoId = empregoId,
            dataHora = LocalDateTime.of(data, localTime),
            horaConsiderada = localTimeConsiderada
        )
    }

    private fun resumo(
        pontos: List<Ponto>,
        diaUtil: Boolean = true,
        jornadaMinutos: Int = 492,
        jornadaMaximaMinutos: Int = 600,
        intervaloMinimoMinutos: Int = 60,
        toleranciaIntervaloMinutos: Int = 20,
        tipoAusencia: TipoAusencia? = null
    ): ResumoDiaCompleto {
        val horario = HorarioDiaSemana(
            id = 1L,
            empregoId = empregoId,
            versaoJornadaId = 1L,
            diaSemana = DiaSemana.TERCA,
            ativo = diaUtil,
            cargaHorariaMinutos = if (diaUtil) jornadaMinutos else 0,
            entradaIdeal = LocalTime.of(8, 0),
            saidaIntervaloIdeal = LocalTime.of(12, 0),
            voltaIntervaloIdeal = LocalTime.of(13, 0),
            saidaIdeal = LocalTime.of(17, 12),
            intervaloMinimoMinutos = intervaloMinimoMinutos
        )
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = data.minusDays(30),
            jornadaMaximaDiariaMinutos = jornadaMaximaMinutos,
            intervaloMinimoAlmocoMinutos = intervaloMinimoMinutos,
            toleranciaRetornoIntervaloMinutos = toleranciaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            cargaHorariaDiariaMinutos = jornadaMinutos
        )
        val contexto = ContextoJornadaDia(
            empregoId = empregoId,
            data = data,
            diaSemana = DiaSemana.TERCA,
            emprego = Emprego(id = empregoId, nome = "Empresa"),
            configuracaoEmprego = mockk<ConfiguracaoEmprego>(relaxed = true),
            versaoJornada = versao,
            horarioDiaSemana = horario,
            jornadaDoDiaMinutos = if (diaUtil) jornadaMinutos else 0,
            acrescimoDiasPontesMinutos = 0,
            intervaloMinimoMinutos = intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = toleranciaIntervaloMinutos,
            turnoMaximoMinutos = 360,
            jornadaMaximaDiariaMinutos = jornadaMaximaMinutos,
            intervaloMinimoInterjornadaMinutos = 660,
            excedenteJornadaNaoContabilizaBanco = versao.excedenteJornadaNaoContabilizaBanco,
            toleranciaAplicadaPrimeiroIntervalo = versao.toleranciaAplicadaPrimeiroIntervalo,
            entradaIdeal = horario.entradaIdeal,
            saidaIntervaloIdeal = horario.saidaIntervaloIdeal,
            voltaIntervaloIdeal = horario.voltaIntervaloIdeal,
            saidaIdeal = horario.saidaIdeal
        )
        return ResumoDiaCompleto(
            data = data,
            resumoDia = ResumoDia(
                data = data,
                jornadaPrevistaMinutos = if (diaUtil) jornadaMinutos else 0,
                intervaloPrevistoMinutos = intervaloMinimoMinutos,
                toleranciaIntervaloMinutos = toleranciaIntervaloMinutos,
                tipoAusencia = tipoAusencia
            ),
            pontos = pontos,
            horarioDiaSemana = horario,
            contextoJornadaDia = contexto
        )
    }

    private class FakeNotificacaoDiaRepository : NotificacaoDiaRepository {
        var salvas: List<NotificacaoDia> = emptyList()

        override fun observar(data: LocalDate): Flow<List<NotificacaoDia>> = flowOf(salvas)

        override suspend fun listar(data: LocalDate): List<NotificacaoDia> = salvas

        override suspend fun salvar(data: LocalDate, notificacoes: List<NotificacaoDia>) {
            salvas = notificacoes
        }
    }
}
