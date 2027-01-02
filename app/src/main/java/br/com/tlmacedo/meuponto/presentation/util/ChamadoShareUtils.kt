package br.com.tlmacedo.meuponto.presentation.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import br.com.tlmacedo.meuponto.R

internal const val SUPORTE_EMAIL = "tl.macedo@hotmail.com"

// Assunto e corpo seguem para a equipe de suporte e ficam literais; só os títulos dos seletores são de tela.
fun compartilharPacoteChamado(context: Context, uri: Uri, fileName: String) {
    val intent = criarIntentCompartilhamentoChamado(context, uri, fileName)
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.chamado_compartilhar_pacote)))
}

fun compartilharPacoteChamadoPorEmail(context: Context, uri: Uri, fileName: String) {
    val intent = criarIntentCompartilhamentoChamado(context, uri, fileName).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPORTE_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Meu Ponto - Chamado $fileName")
        putExtra(
            Intent.EXTRA_TEXT,
            "Olá, segue em anexo o pacote do chamado gerado pelo app Meu Ponto."
        )
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.chamado_enviar_por_email)))
}

fun compartilharPacoteChamadoPorWhatsApp(context: Context, uri: Uri, fileName: String) {
    val baseIntent = criarIntentCompartilhamentoChamado(context, uri, fileName).apply {
        putExtra(Intent.EXTRA_TEXT, "Pacote do chamado Meu Ponto: $fileName")
    }

    val enviado = listOf("com.whatsapp", "com.whatsapp.w4b").any { pacote ->
        runCatching {
            context.startActivity(Intent(baseIntent).setPackage(pacote))
        }.isSuccess
    }

    if (!enviado) {
        context.startActivity(Intent.createChooser(baseIntent, context.getString(R.string.chamado_compartilhar_pacote)))
    }
}

fun criarIntentCompartilhamentoChamado(context: Context, uri: Uri, fileName: String): Intent =
    Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Meu Ponto - Chamado $fileName")
        clipData = ClipData.newUri(context.contentResolver, fileName, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
