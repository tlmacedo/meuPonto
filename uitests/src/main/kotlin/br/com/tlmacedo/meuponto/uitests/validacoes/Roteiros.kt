package br.com.tlmacedo.meuponto.uitests.validacoes

import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import br.com.tlmacedo.meuponto.uitests.Robo
import java.util.regex.Pattern

/** Caminhos até as telas validadas. Somente navegação e leitura: nenhum deles grava dado. */

/** Linhas do painel (SplitFlapRow) são lidas como um único texto, ex.: "08:30" ou "+01:15 h". */
val PADRAO_PAINEL: Pattern = Pattern.compile("^[+\\-−]?\\d{1,3}:\\d{2}.*")

fun Robo.painelDaHome(): List<UiObject2> = device.findObjects(By.desc(PADRAO_PAINEL))

fun Robo.irParaHistorico() = clicar(By.text("Histórico"))

fun Robo.irParaConfiguracoes() {
    clicar(By.text("Configurações"))
    device.waitForIdle()
}

fun Robo.irParaFeriasHub() {
    irParaConfiguracoes()
    rolarAte(By.text("Meus Empregos"))
    clicar(By.text("Meus Empregos"))
    device.waitForIdle()
    val cartao = device.findObjects(By.clickable(true))
        .filter { it.contentDescription != "Novo emprego" && it.contentDescription != "Voltar" }
        .filter { it.visibleBounds.top > device.displayHeight / 8 }
        .minByOrNull { it.visibleBounds.top }
        ?: error("Nenhum emprego listado")
    cartao.click()
    rolarAte(By.text("Férias"))
    clicar(By.text("Férias"))
}

/** A seção "Sobre" é recolhível: abre só se o item ainda não estiver à vista. */
fun Robo.irParaChamados() {
    irParaConfiguracoes()
    if (!existe(By.text("Suporte e Chamados"), tempoMs = 1_000)) {
        rolarAte(By.text("Sobre"))
        clicar(By.text("Sobre"))
    }
    rolarAte(By.text("Suporte e Chamados"))
    clicar(By.text("Suporte e Chamados"))
    device.waitForIdle()
}

/** Uma tela percorrida pelas validações: [ir] parte da Home e só navega. */
data class Tela(val nome: String, val ir: Robo.() -> Unit)

/** Telas sem dado do usuário a escolher, percorridas pelas validações de fonte, largura e toque. */
val TELAS_PRINCIPAIS: List<Tela> = listOf(
    Tela("home") { },
    Tela("historico") { irParaHistorico() },
    Tela("configuracoes") { irParaConfiguracoes() },
    Tela("notificacoes") { irParaNotificacoes() },
    Tela("ferias_hub") { irParaFeriasHub() },
    Tela("chamados") { irParaChamados() }
)
