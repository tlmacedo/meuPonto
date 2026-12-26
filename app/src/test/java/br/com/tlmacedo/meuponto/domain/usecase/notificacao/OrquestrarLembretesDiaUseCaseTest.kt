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
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensEmbutidoProvider
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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

    private var data = LocalDate.of(2026, 5, 5)
    private val zone = ZoneId.of("America/Manaus")
    private var clock = Clock.fixed(Instant.parse("2026-05-05T11:00:00Z"), zone)
    private var catalogo: CatalogoMensagensProvider = CatalogoMensagensEmbutidoProvider
    private val empregoId = 1L

    private val preferenciasRepository = mockk<PreferenciasRepository>()
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val obterResumoDiaCompleto = mockk<ObterResumoDiaCompletoUseCase>()
    private val alarmScheduler = mockk<LembreteAlarmScheduler>(relaxed = true)
    private val workCanceller = mockk<LembreteWorkCanceller>(relaxed = true)
    private val pontoRepository = mockk<PontoRepository>()
    private lateinit var notificacaoRepository: FakeNotificacaoDiaRepository
    private lateinit var useCase: OrquestrarLembretesDiaUseCase

    @Before
    fun setup() {
        notificacaoRepository = FakeNotificacaoDiaRepository()
        every { alarmScheduler.podeAgendarExato() } returns true
        coEvery { pontoRepository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns emptyList()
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

        montarUseCase()
    }

    private fun montarUseCase() {
        useCase = OrquestrarLembretesDiaUseCase(
            preferenciasRepository = preferenciasRepository,
            empregoRepository = empregoRepository,
            obterResumoDiaCompleto = obterResumoDiaCompleto,
            notificacaoDiaRepository = notificacaoRepository,
            pontoRepository = pontoRepository,
            alarmScheduler = alarmScheduler,
            lembreteWorkCanceller = workCanceller,
            selecionarMensagem = SelecionarMensagemNotificacaoUseCase(catalogo),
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

    // ========================================================================
    // INTERJORNADA: início do dia respeita o descanso mínimo entre jornadas
    // ========================================================================

    private data class Agendado(
        val tipo: TipoNotificacaoDia,
        val horario: LocalDateTime,
        val offset: Int,
        val corpo: String
    )

    private val agendados = mutableListOf<Agendado>()

    private fun hojeEm(dia: LocalDate, agoraLocal: String) {
        data = dia
        clock = Clock.fixed(LocalDateTime.parse(agoraLocal).atZone(zone).toInstant(), zone)
        montarUseCase()
        agendados.clear()
        every { alarmScheduler.agendar(any(), any(), any(), any(), any()) } answers {
            agendados += Agendado(
                tipo = firstArg(),
                horario = thirdArg(),
                offset = arg(4),
                corpo = arg<br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada>(3).corpo
            )
        }
    }

    private fun configInicio(
        antes: Int = 0,
        noHorario: Boolean = true,
        depois: Int = 0,
        horaComecaAtivo: Boolean = true
    ) {
        coEvery { preferenciasRepository.obterConfiguracaoNotificacoes(empregoId) } returns ConfiguracaoNotificacoes(
            horaComecaAtivo = horaComecaAtivo,
            entradaAntesMinutos = antes,
            entradaNoHorarioAtivo = noHorario,
            entradaDepoisMinutos = depois,
            horaIntervaloAtivo = false,
            horaRetornarAtivo = false,
            horaIrCasaAtivo = false
        )
    }

    private fun pontoEm(id: Long, dataHora: String, cicloDe: LocalDate? = null): Ponto {
        val dh = LocalDateTime.parse(dataHora)
        return Ponto(
            id = id,
            empregoId = empregoId,
            dataHora = dh,
            horaConsiderada = dh.toLocalTime(),
            data = cicloDe ?: dh.toLocalDate()
        )
    }

    /** Ciclo de 15/10 completo (4 batidas) que termina na saída informada (dataHora real). */
    private fun cicloDe15deOutubro(saidaFinal: String): List<Ponto> = listOf(
        pontoEm(1, "2026-10-15T08:00"),
        pontoEm(2, "2026-10-15T12:00"),
        pontoEm(3, "2026-10-15T13:00"),
        pontoEm(4, saidaFinal, cicloDe = LocalDate.of(2026, 10, 15))
    )

    private fun pontosAnteriores(pontos: List<Ponto>) {
        coEvery {
            pontoRepository.buscarPorEmpregoEPeriodo(empregoId, data.minusDays(3), data.minusDays(1))
        } returns pontos
    }

    private val sextaFeira16 = LocalDate.of(2026, 10, 16)

    private fun catalogoFixo(): CatalogoMensagensProvider = object : CatalogoMensagensProvider {
        override fun candidatas(
            tipo: TipoNotificacaoPonto,
            tom: TomMensagensNotificacao
        ): List<ModeloMensagemNotificacao> {
            fun modelo(corpo: String) = ModeloMensagemNotificacao(
                tipo = tipo,
                titulo = "T-${tipo.name}",
                corpo = corpo,
                severidade = SeveridadeNotificacao.ALERTA,
                acaoPrincipal = AcaoNotificacao.VER_JORNADA,
                id = "fixa_${tipo.name}"
            )
            return when (tipo) {
                TipoNotificacaoPonto.ENTRE_JORNADAS -> listOf(
                    modelo("permitida={proximaEntradaPermitida};restante={tempoRestante};descanso={tempoDescansoEntreJornadas}")
                )

                TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
                TipoNotificacaoPonto.ENTRADA_DEPOIS -> listOf(modelo("entrada={horarioEntrada}"))

                else -> CatalogoMensagensEmbutidoProvider.candidatas(tipo, tom)
            }
        }
    }

    @Test
    fun `caso real saida as 00h33 do ciclo anterior move a serie do inicio para 11h33 e agenda um unico aviso as 08h`() = runTest {
        catalogo = catalogoFixo()
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10, noHorario = true, depois = 5)
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        // Lista agendada (ordem cronológica): 1 aviso sem offsets às 08:00 e a série insistente a partir de 11:33.
        assertThat(agendados.map { Triple(it.tipo, it.horario, it.offset) }).containsExactly(
            Triple(TipoNotificacaoDia.ENTRE_JORNADAS, data.atTime(8, 0), 0),
            Triple(TipoNotificacaoDia.INICIO, data.atTime(11, 33), 0),
            Triple(TipoNotificacaoDia.INICIO, data.atTime(11, 38), 5)
        ).inOrder()

        val aviso = notificacao(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(aviso.tipoMensagem).isEqualTo(TipoNotificacaoPonto.ENTRE_JORNADAS)
        // proximaEntradaPermitida 11:33; restante = 11:33 - 08:00 (hora em que o aviso toca); descanso mínimo 11h.
        assertThat(aviso.mensagem).isEqualTo("permitida=11:33;restante=3h 33min;descanso=11h")

        val inicios = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.INICIO }
        assertThat(inicios.map { it.horario }).containsExactly(data.atTime(11, 33), data.atTime(11, 38)).inOrder()
        assertThat(inicios.map { it.tipoMensagem }).containsExactly(
            TipoNotificacaoPonto.ENTRADA_NO_HORARIO,
            TipoNotificacaoPonto.ENTRADA_DEPOIS
        ).inOrder()
        assertThat(inicios.map { it.mensagem }).containsExactly("entrada=11:33", "entrada=11:33")
        // Nenhum "antes do horário" no dia.
        assertThat(inicios.map { it.tipoMensagem }).doesNotContain(TipoNotificacaoPonto.ENTRADA_ANTES)
    }

    @Test
    fun `saida as 20h do dia anterior ja libera antes das 08h e nada muda`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10, noHorario = true, depois = 5)
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())
        useCase(empregoId = empregoId, data = data)
        val semFuncionalidade = notificacaoRepository.salvas
        val agendadosSem = agendados.toList()

        pontosAnteriores(cicloDe15deOutubro("2026-10-15T20:00"))
        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas).isEqualTo(semFuncionalidade)
        assertThat(agendados.takeLast(agendadosSem.size)).isEqualTo(agendadosSem)
        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendadosSem.map { it.horario }).contains(data.atTime(7, 50))
    }

    @Test
    fun `entrada permitida exatamente no horario normal nao altera nada`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10)
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())
        pontosAnteriores(cicloDe15deOutubro("2026-10-15T21:00")) // 21:00 + 11h = 08:00

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendados.map { it.horario }).contains(data.atTime(7, 50))
    }

    @Test
    fun `sem ponto anterior o comportamento continua o de sempre`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10)
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())
        pontosAnteriores(emptyList())

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendados.map { it.tipo to it.horario }).containsExactly(
            TipoNotificacaoDia.INICIO to data.atTime(7, 50),
            TipoNotificacaoDia.INICIO to data.atTime(8, 0)
        ).inOrder()
    }

    @Test
    fun `ultimo ponto anterior que e entrada sem saida nao ativa a interjornada`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10)
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33").dropLast(1))

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendados.map { it.horario }).contains(data.atTime(8, 0))
        assertThat(agendados.map { it.horario }).doesNotContain(data.atTime(11, 33))
    }

    @Test
    fun `entrada registrada as 11h40 derruba a interjornada e reconstroi o dia a partir dela`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T11:45")
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(pontoEm(10, "2026-10-16T11:40"))
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        val inicio = notificacao(TipoNotificacaoDia.INICIO)
        assertThat(inicio.status).isEqualTo(StatusNotificacaoDia.CANCELADA)
        assertThat(inicio.motivo).isEqualTo("Jornada já iniciada")
        // Intervalo previsto = 12:00 ideal + 3h40 de atraso na entrada = 15:40.
        val intervalo = notificacao(TipoNotificacaoDia.INTERVALO)
        assertThat(intervalo.horario).isEqualTo(data.atTime(15, 40))
        assertThat(agendados.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendados.filter { it.tipo == TipoNotificacaoDia.INICIO }).isEmpty()
    }

    @Test
    fun `entrada antes da permitida nao gera aviso extra e cancela os alarmes de inicio`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T10:05")
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(
            pontos = listOf(pontoEm(10, "2026-10-16T10:00"))
        )

        useCase(empregoId = empregoId, data = data)

        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(agendados.map { it.tipo }).containsNoneOf(
            TipoNotificacaoDia.INICIO,
            TipoNotificacaoDia.ENTRE_JORNADAS
        )
        // O orquestrador sempre limpa os alarmes antigos antes de reagendar.
        verify { alarmScheduler.cancelarTodos() }
    }

    @Test
    fun `relogio as 12h nao agenda o aviso das 08h nem a serie das 11h33 mas mantem offsets futuros`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T12:00")
        configInicio(antes = 10, noHorario = true, depois = 120)
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados.map { it.tipo to it.horario }).containsExactly(
            TipoNotificacaoDia.INICIO to data.atTime(13, 33)
        )
        assertThat(notificacao(TipoNotificacaoDia.ENTRE_JORNADAS).status).isEqualTo(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(notificacao(TipoNotificacaoDia.ENTRE_JORNADAS).motivo).isEqualTo("Horário já passou")
        val inicios = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.INICIO }
        assertThat(inicios.map { it.horario to it.status }).containsExactly(
            data.atTime(11, 33) to StatusNotificacaoDia.INDISPONIVEL,
            data.atTime(13, 33) to StatusNotificacaoDia.AGENDADA
        ).inOrder()
    }

    @Test
    fun `horaComecaAtivo desligado nao gera aviso de inicio nem de interjornada`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10, depois = 5, horaComecaAtivo = false)
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados).isEmpty()
        assertThat(notificacaoRepository.salvas.map { it.tipo }).doesNotContain(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(
            notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.INICIO }
                .map { it.status }.toSet()
        ).containsExactly(StatusNotificacaoDia.INDISPONIVEL)
    }

    @Test
    fun `dia bloqueado por folga continua bloqueado mesmo com interjornada aplicavel`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList(), diaUtil = false)

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados).isEmpty()
        assertThat(notificacaoRepository.salvas).hasSize(TipoNotificacaoDia.entries.size)
        assertThat(notificacaoRepository.salvas.map { it.status }.toSet())
            .containsExactly(StatusNotificacaoDia.INDISPONIVEL)
    }

    @Test
    fun `usa o intervalo minimo de interjornada da versao em vigor e nao fixo 660`() = runTest {
        catalogo = catalogoFixo()
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio()
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns
            resumo(pontos = emptyList(), interjornadaMinutos = 600)

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados.map { it.tipo to it.horario }).containsExactly(
            TipoNotificacaoDia.ENTRE_JORNADAS to data.atTime(8, 0),
            TipoNotificacaoDia.INICIO to data.atTime(10, 33)
        ).inOrder()
        assertThat(notificacao(TipoNotificacaoDia.ENTRE_JORNADAS).mensagem)
            .isEqualTo("permitida=10:33;restante=2h 33min;descanso=10h")
    }

    @Test
    fun `saida do ciclo anterior depois do inicio normal move a serie para 19h30`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T08:35")
        configInicio(antes = 10, noHorario = true, depois = 60)
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T08:30"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados.map { it.tipo to it.horario }).containsExactly(
            TipoNotificacaoDia.INICIO to data.atTime(19, 30),
            TipoNotificacaoDia.INICIO to data.atTime(20, 30)
        ).inOrder()
        val aviso = notificacao(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(aviso.status).isEqualTo(StatusNotificacaoDia.INDISPONIVEL)
        assertThat(aviso.motivo).isEqualTo("Horário já passou")
        val inicios = notificacaoRepository.salvas.filter { it.tipo == TipoNotificacaoDia.INICIO }
        assertThat(inicios.map { it.horario }).containsExactly(
            data.atTime(19, 30), data.atTime(20, 30)
        ).inOrder()
    }

    @Test
    fun `config so com antes mantem ao menos o lembrete no horario permitido`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio(antes = 10, noHorario = false, depois = 0)
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        assertThat(agendados.map { Triple(it.tipo, it.horario, it.offset) }).containsExactly(
            Triple(TipoNotificacaoDia.ENTRE_JORNADAS, data.atTime(8, 0), 0),
            Triple(TipoNotificacaoDia.INICIO, data.atTime(11, 33), 0)
        ).inOrder()
    }

    @get:org.junit.Rule
    val pasta = org.junit.rules.TemporaryFolder()

    @Test
    fun `mensagem do catalogo remoto vence a embutida para ENTRE_JORNADAS`() = runTest {
        val json = """{"schemaVersion":1,"items":[{"id":"entre_jornadas_remota_1","tipo":"ENTRE_JORNADAS",
            "tom":"SERIO","severidade":"ALERTA","titulo":"Descanso remoto",
            "corpo":"Remota: so depois das {proximaEntradaPermitida}.","acaoPrincipal":"VER_JORNADA"}]}"""
        val remoto = br.com.tlmacedo.meuponto.data.notificacao.CatalogoMensagensRemoto(
            diretorio = java.io.File(pasta.root, "notificacoes"),
            fetcher = object : br.com.tlmacedo.meuponto.data.notificacao.CatalogoHttpFetcher {
                override fun buscar(url: String, etag: String?) =
                    br.com.tlmacedo.meuponto.data.notificacao.RespostaCatalogo.Corpo(json, null)
            },
            manifestUrl = "https://exemplo.test/mensagens.json",
            versionCode = 38
        )
        remoto.sincronizar(forcar = true)
        catalogo = remoto
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio()
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        val aviso = notificacao(TipoNotificacaoDia.ENTRE_JORNADAS)
        assertThat(aviso.titulo).isEqualTo("Descanso remoto")
        assertThat(aviso.mensagem).isEqualTo("Remota: so depois das 11:33.")
        assertThat(aviso.tipoMensagem).isEqualTo(TipoNotificacaoPonto.ENTRE_JORNADAS)
        assertThat(agendados.first { it.tipo == TipoNotificacaoDia.ENTRE_JORNADAS }.corpo)
            .isEqualTo("Remota: so depois das 11:33.")
    }

    @Test
    fun `sem mensagem remota o aviso usa a reserva embutida de ENTRE_JORNADAS`() = runTest {
        hojeEm(sextaFeira16, "2026-10-16T06:00")
        configInicio()
        pontosAnteriores(cicloDe15deOutubro("2026-10-16T00:33"))
        coEvery { obterResumoDiaCompleto(empregoId, data) } returns resumo(pontos = emptyList())

        useCase(empregoId = empregoId, data = data)

        val aviso = notificacao(TipoNotificacaoDia.ENTRE_JORNADAS)
        val titulosEmbutidos = br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
            .porTipo(TipoNotificacaoPonto.ENTRE_JORNADAS).map { it.titulo }
        assertThat(titulosEmbutidos).contains(aviso.titulo)
        assertThat(aviso.mensagem).doesNotContain("{")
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
        tipoAusencia: TipoAusencia? = null,
        interjornadaMinutos: Int = 660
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
            intervaloMinimoInterjornadaMinutos = interjornadaMinutos,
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
        override suspend fun limparTudo() = Unit

        var salvas: List<NotificacaoDia> = emptyList()

        override fun observar(data: LocalDate): Flow<List<NotificacaoDia>> = flowOf(salvas)

        override suspend fun listar(data: LocalDate): List<NotificacaoDia> = salvas

        override suspend fun salvar(data: LocalDate, notificacoes: List<NotificacaoDia>) {
            salvas = notificacoes
        }
    }
}
