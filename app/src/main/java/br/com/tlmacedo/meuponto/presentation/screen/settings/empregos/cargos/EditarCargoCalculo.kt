package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais

// ════════════════════════════════════════════════════════════════════════════════
// CÁLCULO DE BASE E DIVERGÊNCIA
// ════════════════════════════════════════════════════════════════════════════════

private fun AjusteFormItem.paraItem(chave: Long) = CalculosSalariais.ItemCascata(
    chave = chave,
    data = dataAjuste,
    tipo = tipo,
    valor = valorCentavos?.let(CalculosSalariais::paraDouble),
    percentual = percentual
)

/** Recalcula a base vigente e a divergência de cada ajuste (chave = posição na lista). */
internal fun EditarCargoUiState.recalculado(): EditarCargoUiState {
    val inicial = CalculosSalariais.paraDouble(salarioInicialCentavos ?: 0L)
    val itens = ajustes.mapIndexed { i, a -> a.paraItem(i.toLong()) }
    val divergencias = CalculosSalariais.divergencias(inicial, itens)
    return copy(
        ajustes = ajustes.mapIndexed { i, a ->
            a.copy(
                baseVigente = CalculosSalariais.baseAntesDe(inicial, itens, i.toLong()),
                divergencia = divergencias[i.toLong()]
            )
        }
    )
}
