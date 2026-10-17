package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import kotlin.coroutines.cancellation.CancellationException

internal const val MENSAGEM_CICLO_INEXISTENTE =
    "Este ciclo não existe mais (os dados podem ter sido restaurados). Atualize a tela e tente novamente."

internal const val MENSAGEM_CICLO_IGNORADO = "Este ciclo está ignorado. Reative-o para lançar férias."

/**
 * Devolve a versão MAIS RECENTE do [ciclo] recebido da tela, para os casos de uso aplicarem só o campo
 * que alteram (a tela pode estar desatualizada: venda, ajuste de faltas ou ignorar feitos antes).
 *
 * - Existe linha para (emprego, início do aquisitivo): devolve a gravada, mantendo `numero` e
 *   `ignoradoPorCorte` do objeto da tela (não persistidos).
 * - Não existe linha e o [ciclo] não tem id: é um ciclo derivado ainda não gravado, devolve-o.
 * - Não existe linha mas o [ciclo] tem id: o ciclo foi removido, devolve null.
 */
internal suspend fun PeriodoAquisitivoRepository.resolverCicloAtual(ciclo: CicloFerias): CicloFerias? {
    val gravado = buscarPorInicio(ciclo.empregoId, ciclo.inicioAquisitivo)
    return when {
        gravado != null -> gravado.copy(numero = ciclo.numero, ignoradoPorCorte = ciclo.ignoradoPorCorte)
        ciclo.id == null -> ciclo
        else -> null
    }
}

/** Mensagem pt-BR para uma falha inesperada (banco etc.); nunca relança, exceto cancelamento da corrotina. */
internal fun mensagemDeFalha(acao: String, e: Exception): String {
    if (e is CancellationException) throw e
    return "Não foi possível $acao: ${e.message ?: "erro inesperado"}"
}
