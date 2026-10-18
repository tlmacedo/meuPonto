package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias

/** Estado do detalhe de um ciclo de férias. */
data class CicloFeriasUiState(
    val carregando: Boolean = true,
    val ciclo: CicloComSaldo? = null,
    /** Erro ao carregar (argumento inválido ou falha de leitura); a tela oferece tentar de novo. */
    val erro: String? = null,
    /** Erro de regra ao tentar salvar (bloqueante). */
    val mensagemValidacao: String? = null,
    /** Aviso não bloqueante (pedido de venda fora do prazo). */
    val avisoVenda: String? = null,
    val salvando: Boolean = false
) {
    val podeAdicionarPeriodo: Boolean
        get() = ciclo != null && !ciclo.ciclo.estaIgnorado &&
            ciclo.ferias.size < RegrasFerias.MAX_PERIODOS &&
            ciclo.saldo.restante > 0
}

sealed interface CicloFeriasEvento {
    data class Mensagem(val texto: String) : CicloFeriasEvento
}
