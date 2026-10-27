// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFiltroSemDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

/**
 * Verdadeiro na Lista com filtro ativo que não casa nenhum dia da janela carregada, já assentada (sem
 * carga em voo). Nesse caso as pontas da lista não existem, a rolagem nunca pede mais meses e o
 * usuário precisa de uma saída explícita: "Carregar mais" ou "Limpar filtros". Com falha de carga
 * pendente a lista não está "vazia no filtro", está incompleta: o erro explica, então a saída não vale.
 */
internal fun HistoryUiState.filtroSemDiaNaJanela(registrosFiltrados: List<InfoDiaHistorico>): Boolean =
    !visualizacaoCalendario && filtrosAtivos.isNotEmpty() && registrosFiltrados.isEmpty() &&
        !isLoading && !carregandoJanela && erroCarga == null
