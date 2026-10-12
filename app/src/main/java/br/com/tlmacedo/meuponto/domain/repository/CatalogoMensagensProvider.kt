// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/repository/CatalogoMensagensProvider.kt
package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao

/** Fornece as mensagens candidatas de um tipo, já filtradas por disponibilidade e tom. */
interface CatalogoMensagensProvider {
    /** Nunca devolve lista vazia: na falta de remotas usa a reserva embutida. */
    fun candidatas(
        tipo: TipoNotificacaoPonto,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao>
}
