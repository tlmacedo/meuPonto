package br.com.tlmacedo.meuponto.uitests

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Validação automática (e visual) da preferência "Estilo das mensagens" em
 * Configurações → Notificações. Substitui os itens 1 e 4 da checklist manual da versão 1.2.38.
 * O tom original do usuário é restaurado ao final de cada teste.
 */
@RunWith(AndroidJUnit4::class)
class NotificacoesEstiloMensagensTest {
    private val robo = Robo()
    private lateinit var tomOriginal: Tom

    @Before
    fun abrirTela() {
        robo.reiniciarApp()
        robo.irParaNotificacoes()
        robo.rolarAteEstilo()
        tomOriginal = robo.tomSelecionado()
    }

    @After
    fun restaurarTom() {
        if (!::tomOriginal.isInitialized) return
        robo.reiniciarApp()
        robo.irParaNotificacoes()
        robo.rolarAteEstilo()
        if (robo.tomSelecionado() != tomOriginal) {
            robo.selecionar(tomOriginal)
            robo.aguardarTomSelecionado(tomOriginal)
        }
    }

    @Test
    fun secaoMostraAsTresOpcoesEOAviso() {
        Tom.values().forEach { assertThat(robo.existe(By.text(it.rotulo))).isTrue() }
        assertThat(robo.existe(By.textContains("sempre usam texto sério"))).isTrue()
        robo.capturar("estilo_secao")
    }

    @Test
    fun exatamenteUmaOpcaoFicaSelecionada() {
        assertThat(robo.selecionadas().values.count { it }).isEqualTo(1)
    }

    @Test
    fun cadaTomEscolhidoPersisteDepoisDeReabrirOApp() {
        Tom.values().forEach { tom ->
            robo.selecionar(tom)
            assertThat(robo.aguardarTomSelecionado(tom)).isTrue()
            assertThat(robo.tomSelecionado()).isEqualTo(tom)
            robo.capturar("estilo_${tom.name.lowercase()}_antes_de_reabrir")

            robo.reiniciarApp()
            robo.irParaNotificacoes()
            robo.rolarAteEstilo()
            assertThat(robo.tomSelecionado()).isEqualTo(tom)
            robo.capturar("estilo_${tom.name.lowercase()}_depois_de_reabrir")
        }
    }

    @Test
    fun buscaDasConfiguracoesEncontraEstiloERolaAteASecao() {
        robo.reiniciarApp()
        robo.clicar(By.desc("Mais opções"))
        robo.clicar(By.text("Configurações"))
        robo.clicar(By.desc("Buscar nas configurações"))
        robo.aguardar(By.clazz("android.widget.EditText")).text = "Estilo das mensagens"

        robo.clicar(By.text("Estilo das mensagens").clazz("android.widget.TextView"))

        // Deve cair na tela de Notificações já rolada até a seção.
        assertThat(robo.existe(By.text("Estilo das mensagens"))).isTrue()
        assertThat(robo.existe(By.text("Misturar"))).isTrue()
        robo.capturar("estilo_busca_destino")
    }
}
