// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/service/SistemaNotificacaoService.kt
package br.com.tlmacedo.meuponto.domain.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SistemaNotificacaoService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val CHANNEL_ID = "sistema_alertas"
        private const val CHANNEL_ID_BACKUP_PROGRESSO = "backup_progresso"
        private const val NOTIFICATION_ID_BACKUP_ERRO = 1001
        private const val NOTIFICATION_ID_CHAMADO_STATUS = 1002
        const val NOTIFICATION_ID_BACKUP_PROGRESSO = 1003
        const val NOTIFICATION_ID_OAUTH_LOGIN = 1004
    }

    init {
        criarCanalNotificacao()
        criarCanalBackupProgresso()
    }

    private fun criarCanalNotificacao() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.dom_notificacoes_servicos_canal_sistema_nome),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.dom_notificacoes_servicos_canal_sistema_descricao)
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun criarCanalBackupProgresso() {
        val channel = NotificationChannel(
            CHANNEL_ID_BACKUP_PROGRESSO,
            context.getString(R.string.dom_notificacoes_servicos_canal_backup_progresso_nome),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description =
                context.getString(R.string.dom_notificacoes_servicos_canal_backup_progresso_descricao)
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    fun criarNotificacaoBackupProgresso(mensagem: String): android.app.Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID_BACKUP_PROGRESSO)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.dom_notificacoes_servicos_backup_progresso_titulo))
            .setContentText(mensagem)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    fun notificarErroBackup(detalhes: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "configuracoes_backup")
        }
        val pendingIntent = PendingIntent.getActivity(
            context, NOTIFICATION_ID_BACKUP_ERRO, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mensagem = context.getString(R.string.dom_notificacoes_servicos_backup_erro_mensagem, detalhes)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.dom_notificacoes_servicos_backup_erro_titulo))
            .setContentText(mensagem)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensagem))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID_BACKUP_ERRO, notification)
    }

    fun notificarMudancaStatusChamado(
        identificador: String,
        statusAnterior: StatusChamado,
        statusNovo: StatusChamado
    ) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "chamado_detalhe")
            putExtra("chamado_identificador", identificador)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_CHAMADO_STATUS,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Os status entram pelo nome da constante, como antes da migração dos textos.
        val mensagem = context.getString(
            R.string.dom_notificacoes_servicos_chamado_status_mensagem,
            identificador,
            statusAnterior.toString(),
            statusNovo.toString()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.dom_notificacoes_servicos_chamado_status_titulo))
            .setContentText(mensagem)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensagem))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(
            NOTIFICATION_ID_CHAMADO_STATUS + identificador.hashCode(),
            notification
        )
    }
}