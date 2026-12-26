// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetConfigDefaults.kt
package br.com.tlmacedo.meuponto.presentation.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.widgetConfigDefaultsDataStore by preferencesDataStore(name = "widget_config_padrao")

private const val TIPO_ULTIMO_USADO = "ultimo_usado"

data class WidgetConfigPadrao(
    val fundoAtivado: Boolean,
    val modo: String,
    val corInicio: Int?,
    val corFim: Int?,
    val ajusteFonte: Int
)

/**
 * Guarda a última personalização (fundo + fonte) usada em cada tipo de
 * widget, além de um ponteiro genérico para "a última usada, em qualquer
 * tipo" — para reaplicar automaticamente numa instância nova (recolada após
 * um backup/restore, ou um segundo widget do mesmo tipo) e para sugerir
 * "copiar de outro widget" no primeiro uso. Vive num DataStore próprio, sem
 * qualquer vínculo a `appWidgetId`/`GlanceId`, então sobrevive a reinstalação
 * + restauração de backup (o mecanismo de backup já varre a pasta inteira
 * `datastore/` onde esse arquivo também fica).
 */
object WidgetConfigDefaults {

    private fun chave(tipo: String, sufixo: String) = "${tipo}_$sufixo"

    suspend fun salvar(context: Context, tipo: String, padrao: WidgetConfigPadrao) {
        salvarSob(context, tipo, padrao)
        salvarSob(context, TIPO_ULTIMO_USADO, padrao)
    }

    private suspend fun salvarSob(context: Context, tipo: String, padrao: WidgetConfigPadrao) {
        context.widgetConfigDefaultsDataStore.edit { estado ->
            estado[booleanPreferencesKey(chave(tipo, "fundo_ativado"))] = padrao.fundoAtivado
            estado[stringPreferencesKey(chave(tipo, "modo"))] = padrao.modo
            val ci = padrao.corInicio
            val cf = padrao.corFim
            if (ci != null) {
                estado[intPreferencesKey(chave(tipo, "cor_inicio"))] = ci
            } else {
                estado.remove(intPreferencesKey(chave(tipo, "cor_inicio")))
            }
            if (cf != null) {
                estado[intPreferencesKey(chave(tipo, "cor_fim"))] = cf
            } else {
                estado.remove(intPreferencesKey(chave(tipo, "cor_fim")))
            }
            estado[intPreferencesKey(chave(tipo, "ajuste_fonte"))] = padrao.ajusteFonte
        }
    }

    /** Apaga as personalizações guardadas (exclusão de conta). */
    suspend fun limpar(context: Context) {
        context.widgetConfigDefaultsDataStore.edit { it.clear() }
    }

    suspend fun carregarPorTipo(context: Context, tipo: String): WidgetConfigPadrao? =
        carregarSob(context, tipo)

    suspend fun carregarUltimoUsado(context: Context): WidgetConfigPadrao? =
        carregarSob(context, TIPO_ULTIMO_USADO)

    private suspend fun carregarSob(context: Context, tipo: String): WidgetConfigPadrao? {
        val prefs = context.widgetConfigDefaultsDataStore.data.first()
        val fundoAtivado = prefs[booleanPreferencesKey(chave(tipo, "fundo_ativado"))] ?: return null
        val modo = prefs[stringPreferencesKey(chave(tipo, "modo"))] ?: "solido"
        val corInicio = prefs[intPreferencesKey(chave(tipo, "cor_inicio"))]
        val corFim = prefs[intPreferencesKey(chave(tipo, "cor_fim"))]
        val ajusteFonte = prefs[intPreferencesKey(chave(tipo, "ajuste_fonte"))] ?: 0
        return WidgetConfigPadrao(fundoAtivado, modo, corInicio, corFim, ajusteFonte)
    }
}
