package br.com.tlmacedo.meuponto.worker

import kotlinx.coroutines.sync.withLock
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.IntervaloMinimoPontosRegra
import com.google.android.gms.location.Geofence
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.LocalDateTime

/**
 * Worker para realizar o registro automático de ponto baseado em Geofence.
 */
@HiltWorker
class GeofenceWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository,
    private val preferenciasRepository: PreferenciasRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val transitionType = inputData.getInt(KEY_TRANSITION_TYPE, -1)
        Timber.d("GeofenceWorker processando transição: $transitionType")

        return try {
            // 1. Busca o emprego selecionado nas preferências.
            // Múltiplos empregos podem estar ativos/visíveis, mas apenas um deve ser
            // usado operacionalmente para registro automático.
            val empregoAtivo = obterEmpregoSelecionado()
                ?: return Result.failure()

            // 2. Cria o registro de ponto
            val agora = LocalDateTime.now()
            val observacao = if (transitionType == Geofence.GEOFENCE_TRANSITION_ENTER) {
                "Registro automático: Entrada detectada via Geofencing"
            } else {
                "Registro automático: Saída detectada via Geofencing"
            }

            // C-61: a cerca pode disparar de novo em seguida; não grava perto de outro ponto.
            // Devolve sucesso de propósito: repetir o worker só repetiria a recusa.
            IntervaloMinimoPontosRegra.gravacao.withLock {
                IntervaloMinimoPontosRegra.buscarConflito(pontoRepository, empregoAtivo.id, agora)?.let {
                    Timber.w(
                        "evento=geofence_recusado_intervalo_minimo pretendido=%s conflito=%s",
                        agora, it.ponto.dataHora
                    )
                    return Result.success()
                }

                // 3. Salva no banco de dados
                pontoRepository.inserir(
                    Ponto.criar(
                        empregoId = empregoAtivo.id,
                        dataHora = agora,
                        observacao = observacao
                    )
                )
            }

            Timber.i("Ponto registrado automaticamente via Geofencing: ${agora}")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Erro ao registrar ponto via Geofencing")
            Result.retry()
        }
    }


    private suspend fun obterEmpregoSelecionado() =
        preferenciasRepository.obterEmpregoAtivoId()
            ?.let { empregoId -> empregoRepository.buscarPorId(empregoId) }
            ?.takeIf { it.isVisivel }
            ?: empregoRepository.buscarAtivos().firstOrNull()

    companion object {
        const val KEY_TRANSITION_TYPE = "transition_type"
    }
}
