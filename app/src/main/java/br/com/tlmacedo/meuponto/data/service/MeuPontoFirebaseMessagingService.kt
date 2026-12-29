package br.com.tlmacedo.meuponto.data.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import timber.log.Timber
import kotlin.random.Random

class MeuPontoFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val CHANNEL_ID = "meuponto_chamados"
        const val EXTRA_TIPO = "tipo"
        const val TIPO_CHAMADO = "chamado"
    }

    override fun onCreate() {
        super.onCreate()
        criarCanalNotificacao()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.i("Novo FCM token recebido tamanho=%d", token.length)
        // Token pode ser enviado ao backend aqui quando a infraestrutura estiver pronta
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val tipo = message.data[EXTRA_TIPO]
        val titulo = message.notification?.title ?: message.data["titulo"]
            ?: getString(R.string.dom_notificacoes_servicos_remota_titulo_padrao)
        val corpo = message.notification?.body ?: message.data["corpo"] ?: ""

        when (tipo) {
            TIPO_CHAMADO -> exibirNotificacaoChamado(titulo, corpo)
            else -> if (titulo.isNotBlank() || corpo.isNotBlank()) {
                exibirNotificacaoGenerica(titulo, corpo)
            }
        }
    }

    private fun exibirNotificacaoChamado(titulo: String, corpo: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TIPO, TIPO_CHAMADO)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mostrarNotificacao(titulo, corpo, pendingIntent)
    }

    private fun exibirNotificacaoGenerica(titulo: String, corpo: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mostrarNotificacao(titulo, corpo, pendingIntent)
    }

    private fun mostrarNotificacao(titulo: String, corpo: String, pendingIntent: PendingIntent) {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val notificationManager = getSystemService(NotificationManager::class.java)
        val notificacao = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(corpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(corpo))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(Random.nextInt(10_000), notificacao)
    }

    private fun criarCanalNotificacao() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.dom_notificacoes_servicos_canal_chamados_nome),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.dom_notificacoes_servicos_canal_chamados_descricao)
            enableVibration(true)
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }
}
