package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResultadoLote
import br.com.tlmacedo.meuponto.util.pluralizar

/**
 * Texto de feedback de uma resolução em lote.
 * Pulados são dias que não precisavam de ação (fins de semana cobertos, dias sem pendência);
 * recusados são dias de trechos que a criação da ausência rejeitou, com o motivo.
 */
internal fun textoResultadoLote(r: ResultadoLote): String {
    val aplicados = r.aplicados.size
    val partes = mutableListOf<String>()
    if (aplicados > 0) partes.add(pluralizar(aplicados, "dia resolvido", "dias resolvidos"))
    if (r.recusados > 0) {
        val motivo = r.motivoRecusa?.let { ": $it" }.orEmpty()
        partes.add(
            pluralizar(r.recusados, "dia não pôde receber a ausência", "dias não puderam receber a ausência") + motivo
        )
    }
    if (r.pulados > 0 && (aplicados > 0 || r.recusados > 0)) {
        partes.add(pluralizar(r.pulados, "dia do período não precisava de ação", "dias do período não precisavam de ação"))
    }
    return if (partes.isEmpty()) "Nenhum dia do período precisava de ação" else partes.joinToString("; ")
}
