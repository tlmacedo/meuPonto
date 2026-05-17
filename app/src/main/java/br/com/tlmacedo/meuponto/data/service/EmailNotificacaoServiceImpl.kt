// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/service/EmailNotificacaoServiceImpl.kt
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
            Timber.d("Simulação: E-mail de novo chamado enviado")
            // Integração com SendGrid/Mailgun prevista na Fase 3 do roadmap; v1.0 registra em log apenas.
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar novo chamado")
        }
    }

    override suspend fun notificarMudancaStatus(
        chamado: Chamado,
        historico: HistoricoChamado
    ): Result<Unit> {
        return try {
            Timber.d("Simulação: E-mail de mudança de status enviado")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar mudança de status")
            Result.failure(e)
        }
    }

    override suspend fun notificarChamadoResolvido(chamado: Chamado): Result<Unit> {
        return try {
            Timber.d("Simulação: E-mail de chamado resolvido enviado")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao notificar chamado resolvido")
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
