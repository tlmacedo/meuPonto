package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import timber.log.Timber

/** Como terminou o pedido de confirmação. */
enum class ResultadoAutenticacao { CONFIRMADO, CANCELADO, FALHOU }

/** Confirmação com a credencial do próprio aparelho: digital, rosto, PIN, padrão ou senha (C-100). */
interface AutenticadorDoAparelho {
    /** true se o aparelho tem digital, rosto ou bloqueio de tela que o BiometricPrompt aceite. */
    fun temCredencial(): Boolean

    /**
     * true só quando o Android confirma que o aparelho não tem PIN, padrão nem senha. Um erro
     * passageiro do sensor não conta: o bloqueio só pode ser desligado sozinho com a ausência
     * confirmada, nunca por uma resposta indeterminada.
     */
    fun semBloqueioDeTela(): Boolean

    /** Abre a janela do Android; [aoTerminar] é chamado na thread principal. */
    fun pedir(
        activity: FragmentActivity,
        titulo: String,
        subtitulo: String,
        aoTerminar: (ResultadoAutenticacao) -> Unit,
    )
}

class AutenticadorDoAparelhoImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AutenticadorDoAparelho {

    override fun temCredencial(): Boolean {
        val codigo = BiometricManager.from(context).canAuthenticate(AUTENTICADORES)
        if (codigo != BiometricManager.BIOMETRIC_SUCCESS) {
            Timber.w(
                "evento=bloqueio_sem_credencial esperado=%d recebido=%d",
                BiometricManager.BIOMETRIC_SUCCESS,
                codigo,
            )
        }
        return codigo == BiometricManager.BIOMETRIC_SUCCESS
    }

    override fun semBloqueioDeTela(): Boolean {
        val keyguard = context.getSystemService(KeyguardManager::class.java) ?: return false
        return !keyguard.isDeviceSecure
    }

    override fun pedir(
        activity: FragmentActivity,
        titulo: String,
        subtitulo: String,
        aoTerminar: (ResultadoAutenticacao) -> Unit,
    ) {
        val retorno = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                aoTerminar(ResultadoAutenticacao.CONFIRMADO)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                Timber.w("evento=bloqueio_confirmacao_encerrada codigo=%d", errorCode)
                aoTerminar(
                    when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> ResultadoAutenticacao.CANCELADO
                        else -> ResultadoAutenticacao.FALHOU
                    }
                )
            }
            // onAuthenticationFailed (digital não reconhecida) não encerra: a janela segue aberta.
        }
        // Sem botão negativo: o Android não permite junto com a credencial do aparelho.
        val pedido = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titulo)
            .setSubtitle(subtitulo)
            .setAllowedAuthenticators(AUTENTICADORES)
            .build()
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), retorno).authenticate(pedido)
    }

    private companion object {
        // Única combinação com credencial do aparelho aceita em todas as versões a partir da API 26.
        const val AUTENTICADORES = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }
}
