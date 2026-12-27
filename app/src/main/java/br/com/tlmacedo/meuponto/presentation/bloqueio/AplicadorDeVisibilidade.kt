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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

/** Leva a [RegraDeVisibilidade] até a janela de uma Activity (C-100). */
object AplicadorDeVisibilidade {

    /** Estado de quem ainda não sabe o que o usuário escolheu: protege tudo. */
    private val ENQUANTO_NAO_LEU = VisibilidadeDaJanela(flagSecure = true, miniaturaNosRecentes = false)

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
     * chega; daí em diante acompanha cada mudança. Se a leitura falhar, continua protegida.
     */
    fun acompanhar(activity: ComponentActivity, preferencias: PreferenciasRepository) {
        aplicar(activity, ENQUANTO_NAO_LEU)
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                preferencias.observarConfiguracaoVisibilidade()
                    .map { config ->
                        // A biometria ainda não tem efeito; passa a contar na tarefa 8.
                        RegraDeVisibilidade.calcular(Build.VERSION.SDK_INT, config, biometriaLigada = false)
                    }
                    .distinctUntilChanged()
                    .catch { erro ->
                        if (erro !is IOException) throw erro
                        Timber.e(erro, "evento=privacidade_visibilidade_leitura_falhou")
                    }
                    .collect { aplicar(activity, it) }
            }
        }
    }
}
