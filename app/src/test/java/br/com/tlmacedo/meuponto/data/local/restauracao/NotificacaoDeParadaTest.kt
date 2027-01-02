package br.com.tlmacedo.meuponto.data.local.restauracao

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ContextWrapper
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.PartidaSimulada
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.restauracao.RestauracaoParadaActivity
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** A notificação de restauração parada, sem `super.onCreate()` da aplicação (C-122, spec §8.5, plano Tarefa 4.3). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "pt-rBR")
class NotificacaoDeParadaTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val pastas = PastasRestauracao.de(context)
    private val gerenciador = context.getSystemService(NotificationManager::class.java)

    @After
    fun desfazer() = PortaoDaPartida.redefinir()

    private fun ativas(): List<Notification> = shadowOf(gerenciador).allNotifications

    private fun partida(): PartidaSimulada = PartidaSimulada(context).anexar().apply { app.onCreate() }

    private fun partidaParada(): PartidaSimulada {
        File(pastas.trabalho, "desconhecido").mkdirs()
        return partida().also {
            assertThat(PortaoDaPartida.aberto).isFalse()
            assertThat(it.injetou()).isFalse()
        }
    }

    @Test
    fun `avisa com canal, texto e toque proprios`() {
        partidaParada()
        val canal = gerenciador.getNotificationChannel(NotificacaoDeParada.CANAL)
        assertThat(canal.name.toString()).isEqualTo("Restauração de backup")
        assertThat(canal.description).isEqualTo("Avisa quando uma restauração de backup não termina.")
        assertThat(canal.importance).isEqualTo(NotificationManager.IMPORTANCE_DEFAULT)

        val aviso = ativas().single()
        val texto = "Toque para resolver. O registro automático de ponto, os lembretes e o backup automático estão parados."
        assertThat(aviso.channelId).isEqualTo(NotificacaoDeParada.CANAL)
        assertThat(aviso.extras.getCharSequence(Notification.EXTRA_TITLE).toString()).isEqualTo("A restauração não terminou")
        assertThat(aviso.extras.getCharSequence(Notification.EXTRA_TEXT).toString()).isEqualTo(texto)
        assertThat(aviso.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString()).isEqualTo(texto)
        assertThat(aviso.smallIcon.resId).isEqualTo(R.drawable.ic_launcher_foreground)
        assertThat(aviso.flags and Notification.FLAG_ONLY_ALERT_ONCE).isNotEqualTo(0)
        assertThat(aviso.actions).isNull()

        val toque = shadowOf(aviso.contentIntent).savedIntent
        assertThat(toque.component?.className).isEqualTo(RestauracaoParadaActivity::class.java.name)
        assertThat(toque.extras).isNull()
    }

    @Test
    fun `a partida seguinte atualiza a mesma, e a mostra de novo se foi dispensada`() {
        partidaParada()
        partidaParada()
        assertThat(ativas()).hasSize(1)
        gerenciador.cancelAll()
        partidaParada()
        assertThat(ativas()).hasSize(1)
    }

    @Test
    fun `esperando o desbloqueio nao avisa`() {
        shadowOf(context.getSystemService(UserManager::class.java)).setUserUnlocked(false)
        partida()
        assertThat(PortaoDaPartida.estado).isEqualTo(EstadoDoPortao.Fechado(MotivoDoPortao.AguardandoDesbloqueio))
        assertThat(ativas()).isEmpty()
    }

    @Test
    fun `a tela de parada cancela o aviso`() {
        partidaParada()
        Robolectric.buildActivity(RestauracaoParadaActivity::class.java).setup()
        assertThat(ativas()).isEmpty()
    }

    @Test
    fun `sem permissao ou sem o servico, nao lanca`() {
        PortaoDaPartida.decidir(ResultadoDaPartida.Parada(MotivoParada.PASTA_ILEGIVEL, null, null, ""))
        shadowOf(gerenciador).setNotificationsEnabled(false)
        NotificacaoDeParada.mostrar(context)
        val recusa = object : ContextWrapper(context) {
            override fun getSystemService(name: String): Any? = throw SecurityException("de teste")
        }
        NotificacaoDeParada.mostrar(recusa)
        NotificacaoDeParada.cancelar(recusa)
    }
}
