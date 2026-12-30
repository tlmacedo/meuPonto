package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ResultadoLote
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.R
import android.content.res.Resources

/**
 * Texto de feedback de uma resolução em lote.
 * Pulados são dias que não precisavam de ação (fins de semana cobertos, dias sem pendência);
 * recusados são dias de trechos que a criação da ausência rejeitou, com o motivo ([textos] resolve a chave).
 */
internal fun textoResultadoLote(r: ResultadoLote, recursos: Resources, textos: Textos): String {
    fun plural(id: Int, n: Int) = recursos.getQuantityString(id, formaPlural(n), n)
    val aplicados = r.aplicados.size
    val partes = mutableListOf<String>()
    if (aplicados > 0) partes.add(plural(R.plurals.pend_lote_resolvidos, aplicados))
    if (r.recusados > 0) {
        val motivo = r.motivoRecusa?.let { ": ${textos.de(it)}" }.orEmpty()
        partes.add(
            plural(R.plurals.pend_lote_recusados, r.recusados) + motivo
        )
    }
    if (r.pulados > 0 && (aplicados > 0 || r.recusados > 0)) {
        partes.add(plural(R.plurals.pend_lote_pulados, r.pulados))
    }
    return if (partes.isEmpty()) recursos.getString(R.string.pend_lote_nenhum) else partes.joinToString("; ")
}
