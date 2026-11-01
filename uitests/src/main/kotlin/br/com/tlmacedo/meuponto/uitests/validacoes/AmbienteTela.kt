package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.uitests.Robo
import org.junit.Assume.assumeTrue

/**
 * As validações deste pacote mudam a escala de fonte e a densidade do aparelho. Por isso só rodam
 * quando chamadas por `tools/ui_tests_validacoes.sh`, que faz backup dos dados antes e restaura o
 * aparelho no fim (mesmo se o Gradle for interrompido). Fora dele, os testes são ignorados.
 */
fun exigirModoValidacao() {
    val ligado = InstrumentationRegistry.getArguments().getString("validacoes") == "true"
    assumeTrue("Rode via tools/ui_tests_validacoes.sh (altera fonte/densidade do aparelho)", ligado)
}

/**
 * Altera escala de fonte e largura em dp do aparelho e devolve tudo ao estado original em [restaurar].
 * A largura é simulada trocando a densidade (`wm density`); a resolução física não muda.
 */
class AmbienteTela(private val robo: Robo) {
    private class Original(val fonte: String, val densidade: String?)

    // Lido só na primeira alteração: em modo normal (testes ignorados) o aparelho nem é consultado.
    private var original: Original? = null

    private fun larguraFisicaPx(): Int =
        Regex("Physical size: (\\d+)x(\\d+)").find(robo.shell("wm size"))
            ?.groupValues?.drop(1)?.minOf { it.toInt() }
            ?: error("Não consegui ler a resolução física (wm size)")

    fun aplicar(fonte: Float? = null, larguraDp: Int? = null) {
        if (original == null) {
            original = Original(
                fonte = robo.shell("settings get system font_scale").trim(),
                densidade = Regex("Override density: (\\d+)").find(robo.shell("wm density"))?.groupValues?.get(1)
            )
        }
        if (fonte != null) robo.shell("settings put system font_scale $fonte")
        if (larguraDp != null) robo.shell("wm density ${(larguraFisicaPx() * 160f / larguraDp).toInt().coerceAtLeast(72)}")
        robo.device.waitForIdle()
        Thread.sleep(1_000)
    }

    fun restaurar() {
        val o = original ?: return
        if (o.fonte.isBlank() || o.fonte == "null") robo.shell("settings delete system font_scale")
        else robo.shell("settings put system font_scale ${o.fonte}")
        if (o.densidade != null) robo.shell("wm density ${o.densidade}") else robo.shell("wm density reset")
        robo.device.waitForIdle()
        original = null
    }
}
