package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import android.app.NotificationManager
import android.content.Context
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class NotificacoesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>()
    private val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    private val agendarLembretesUseCase = mockk<AgendarLembretesUseCase>(relaxed = true)
    private val alarmScheduler = mockk<LembreteAlarmScheduler>()
    private val context = mockk<Context>()
    private val notificationManager = mockk<NotificationManager>()

    private val notificacoesFlow = MutableStateFlow(true)
    private val configFlow = MutableStateFlow(ConfiguracaoNotificacoes())
    private val vibracaoFlow = MutableStateFlow(true)
    private val somFlow = MutableStateFlow(true)
    private val empregoFlow = MutableStateFlow<Emprego?>(
        Emprego(
            id = 1L,
            nome = "Meu Ponto",
            apelido = "Meu Ponto"
        )
    )

    private lateinit var viewModel: NotificacoesViewModel

    @Before
    fun setup() {
        every { preferenciasRepository.observarNotificacoesHabilitadas() } returns notificacoesFlow
        every { preferenciasRepository.observarConfiguracaoNotificacoes() } returns configFlow
        every { preferenciasRepository.observarVibracao() } returns vibracaoFlow
        every { preferenciasRepository.observarSom() } returns somFlow
        every { obterEmpregoAtivoUseCase.observar() } returns empregoFlow
        every { alarmScheduler.podeAgendarExato() } returns true
        every { context.getSystemService(NotificationManager::class.java) } returns notificationManager
        every { notificationManager.isNotificationPolicyAccessGranted } returns true

        // Os textos das mensagens vêm de recursos (C-88).
        every { context.getString(any()) } returns ""

        coEvery { versaoJornadaRepository.buscarVigente(1L) } returns VersaoJornada(
            empregoId = 1L,
            dataInicio = LocalDate.of(2026, 1, 1),
            bancoHorasHabilitado = true,
            periodoBancoMeses = 1
        )
        coEvery { preferenciasRepository.obterConfiguracaoNotificacoes() } answers { configFlow.value }
        coEvery { preferenciasRepository.salvarConfiguracaoNotificacoes(any()) } answers {
            configFlow.value = firstArg()
        }
        coEvery { preferenciasRepository.definirNotificacoesHabilitadas(any()) } answers {
            notificacoesFlow.value = firstArg()
        }
        coEvery { preferenciasRepository.definirVibracao(any()) } answers {
            vibracaoFlow.value = firstArg()
        }
        coEvery { preferenciasRepository.definirSom(any()) } answers {
            somFlow.value = firstArg()
        }
        coEvery { agendarLembretesUseCase.invoke() } just runs

        viewModel = NotificacoesViewModel(
            preferenciasRepository = preferenciasRepository,
            obterEmpregoAtivoUseCase = obterEmpregoAtivoUseCase,
            versaoJornadaRepository = versaoJornadaRepository,
            agendarLembretesUseCase = agendarLembretesUseCase,
            alarmScheduler = alarmScheduler,
            context = context
        )
    }

    @Test
    fun `init carrega configuracao preferencias e estado do sistema`() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.notificacoesHabilitadas).isTrue()
        assertThat(state.vibracaoHabilitada).isTrue()
        assertThat(state.somHabilitado).isTrue()
        assertThat(state.podeAgendarExato).isTrue()
        assertThat(state.podeIgnorarNaoPerturbe).isTrue()
        assertThat(state.bancoHorasDisponivel).isTrue()
        assertThat(state.empregoApelido).isEqualTo("Meu Ponto")
    }

    @Test
    fun `alternar notificacoes atualiza preferencia e reagenda lembretes`() = runTest {
        advanceUntilIdle()

        viewModel.alternarNotificacoes()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.notificacoesHabilitadas).isFalse()
        coVerify(exactly = 1) { preferenciasRepository.definirNotificacoesHabilitadas(false) }
        coVerify(exactly = 1) { agendarLembretesUseCase.invoke() }
    }

    @Test
    fun `trocar o tom das mensagens grava a preferencia e reagenda lembretes`() = runTest {
        advanceUntilIdle()

        viewModel.atualizarTomMensagens(TomMensagensNotificacao.SERIAS)
        advanceUntilIdle()

        coVerify(exactly = 1) { preferenciasRepository.definirTomMensagensNotificacao(TomMensagensNotificacao.SERIAS) }
        coVerify(exactly = 1) { agendarLembretesUseCase.invoke() }
    }

    @Test
    fun `ativar hora de comecar liga lembrete e no horario juntos`() = runTest {
        configFlow.value = ConfiguracaoNotificacoes(
            horaComecaAtivo = false,
            entradaNoHorarioAtivo = false
        )
        advanceUntilIdle()

        viewModel.atualizarHoraComecaAtivo(true)
        advanceUntilIdle()

        assertThat(configFlow.value.horaComecaAtivo).isTrue()
        assertThat(configFlow.value.entradaNoHorarioAtivo).isTrue()
        coVerify { agendarLembretesUseCase.invoke() }
    }

    @Test
    fun `saldo positivo nao alterna quando banco de horas nao estiver disponivel`() = runTest {
        configFlow.value = ConfiguracaoNotificacoes(bancoHorasPositivoAtivo = false)
        coEvery { versaoJornadaRepository.buscarVigente(1L) } returns VersaoJornada(
            empregoId = 1L,
            dataInicio = LocalDate.of(2026, 1, 1),
            bancoHorasHabilitado = false
        )
        viewModel = NotificacoesViewModel(
            preferenciasRepository = preferenciasRepository,
            obterEmpregoAtivoUseCase = obterEmpregoAtivoUseCase,
            versaoJornadaRepository = versaoJornadaRepository,
            agendarLembretesUseCase = agendarLembretesUseCase,
            alarmScheduler = alarmScheduler,
            context = context
        )
        advanceUntilIdle()

        viewModel.atualizarSaldoPositivoAtivo(true)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.bancoHorasDisponivel).isFalse()
        assertThat(configFlow.value.bancoHorasPositivoAtivo).isFalse()
        coVerify(exactly = 0) {
            preferenciasRepository.salvarConfiguracaoNotificacoes(
                match { it.bancoHorasPositivoAtivo }
            )
        }
    }
}
