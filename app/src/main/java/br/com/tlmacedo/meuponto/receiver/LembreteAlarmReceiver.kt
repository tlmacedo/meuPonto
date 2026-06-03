package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.SeveridadeNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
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

    @Inject
    lateinit var obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase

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

        val motivoBloqueio = runCatching {
            motivoBloqueioNotificacaoJornada(obterResumoDiaCompleto(empregoId, data))
        }.getOrNull()
        if (motivoBloqueio != null) {
            marcarIndisponivel(data, tipo, motivoBloqueio)
            return
        }

        val offset = intent.getIntExtra(LembreteAlarmScheduler.EXTRA_OFFSET, 0)

        val config = preferenciasRepository.obterConfiguracaoNotificacoes(empregoId)
        val ativo = when (tipo) {
            TipoNotificacaoDia.INICIO -> config.horaComecaAtivo
            TipoNotificacaoDia.INTERVALO -> config.horaIntervaloAtivo
            TipoNotificacaoDia.RETORNO -> config.horaRetornarAtivo
            TipoNotificacaoDia.SAIDA -> config.horaIrCasaAtivo
            TipoNotificacaoDia.TURNO_MAXIMO -> config.turnoMaximoExcedidoAtivo
            TipoNotificacaoDia.JORNADA_MAXIMA -> config.jornadaMaximaExcedidaAtivo
        }
        if (!ativo) return

        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        val podeNotificar = when (tipo) {
            TipoNotificacaoDia.INICIO -> pontos.isEmpty()
            TipoNotificacaoDia.INTERVALO -> pontos.size == 1
            TipoNotificacaoDia.RETORNO -> pontos.size == 2
            TipoNotificacaoDia.SAIDA -> pontos.isNotEmpty() && pontos.size % 2 == 1
            TipoNotificacaoDia.TURNO_MAXIMO,
            TipoNotificacaoDia.JORNADA_MAXIMA -> pontos.isNotEmpty() && pontos.size % 2 == 1
        }
        if (!podeNotificar) return

        val tipoMensagem = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_TIPO_MENSAGEM)
            ?.let { runCatching { TipoNotificacaoPonto.valueOf(it) }.getOrNull() }
            ?: return
        val acaoPrincipal = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_ACAO_PRINCIPAL)
            ?.let { runCatching { AcaoNotificacao.valueOf(it) }.getOrNull() }
            ?: AcaoNotificacao.VER_RESUMO_DIA
        val acaoSecundaria = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_ACAO_SECUNDARIA)
            ?.let { runCatching { AcaoNotificacao.valueOf(it) }.getOrNull() }
        val mensagem = MensagemNotificacaoRenderizada(
            tipo = tipoMensagem,
            titulo = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_TITULO) ?: tipo.titulo,
            corpo = intent.getStringExtra(LembreteAlarmScheduler.EXTRA_MENSAGEM).orEmpty(),
            severidade = SeveridadeNotificacao.LEMBRETE,
            acaoPrincipal = acaoPrincipal,
            acaoSecundaria = acaoSecundaria
        )
        lembreteService.notificarLembreteHorario(tipo, mensagem, offset, config)
        marcarDisparada(data, tipo)
    }

    private fun motivoBloqueioNotificacaoJornada(resumo: ResumoDiaCompleto): String? {
        return when {
            resumo.isFerias -> "Lembretes bloqueados: período de férias"
            resumo.isAtestado -> "Lembretes bloqueados: ausência por atestado"
            resumo.isDayOff -> "Lembretes bloqueados: day off"
            resumo.isFaltaJustificada -> "Lembretes bloqueados: falta justificada"
            resumo.isDescanso -> "Lembretes bloqueados: descanso"
            resumo.isFolga -> "Lembretes bloqueados: folga"
            resumo.temFeriado && resumo.cargaHorariaEfetivaMinutos <= 0 ->
                "Lembretes bloqueados: feriado sem jornada"

            resumo.zeraJornada -> "Lembretes bloqueados: ausência sem jornada obrigatória"
            !resumo.isDiaUtil -> "Lembretes bloqueados: dia sem jornada útil"
            resumo.cargaHorariaEfetivaMinutos <= 0 ->
                "Lembretes bloqueados: carga horária efetiva zerada"

            else -> null
        }
    }

    private suspend fun marcarIndisponivel(
        data: LocalDate,
        tipo: TipoNotificacaoDia,
        motivo: String
    ) {
        val atuais = notificacaoDiaRepository.listar(data)
        notificacaoDiaRepository.salvar(
            data,
            atuais.map { notificacao ->
                if (notificacao.tipo == tipo) {
                    notificacao.copy(status = StatusNotificacaoDia.INDISPONIVEL, motivo = motivo)
                } else {
                    notificacao
                }
            }
        )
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
