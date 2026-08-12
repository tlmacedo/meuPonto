// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/preferences/BancoHorasPreferences.kt
package br.com.tlmacedo.meuponto.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Flags locais relacionadas ao banco de horas que não pertencem ao domínio
 * (não são dados do usuário, só controle de execução única de rotinas).
 */
@Singleton
class BancoHorasPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    companion object {
        private const val PREFS_NAME = "banco_horas_prefs"
        private const val KEY_RECALCULO_SALDOS_FECHAMENTO_V1 =
            "recalculo_saldos_fechamento_v1_executado"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Indica se a correção retroativa de saldos de fechamento (CHM-20260811-FC61133A,
     * unificação do motor de cálculo) já foi executada nesta instalação.
     */
    var recalculoSaldosFechamentoV1Executado: Boolean
        get() = prefs.getBoolean(KEY_RECALCULO_SALDOS_FECHAMENTO_V1, false)
        set(value) = prefs.edit().putBoolean(KEY_RECALCULO_SALDOS_FECHAMENTO_V1, value).apply()
}
