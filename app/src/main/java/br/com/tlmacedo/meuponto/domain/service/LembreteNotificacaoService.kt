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
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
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
                context.getString(R.string.dom_notificacoes_servicos_canal_lembretes_nome),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.dom_notificacoes_servicos_canal_lembretes_descricao)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
                context.getString(R.string.dom_notificacoes_servicos_canal_alertas_nome),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.dom_notificacoes_servicos_canal_alertas_descricao)
            }
        )
    }

    suspend fun notificarHoraComeca() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val apelido = obterApelido()
        disparar(
            id = ID_HORA_COMECA,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = context.getString(R.string.dom_notificacoes_servicos_hora_comeca_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_hora_comeca_mensagem, apelido),
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraIntervalo() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val apelido = obterApelido()
        disparar(
            id = ID_HORA_INTERVALO,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = context.getString(R.string.dom_notificacoes_servicos_hora_intervalo_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_hora_intervalo_mensagem, apelido),
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraRetornar() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_HORA_RETORNAR,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = context.getString(R.string.dom_notificacoes_servicos_hora_retornar_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_hora_retornar_mensagem),
            prioridade = NotificationCompat.PRIORITY_HIGH
        )
    }

    suspend fun notificarHoraIrParaCasa(atrasado: Boolean = false) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        val id = if (atrasado) ID_HORA_IR_CASA_DEPOIS else ID_HORA_IR_CASA_ANTES
        val mensagem = if (atrasado)
            context.getString(R.string.dom_notificacoes_servicos_hora_ir_casa_atrasado)
        else
            context.getString(R.string.dom_notificacoes_servicos_hora_ir_casa_mensagem)
        disparar(
            id = id,
            canal = Constants.NotificationChannels.CHANNEL_LEMBRETES,
            titulo = context.getString(R.string.dom_notificacoes_servicos_hora_ir_casa_titulo),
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
            titulo = context.getString(R.string.dom_notificacoes_servicos_saldo_mensal_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_saldo_mensal_mensagem),
            prioridade = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    suspend fun notificarBancoHorasPositivo(mensagem: MensagemNotificacaoRenderizada? = null) {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_BANCO_HORAS,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagem?.titulo
                ?: context.getString(R.string.dom_notificacoes_servicos_banco_positivo_titulo),
            mensagem = mensagem?.corpo
                ?: context.getString(R.string.dom_notificacoes_servicos_banco_positivo_mensagem),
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
            context.getString(R.string.dom_notificacoes_servicos_turno_maximo_faltam, minutosAntecedencia)
        else
            context.getString(R.string.dom_notificacoes_servicos_turno_maximo_excedido)
        disparar(
            id = ID_TURNO_MAXIMO,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagemRenderizada?.titulo
                ?: context.getString(R.string.dom_notificacoes_servicos_turno_maximo_titulo),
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
            context.getString(R.string.dom_notificacoes_servicos_jornada_maxima_faltam, minutosAntecedencia)
        else
            context.getString(R.string.dom_notificacoes_servicos_jornada_maxima_excedida)
        disparar(
            id = ID_JORNADA_MAXIMA,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = mensagemRenderizada?.titulo
                ?: context.getString(R.string.dom_notificacoes_servicos_jornada_maxima_titulo),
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
            titulo = context.getString(R.string.dom_notificacoes_servicos_meta_semanal_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_meta_semanal_mensagem),
            prioridade = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    suspend fun notificarMetaMensal() {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return
        disparar(
            id = ID_META_MENSAL,
            canal = Constants.NotificationChannels.CHANNEL_ALERTAS_SALDO,
            titulo = context.getString(R.string.dom_notificacoes_servicos_meta_mensal_titulo),
            mensagem = context.getString(R.string.dom_notificacoes_servicos_meta_mensal_mensagem),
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
                context.getString(acao.rotuloRes()),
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
        preferenciasRepository.obterApelidoUsuario()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.dom_notificacoes_servicos_apelido_padrao)

}
