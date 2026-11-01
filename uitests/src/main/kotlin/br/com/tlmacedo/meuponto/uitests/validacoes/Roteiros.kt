package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiObject2
import br.com.tlmacedo.meuponto.uitests.Robo
import java.util.regex.Pattern

/** Caminhos até as telas validadas. Somente navegação e leitura: nenhum deles grava dado. */

/** Linhas do painel (SplitFlapRow) são lidas como um único texto, ex.: "08:30" ou "+01:15 h". */
val PADRAO_PAINEL: Pattern = Pattern.compile("^[+\\-−]?\\d{1,3}:\\d{2}.*")

/** Só dentro do app: o relógio da barra de status ("12:06") também casaria com o padrão. */
fun Robo.painelDaHome(): List<UiObject2> = device.findObjects(By.desc(PADRAO_PAINEL).pkg(Robo.PACOTE))

/** Na Home o histórico é um ícone da barra superior (não há barra de navegação inferior). */
fun Robo.irParaHistorico() = clicar(By.descContains("Histórico"))

fun Robo.irParaConfiguracoes() {
    clicar(By.desc("Mais opções"))
    clicar(By.text("Configurações"))
    device.waitForIdle()
}

/**
 * As seções das Configurações começam recolhidas e o toque no título alterna: só expande se o
 * item ainda não estiver à vista, e espera a animação antes de procurá-lo.
 */
fun Robo.abrirItemDaSecao(secao: String, item: String) {
    if (!existe(By.text(item), tempoMs = 1_000)) {
        rolarListaAte(By.text(secao))
        clicar(By.text(secao))
        device.waitForIdle()
        Thread.sleep(800)
    }
    rolarListaAte(By.text(item))
    clicar(By.text(item))
    device.waitForIdle()
}

/**
 * Rola com `input swipe` do shell e espera a árvore de acessibilidade assentar. O gesto injetado pelo
 * UI Automator deixava a árvore do Compose desatualizada (a tela mostrava os itens, a hierarquia não).
 */
fun Robo.rolarListaAte(seletor: BySelector, tentativas: Int = 12): UiObject2 {
    device.findObject(seletor)?.let { return it }
    val x = device.displayWidth / 2
    repeat(tentativas) {
        shell("input swipe $x ${device.displayHeight * 70 / 100} $x ${device.displayHeight * 30 / 100} 250")
        Thread.sleep(700)
        device.findObject(seletor)?.let { return it }
    }
    return aguardar(seletor, 2_000)
}

fun Robo.irParaNotificacoesDasConfiguracoes() {
    irParaConfiguracoes()
    abrirItemDaSecao("Configurações Gerais", "Notificações")
}

fun Robo.irParaFeriasHub() {
    irParaConfiguracoes()
    abrirItemDaSecao("Gestão de Empregos", "Meus Empregos")
    // O cartão do emprego não é "clicável" para o UI Automator e o toque no logo não o abre:
    // o que abre é o nome do emprego, ao lado do logo.
    val logo = aguardar(By.desc("Logo da empresa")).visibleBounds
    val nome = device.findObjects(By.pkg(Robo.PACOTE)).lerSemObsoletos { o ->
        val b = o.visibleBounds
        if (!o.text.isNullOrBlank() && b.left >= logo.right && b.centerY() in logo.top..logo.bottom) o to b.top else null
    }.minByOrNull { it.second }?.first ?: error("Nome do emprego não encontrado")
    nome.click()
    device.waitForIdle()
    rolarListaAte(By.text("Férias"))
    clicar(By.text("Férias"))
}

fun Robo.irParaChamados() {
    irParaConfiguracoes()
    abrirItemDaSecao("Sobre", "Suporte e Chamados")
}

/**
 * Uma tela percorrida pelas validações: [ir] parte da Home e só navega; [confirmar] é algo que só
 * existe na tela de destino (sem ele, um "passou" poderia ser só a tela anterior ou a transição).
 */
data class Tela(val nome: String, val confirmar: BySelector?, val ir: Robo.() -> Unit)

/** Navega até [tela], confere que ela abriu e espera a transição acabar antes de qualquer captura. */
fun Robo.chegarEm(tela: Tela) {
    tela.ir(this)
    tela.confirmar?.let { check(existe(it, tempoMs = 5_000)) { "A tela ${tela.nome} não abriu (não achei $it)" } }
    Thread.sleep(700)
}

/** Telas sem dado do usuário a escolher, percorridas pelas validações de fonte, largura e toque. */
val TELAS_PRINCIPAIS: List<Tela> = listOf(
    Tela("home", By.desc("Pesquisar registros")) { },
    Tela("historico", By.desc("Filtrar dias")) { irParaHistorico() },
    Tela("configuracoes", By.desc("Buscar nas configurações")) { irParaConfiguracoes() },
    Tela("notificacoes", By.text("Notificações")) { irParaNotificacoesDasConfiguracoes() },
    Tela("ferias_hub", By.textContains("estimativas informativas")) { irParaFeriasHub() },
    Tela("chamados", null) { irParaChamados() }
)

/** O relógio da Home atualiza a cada segundo e invalida os elementos: leitura que ignora os já obsoletos. */
inline fun <T> List<UiObject2>.lerSemObsoletos(leitura: (UiObject2) -> T?): List<T> =
    mapNotNull { runCatching { leitura(it) }.getOrNull() }
