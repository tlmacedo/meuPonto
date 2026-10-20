package br.com.tlmacedo.meuponto.domain.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.presentation.MainActivity
import br.com.tlmacedo.meuponto.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LembreteNotificacaoService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository
) {
    companion object {
        private const val CHANNEL_LEMBRETES_NAME = "Lembretes de Ponto"
        private const val CHANNEL_ALERTAS_NAME = "Alertas de Jornada"
        private const val ID_HORA_COMECA = 2001
        private const val ID_HORA_INTERVALO = 2002
        private const val ID_HORA_RETORNAR = 2003
        private const val ID_HORA_IR_CASA_ANTES = 2004
        private const val ID_HORA_IR_CASA_DEPOIS = 2005
        private const val ID_SALDO_MENSAL = 2006
        private const val ID_BANCO_HORAS = 2007
        private const val ID_TURNO_MAXIMO = 2008
        private const val ID_JORNADA_MAXIMA = 2009
        private const val ID_META_SEMANAL = 2010
        private const val ID_META_MENSAL = 2011
        private const val ID_ENTRE_JORNADAS = 2012
        const val ACTION_NOTIFICACAO = "br.com.tlmacedo.meuponto.action.NOTIFICACAO"
        const val EXTRA_ACAO_NOTIFICACAO = "acao_notificacao"
    }

    init {
        criarCanais()
    }

    private fun criarCanais() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                Constants.NotificationChannels.CHANNEL_LEMBRETES,
                CHANNEL_LEMBRETES_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Lembretes para registrar ponto no horário certo" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
                CHANNEL_ALERTAS_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Alertas sobre jornada, saldo e metas" }
        )
    }

    suspend fun notificarHoraComeca() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val apelido = obterApelido()
        disparar(
            id = ID_HORA_COMECA,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = "Hora de começar",
            mensagem = "Bom dia $apelido, vamos começar a trabalhar!",
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraIntervalo() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val apelido = obterApelido()
        disparar(
            id = ID_HORA_INTERVALO,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = "Hora do intervalo",
            mensagem = "Olá $apelido, lembrando você, para não esquecer de se alimentar",
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraRetornar() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_HORA_RETORNAR,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = "Hora de retornar",
            mensagem = "Avise-me quando o tempo de intervalo estiver completo.",
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraIrParaCasa(atrasado: Boolean = false) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val id = if (atrasado) ID_HORA_IR_CASA_DEPOIS else ID_HORA_IR_CASA_ANTES
        val mensagem = if (atrasado)
            "Você ultrapassou o horário previsto de saída. Não se esqueça de bater o ponto!"
        else
            "Avise-me quando a carga horária estiver completa."
        disparar(
            id = id,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = "Hora de ir para casa",
            mensagem = mensagem,
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarLembreteHorario(tipo: TipoNotificacaoDia, mensagem: String) {
        notificarLembreteHorario(tipo, mensagem, offset = 0)
    }

    suspend fun notificarLembreteHorario(
        tipo: TipoNotificacaoDia,
        mensagem: String,
        offset: Int = 0
    ) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val baseId = when (tipo) {
            TipoNotificacaoDia.INICIO -> ID_HORA_COMECA
            TipoNotificacaoDia.INTERVALO -> ID_HORA_INTERVALO
            TipoNotificacaoDia.RETORNO -> ID_HORA_RETORNAR
            TipoNotificacaoDia.SAIDA -> ID_HORA_IR_CASA_ANTES
            TipoNotificacaoDia.TURNO_MAXIMO -> ID_TURNO_MAXIMO
            TipoNotificacaoDia.JORNADA_MAXIMA -> ID_JORNADA_MAXIMA
            TipoNotificacaoDia.ENTRE_JORNADAS -> ID_ENTRE_JORNADAS
        }
        val offsetIndex = offset + 50
        val notificationId = baseId + (tipo.ordinal * 1000) + offsetIndex

        disparar(
            id = notificationId,
            canal = when (tipo) {
                TipoNotificacaoDia.TURNO_MAXIMO,
                TipoNotificacaoDia.JORNADA_MAXIMA -> Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO

                else -> Constants.NotificationChannels.CHANNEL_LEMBRETES
            },
            titulo = tipo.titulo,
            mensagem = mensagem,
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarLembreteHorario(
        tipo: TipoNotificacaoDia,
        mensagem: MensagemNotificacaoRenderizada,
        offset: Int = 0,
        config: ConfiguracaoNotificacoes? = null
    ) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val baseId = when (tipo) {
            TipoNotificacaoDia.INICIO -> ID_HORA_COMECA
            TipoNotificacaoDia.INTERVALO -> ID_HORA_INTERVALO
            TipoNotificacaoDia.RETORNO -> ID_HORA_RETORNAR
            TipoNotificacaoDia.SAIDA -> ID_HORA_IR_CASA_ANTES
            TipoNotificacaoDia.TURNO_MAXIMO -> ID_TURNO_MAXIMO
            TipoNotificacaoDia.JORNADA_MAXIMA -> ID_JORNADA_MAXIMA
            TipoNotificacaoDia.ENTRE_JORNADAS -> ID_ENTRE_JORNADAS
        }
        val offsetIndex = offset + 50
        val notificationId = baseId + (tipo.ordinal * 1000) + offsetIndex

        disparar(
            id = notificationId,
            canal = when (tipo) {
                TipoNotificacaoDia.TURNO_MAXIMO,
                TipoNotificacaoDia.JORNADA_MAXIMA -> Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO

                else -> Constants.NotificationChannels.CHANNEL_LEMBRETES
            },
            titulo = mensagem.titulo,
            mensagem = mensagem.corpo,
            prioridade = NotificationCompat.PRIORITY_HIGH,
            acoes = mensagem.acoes,
            configOverride = config
        )
    }

    suspend fun notificarSaldoMensalPositivo() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_SALDO_MENSAL,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = "Saldo mensal positivo",
            mensagem = "O saldo do mês ficou positivo — parabéns!",
            prioridade = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    suspend fun notificarBancoHorasPositivo(mensagem: MensagemNotificacaoRenderizada? = null) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_BANCO_HORAS,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagem?.titulo ?: "Banco de horas positivo",
            mensagem = mensagem?.corpo ?: "O banco de horas ficou positivo.",
            prioridade = NotificationCompat.PRIORITY_DEFAULT,
            acoes = mensagem?.acoes.orEmpty()
        )
    }

    suspend fun notificarJornadaCompleta(mensagem: MensagemNotificacaoRenderizada) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_META_SEMANAL,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagem.titulo,
            mensagem = mensagem.corpo,
            prioridade = NotificationCompat.PRIORITY_DEFAULT,
            acoes = mensagem.acoes
        )
    }

    suspend fun notificarTurnoMaximoExcedido(
        minutosAntecedencia: Int,
        mensagemRenderizada: MensagemNotificacaoRenderizada? = null
    ) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val mensagem = if (minutosAntecedencia > 0)
            "Faltam $minutosAntecedencia minutos para atingir o turno máximo de trabalho."
        else
            "O turno máximo de trabalho foi excedido."
        disparar(
            id = ID_TURNO_MAXIMO,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagemRenderizada?.titulo ?: "Turno máximo de trabalho",
            mensagem = mensagemRenderizada?.corpo ?: mensagem,
            prioridade = NotificationCompat.PRIORITY_HIGH,
            acoes = mensagemRenderizada?.acoes.orEmpty()
        )
    }

    suspend fun notificarJornadaMaximaExcedida(
        minutosAntecedencia: Int,
        mensagemRenderizada: MensagemNotificacaoRenderizada? = null
    ) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val mensagem = if (minutosAntecedencia > 0)
            "Faltam $minutosAntecedencia minutos para atingir a jornada máxima diária."
        else
            "A jornada máxima de trabalho foi excedida."
        disparar(
            id = ID_JORNADA_MAXIMA,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagemRenderizada?.titulo ?: "Jornada máxima excedida",
            mensagem = mensagemRenderizada?.corpo ?: mensagem,
            prioridade = NotificationCompat.PRIORITY_HIGH,
            acoes = mensagemRenderizada?.acoes.orEmpty()
        )
    }

    suspend fun notificarMetaSemanal() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_META_SEMANAL,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = "Meta semanal cumprida",
            mensagem = "Você atingiu a meta semanal de horas — ótimo trabalho!",
            prioridade = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    suspend fun notificarMetaMensal() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_META_MENSAL,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = "Meta mensal cumprida",
            mensagem = "Você atingiu a meta mensal de horas — parabéns!",
            prioridade = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    private suspend fun disparar(
        id: Int,
        canal: String,
        titulo: String,
        mensagem: String,
        prioridade: Int,
        acoes: List<AcaoNotificacao> = emptyList(),
        configOverride: ConfiguracaoNotificacoes? = null
    ) {
        val config = configOverride ?: preferenciasRepository.obterConfiguracaoNotificacoes()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(titulo)
            .setContentText(mensagem)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensagem))
            .setPriority(prioridade)
            .setContentIntent(pendingIntent)
            .setAutoCancel(!config.tocarIncessantemente)
            .setOngoing(config.tocarIncessantemente)
            .setOnlyAlertOnce(false)

        acoes.take(2).forEachIndexed { index, acao ->
            builder.addAction(
                0,
                acao.label,
                criarPendingIntentAcao(id, index, acao)
            )
        }

        if (config.tocarIncessantemente) {
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        val notification = builder.build()
        if (config.tocarIncessantemente) {
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
        }
        context.getSystemService(NotificationManager::class.java).notify(id, notification)
    }

    private fun criarPendingIntentAcao(
        notificationId: Int,
        index: Int,
        acao: AcaoNotificacao
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            action = ACTION_NOTIFICACAO
            putExtra(EXTRA_ACAO_NOTIFICACAO, acao.name)
        }
        return PendingIntent.getActivity(
            context,
            notificationId * 10 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun obterApelido(): String =
        preferenciasRepository.obterApelidoUsuario()?.takeIf { it.isNotBlank() } ?: "Tudo bem"

}
