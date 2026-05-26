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

private val Context.assinaturaTestOverrideDataStore by preferencesDataStore("assinatura_test_override_prefs")

import br.com.tlmacedo.meuponto.domain.model.assinatura.PlanoAssinatura
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.assinaturaTestOverrideDataStore by preferencesDataStore(
    "assinatura_teste_override_prefs"
)

/**
 * Override local usado somente em builds de teste para validar gates Free/Premium/PRO.
 */
@Singleton
class AssinaturaTestOverrideDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val OVERRIDE_PLANO = stringPreferencesKey("override_plano")
    }

    fun observarOverride(): Flow<String?> {
        Timber.d("AssinaturaTestOverrideDataSource: Iniciando observação do override")
        return context.assinaturaTestOverrideDataStore.data.map { prefs ->
            val valor = prefs[Keys.OVERRIDE_PLANO]
            Timber.d("AssinaturaTestOverrideDataSource: Override observado: $valor")
            valor
        }
    }

    suspend fun salvarOverride(plano: String?) {
        Timber.i("AssinaturaTestOverrideDataSource: Salvando override: $plano")
        try {
            context.assinaturaTestOverrideDataStore.edit { prefs ->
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
        val PLANO = stringPreferencesKey("plano")
    }

    fun observarPlanoOverride(): Flow<PlanoAssinatura?> {
        return context.assinaturaTestOverrideDataStore.data.map { prefs ->
            prefs[Keys.PLANO]
                ?.let { runCatching { PlanoAssinatura.valueOf(it) }.getOrNull() }
        }
    }

    suspend fun salvarPlanoOverride(plano: PlanoAssinatura) {
        context.assinaturaTestOverrideDataStore.edit { prefs ->
            prefs[Keys.PLANO] = plano.name
        }
    }

    suspend fun limpar() {
        context.assinaturaTestOverrideDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
