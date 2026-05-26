package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@AndroidEntryPoint
class LembreteAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var preferenciasRepository: PreferenciasRepository
    @Inject
    lateinit var empregoRepository: EmpregoRepository
    @Inject
    lateinit var pontoRepository: PontoRepository
    @Inject
    lateinit var notificacaoDiaRepository: NotificacaoDiaRepository
    @Inject
    lateinit var lembreteService: LembreteNotificacaoService

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handle(intent: Intent) {
        if (intent.action != LembreteAlarmScheduler.ACTION_LEMBRETE) return
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return

        val tipo = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_TIPO)
            ?.let { runCatching { TipoNotificacaoDia.valueOf(it) }.getOrNull() }
            ?: return
        val empregoId = intent.getLongExtra(LembreteAlarmScheduler.EXTRA_EMPREGO_ID, -1L)
            .takeIf { it > 0 }
            ?: preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id
            ?: return
        val dataHora = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_DATA_HORA)
            ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
            ?: LocalDateTime.now()
        val data = dataHora.toLocalDate()
        if (data != LocalDate.now()) return

        val offset = intent.getIntExtra(LembreteAlarmScheduler.EXTRA_OFFSET, 0)

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()
        val ativo = when (tipo) {
            TipoNotificacaoDia.INICIO -> config.horaComecaAtivo
            TipoNotificacaoDia.INTERVALO -> config.horaIntervaloAtivo
            TipoNotificacaoDia.RETORNO -> config.horaRetornarAtivo
            TipoNotificacaoDia.SAIDA -> config.horaIrCasaAtivo
        }
        if (!ativo) return

        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        val podeNotificar = when (tipo) {
            TipoNotificacaoDia.INICIO -> pontos.isEmpty()
            TipoNotificacaoDia.INTERVALO -> pontos.size == 1
            TipoNotificacaoDia.RETORNO -> pontos.size == 2
            TipoNotificacaoDia.SAIDA -> pontos.isNotEmpty() && pontos.size % 2 == 1
        }
        if (!podeNotificar) return

        val mensagem = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_MENSAGEM).orEmpty()
        lembreteService.notificarLembreteHorario(tipo, mensagem, offset)
        marcarDisparada(data, tipo)
    }

    private suspend fun marcarDisparada(data: LocalDate, tipo: TipoNotificacaoDia) {
        val atuais = notificacaoDiaRepository.listar(data)
        notificacaoDiaRepository.salvar(
            data,
            atuais.map { notificacao ->
                if (notificacao.tipo == tipo) {
                    notificacao.copy(status = StatusNotificacaoDia.DISPARADA, motivo = null)
                } else {
                    notificacao
                }
            }
        )
    }
}
