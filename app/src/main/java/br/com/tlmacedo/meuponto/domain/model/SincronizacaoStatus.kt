package br.com.tlmacedo.meuponto.domain.model

/** Estado de sincronização da fila de operações pendentes com a nuvem. */
sealed class SincronizacaoStatus {
    /** Sem operações pendentes — dados protegidos na nuvem. */
    object Sincronizado : SincronizacaoStatus()

    /** Há operações aguardando envio. */
    data class Pendente(val quantidade: Int) : SincronizacaoStatus()

    /** Uma ou mais operações falharam. */
    object Erro : SincronizacaoStatus()

    /** Estado ainda não avaliado (app acabou de iniciar). */
    object Desconhecido : SincronizacaoStatus()
}
