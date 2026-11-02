// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryArgumentos.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import timber.log.Timber

/** O que o argumento `filtro` da rota pede ao abrir o Histórico (extraído do HistoryViewModel). */
internal sealed interface ArgumentoFiltroHistory {
    /** `CALENDARIO` ou `LISTA`: escolhe a visão inicial (e grava a preferência). */
    data class Visao(val calendario: Boolean) : ArgumentoFiltroHistory

    /** Qualquer outro valor de [FiltroHistorico]: abre com esse filtro ativo. */
    data class Filtro(val filtro: FiltroHistorico) : ArgumentoFiltroHistory
}

/**
 * Interpreta o argumento `filtro` da navegação; devolve nulo quando ausente, quando é o
 * placeholder literal da rota (navegação incorreta) ou quando não é um [FiltroHistorico].
 */
internal fun interpretarArgumentoFiltro(valor: String?): ArgumentoFiltroHistory? {
    if (valor == null || valor == "{${MeuPontoDestinations.ARG_FILTRO}}") return null
    val filtro = try {
        FiltroHistorico.valueOf(valor)
    } catch (e: IllegalArgumentException) {
        Timber.w(e, "Filtro inválido recebido: $valor")
        return null
    }
    return when (filtro) {
        FiltroHistorico.CALENDARIO -> ArgumentoFiltroHistory.Visao(calendario = true)
        FiltroHistorico.LISTA -> ArgumentoFiltroHistory.Visao(calendario = false)
        else -> ArgumentoFiltroHistory.Filtro(filtro)
    }
}

/**
 * Texto do estado de erro de carga (pt-BR, voltado ao usuário). A mensagem técnica da exceção vai só
 * para o log: ela não ajuda quem está na tela.
 */
@Suppress("UNUSED_PARAMETER")
internal fun mensagemDeErroDeCarga(erro: Throwable): String =
    "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app."

/** Texto fixo quando a exportação do CSV falha (a causa técnica vai só para o log). */
internal const val MENSAGEM_ERRO_CSV = "Não foi possível gerar o CSV. Tente novamente."

/** Texto fixo quando não há emprego ou janela que cubra o mês para gerar o CSV. */
internal const val MENSAGEM_CSV_INDISPONIVEL = "Não foi possível gerar o CSV neste momento."

/** Texto fixo quando gravar ou abrir o compartilhamento do CSV falha (a causa técnica vai só para o log). */
internal const val MENSAGEM_ERRO_COMPARTILHAR_CSV = "Não foi possível compartilhar o CSV. Tente novamente."

/** Texto fixo quando o feriado não pôde ser ativado/desativado (a causa técnica vai só para o log). */
/** Aviso quando a gravação de uma preferência do Histórico falha. */
internal const val MENSAGEM_ERRO_PREFERENCIA = "Não foi possível salvar a preferência. Tente novamente."

internal const val MENSAGEM_ERRO_FERIADO = "Não foi possível atualizar o feriado. Tente novamente."

/** Texto do erro ao calcular o resumo do mês de RH; a mensagem técnica da exceção vai só para o log. */
@Suppress("UNUSED_PARAMETER")
internal fun mensagemDeErroDoResumo(erro: Throwable): String =
    "Não foi possível carregar o resumo deste mês."

/** Itens do resumo salvos nas preferências (nomes); vazio ou inválido volta a "todos". */
internal fun itensResumoDasPreferencias(chaves: Collection<String>): Set<ResumoPeriodoCardItem> =
    chaves.mapNotNull { chave -> ResumoPeriodoCardItem.entries.firstOrNull { it.name == chave } }
        .toSet()
        .ifEmpty { ResumoPeriodoCardItem.entries.toSet() }

/** Ordem dos itens do resumo sem repetição, completada com os itens que faltarem. */
internal fun normalizarOrdemResumo(ordem: List<ResumoPeriodoCardItem>): List<ResumoPeriodoCardItem> =
    ordem.distinct().toMutableList().apply {
        ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
    }.toList()

/** Ordem salva nas preferências (nomes) convertida e normalizada. */
internal fun ordemResumoDasPreferencias(chaves: List<String>): List<ResumoPeriodoCardItem> =
    normalizarOrdemResumo(
        chaves.mapNotNull { chave -> ResumoPeriodoCardItem.entries.firstOrNull { it.name == chave } }
    )
