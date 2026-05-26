package br.com.tlmacedo.meuponto.data.local.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject

class AssinaturaTestOverrideDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val OVERRIDE_PLANO = stringPreferencesKey("override_plano")
    }

    private val dataStore by lazy {
        context.preferencesDataStore
    }

    fun observarOverride(): Flow<String?> {
        Timber.d("AssinaturaTestOverrideDataSource: Iniciando observação do override")
        return dataStore.data.map { prefs ->
            val valor = prefs[Keys.OVERRIDE_PLANO]
            Timber.d("AssinaturaTestOverrideDataSource: Override observado: $valor")
            valor
        }
    }

    suspend fun salvarOverride(plano: String?) {
        Timber.i("AssinaturaTestOverrideDataSource: Salvando override: $plano")
        try {
            dataStore.edit { prefs ->
                if (plano == null) {
                    prefs.remove(Keys.OVERRIDE_PLANO)
                    Timber.d("AssinaturaTestOverrideDataSource: Override removido")
                } else {
                    prefs[Keys.OVERRIDE_PLANO] = plano
                    Timber.d("AssinaturaTestOverrideDataSource: Override salvo: $plano")
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "AssinaturaTestOverrideDataSource: Erro ao salvar override")
            throw e
        }
    }
}

private val Context.preferencesDataStore by preferencesDataStore("assinatura_test_override_prefs")
