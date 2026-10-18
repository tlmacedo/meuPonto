package br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes

import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import java.time.LocalDate

/** Estado da tela de ajustes de férias (ponto de corte e ciclos ignorados). */
data class AjustesFeriasUiState(
    val carregando: Boolean = true,
    /** Todos os ciclos (inclusive ignorados), do mais antigo ao mais recente. */
    val ciclos: List<CicloComSaldo> = emptyList(),
    /** Ponto de corte atual ("controlar a partir de"); nulo = controla todos os ciclos. */
    val controlarAPartirDe: LocalDate? = null,
    /** Erro ao carregar; a tela oferece tentar de novo. */
    val erro: String? = null,
    /** Falha ao salvar uma alteração; exibida na seção de [origemMensagem]. */
    val mensagem: String? = null,
    val origemMensagem: OrigemMensagemAjustes? = null,
    /** Alteração em andamento: os controles ficam desabilitados até recarregar. */
    val salvando: Boolean = false
)

sealed interface AjustesFeriasEvento {
    data class Mensagem(val texto: String) : AjustesFeriasEvento
}

/** Seção da tela que originou uma mensagem de falha. */
enum class OrigemMensagemAjustes { CORTE, CICLOS }

/** Ciclo fora do controle por estar antes do ponto de corte (a ação correta é mudar o corte). */
val CicloComSaldo.ignoradoPorCorte: Boolean get() = ciclo.ignoradoPorCorte

/** Só ciclos ignorados individualmente e fora do corte podem ser reativados aqui. */
val CicloComSaldo.podeReativar: Boolean get() = ciclo.ignorado && !ciclo.ignoradoPorCorte
