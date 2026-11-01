// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeEstadoCompartilhado.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Usuario

/**
 * Estado interno da Home que mais de um colaborador do [HomeViewModel] precisa enxergar.
 *
 * Não faz parte do [HomeUiState]: são detalhes de coordenação entre a carga do dia,
 * a busca/destaque de itens e o fluxo de comprovantes.
 */
internal class HomeEstadoCompartilhado {

    /** Ponto cujo turno (intervalo) precisa ser resolvido após carregar uiState.intervalos, para destacar sem abrir modal (busca da Home). */
    var pontoIdPendenteDestaque: Long? = null

    /** Usuário logado, atualizado pela observação do repositório de autenticação. */
    var usuarioLogado: Usuario? = null
}
