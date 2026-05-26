package br.com.tlmacedo.meuponto.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.assinaturaTestOverrideDataStore by preferencesDataStore("assinatura_test_override_prefs")

class AssinaturaTestOverrideDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val OVERRIDE_PLANO = stringPreferencesKey("override_plano")
    }

    fun observarOverride(): Flow<String?> {
        return context.assinaturaTestOverrideDataStore.data.map { prefs ->
            prefs[Keys.OVERRIDE_PLANO]
        }
    }

    suspend fun salvarOverride(plano: String?) {
        context.assinaturaTestOverrideDataStore.edit { prefs ->
            if (plano == null) {
                prefs.remove(Keys.OVERRIDE_PLANO)
            } else {
                prefs[Keys.OVERRIDE_PLANO] = plano
            }
        }
    }
}
