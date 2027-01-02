package br.com.tlmacedo.meuponto.presentation.restauracao

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.lifecycleScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoDoPortao
import br.com.tlmacedo.meuponto.data.local.restauracao.MotivoDoPortao
import br.com.tlmacedo.meuponto.data.local.restauracao.NotificacaoDeParada
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.TAG_DA_PARTIDA
import br.com.tlmacedo.meuponto.data.local.restauracao.diagnosticoDaRestauracao
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.MainActivity
import br.com.tlmacedo.meuponto.presentation.bloqueio.BarrasDoSistema
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.SUPORTE_EMAIL
import br.com.tlmacedo.meuponto.presentation.util.encerrarProcesso
import br.com.tlmacedo.meuponto.presentation.util.reiniciarParaAplicar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Abre no lugar do app quando a restauração não pôde terminar (C-122, spec §8.3 e §9). Sem Hilt, ViewModel, Timber nem
 * preferências: nada do app pode rodar sobre dados pela metade. Por isso o tema é o do aparelho, não o escolhido no app.
 */
class RestauracaoParadaActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (motivoDoPortaoFechado()) {
            // O toque na notificação pode iniciar um processo novo, e a nova tentativa dar certo.
            null -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return
            }
            MotivoDoPortao.AguardandoDesbloqueio -> return reiniciarParaAplicar(encerrar = encerrar)
            else -> NotificacaoDeParada.cancelar(this)
        }
        enableEdgeToEdge()
        setContent {
            MeuPontoTheme {
                BarrasDoSistema(this, TEMA_DO_APARELHO)
                RestauracaoParadaConteudo(
                    tentouAgora = intent.getBooleanExtra(EXTRA_DEPOIS_DE_TENTAR, false),
                    // A nova tentativa é a próxima partida: a aplicação nunca roda no processo atual.
                    onTentarDeNovo = { reiniciarParaAplicar(depoisDeTentar = true, encerrar = encerrar) },
                    onEnviarDiagnostico = ::enviarDiagnostico,
                )
            }
        }
    }

    private fun enviarDiagnostico() {
        lifecycleScope.launch {
            val texto = withContext(Dispatchers.IO) { diagnosticoDaRestauracao(applicationContext) }
            val envio = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPORTE_EMAIL))
                .putExtra(Intent.EXTRA_SUBJECT, texto.lineSequence().first())
                .putExtra(Intent.EXTRA_TEXT, texto)
            try {
                startActivity(Intent.createChooser(envio, getString(R.string.backup_parada_enviar_diagnostico)))
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG_DA_PARTIDA, textoTecnico("nenhum app recebe o diagnóstico"), e)
            }
        }
    }

    companion object {
        private const val TEMA_DO_APARELHO = "system"

        /** Esta abertura veio de "Tentar de novo" (P26). Só vai no `Intent`, e nenhuma decisão o lê. */
        const val EXTRA_DEPOIS_DE_TENTAR = "br.com.tlmacedo.meuponto.EXTRA_DEPOIS_DE_TENTAR"

        @VisibleForTesting
        internal var encerrar: () -> Unit = ::encerrarProcesso

        fun intent(context: Context, depoisDeTentar: Boolean = false): Intent =
            Intent(context, RestauracaoParadaActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .apply { if (depoisDeTentar) putExtra(EXTRA_DEPOIS_DE_TENTAR, true) }
    }
}

private fun motivoDoPortaoFechado(): MotivoDoPortao? = (PortaoDaPartida.estado as? EstadoDoPortao.Fechado)?.motivo

/**
 * Para as telas do app, logo depois de `super.onCreate()`: com o portão fechado, abre a tela de parada no lugar delas.
 * O aparelho que ainda não tinha sido desbloqueado não tem restauração parada: basta o processo nascer de novo.
 *
 * @param depoisDeTentar repassado à tela de parada (P26)
 * @return `true` se a tela deve parar por aqui, sem usar o que o Hilt injetou
 */
internal fun Activity.desviarComPortaoFechado(depoisDeTentar: Boolean = false): Boolean {
    when (motivoDoPortaoFechado()) {
        null -> return false
        MotivoDoPortao.AguardandoDesbloqueio -> reiniciarParaAplicar(encerrar = RestauracaoParadaActivity.encerrar)
        else -> {
            startActivity(RestauracaoParadaActivity.intent(this, depoisDeTentar))
            finish()
        }
    }
    return true
}
