package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import java.time.LocalDate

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
    val salvandoVenda: Boolean = false,
    /** Período aguardando o usuário confirmar o aviso do art. 134 §3º (nada foi gravado ainda). */
    val confirmacaoPeriodo: PeriodoPendente? = null,
    /** Ajuste de faltas em andamento: ignora novos envios até terminar. */
    val salvandoFaltas: Boolean = false,
    /** Folha "Faltas do período aquisitivo" aberta (no ViewModel para sobreviver à rotação). */
    val mostrarFaltas: Boolean = false
) {
    val podeAdicionarPeriodo: Boolean
        get() = ciclo != null && !ciclo.ciclo.estaIgnorado &&
            ciclo.ferias.size < RegrasFerias.MAX_PERIODOS &&
            ciclo.saldo.restante > 0
}

/** Datas do período cujo registro espera confirmação. */
data class PeriodoPendente(val inicio: LocalDate, val fim: LocalDate)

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

/**
 * Alvo do ajuste da venda: o maior número de dias vendidos que ainda cabe no direito depois dos
 * dias gozados e marcados, sem passar de 1/3 do direito (art. 143).
 */
val SaldoCiclo.alvoVendaAjustada: Int
    get() = (diasDeDireito - gozados - marcados).coerceIn(0, limiteAbono)

/**
 * Valor enviado ao diminuir a venda: um dia a menos, mas nunca acima de [alvoMaximo]
 * ([alvoVendaAjustada]); assim o "−" tira o ciclo do estado inconsistente em vez de ser recusado.
 */
fun diasVendidosAoDiminuir(vendidos: Int, alvoMaximo: Int): Int =
    minOf(vendidos - 1, alvoMaximo).coerceAtLeast(0)
