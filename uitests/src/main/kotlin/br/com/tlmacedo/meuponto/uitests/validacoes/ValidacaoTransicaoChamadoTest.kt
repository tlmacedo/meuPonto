package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import br.com.tlmacedo.meuponto.uitests.Robo
import com.google.common.truth.Truth.assertThat
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Pendência: shared element chamado → detalhe (onda 4) depende do aval do usuário sobre a fluidez.
 * Mede a fluidez da transição atual (lista → detalhe → lista) com `dumpsys gfxinfo`: % de quadros
 * lentos e percentil 90. O número vai para `jank_chamado.txt` junto das capturas, como base de
 * comparação caso o shared element seja implementado. Só lê: abre um chamado existente e volta.
 * Build debug é mais lento que release: o limite é folgado e o valor absoluto é o que importa.
 */
@RunWith(AndroidJUnit4::class)
class ValidacaoTransicaoChamadoTest {
    private val robo = Robo()

    @Before
    fun preparar() = exigirModoValidacao()

    @Test
    fun transicaoListaDetalheTemFluidezAceitavel() {
        robo.reiniciarApp()
        robo.irParaChamados()
        val alturaMinima = (72f * robo.contexto.resources.displayMetrics.density).toInt()
        assumeTrue("Nenhum chamado na lista para abrir: nada a medir", abrirPrimeiroChamado(alturaMinima, clicar = false))
        robo.capturar("chamado_lista")

        robo.shell("dumpsys gfxinfo ${Robo.PACOTE} reset")
        repeat(RODADAS) {
            val antes = textosVisiveis()
            check(abrirPrimeiroChamado(alturaMinima, clicar = true)) { "O primeiro chamado sumiu da lista" }
            robo.device.waitForIdle()
            val depois = textosVisiveis()
            assertThat(depois).isNotEqualTo(antes) // o detalhe realmente abriu
            if (it == 0) robo.capturar("chamado_detalhe")
            robo.shell("input keyevent KEYCODE_BACK")
            robo.device.waitForIdle()
        }
        val quadros = robo.shell("dumpsys gfxinfo ${Robo.PACOTE}")
        val lentos = Regex("Janky frames: (\\d+) \\(([\\d.]+)%\\)").find(quadros)
        val total = Regex("Total frames rendered: (\\d+)").find(quadros)?.groupValues?.get(1)
        val p90 = Regex("90th percentile: (\\d+)ms").find(quadros)?.groupValues?.get(1)
        val resumo = "rodadas=$RODADAS quadros=$total lentos=${lentos?.groupValues?.get(1)} " +
            "(${lentos?.groupValues?.get(2)}%) p90=${p90}ms"
        val pasta = InstrumentationRegistry.getInstrumentation().context.getExternalFilesDir("telas")
        pasta?.let { File(it, "jank_chamado.txt").writeText(resumo + "\n") }
        println("FLUIDEZ_CHAMADO $resumo")

        assertThat(lentos).isNotNull()
        assertThat(lentos!!.groupValues[2].toFloat()).isAtMost(LIMITE_QUADROS_LENTOS_PCT)
    }

    private fun textosVisiveis() = robo.device.findObjects(By.pkg(Robo.PACOTE)).lerSemObsoletos { it.text }.toSet()

    /** Acha (e, com [clicar], toca) o primeiro item alto da lista; tolera elementos obsoletos. */
    private fun abrirPrimeiroChamado(alturaMinima: Int, clicar: Boolean): Boolean {
        repeat(3) {
            val item = robo.device.findObjects(By.clickable(true).pkg(Robo.PACOTE))
                .mapNotNull { o -> runCatching { o to o.visibleBounds }.getOrNull() }
                .filter { (_, b) -> b.height() >= alturaMinima && b.top > robo.device.displayHeight / 5 }
                .minByOrNull { (_, b) -> b.top }?.first ?: return false
            if (!clicar || runCatching { item.click() }.isSuccess) return true
        }
        return false
    }

    private companion object {
        const val RODADAS = 5
        const val LIMITE_QUADROS_LENTOS_PCT = 25f
    }
}
