// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/notificacao/CatalogoMensagensEmbutidoProvider.kt
package br.com.tlmacedo.meuponto.data.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.RegrasEscolhaMensagem

/** Provider que usa somente o catálogo embutido (reserva). Útil em testes e com o recurso desligado. */
object CatalogoMensagensEmbutidoProvider : CatalogoMensagensProvider {
    override fun candidatas(
        tipo: TipoNotificacaoPonto,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao> =
        RegrasEscolhaMensagem.candidatas(
            remotas = emptyList(),
            embutidas = CatalogoMensagensNotificacao.porTipo(tipo),
            tom = tom
        )
}
