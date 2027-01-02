package br.com.tlmacedo.meuponto.data.local.restauracao

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.restauracao.RestauracaoParadaActivity

/**
 * Avisa que a restauração parou e o registro automático, os lembretes e o backup estão suspensos (C-122, spec §8.5). Sai em
 * `Application.onCreate` com o portão fechado: só usa o serviço do sistema e os recursos. Nunca lança.
 */
internal object NotificacaoDeParada {
    const val CANAL = "meuponto_restauracao"

    /** Um só: a partida seguinte atualiza a mesma. Fora das faixas dos outros avisos, que vão até 9.999. */
    const val ID = 12_201

    /**
     * Quem nasceu só por causa de um trabalho também avisa: a partida não sabe se há tela. Dispensada, volta na próxima
     * (P12). Com o aparelho ainda não desbloqueado não há restauração parada a avisar.
     */
    fun mostrar(context: Context) = comGerenciador(context) { gerenciador ->
        val fechado = PortaoDaPartida.estado as? EstadoDoPortao.Fechado ?: return
        if (fechado.motivo == MotivoDoPortao.AguardandoDesbloqueio) return
        gerenciador.createNotificationChannel(
            NotificationChannel(
                CANAL, context.getString(R.string.backup_notificacao_canal), NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.backup_notificacao_canal_descricao) }
        )
        val texto = context.getString(R.string.backup_notificacao_texto)
        gerenciador.notify(
            ID,
            NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.backup_parada_titulo))
                .setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(
                    PendingIntent.getActivity(
                        context, ID, RestauracaoParadaActivity.intent(context),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .build()
        )
    }

    /** A tela de parada abriu, ou a partida achou o portão aberto. */
    fun cancelar(context: Context) = comGerenciador(context) { it.cancel(ID) }

    private inline fun comGerenciador(context: Context, bloco: (NotificationManager) -> Unit) {
        try {
            bloco(context.getSystemService(NotificationManager::class.java))
        } catch (e: Exception) {
            // Sem o aviso a pessoa ainda vê a tela ao abrir o app; derrubar a partida seria pior.
            Log.w(TAG_DA_PARTIDA, textoTecnico("aviso de restauração parada não atualizado"), e)
        }
    }
}
