package br.com.tlmacedo.meuponto.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.model.assinatura.OrigemAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext

private val Context.assinaturaDataStore by preferencesDataStore("assinatura_prefs")

/**
 * Cache local da assinatura.
 *
 * Importante:
 * esta classe respeita o modelo atual de AssinaturaUsuario do projeto,
 * que usa usuarioId + plano + origem.
 */
class AssinaturaLocalDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val PLANO = stringPreferencesKey("plano")
        val ORIGEM = stringPreferencesKey("origem")
    }

    fun observar(): Flow<AssinaturaUsuario> {
        return context.assinaturaDataStore.data.map { prefs ->
            val plano = prefs[Keys.PLANO]
                ?.let { runCatching { PlanoAssinatura.valueOf(it) }.getOrNull() }
                ?: PlanoAssinatura.FREE

            val origem = prefs[Keys.ORIGEM]
                ?.let { runCatching { OrigemAssinatura.valueOf(it) }.getOrNull() }
                ?: OrigemAssinatura.LOCAL

            AssinaturaUsuario(
                usuarioId = "local_user",
                plano = plano,
                origem = origem
            )
        }
    }

    suspend fun salvar(assinatura: AssinaturaUsuario) {
        context.assinaturaDataStore.edit { prefs ->
            prefs[Keys.PLANO] = assinatura.plano.name
            prefs[Keys.ORIGEM] = assinatura.origem.name
        }
    }

    suspend fun limpar() {
        context.assinaturaDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.PLANO] = PlanoAssinatura.FREE.name
            prefs[Keys.ORIGEM] = OrigemAssinatura.LOCAL.name
        }
    }
}
