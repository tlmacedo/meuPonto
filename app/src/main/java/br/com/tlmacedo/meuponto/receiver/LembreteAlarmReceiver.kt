package br.com.tlmacedo.meuponto.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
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
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * O grafo do Hilt só pode ser montado depois de conferir o portão, e `@AndroidEntryPoint` o montaria antes de qualquer
 * código nosso (C-122, spec §8.3).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface LembreteAlarmEntryPoint {
    fun preferenciasRepository(): PreferenciasRepository
    fun empregoRepository(): EmpregoRepository
    fun pontoRepository(): PontoRepository
    fun notificacaoDiaRepository(): NotificacaoDiaRepository
    fun lembreteService(): LembreteNotificacaoService
    fun obterResumoDiaCompleto(): ObterResumoDiaCompletoUseCase
}

class LembreteAlarmReceiver : BroadcastReceiver() {

    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var empregoRepository: EmpregoRepository
    private lateinit var pontoRepository: PontoRepository
    private lateinit var notificacaoDiaRepository: NotificacaoDiaRepository
    private lateinit var lembreteService: LembreteNotificacaoService
    private lateinit var obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase

    override fun onReceive(context: Context, intent: Intent) {
        // O lembrete deste horário não sai com a restauração parada: dependeria de dados que não podem ser abertos.
        if (!PortaoDaPartida.aberto) return
        buscarDependencias(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buscarDependencias(context: Context) {
        val grafo = EntryPointAccessors.fromApplication(context.applicationContext, LembreteAlarmEntryPoint::class.java)
        preferenciasRepository = grafo.preferenciasRepository()
        empregoRepository = grafo.empregoRepository()
        pontoRepository = grafo.pontoRepository()
        notificacaoDiaRepository = grafo.notificacaoDiaRepository()
        lembreteService = grafo.lembreteService()
        obterResumoDiaCompleto = grafo.obterResumoDiaCompleto()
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

        /*
         * Falha ao obter o resumo do dia deve bloquear o lembrete (fail-closed):
         * uma falha pontual de leitura não pode resultar em notificação disparada
         * num dia de ausência/feriado só porque não foi possível confirmar o bloqueio.
         */
        val resumo = runCatching { obterResumoDiaCompleto(empregoId, data) }
            .onFailure { Timber.e(it, "Erro ao obter resumo do dia para checagem de lembrete") }
            .getOrNull()
        val motivoBloqueio = resumo?.motivoBloqueioNotificacaoJornada
            ?: if (resumo == null) "Não foi possível confirmar a jornada do dia" else null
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
            // O aviso de descanso entre jornadas nasce do lembrete de início do dia.
            TipoNotificacaoDia.ENTRE_JORNADAS -> config.horaComecaAtivo
        }
        if (!ativo) return

        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        val podeNotificar = when (tipo) {
            TipoNotificacaoDia.INICIO,
            // Se o usuário já registrou ponto, o aviso de descanso perde o sentido.
            TipoNotificacaoDia.ENTRE_JORNADAS -> pontos.isEmpty()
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
