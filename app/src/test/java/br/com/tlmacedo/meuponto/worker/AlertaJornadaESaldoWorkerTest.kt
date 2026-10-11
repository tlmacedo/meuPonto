package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.SelecionarMensagemNotificacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class AlertaJornadaESaldoWorkerTest {

    private val context = mockk<Context>(relaxed = true)
    private val workerParams = mockk<WorkerParameters>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val empregoRepository = mockk<EmpregoRepository>(relaxed = true)
    private val calcularSaldoDia = mockk<CalcularSaldoDiaUseCase>()
    private val calcularBancoHoras = mockk<CalcularBancoHorasUseCase>()
    private val obterContextoJornadaDia = mockk<ObterContextoJornadaDiaUseCase>()
    private val selecionarMensagem = mockk<SelecionarMensagemNotificacaoUseCase>()
    private val lembreteService = mockk<LembreteNotificacaoService>(relaxed = true)

    @Test
    fun `worker mantem apenas saldo positivo como alerta real`() = runTest {
        val hoje = LocalDate.now()
        val contexto =
            mockk<br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia>(relaxed = true) {
                every { turnoMaximoMinutos } returns 360
                every { jornadaMaximaDiariaMinutos } returns 600
                every { emprego } returns Emprego(id = 1L, nome = "Empresa")
            }
        val mensagem = MensagemNotificacaoRenderizada(
            tipo = TipoNotificacaoPonto.SALDO_POSITIVO,
            titulo = "Saldo positivo",
            corpo = "Seu banco ficou positivo.",
            severidade = br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao.ALERTA,
            acaoPrincipal = br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao.VER_BANCO_HORAS
        )

        coEvery { preferenciasRepository.isNotificacoesHabilitadas() } returns true
        coEvery { preferenciasRepository.obterEmpregoAtivoId() } returns 1L
        coEvery { preferenciasRepository.obterConfiguracaoNotificacoes(1L) } returns ConfiguracaoNotificacoes(
            bancoHorasPositivoAtivo = true,
            turnoMaximoExcedidoAtivo = true,
            jornadaMaximaExcedidaAtivo = true,
            jornadaCompletaAtivo = true
        )
        coEvery { preferenciasRepository.obterApelidoUsuario() } returns "Thiago"
        coEvery { preferenciasRepository.obterTomMensagensNotificacao() } returns TomMensagensNotificacao.MISTURAR
        coEvery { preferenciasRepository.obterDataUltimoAlertaSaldoPositivo() } returns null
        coEvery { empregoRepository.buscarAtivos() } returns emptyList()
        coEvery {
            obterContextoJornadaDia.invoke(
                1L,
                hoje
            )
        } returns ObterContextoJornadaDiaUseCase.Resultado.Sucesso(contexto)
        coEvery { calcularSaldoDia.invoke(1L, hoje) } returns CalcularSaldoDiaUseCase.SaldoDia(
            data = hoje,
            trabalhadoMinutos = 300,
            esperadoMinutos = 480,
            saldoMinutos = -180,
            intervaloRealMinutos = 0,
            intervaloConsideradoMinutos = 0,
            isDiaUtil = true,
            temAjusteTolerancia = false
        )
        coEvery {
            calcularBancoHoras.calcular(
                1L,
                hoje.minusDays(1)
            )
        } returns CalcularBancoHorasUseCase.ResultadoBancoHoras(
            saldoTotal = Duration.ofMinutes(-30),
            dataInicio = hoje.minusDays(30),
            dataFim = hoje.minusDays(1),
            diasTrabalhados = 10,
            totalAjustesMinutos = 0,
            ultimoFechamento = null
        )
        coEvery {
            calcularBancoHoras.calcular(
                1L,
                hoje
            )
        } returns CalcularBancoHorasUseCase.ResultadoBancoHoras(
            saldoTotal = Duration.ZERO,
            dataInicio = hoje.minusDays(30),
            dataFim = hoje,
            diasTrabalhados = 11,
            totalAjustesMinutos = 0,
            ultimoFechamento = null
        )
        every {
            selecionarMensagem.selecionarAleatoria(
                TipoNotificacaoPonto.SALDO_POSITIVO,
                any(),
                any(),
                TomMensagensNotificacao.MISTURAR
            )
        } returns mensagem

        val worker = AlertaJornadaESaldoWorker(
            context = context,
            params = workerParams,
            preferenciasRepository = preferenciasRepository,
            empregoRepository = empregoRepository,
            calcularSaldoDia = calcularSaldoDia,
            calcularBancoHoras = calcularBancoHoras,
            obterContextoJornadaDia = obterContextoJornadaDia,
            selecionarMensagem = selecionarMensagem,
            lembreteService = lembreteService
        )

        val result = worker.doWork()

        assertThat(result).isInstanceOf(ListenableWorker.Result.Success::class.java)
        coVerify(exactly = 1) { lembreteService.notificarBancoHorasPositivo(mensagem) }
        coVerify(exactly = 0) { lembreteService.notificarTurnoMaximoExcedido(any(), any()) }
        coVerify(exactly = 0) { lembreteService.notificarJornadaMaximaExcedida(any(), any()) }
        coVerify(exactly = 0) { lembreteService.notificarJornadaCompleta(any()) }
    }
}
