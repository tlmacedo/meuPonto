package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlin.coroutines.cancellation.CancellationException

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

/**
 * Texto de uma falha inesperada (banco etc.) na ação de [chave] ("Não foi possível …: <causa>"); nunca
 * relança, exceto cancelamento da corrotina. A causa é a frase da [FalhaDominio], a mensagem da exceção ou,
 * sem mensagem, [TextoFerias.ERRO_INESPERADO].
 */
internal fun textoDeFalha(chave: TextoFerias, e: Exception): TextoDominio {
    if (e is CancellationException) throw e
    val causa: Any = (e as? FalhaDominio)?.texto ?: e.message ?: TextoFerias.ERRO_INESPERADO.texto()
    return chave.texto(causa)
}
