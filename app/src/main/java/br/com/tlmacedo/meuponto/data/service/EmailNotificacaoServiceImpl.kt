// path: app/src/main/java/br/com/tlmacedo/meuponto/data/service/EmailNotificacaoServiceImpl.kt
package br.com.tlmacedo.meuponto.data.service

import br.com.tlmacedo.meuponto.data.remote.api.ChamadoApiService
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.service.EmailNotificacaoService
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmailNotificacaoServiceImpl @Inject constructor(chamadoApiService: ChamadoApiService) :
    EmailNotificacaoService {

    override suspend fun notificarNovoChamado(chamado: Chamado) {
        try {
            val request = chamado.toNotificacaoRequest()
            Timber.d("Simulação: E-mail de novo chamado enviado para ${request.usuarioEmail} (ID: ${request.identificador})")
            // TODO: integrar com serviço de e-mail real (ex: SendGrid, Mailgun)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar novo chamado: ${chamado.identificador}")
        }
    }

    override suspend fun notificarMudancaStatus(
        chamado: Chamado,
        historico: HistoricoChamado
    ): Result<Unit> {
        return try {
            Timber.d("Simulação: E-mail de mudança de status enviado para ${chamado.usuarioEmail} (Novo status: ${historico.statusNovo})")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar mudança de status: ${chamado.identificador}")
            Result.failure(e)
        }
    }

    override suspend fun notificarChamadoResolvido(chamado: Chamado): Result<Unit> {
        return try {
            Timber.d("Simulação: E-mail de chamado resolvido enviado para ${chamado.usuarioEmail} (ID: ${chamado.identificador})")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar chamado resolvido: ${chamado.identificador}")
            Result.failure(e)
        }
    }

    // Extensão local para montar o payload de notificação
    private fun Chamado.toNotificacaoRequest(): NotificacaoChamadoRequest =
        NotificacaoChamadoRequest(
            identificador = identificador,
            titulo = titulo,
            descricao = descricao,
            categoria = categoria.name,
            prioridade = prioridade.name,
            usuarioEmail = usuarioEmail,
            usuarioNome = usuarioNome
        )
}

private data class NotificacaoChamadoRequest(
    val identificador: String,
    val titulo: String,
    val descricao: String,
    val categoria: String,
    val prioridade: String,
    val usuarioEmail: String,
    val usuarioNome: String
)
