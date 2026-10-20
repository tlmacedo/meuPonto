// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeDocumentosFerias.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Ids das férias entre as ausências do dia (sem repetição, em ordem), que são as que têm documentos. */
internal fun idsDasFerias(ausencias: List<Ausencia>): List<Long> =
    ausencias
        .filter { it.tipo == TipoAusencia.Ferias && it.id > 0 }
        .map { it.id }
        .distinct()
        .sorted()

/**
 * Contagem de documentos por férias do dia. Só consulta o repositório quando há férias e só
 * reinicia a observação quando o conjunto de férias muda.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<List<Ausencia>>.contagemDocumentosFerias(
    obter: ObterDocumentosFeriasUseCase
): Flow<Map<Long, Int>> =
    map(::idsDasFerias)
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyMap()) else obter.observarContagem(ids)
        }
