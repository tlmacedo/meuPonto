// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/NotificarTransicaoCicloUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.presentation.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UseCase responsável por notificar o usuário sobre transições de ciclo do banco de horas.
 *
 * @author Thiago
 * @since 3.0.0
 */
@Singleton
class NotificarTransicaoCicloUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val CHANNEL_ID = "banco_horas_ciclo"
        private const val NOTIFICATION_ID_BASE = 3000
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    init {
        criarCanalNotificacao()
    }

    private fun criarCanalNotificacao() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.dom_notificacoes_servicos_canal_ciclo_nome),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.dom_notificacoes_servicos_canal_ciclo_descricao)
            enableVibration(true)
        }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * Notifica o usuário sobre um ou mais fechamentos de ciclo realizados.
     */
    operator fun invoke(ciclosFechados: List<FechamentoPeriodo>) {
        if (ciclosFechados.isEmpty()) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "banco_horas")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titulo = if (ciclosFechados.size == 1) {
            context.getString(R.string.dom_notificacoes_servicos_ciclo_fechado_titulo)
        } else {
            context.getString(R.string.dom_notificacoes_servicos_ciclos_fechados_titulo, ciclosFechados.size)
        }

        // Cada ramo é uma frase só no recurso, com a quebra de linha dentro.
        val mensagem = if (ciclosFechados.size == 1) {
            val ciclo = ciclosFechados.first()
            context.getString(
                R.string.dom_notificacoes_servicos_ciclo_fechado_mensagem,
                ciclo.dataInicioPeriodo.format(dateFormatter),
                ciclo.dataFimPeriodo.format(dateFormatter),
                ciclo.saldoAnteriorFormatado
            )
        } else {
            context.getString(R.string.dom_notificacoes_servicos_ciclos_fechados_mensagem, ciclosFechados.size)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Usar ícone existente
            .setContentTitle(titulo)
            .setContentText(mensagem)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensagem))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID_BASE + ciclosFechados.hashCode(), notification)
    }
}
