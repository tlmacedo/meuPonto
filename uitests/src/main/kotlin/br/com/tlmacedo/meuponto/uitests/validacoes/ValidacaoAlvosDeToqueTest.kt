package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import br.com.tlmacedo.meuponto.uitests.Robo
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pendência do redesenho: acessibilidade padrão Android — toque mínimo de 48dp.
 * Percorre as telas principais com a fonte atual do aparelho e lista todo elemento clicável
 * menor que 48dp em alguma dimensão. Somente leitura (não toca em nada além de navegar).
 */
@RunWith(AndroidJUnit4::class)
class ValidacaoAlvosDeToqueTest {
    private val robo = Robo()

    @Before
    fun preparar() = exigirModoValidacao()

    @Test
    fun alvosClicaveisTemAoMenos48dp() {
        val pisoPx = (48f * robo.contexto.resources.displayMetrics.density).toInt() - 1
        val violacoes = mutableListOf<String>()
        for (tela in TELAS_PRINCIPAIS) {
            val nome = tela.nome
            runCatching {
                robo.reiniciarApp()
                robo.chegarEm(tela)
                robo.device.waitForIdle()
                robo.device.findObjects(By.clickable(true).pkg(Robo.PACOTE))
                    .lerSemObsoletos { it.visibleBounds to (it.contentDescription ?: it.text ?: it.className) }
                    .forEach { (b, rotulo) ->
                        // Elementos parcialmente fora da tela aparecem cortados: só julga os inteiros.
                        val inteiro = b.top > 0 && b.bottom < robo.device.displayHeight
                        if (inteiro && (b.width() < pisoPx || b.height() < pisoPx)) {
                            violacoes += "$nome: \"$rotulo\" ${b.width()}x${b.height()}px (piso $pisoPx)"
                        }
                    }
                robo.capturar("toque_$nome")
            }.onFailure { violacoes += "$nome: não consegui abrir (${it.message?.lineSequence()?.first()})" }
        }
        assertThat(violacoes).isEmpty()
    }
}
