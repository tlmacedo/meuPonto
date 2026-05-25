package br.com.tlmacedo.meuponto.domain.service

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresPermission
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.receiver.LembreteAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LembreteAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    fun podeAgendarExato(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    @RequiresPermission(Manifest.permission.SCHEDULE_EXACT_ALARM)
    fun agendar(
        tipo: TipoNotificacaoDia,
        empregoId: Long,
        horario: LocalDateTime,
        mensagem: String
    ) {
        val intent = Intent(context, LembreteAlarmReceiver::class.java).apply {
            action = ACTION_LEMBRETE
            putExtra(EXTRA_TIPO, tipo.name)
            putExtra(EXTRA_EMPREGO_ID, empregoId)
            putExtra(EXTRA_DATA_HORA, horario.toString())
            putExtra(EXTRA_MENSAGEM, mensagem)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(tipo),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = horario.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelarTodos() {
        TipoNotificacaoDia.entries.forEach(::cancelar)
    }

    fun cancelar(tipo: TipoNotificacaoDia) {
        val intent = Intent(context, LembreteAlarmReceiver::class.java).apply {
            action = ACTION_LEMBRETE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(tipo),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun requestCode(tipo: TipoNotificacaoDia): Int = 3100 + tipo.ordinal

    companion object {
        const val ACTION_LEMBRETE = "br.com.tlmacedo.meuponto.action.LEMBRETE_HORARIO"
        const val EXTRA_TIPO = "tipo"
        const val EXTRA_EMPREGO_ID = "empregoId"
        const val EXTRA_DATA_HORA = "dataHora"
        const val EXTRA_MENSAGEM = "mensagem"
    }
}
