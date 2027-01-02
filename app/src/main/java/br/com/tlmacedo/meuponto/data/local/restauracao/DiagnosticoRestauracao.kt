package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.os.Build
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.io.File
import java.nio.file.Files
import java.util.Locale

/**
 * O texto que a pessoa envia ao suporte pela tela de parada (C-122, spec §9 e P27). Só contagens, tamanhos e nomes de
 * estado: nenhum nome de arquivo, caminho, emprego ou e-mail. Só lê o disco e nunca lança; o que não der para ver vira "?".
 */
internal fun diagnosticoDaRestauracao(context: Context): String {
    val motivo = (PortaoDaPartida.estado as? EstadoDoPortao.Fechado)?.motivo
    val parada = (motivo as? MotivoDoPortao.RestauracaoParada)?.parada
    return buildList {
        add(textoTecnico("Meu Ponto: diagnóstico da restauração"))
        add(textoTecnico("motivo: ${parada?.motivo ?: motivo?.javaClass?.simpleName ?: SEM_DADO}"))
        add(textoTecnico("estado: ${parada?.estado?.pasta ?: SEM_DADO}"))
        add(textoTecnico("item: ${parada?.item?.pasta ?: SEM_DADO}"))
        add(textoTecnico("etapa: ${parada?.detalhe ?: SEM_DADO}"))
        parada?.estado?.let { addAll(ouNada(emptyList()) { conteudo(PastasRestauracao.de(context), it) }) }
        add(textoTecnico("espaço livre: ${ouNada("?") { tamanho(context.filesDir.usableSpace) }}"))
        add(textoTecnico("app: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | dados: $VERSAO_DO_BANCO"))
        add(textoTecnico("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"))
    }.joinToString("\n")
}

private fun conteudo(pastas: PastasRestauracao, estado: EstadoRestauracao): List<String> =
    ItemRestaurado.entries.flatMap { item ->
        listOf("novo" to pastas.novo(estado), "antigo" to pastas.antigo(estado)).mapNotNull { (lado, pasta) ->
            File(pasta, item.pasta).takeUnless(::comprovadamenteAusente)
                ?.let { "${item.pasta} $lado: ${ouNada("?") { contar(it) }}" }
        }
    }

private fun contar(pasta: File): String {
    val tamanhos = Files.walk(pasta.toPath()).use { caminhos ->
        caminhos.filter { Files.isRegularFile(it) }.mapToLong { Files.size(it) }.toArray()
    }
    return "${tamanhos.size} ${if (tamanhos.size == 1) "arquivo" else "arquivos"}, ${tamanho(tamanhos.sum())}"
}

private fun tamanho(bytes: Long): String {
    val portugues = Locale.forLanguageTag("pt-BR")
    return when {
        bytes >= GB -> "%.1f GB".format(portugues, bytes.toDouble() / GB)
        bytes >= MB -> "%.1f MB".format(portugues, bytes.toDouble() / MB)
        else -> "%.1f KB".format(portugues, bytes.toDouble() / KB)
    }
}

private inline fun <T> ouNada(semLeitura: T, bloco: () -> T): T = try {
    bloco()
} catch (_: Exception) {
    semLeitura
}

private const val SEM_DADO = "-"
private const val KB = 1024L
private const val MB = KB * 1024
private const val GB = MB * 1024
