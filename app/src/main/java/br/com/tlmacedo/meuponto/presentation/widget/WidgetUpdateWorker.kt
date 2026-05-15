// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetUpdateWorker.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoMensalUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoSemanalUseCase
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val Context.widgetDataStore by preferencesDataStore(name = "meuponto_preferences")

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
    private val calcularSaldoDiaUseCase: CalcularSaldoDiaUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val calcularSaldoSemanalUseCase: CalcularSaldoSemanalUseCase,
    private val calcularSaldoMensalUseCase: CalcularSaldoMensalUseCase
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

            val minutosTrabalhadosHoje = resumoDia?.trabalhadoMinutos ?: 0
            val saldoDiaMinutos = resumoDia?.saldoMinutos ?: 0

            val resultadoBanco = try {
                calcularBancoHorasUseCase.calcular(empregoAtivo.id, hoje)
            } catch (e: Exception) {
                Timber.e(e, "WidgetUpdateWorker: erro ao calcular banco de horas")
                null
            }

            val saldoTotalMinutos = resultadoBanco
                ?.saldoTotal
                ?.toMinutes()
                ?.toInt()
                ?: 0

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

            val horaFormatter = DateTimeFormatter.ofPattern("HH:mm")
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
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))

            applicationContext.widgetDataStore.edit { prefs ->
                prefs[KEY_APELIDO_EMPREGO]        = empregoAtivo.apelido ?: empregoAtivo.nome
                prefs[KEY_HORAS_HOJE]             = horasHojeText
                prefs[KEY_SALDO_DIA]              = saldoDiaText
                prefs[KEY_SALDO_DIA_NEGATIVO]     = saldoDiaNeg.toString()
                prefs[KEY_SALDO_TOTAL]            = saldoTotalText
                prefs[KEY_SALDO_TOTAL_NEGATIVO]   = saldoTotalNeg.toString()
                prefs[KEY_SALDO_SEMANA]           = saldoSemanaText
                prefs[KEY_SALDO_SEMANA_NEGATIVO]  = saldoSemanaNeg.toString()
                prefs[KEY_SALDO_MES]              = saldoMesText
                prefs[KEY_SALDO_MES_NEGATIVO]     = saldoMesNeg.toString()
                prefs[KEY_REGISTRO_1]             = reg1
                prefs[KEY_REGISTRO_2]             = reg2
                prefs[KEY_REGISTRO_3]             = reg3
                prefs[KEY_REGISTRO_4]             = reg4
                prefs[KEY_PREVISAO_SAIDA]         = "--:--"
                prefs[KEY_ULTIMA_ATUALIZACAO]     = ultimaAtualizacao
            }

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
        applicationContext.widgetDataStore.edit { prefs ->
            prefs[KEY_APELIDO_EMPREGO]        = "Sem emprego ativo"
            prefs[KEY_HORAS_HOJE]             = "--h --min"
            prefs[KEY_SALDO_DIA]              = "+--h --min"
            prefs[KEY_SALDO_DIA_NEGATIVO]     = "false"
            prefs[KEY_SALDO_TOTAL]            = "+--h --min"
            prefs[KEY_SALDO_TOTAL_NEGATIVO]   = "false"
            prefs[KEY_SALDO_SEMANA]           = "+--h --min"
            prefs[KEY_SALDO_SEMANA_NEGATIVO]  = "false"
            prefs[KEY_SALDO_MES]              = "+--h --min"
            prefs[KEY_SALDO_MES_NEGATIVO]     = "false"
            prefs[KEY_REGISTRO_1]             = "--:--"
            prefs[KEY_REGISTRO_2]             = "--:--"
            prefs[KEY_REGISTRO_3]             = "--:--"
            prefs[KEY_REGISTRO_4]             = "--:--"
            prefs[KEY_PREVISAO_SAIDA]         = "--:--"
            prefs[KEY_ULTIMA_ATUALIZACAO]     = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        }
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
        val KEY_ULTIMA_ATUALIZACAO    = stringPreferencesKey("ultima_atualizacao")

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
