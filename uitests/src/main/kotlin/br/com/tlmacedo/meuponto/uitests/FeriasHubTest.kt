package br.com.tlmacedo.meuponto.uitests

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Valida o hub de Férias (Configurações → Meus Empregos → emprego → Férias): título, aviso legal e,
 * quando o emprego tem admissão, ao menos um cartão de ciclo. Somente leitura: não grava nem edita nada.
 */
@RunWith(AndroidJUnit4::class)
class FeriasHubTest {
    private val robo = Robo()

    @Before
    fun abrirHubDeFerias() {
        robo.reiniciarApp()
        robo.clicar(By.desc("Mais opções"))
        robo.clicar(By.text("Configurações"))
        robo.rolarAte(By.text("Meus Empregos"))
        robo.clicar(By.text("Meus Empregos"))
        // Abre o primeiro emprego da lista (os cartões não têm texto fixo): primeiro item clicável fora da barra e do botão Novo.
        robo.device.waitForIdle()
        val cartao = robo.device.findObjects(By.clickable(true))
            .filter { it.contentDescription != "Novo emprego" && it.contentDescription != "Voltar" }
            .filter { it.visibleBounds.top > robo.device.displayHeight / 8 }
            .minByOrNull { it.visibleBounds.top }
            ?: error("Nenhum emprego listado")
        cartao.click()
        robo.rolarAte(By.text("Férias"))
        robo.clicar(By.text("Férias"))
    }

    @Test
    fun hubMostraTituloEAvisoLegal() {
        assertThat(robo.existe(By.text("Férias"))).isTrue()
        assertThat(robo.existe(By.textContains("estimativas informativas"))).isTrue()
        robo.capturar("ferias_hub")
    }

    @Test
    fun comAdmissaoMostraAoMenosUmCartaoDeCiclo() {
        // Sem admissão o hub pede o cadastro; nesse caso não há ciclo a verificar.
        if (robo.existe(By.textContains("admissão"), tempoMs = 1_500)) return
        assertThat(robo.existe(By.textStartsWith("Ciclo "))).isTrue()
    }
}
