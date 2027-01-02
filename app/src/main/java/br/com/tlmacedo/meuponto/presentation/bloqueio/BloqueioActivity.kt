package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.os.Build
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.presentation.restauracao.desviarComPortaoFechado
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Tela opaca por cima da `MainActivity` enquanto o app está bloqueado (C-100). Só fecha quando o
 * estado do controle vira `ABERTO`; o voltar manda o app para o segundo plano.
 */
@AndroidEntryPoint
class BloqueioActivity : FragmentActivity() {
    private val viewModel: BloqueioViewModel by viewModels()

    @Inject
    lateinit var autenticador: AutenticadorDoAparelho

    @Inject
    lateinit var preferenciasRepository: PreferenciasRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // C-122: o sistema recria o topo da tarefa direto, sem passar pela MainActivity.
        if (desviarComPortaoFechado()) return
        AplicadorDeVisibilidade.acompanhar(this, preferenciasRepository)
        enableEdgeToEdge()
        // Em toda instância: é o que entrega o resultado a esta tela depois de uma recriação.
        val pedido = autenticador.registrar(this, viewModel::aoTerminar)
        val abrirJanela = {
            pedido.pedir(
                getString(R.string.privacidade_janela_titulo),
                getString(R.string.privacidade_janela_subtitulo),
            )
        }
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }
        setContent {
            val tema by viewModel.tema.collectAsState()
            val corDinamica by viewModel.corDinamica.collectAsState()
            val erro by viewModel.erro.collectAsState()
            MeuPontoTheme(
                temaForcado = tema,
                dynamicColor = corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                BarrasDoSistema(this, tema)
                BloqueioScreen(erro = erro, onDesbloquear = { viewModel.pedirConfirmacao(abrirJanela) })
            }
        }
        lifecycleScope.launch {
            // Só retomada: com o estado da janela já salvo o BiometricPrompt ignora o pedido.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.estado.collect { estado ->
                    when (estado) {
                        EstadoBloqueio.ABERTO -> fechar()
                        EstadoBloqueio.BLOQUEADO -> viewModel.aoFicarPronta(abrirJanela)
                        EstadoBloqueio.CARREGANDO -> Unit
                    }
                }
            }
        }
    }

    private fun fechar() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
