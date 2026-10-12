package br.com.tlmacedo.meuponto.uitests

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Item 4 da checklist manual: com o aparelho em modo avião o app abre normalmente e a tela de
 * notificações segue funcionando (a sincronização do catálogo falha em silêncio).
 * O modo avião é desligado ao final, mesmo se o teste falhar.
 */
@RunWith(AndroidJUnit4::class)
class NotificacoesSemRedeTest {
    private val robo = Robo()

    @Before
    fun ligarModoAviao() {
        robo.shell("cmd connectivity airplane-mode enable")
        assertThat(robo.shell("settings get global airplane_mode_on").trim()).isEqualTo("1")
    }

    @After
    fun desligarModoAviao() {
        robo.shell("cmd connectivity airplane-mode disable")
    }

    @Test
    fun appAbreENotificacoesFuncionamEmModoAviao() {
        robo.reiniciarApp()
        assertThat(robo.appEstaVivo()).isTrue()
        robo.capturar("sem_rede_home")

        robo.irParaNotificacoes()
        robo.rolarAteEstilo()
        assertThat(robo.selecionadas().values.count { it }).isEqualTo(1)
        assertThat(robo.appEstaVivo()).isTrue()
        robo.capturar("sem_rede_estilo")
    }
}
