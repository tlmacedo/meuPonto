// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/bloqueio/AplicadorDeVisibilidade.kt
package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.RegraDeVisibilidade
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.VisibilidadeDaJanela
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import timber.log.Timber

/** Leva a [RegraDeVisibilidade] até a janela de uma Activity (C-100). */
object AplicadorDeVisibilidade {

    /** Estado de quem ainda não sabe o que o usuário escolheu: protege tudo. */
    private val ENQUANTO_NAO_LEU = VisibilidadeDaJanela(flagSecure = true, miniaturaNosRecentes = false)

    private const val ESPERA_INICIAL_MS = 500L
    private const val ESPERA_MAXIMA_MS = 10_000L

    fun aplicar(activity: Activity, visibilidade: VisibilidadeDaJanela) {
        if (visibilidade.flagSecure) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.setRecentsScreenshotEnabled(visibilidade.miniaturaNosRecentes)
        }
    }

    /**
     * Chamar no `onCreate`, antes do `setContent`. A leitura da preferência é assíncrona, então a
     * janela nasce protegida (sem tocar no disco na thread principal) e é liberada quando o valor
     * chega; daí em diante acompanha cada mudança. Se a leitura falhar, continua protegida e tenta de novo.
     */
    fun acompanhar(activity: ComponentActivity, preferencias: PreferenciasRepository) {
        aplicar(activity, ENQUANTO_NAO_LEU)
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    preferencias.observarConfiguracaoVisibilidade(),
                    preferencias.observarConfiguracaoBloqueio(),
                ) { visibilidade, bloqueio ->
                    // Com a biometria, a miniatura some dos recentes (Android 13+).
                    RegraDeVisibilidade.calcular(Build.VERSION.SDK_INT, visibilidade, bloqueio.biometria)
                }
                    .distinctUntilChanged()
                    .retryWhen { erro, tentativa ->
                        // Falha de leitura não pode deixar a janela protegida até o app fechar:
                        // segue protegida e tenta de novo, com espera crescente até o teto.
                        if (erro !is IOException) return@retryWhen false
                        Timber.e(erro, "evento=privacidade_visibilidade_leitura_falhou tentativa=%d", tentativa)
                        delay(minOf(ESPERA_INICIAL_MS shl tentativa.coerceAtMost(5).toInt(), ESPERA_MAXIMA_MS))
                        true
                    }
                    .collect { aplicar(activity, it) }
            }
        }
    }
}
