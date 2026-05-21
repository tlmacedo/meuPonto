package br.com.tlmacedo.meuponto.presentation.util

import br.com.tlmacedo.meuponto.BuildConfig
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

fun mensagemErroAutenticacaoGoogleDrive(
    causa: Throwable?,
    incluirDetalhesTecnicos: Boolean = BuildConfig.BUILD_TYPE == "releaseDebug"
): String {
    val base = when ((causa as? ApiException)?.statusCode) {
        CommonStatusCodes.CANCELED -> "Login cancelado"
        CommonStatusCodes.NETWORK_ERROR -> "Erro de rede. Verifique sua conexão"
        else -> "Não foi possível confirmar a conexão com Google Drive"
    }

    if (!incluirDetalhesTecnicos) return base

    val detalhe = causa?.let {
        val mensagem = it.message?.take(140)?.takeIf { msg -> msg.isNotBlank() }
        val statusCode = (it as? ApiException)?.statusCode?.let { code -> "status=$code" }
        listOfNotNull(it::class.simpleName, statusCode, mensagem).joinToString(": ")
    } ?: "sem detalhe técnico"

    return "$base ($detalhe)"
}
