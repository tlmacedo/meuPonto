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
    val salvando: Boolean = false,
    /** Seção que gerou [mensagemValidacao]; a tela exibe a mensagem dentro dela. */
    val origemMensagem: OrigemMensagem? = null,
    /** Venda de dias em andamento: os controles da seção ficam desabilitados até recarregar. */
    val salvandoVenda: Boolean = false
) {
    val podeAdicionarPeriodo: Boolean
        get() = ciclo != null && !ciclo.ciclo.estaIgnorado &&
            ciclo.ferias.size < RegrasFerias.MAX_PERIODOS &&
            ciclo.saldo.restante > 0
}

sealed interface CicloFeriasEvento {
    data class Mensagem(val texto: String) : CicloFeriasEvento
}

/** Seção da tela que originou uma mensagem de validação. */
enum class OrigemMensagem { PERIODO, VENDA, FALTAS }

/**
 * Ciclo em estado inconsistente: gozados + marcados + vendidos passam do direito (por exemplo,
 * uma nova falta reduziu o direito depois da venda). O saldo restante fica travado em zero.
 */
val CicloComSaldo.vendaInconsistente: Boolean
    get() = saldo.consumidos > saldo.diasDeDireito || saldo.vendidos > saldo.limiteAbono

/** Valor enviado ao diminuir a venda: nunca acima do limite atual, para o usuário conseguir corrigir. */
fun diasVendidosAoDiminuir(vendidos: Int, limite: Int): Int =
    minOf(vendidos - 1, limite).coerceAtLeast(0)
