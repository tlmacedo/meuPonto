// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetUpdateWorker.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.extensions.prioridade
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.CalcularContagemRegressivaPreFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.selecionarProximaFeriasCountdown
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoMensalUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoSemanalUseCase
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.LogoImageStorage
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Worker responsável por atualizar os dados exibidos no widget MeuPonto.
 *
 * Usa os mesmos use cases que a HomeScreen para garantir consistência.
 *
 * @author Thiago
 */
@HiltWorker
class WidgetUpdateWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val empregoRepository: EmpregoRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val calcularSaldoDiaUseCase: CalcularSaldoDiaUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val calcularSaldoSemanalUseCase: CalcularSaldoSemanalUseCase,
    private val calcularSaldoMensalUseCase: CalcularSaldoMensalUseCase,
    private val obterContextoJornadaDiaUseCase: ObterContextoJornadaDiaUseCase,
    private val calcularPrevisaoPontosUseCase: CalcularPrevisaoPontosUseCase,
    private val calcularContagemRegressivaPreFeriasUseCase: CalcularContagemRegressivaPreFeriasUseCase,
    private val logoImageStorage: LogoImageStorage
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Timber.d("WidgetUpdateWorker: iniciando atualização")

        return try {
            val empregoAtivo = obterEmpregoSelecionado()

            if (empregoAtivo == null) {
                Timber.w("WidgetUpdateWorker: nenhum emprego ativo")
                salvarPlaceholderSemEmprego()
                return Result.success()
            }

            val hoje = LocalDate.now()

            val resumoDia = try {
                calcularSaldoDiaUseCase(empregoAtivo.id, hoje)
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular saldo do dia")
                null
            }

            val saldoDiaMinutos = resumoDia?.saldoMinutos ?: 0

            val saldoTotalMinutos = try {
                calcularBancoHorasUseCase.calcularCicloAteData(empregoAtivo.id, hoje)
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular banco de horas")
                0
            }

            val saldoSemanal = try {
                calcularSaldoSemanalUseCase(empregoAtivo.id, hoje)
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular saldo semanal")
                null
            }

            val saldoMensal = try {
                calcularSaldoMensalUseCase(empregoAtivo.id, YearMonth.now())
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular saldo mensal")
                null
            }

            val pontos = try {
                pontoRepository.buscarPorEmpregoEData(empregoAtivo.id, hoje)
                    .sortedBy { it.dataHora }
                    .take(4)
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao buscar pontos do dia")
                emptyList()
            }

            // Inclui tempo do turno aberto (entrada sem saída) para ficar igual à HomeScreen
            val minutosTrabalhadosHoje: Long = run {
                val base = resumoDia?.trabalhadoMinutos ?: 0L
                if (pontos.size % 2 == 1) {
                    val ultimaEntrada = pontos.last().hora
                    val minutosAbertos = java.time.Duration.between(ultimaEntrada, LocalTime.now()).toMinutes()
                    base + minutosAbertos.coerceAtLeast(0L)
                } else base
            }

            val horaFormatter = DateFormatters.HORA
            val reg1 = pontos.getOrNull(0)?.hora?.format(horaFormatter) ?: "--:--"
            val reg2 = pontos.getOrNull(1)?.hora?.format(horaFormatter) ?: "--:--"
            val reg3 = pontos.getOrNull(2)?.hora?.format(horaFormatter) ?: "--:--"
            val reg4 = pontos.getOrNull(3)?.hora?.format(horaFormatter) ?: "--:--"

            val horasHojeText    = minutosTrabalhadosHoje.minutosParaHoraMinuto()
            val saldoDiaText     = saldoDiaMinutos.minutosParaSaldoFormatado()
            val saldoDiaNeg      = saldoDiaMinutos < 0
            val saldoTotalText   = saldoTotalMinutos.minutosParaSaldoFormatado()
            val saldoTotalNeg    = saldoTotalMinutos < 0
            val saldoSemanaText  = saldoSemanal?.saldoFormatado ?: "+00h 00min"
            val saldoSemanaNeg   = (saldoSemanal?.saldoMinutos ?: 0L) < 0L
            val saldoMesText     = saldoMensal?.saldoFormatado ?: "+00h 00min"
            val saldoMesNeg      = (saldoMensal?.saldoMinutos ?: 0L) < 0L
            val ultimaAtualizacao = LocalDateTime.now()
                .format(DateFormatters.DATA_HORA)

            val diaEspecialLabel = try {
                ausenciaRepository.buscarPorData(empregoAtivo.id, hoje)
                    .maxByOrNull { it.tipo.prioridade }
                    ?.tipoDescricaoCompleta
                    ?: ""
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao buscar ausência do dia")
                ""
            }

            val feriasCountdown = try {
                selecionarProximaFeriasCountdown(
                    ausencias = ausenciaRepository.observarPorEmprego(empregoAtivo.id).first(),
                    empregoId = empregoAtivo.id,
                    hoje = hoje
                )
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular contador de férias")
                null
            }

            val feriasContagem = try {
                feriasCountdown?.let {
                    calcularContagemRegressivaPreFeriasUseCase(
                        empregoId = empregoAtivo.id,
                        dataInicioFerias = it.ausencia.dataInicio
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular contagem regressiva de férias")
                null
            }

            // Meta do dia (carga horária esperada)
            val metaMinutos = resumoDia?.esperadoMinutos?.takeIf { it > 0 } ?: 0L
            val metaDiaText =
                metaMinutos.takeIf { it > 0 }?.toInt()?.minutosParaHoraMinuto() ?: "00h 00min"
            val progressoDia = if (metaMinutos > 0)
                (minutosTrabalhadosHoje * 100L / metaMinutos).coerceIn(0L, 100L).toInt()
            else 0

            // Previsão de saída: usa o mesmo use case que a HomeScreen
            val previsaoSaida = run {
                if (pontos.isEmpty()) "--:--"
                else try {
                    val resultado = obterContextoJornadaDiaUseCase(empregoAtivo.id, hoje)
                    if (resultado is ObterContextoJornadaDiaUseCase.Resultado.Sucesso) {
                        val previsao = calcularPrevisaoPontosUseCase(pontos, resultado.contexto)
                        val horaSaida = previsao.proximosShifts.lastOrNull()?.horaSaida
                            ?: previsao.saidaShiftAtual
                        horaSaida?.format(horaFormatter) ?: "--:--"
                    } else "--:--"
                } catch (e: Exception) {
                    Timber.e(e, "WidgetUpdateWorker: erro ao calcular previsão de saída")
                    "--:--"
                }
            }

            val widgetTheme = try {
                preferenciasRepository.obterTema()
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao obter tema do app")
                "dark_premium"
            }

            val logoPath = try {
                empregoAtivo.logo
                    ?.let { logoImageStorage.getAbsoluteFile(it) }
                    ?.takeIf { it.exists() }
                    ?.absolutePath
                    ?: ""
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao resolver logo do emprego")
                ""
            }

            var possuiWidgetInstalado = false

            val widgetClasses = listOf(
                MeuPontoWidget::class.java to MeuPontoWidget(),
                MeuPontoWidgetDetalhado::class.java to MeuPontoWidgetDetalhado(),
                MeuPontoWidgetSaldoTotal::class.java to MeuPontoWidgetSaldoTotal(),
                MeuPontoWidgetSaldoDia::class.java to MeuPontoWidgetSaldoDia(),
                MeuPontoWidgetTrabDia::class.java to MeuPontoWidgetTrabDia(),
                MeuPontoWidgetFeriasCountdown::class.java to MeuPontoWidgetFeriasCountdown(),
                MeuPontoWidgetRegistros::class.java to MeuPontoWidgetRegistros(),
                MeuPontoWidgetRegistroPonto::class.java to MeuPontoWidgetRegistroPonto()
            )
            val glanceManager = GlanceAppWidgetManager(applicationContext)
            widgetClasses.forEach { (clazz, widget) ->
                glanceManager.getGlanceIds(clazz).forEach { glanceId ->
                    possuiWidgetInstalado = true
                    updateAppWidgetState(applicationContext, glanceId) { state ->
                        state[KEY_APELIDO_EMPREGO] = empregoAtivo.apelido ?: empregoAtivo.nome
                        state[MeuPontoWidget.Keys.KEY_LOGO_PATH] = logoPath
                        state[MeuPontoWidget.Keys.KEY_DIA_ESPECIAL] = diaEspecialLabel
                        state[KEY_HORAS_HOJE] = horasHojeText
                        state[KEY_SALDO_DIA] = saldoDiaText
                        state[KEY_SALDO_DIA_NEGATIVO] = saldoDiaNeg.toString()
                        state[KEY_SALDO_TOTAL] = saldoTotalText
                        state[KEY_SALDO_TOTAL_NEGATIVO] = saldoTotalNeg.toString()
                        state[KEY_SALDO_SEMANA] = saldoSemanaText
                        state[KEY_SALDO_SEMANA_NEGATIVO] = saldoSemanaNeg.toString()
                        state[KEY_SALDO_MES] = saldoMesText
                        state[KEY_SALDO_MES_NEGATIVO] = saldoMesNeg.toString()
                        state[KEY_REGISTRO_1] = reg1
                        state[KEY_REGISTRO_2] = reg2
                        state[KEY_REGISTRO_3] = reg3
                        state[KEY_REGISTRO_4] = reg4
                        state[KEY_PREVISAO_SAIDA] = previsaoSaida
                        state[KEY_META_DIA] = metaDiaText
                        state[KEY_PROGRESSO_DIA] = progressoDia.toString()
                        state[KEY_ULTIMA_ATUALIZACAO] = ultimaAtualizacao
                        state[KEY_WIDGET_THEME] = widgetTheme
                        state[KEY_FERIAS_TITULO] =
                            feriasCountdown?.titulo ?: "Sem férias no contador"
                        state[KEY_FERIAS_DIAS] = feriasCountdown?.diasRestantes?.toString() ?: ""
                        state[KEY_FERIAS_PERIODO] =
                            feriasCountdown?.periodo ?: "Ative o contador em uma férias futura."
                        state[KEY_FERIAS_DETALHE] = feriasCountdown?.detalhe ?: ""
                        state[KEY_FERIAS_AUSENCIA_ID] =
                            feriasCountdown?.ausencia?.id?.toString() ?: ""
                        if (feriasContagem != null) {
                            state[MeuPontoWidget.Keys.KEY_FERIAS_CONTAGEM_DIAS] =
                                feriasContagem.diasRestantes
                            state[MeuPontoWidget.Keys.KEY_FERIAS_CONTAGEM_SEGUNDOS] =
                                feriasContagem.segundosRestantesNoDia
                        } else {
                            state.remove(MeuPontoWidget.Keys.KEY_FERIAS_CONTAGEM_DIAS)
                            state.remove(MeuPontoWidget.Keys.KEY_FERIAS_CONTAGEM_SEGUNDOS)
                        }
                    }
                    widget.update(applicationContext, glanceId)
                }
            }

            if (possuiWidgetInstalado) WidgetUpdateScheduler.scheduleNextMinute(applicationContext)
            Timber.d("WidgetUpdateWorker: concluído — $horasHojeText / $saldoDiaText / $saldoTotalText / semana: $saldoSemanaText / mês: $saldoMesText | regs: $reg1 $reg2 $reg3 $reg4")
            Result.success()

        } catch (e: Exception) {
            Timber.e(e, "WidgetUpdateWorker: erro inesperado")
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    private suspend fun obterEmpregoSelecionado() =
        preferenciasRepository.obterEmpregoAtivoId()
            ?.let { empregoId -> empregoRepository.buscarPorId(empregoId) }
            ?.takeIf { it.isVisivel }
            ?: empregoRepository.buscarAtivos().firstOrNull()

    private suspend fun salvarPlaceholderSemEmprego() {
        val ultimaAtualizacao = LocalDateTime.now()
            .format(DateFormatters.DATA_HORA)
        var possuiWidgetInstalado = false

        val widgetClasses = listOf(
            MeuPontoWidget::class.java to MeuPontoWidget(),
            MeuPontoWidgetDetalhado::class.java to MeuPontoWidgetDetalhado(),
            MeuPontoWidgetSaldoTotal::class.java to MeuPontoWidgetSaldoTotal(),
            MeuPontoWidgetSaldoDia::class.java to MeuPontoWidgetSaldoDia(),
            MeuPontoWidgetTrabDia::class.java to MeuPontoWidgetTrabDia(),
            MeuPontoWidgetRegistros::class.java to MeuPontoWidgetRegistros(),
            MeuPontoWidgetRegistroPonto::class.java to MeuPontoWidgetRegistroPonto()
        )
        val glanceManager = GlanceAppWidgetManager(applicationContext)
        widgetClasses.forEach { (clazz, widget) ->
            glanceManager.getGlanceIds(clazz).forEach { glanceId ->
                possuiWidgetInstalado = true
                updateAppWidgetState(applicationContext, glanceId) { state ->
                    state[KEY_APELIDO_EMPREGO] = "Sem emprego ativo"
                    state[MeuPontoWidget.Keys.KEY_LOGO_PATH] = ""
                    state[MeuPontoWidget.Keys.KEY_DIA_ESPECIAL] = ""
                    state[KEY_HORAS_HOJE] = "--h --min"
                    state[KEY_SALDO_DIA] = "+--h --min"
                    state[KEY_SALDO_DIA_NEGATIVO] = "false"
                    state[KEY_SALDO_TOTAL] = "+--h --min"
                    state[KEY_SALDO_TOTAL_NEGATIVO] = "false"
                    state[KEY_SALDO_SEMANA] = "+--h --min"
                    state[KEY_SALDO_SEMANA_NEGATIVO] = "false"
                    state[KEY_SALDO_MES] = "+--h --min"
                    state[KEY_SALDO_MES_NEGATIVO] = "false"
                    state[KEY_REGISTRO_1] = "--:--"
                    state[KEY_REGISTRO_2] = "--:--"
                    state[KEY_REGISTRO_3] = "--:--"
                    state[KEY_REGISTRO_4] = "--:--"
                    state[KEY_PREVISAO_SAIDA] = "--:--"
                    state[KEY_META_DIA] = "08h 00min"
                    state[KEY_PROGRESSO_DIA] = "0"
                    state[KEY_ULTIMA_ATUALIZACAO] = ultimaAtualizacao
                }
                widget.update(applicationContext, glanceId)
            }
        }
        if (possuiWidgetInstalado) WidgetUpdateScheduler.scheduleNextMinute(applicationContext)
    }

    companion object {
        const val WORK_NAME = "WidgetUpdateWorker"

        // Chaves do DataStore — devem bater com as que MeuPontoWidget lê
        val KEY_APELIDO_EMPREGO      = stringPreferencesKey("apelido_emprego")
        val KEY_HORAS_HOJE           = stringPreferencesKey("horas_hoje")
        val KEY_SALDO_DIA            = stringPreferencesKey("saldo_dia")
        val KEY_SALDO_DIA_NEGATIVO   = stringPreferencesKey("saldo_dia_negativo")
        val KEY_SALDO_TOTAL          = stringPreferencesKey("saldo_total")
        val KEY_SALDO_TOTAL_NEGATIVO = stringPreferencesKey("saldo_total_negativo")
        val KEY_SALDO_SEMANA          = stringPreferencesKey("saldo_semana")
        val KEY_SALDO_SEMANA_NEGATIVO = stringPreferencesKey("saldo_semana_negativo")
        val KEY_SALDO_MES             = stringPreferencesKey("saldo_mes")
        val KEY_SALDO_MES_NEGATIVO    = stringPreferencesKey("saldo_mes_negativo")
        val KEY_REGISTRO_1            = stringPreferencesKey("registro_1")
        val KEY_REGISTRO_2            = stringPreferencesKey("registro_2")
        val KEY_REGISTRO_3            = stringPreferencesKey("registro_3")
        val KEY_REGISTRO_4            = stringPreferencesKey("registro_4")
        val KEY_PREVISAO_SAIDA        = stringPreferencesKey("previsao_saida")
        val KEY_META_DIA = stringPreferencesKey("meta_dia")
        val KEY_PROGRESSO_DIA = stringPreferencesKey("progresso_dia")
        val KEY_ULTIMA_ATUALIZACAO    = stringPreferencesKey("ultima_atualizacao")
        val KEY_WIDGET_THEME = stringPreferencesKey("widget_theme")
        val KEY_FERIAS_TITULO = stringPreferencesKey("ferias_countdown_titulo")
        val KEY_FERIAS_DIAS = stringPreferencesKey("ferias_countdown_dias")
        val KEY_FERIAS_PERIODO = stringPreferencesKey("ferias_countdown_periodo")
        val KEY_FERIAS_DETALHE = stringPreferencesKey("ferias_countdown_detalhe")
        val KEY_FERIAS_AUSENCIA_ID = stringPreferencesKey("ferias_countdown_ausencia_id")

        fun scheduleNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
