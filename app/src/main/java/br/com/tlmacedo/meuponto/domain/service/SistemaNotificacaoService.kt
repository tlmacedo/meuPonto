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
        private const val CHANNEL_NAME = "Alertas do Sistema"
        private const val CHANNEL_ID_BACKUP_PROGRESSO = "backup_progresso"
        private const val CHANNEL_NAME_BACKUP_PROGRESSO = "Progresso do Backup na Nuvem"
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
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas críticos sobre o funcionamento do aplicativo"
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun criarCanalBackupProgresso() {
        val channel = NotificationChannel(
            CHANNEL_ID_BACKUP_PROGRESSO,
            CHANNEL_NAME_BACKUP_PROGRESSO,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Indica que um backup na nuvem está em andamento em segundo plano"
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    fun criarNotificacaoBackupProgresso(mensagem: String): android.app.Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID_BACKUP_PROGRESSO)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Meu Ponto")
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
        val mensagem =
            "Não foi possível realizar o backup: $detalhes. Verifique sua conexão ou conta Google."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Falha no Backup na Nuvem")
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

        val mensagem = "Chamado $identificador: " +
                "$statusAnterior → $statusNovo"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Atualização de Chamado")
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