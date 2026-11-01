package br.com.tlmacedo.meuponto.uitests

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import java.io.File
import kotlin.math.abs

/** Opções da preferência "Estilo das mensagens", na ordem em que aparecem na tela. */
enum class Tom(val rotulo: String) {
    SERIAS("Sérias"),
    MISTURAR("Misturar"),
    ENGRACADAS("Engraçadas")
}

/**
 * Assistente de UI Automator para dirigir o app MeuPonto (build debug) como um usuário:
 * abre o app, navega pelas Configurações e lê o estado visual das telas.
 */
class Robo {
    private val instr = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice = UiDevice.getInstance(instr)
    val contexto get() = instr.context
    private val densidade = instr.context.resources.displayMetrics.density
    private val pastaTelas: File =
        (instr.context.getExternalFilesDir("telas") ?: instr.context.filesDir).apply { mkdirs() }

    fun shell(comando: String): String = device.executeShellCommand(comando)

    // ---------- ciclo de vida do app ----------

    /** Encerra o app e o abre do zero na tela inicial. */
    fun reiniciarApp() {
        shell("am force-stop $PACOTE")
        device.wakeUp()
        shell("wm dismiss-keyguard")
        shell("am start -W -n $PACOTE/$ATIVIDADE")
        check(device.wait(Until.hasObject(By.pkg(PACOTE)), ESPERA_MS)) { "App não abriu" }
        aguardarTelaInicial()
    }

    /** Espera a barra superior da Home; no caminho, responde à pergunta única sobre a splash. */
    private fun aguardarTelaInicial() {
        val limite = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < limite) {
            if (device.hasObject(By.desc("Mais opções"))) return
            device.findObject(By.text("Continuar exibindo"))?.let { runCatching { it.click() } }
            Thread.sleep(500)
        }
        error("Tela inicial não apareceu\n${resumoTela()}")
    }

    fun appEstaVivo(): Boolean = shell("pidof $PACOTE").isNotBlank()

    // ---------- navegação ----------

    /** Home → Mais opções → Configurações → Configurações Gerais → Notificações. */
    fun irParaNotificacoes() {
        clicar(By.desc("Mais opções"))
        clicar(By.text("Configurações"))
        rolarAte(By.text("Configurações Gerais"))
        if (device.findObject(By.text("Lembretes e alertas de ponto")) == null) {
            clicar(By.text("Configurações Gerais"))
        }
        rolarAte(By.text("Notificações"))
        clicar(By.text("Notificações"))
        device.waitForIdle()
    }

    /** Rola a tela de Notificações até que as três opções de estilo estejam visíveis. */
    fun rolarAteEstilo() {
        rolarAte(By.text("Estilo das mensagens"))
        repeat(4) {
            if (radios().size == 3 && device.hasObject(By.textContains("Avisos importantes"))) return
            rolar()
        }
        check(radios().size == 3) { "As três opções de estilo não ficaram visíveis" }
    }

    fun voltarAoInicio() {
        shell("input keyevent KEYCODE_HOME")
    }

    // ---------- leitura e ação sobre o estilo ----------

    private fun radios(): List<UiObject2> =
        device.findObjects(By.clazz("android.widget.RadioButton")).sortedBy { it.visibleBounds.top }

    fun selecionar(tom: Tom) {
        radios()[tom.ordinal].click()
        device.waitForIdle()
    }

    /** Estado visual de cada opção: o miolo do botão de rádio é preenchido só na selecionada. */
    fun selecionadas(): Map<Tom, Boolean> {
        val tela = capturar("estado")
        val lista = radios()
        return Tom.values().associateWith { tom ->
            val b = lista[tom.ordinal].visibleBounds
            val cy = b.centerY()
            val centro = tela.getPixel(b.left + (RAIO_CENTRO_DP * densidade).toInt(), cy)
            val fundo = tela.getPixel(b.left + b.width() * 7 / 10, cy)
            distancia(centro, fundo) > LIMIAR_COR
        }
    }

    fun tomSelecionado(): Tom {
        val marcadas = selecionadas().filterValues { it }.keys
        check(marcadas.size == 1) { "Esperava exatamente 1 opção selecionada, achei: $marcadas" }
        return marcadas.single()
    }

    /** A seleção passa pelo DataStore e atualiza a tela depois do toque: espera até [tempoMs]. */
    fun aguardarTomSelecionado(tom: Tom, tempoMs: Long = 5_000): Boolean {
        val limite = System.currentTimeMillis() + tempoMs
        while (System.currentTimeMillis() < limite) {
            if (selecionadas()[tom] == true) return true
            Thread.sleep(250)
        }
        return false
    }

    // ---------- utilitários ----------

    /** Espera o elemento e clica, repetindo se a tela se redesenhar entre a busca e o clique. */
    fun clicar(seletor: BySelector) {
        repeat(3) {
            try {
                aguardar(seletor).click()
                return
            } catch (e: StaleObjectException) {
                device.waitForIdle()
            }
        }
        aguardar(seletor).click()
    }

    fun aguardar(seletor: BySelector, tempoMs: Long = ESPERA_MS): UiObject2 =
        device.wait(Until.findObject(seletor), tempoMs)
            ?: run {
                salvarEvidenciaDaFalha()
                error("Elemento não encontrado: $seletor\n${resumoTela()}")
            }

    /** Guarda a tela e a hierarquia do momento da falha (a última falha sobrescreve a anterior). */
    private fun salvarEvidenciaDaFalha() {
        runCatching { device.takeScreenshot(File(pastaTelas, "falha.png")) }
        runCatching { device.dumpWindowHierarchy(File(pastaTelas, "falha_hierarquia.xml")) }
    }

    fun existe(seletor: BySelector, tempoMs: Long = 3_000): Boolean =
        device.wait(Until.hasObject(seletor), tempoMs) == true

    fun rolar() {
        val w = device.displayWidth
        val h = device.displayHeight
        device.swipe(w / 2, h * 70 / 100, w / 2, h * 30 / 100, 25)
        device.waitForIdle()
    }

    fun rolarAte(seletor: BySelector, tentativas: Int = 10): UiObject2 {
        repeat(tentativas) {
            device.findObject(seletor)?.let { return it }
            rolar()
        }
        return aguardar(seletor, 2_000)
    }

    /** Salva uma captura de tela (puxada pelo script tools/ui_tests.sh) e devolve o bitmap. */
    fun capturar(nome: String): Bitmap {
        val arquivo = File(pastaTelas, "$nome.png")
        check(device.takeScreenshot(arquivo)) { "Falha ao capturar a tela" }
        return BitmapFactory.decodeFile(arquivo.path)
    }

    private fun resumoTela(): String =
        device.findObjects(By.pkg(PACOTE)).mapNotNull { runCatching { it.text ?: it.contentDescription }.getOrNull() }.take(40).joinToString(" | ")

    private fun distancia(a: Int, b: Int) =
        abs(Color.red(a) - Color.red(b)) + abs(Color.green(a) - Color.green(b)) + abs(Color.blue(a) - Color.blue(b))

    companion object {
        const val PACOTE = "br.com.tlmacedo.meuponto.debug"
        const val ATIVIDADE = "br.com.tlmacedo.meuponto.presentation.MainActivity"
        const val ESPERA_MS = 15_000L
        private const val RAIO_CENTRO_DP = 12
        private const val LIMIAR_COR = 120
    }
}
