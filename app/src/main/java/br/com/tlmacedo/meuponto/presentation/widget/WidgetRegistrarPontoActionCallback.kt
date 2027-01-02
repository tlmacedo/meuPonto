// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetRegistrarPontoActionCallback.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.domain.model.Localizacao
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoSemUiUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import br.com.tlmacedo.meuponto.presentation.MainActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * CHM-20260822-D8EEE0D0:
 * ActionCallback do Glance é instanciado por reflection (exige construtor
 * sem argumentos), então não recebe injeção via construtor do Hilt. O
 * EntryPoint é a forma suportada de acessar dependências do grafo do Hilt
 * nesse tipo de classe.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RegistrarPontoWidgetEntryPoint {
    fun registrarPontoSemUiUseCase(): RegistrarPontoSemUiUseCase

    /** Resolve as frases do registro (sucesso e intervalo mínimo) no idioma do app (C-88). */
    fun resolvedorTextos(): ResolvedorTextos
}

/**
 * Ação de clique do widget 1x1 "Registro de ponto".
 *
 * Toda a decisão de negócio (localização, inconsistência real, NSR/foto)
 * está em [RegistrarPontoSemUiUseCase] — compartilhada com o registro via
 * comando do relógio Wear OS (ver `WearSyncListenerService`). Este
 * callback só cuida do que é específico do widget: ler/gravar o
 * "registro rápido" por instância (`GlanceId`) e traduzir o resultado em
 * toast, refresh do widget, ou abrir o app (com ou sem a pergunta de
 * registro rápido).
 */
class WidgetRegistrarPontoActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        // Restauração parada: não registra, e o app aberto é quem explica (C-122).
        if (!PortaoDaPartida.aberto) {
            abrirAppParaRegistro(context)
            return
        }
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            RegistrarPontoWidgetEntryPoint::class.java
        )
        val textos = entryPoint.resolvedorTextos()

        val registroRapidoHabilitado = getAppWidgetState(
            context,
            PreferencesGlanceStateDefinition,
            glanceId
        )[MeuPontoWidget.Keys.KEY_REGISTRO_RAPIDO_HABILITADO]

        when (val resultado = entryPoint.registrarPontoSemUiUseCase()(registroRapidoHabilitado)) {
            is RegistrarPontoSemUiUseCase.Resultado.Sucesso -> {
                Timber.i(
                    "evento=widget_registro_ponto_sucesso pontoId=%d",
                    resultado.ponto.id
                )
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, textos.de(resultado.texto), Toast.LENGTH_SHORT).show()
                }
                WidgetUpdateWorker.scheduleNow(context)
            }

            is RegistrarPontoSemUiUseCase.Resultado.PrecisaAbrirApp -> {
                Timber.i(
                    "evento=widget_registro_ponto_fallback_app motivo=%s",
                    resultado.motivo
                )
                if (resultado.motivo == RegistrarPontoSemUiUseCase.Motivo.INTERVALO_MINIMO) {
                    // Toque repetido: informa e não abre o modal, que só repetiria a recusa.
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, textos.de(TextoPonto.INTERVALO_MINIMO.texto()), Toast.LENGTH_LONG).show()
                    }
                } else {
                    abrirAppParaRegistro(context)
                }
            }

            is RegistrarPontoSemUiUseCase.Resultado.PrecisaConfirmarRegistroRapido -> {
                Timber.i(
                    "evento=widget_registro_ponto_pergunta_registro_rapido empregoId=%d",
                    resultado.empregoId
                )
                abrirAppParaPerguntarRegistroRapido(
                    context, glanceId, resultado.empregoId, resultado.localizacao
                )
            }
        }
    }

    private fun abrirAppParaRegistro(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_REGISTRAR_PONTO
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        context.startActivity(intent)
    }

    private fun abrirAppParaPerguntarRegistroRapido(
        context: Context,
        glanceId: GlanceId,
        empregoId: Long,
        localizacao: Localizacao?
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_CONFIRMAR_REGISTRO_RAPIDO_WIDGET
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(MainActivity.EXTRA_EMPREGO_ID, empregoId)
            localizacao?.let {
                putExtra(MainActivity.EXTRA_LATITUDE, it.latitude)
                putExtra(MainActivity.EXTRA_LONGITUDE, it.longitude)
                it.endereco?.let { endereco -> putExtra(MainActivity.EXTRA_ENDERECO, endereco) }
            }
        }
        context.startActivity(intent)
    }
}
