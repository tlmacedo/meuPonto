package br.com.tlmacedo.meuponto.data.service.wear

import android.util.Log
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.domain.model.auditoria.OrigemRegistro
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoSemUiUseCase
import br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * O grafo do Hilt só pode ser montado depois de conferir o portão, e `@AndroidEntryPoint` o montaria antes de qualquer
 * código nosso (C-122, spec §8.3).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WearSyncListenerEntryPoint {
    fun registrarPontoSemUiUseCase(): RegistrarPontoSemUiUseCase
    fun syncPontoStatusWithWearUseCase(): SyncPontoStatusWithWearUseCase
}

class WearSyncListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)

        if (messageEvent.path == WearSyncConstants.PATH_PONTO_COMMAND) {
            val command = String(messageEvent.data)
            if (command == WearSyncConstants.KEY_COMMAND_REGISTER) {
                if (!PortaoDaPartida.aberto) {
                    scope.launch { pedirParaAbrirOApp() }
                    return
                }
                Timber.d("Comando de registro de ponto recebido do Wear OS")
                val grafo = EntryPointAccessors.fromApplication(applicationContext, WearSyncListenerEntryPoint::class.java)
                val registrarPontoSemUiUseCase = grafo.registrarPontoSemUiUseCase()
                val syncPontoStatusWithWearUseCase = grafo.syncPontoStatusWithWearUseCase()
                scope.launch {
                    /*
                     * CHM-20260822-D8EEE0D0: o relógio não tem como digitar
                     * NSR nem tirar foto, e não tem uma UI de consentimento
                     * equivalente à do widget — por isso sempre passa
                     * `registroRapidoHabilitado = false`, nunca `null`. Se o
                     * emprego ativo exigir NSR/foto, o registro é bloqueado e
                     * o relógio é avisado para completar pelo celular, em vez
                     * de registrar sem essas informações ou falhar em
                     * silêncio.
                     */
                    when (val resultado =
                        registrarPontoSemUiUseCase(
                            registroRapidoHabilitado = false,
                            origem = OrigemRegistro.WEAR
                        )) {
                        is RegistrarPontoSemUiUseCase.Resultado.Sucesso -> {
                            Timber.i(
                                "evento=wear_registro_ponto_sucesso pontoId=%d",
                                resultado.ponto.id
                            )
                            syncPontoStatusWithWearUseCase()
                        }

                        is RegistrarPontoSemUiUseCase.Resultado.PrecisaAbrirApp -> {
                            Timber.i(
                                "evento=wear_registro_ponto_bloqueado motivo=%s",
                                resultado.motivo
                            )
                            syncPontoStatusWithWearUseCase(
                                precisaAbrirApp = true,
                                motivoBloqueio = getString(resultado.motivo.mensagemRelogioRes())
                            )
                        }

                        is RegistrarPontoSemUiUseCase.Resultado.PrecisaConfirmarRegistroRapido -> {
                            // Não deveria acontecer: o relógio sempre passa
                            // `registroRapidoHabilitado = false`, que nunca
                            // gera esse resultado. Mantido só por segurança.
                            Timber.w("evento=wear_registro_ponto_pergunta_inesperada")
                            syncPontoStatusWithWearUseCase(
                                precisaAbrirApp = true,
                                motivoBloqueio = getString(R.string.wear_bloqueio_complete_pelo_celular)
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Resposta com a restauração parada. Vai direto pelo cliente do relógio, porque o caso de uso lê o banco.
     *
     * Com o portão fechado não há como ler o banco: as horas e os saldos vão como "sem dado", para o relógio não mostrar
     * zero. Os saldos saem em vermelho, resíduo conhecido que a C-152 corrige no relógio.
     */
    private suspend fun pedirParaAbrirOApp() {
        try {
            val pedido = PutDataMapRequest.create(WearSyncConstants.PATH_PONTO_STATUS).apply {
                dataMap.putBoolean(WearSyncConstants.KEY_PRECISA_ABRIR_APP, true)
                dataMap.putString(
                    WearSyncConstants.KEY_MOTIVO_BLOQUEIO, getString(R.string.wear_bloqueio_restauracao_parada)
                )
                dataMap.putString(WearSyncConstants.KEY_TRABALHADO, WearSyncConstants.VALOR_SEM_DADO)
                dataMap.putString(WearSyncConstants.KEY_SALDO_DIA, WearSyncConstants.VALOR_SEM_DADO)
                dataMap.putString(WearSyncConstants.KEY_SALDO_ATUAL, WearSyncConstants.VALOR_SEM_DADO)
                // O relógio só é avisado se o conteúdo mudar.
                dataMap.putLong("timestamp", System.currentTimeMillis())
            }
            Wearable.getDataClient(this).putDataItem(pedido.asPutDataRequest()).await()
        } catch (e: Exception) {
            // O Timber não foi iniciado nesta partida.
            Log.w(TAG, textoTecnico("relógio não avisado da restauração parada"), e)
        }
    }

    private companion object {
        const val TAG = "WearSyncListener"
    }
}

/**
 * Frase enviada ao relógio para cada motivo de bloqueio (C-88). O serviço resolve o recurso no celular antes de
 * enviar: o relógio só mostra o texto que recebe.
 */
@StringRes
internal fun RegistrarPontoSemUiUseCase.Motivo.mensagemRelogioRes(): Int = when (this) {
    RegistrarPontoSemUiUseCase.Motivo.SEM_EMPREGO_ATIVO ->
        R.string.wear_bloqueio_sem_emprego_ativo

    RegistrarPontoSemUiUseCase.Motivo.LOCALIZACAO_OBRIGATORIA_INDISPONIVEL ->
        R.string.wear_bloqueio_localizacao_indisponivel

    RegistrarPontoSemUiUseCase.Motivo.INCONSISTENCIA_REAL_EXIGE_JUSTIFICATIVA ->
        R.string.wear_bloqueio_inconsistencia

    RegistrarPontoSemUiUseCase.Motivo.REGISTRO_RAPIDO_NAO_HABILITADO ->
        R.string.wear_bloqueio_registro_rapido_nao_habilitado

    RegistrarPontoSemUiUseCase.Motivo.INTERVALO_MINIMO ->
        R.string.wear_bloqueio_intervalo_minimo

    RegistrarPontoSemUiUseCase.Motivo.RESULTADO_INESPERADO ->
        R.string.wear_bloqueio_resultado_inesperado
}
