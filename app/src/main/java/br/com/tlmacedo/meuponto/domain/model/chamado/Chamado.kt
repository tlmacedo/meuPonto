// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/Chamado.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

import java.time.LocalDateTime

data class Chamado(
    val id: Long = 0,
    val identificador: String,        // ex: "MP-2026-00042"
    val titulo: String,
    val descricao: String,
    val passosParaReproduzir: String? = null,
    val deviceInfo: String? = null,
    val categoria: CategoriaChamado,
    val prioridade: PrioridadeChamado,
    val status: StatusChamado,
    val empregoId: Long?,
    val usuarioEmail: String,
    val usuarioNome: String,
    val resposta: String?,
    val anexos: ArrayList<String>? = null,
    val criadoEm: LocalDateTime,
    val atualizadoEm: LocalDateTime,
    val resolvidoEm: LocalDateTime? = null,
    val avaliacaoNota: AvaliacaoChamado? = null,
    val avaliacaoComentario: String? = null,
    val avaliadoEm: LocalDateTime? = null,
    /** Token HMAC-SHA256 para validar ZIPs trocados com a equipe de suporte. */
    val tokenSync: String = "",
    /** Número da última resposta da equipe importada com sucesso (0 = nenhuma ainda). */
    val sequenciaSync: Int = 0,
    val solucaoDisponivelVersionName: String? = null,
    val solucaoDisponivelVersionCode: Int? = null,
    val updateAlertadoEm: LocalDateTime? = null,
    /** UUID do chamado no backend, preenchido após o primeiro envio bem-sucedido. */
    val remoteId: String? = null,
    /** Código público atribuído pelo backend. */
    val codigoPublico: String? = null,
    /** Estado de sincronização: LOCAL_ONLY, PENDING, SYNCED ou ERROR. */
    val syncStatus: String = "LOCAL_ONLY",
    val lastSyncedAt: String? = null,
    /** Data em que o Backend recebeu o chamado (recebido_em remoto, ISO). */
    val recebidoEmRemoto: String? = null,
    /** Última alteração relevante registrada no Backend (atualizado_em remoto, ISO). */
    val atualizadoEmRemoto: String? = null,
    /** Análise/resolução técnica completa da equipe (JSON opaco; sem exibição). */
    val analiseTecnicaJson: String? = null,
    val analiseAtualizadaEmRemoto: String? = null,
    /** Preenchido só quando o backend confirmou, via round-trip, diagnóstico + anexos completos. */
    val verificadoCompletoEm: String? = null,
    val versaoIntegridade: Int? = null,
    val estadoIntegridade: String? = null,
    val hashPacoteMobile: String? = null,
    val hashDiagnostico: String? = null,
    val hashEstadoRemoto: String? = null,
    val sequenciaRemota: Long = 0L,
    val estadoVerificacaoIntegridade: String = "PENDENTE",
    val detalheVerificacaoIntegridade: String? = null,
    /** Métricas de andamento calculadas pelo backend (CHM-20260721-15B78882). */
    val metricas: ChamadoMetricas? = null,
)

/**
 * Métricas de andamento do ponto de vista do usuário (CHM-20260721-15B78882):
 * tempo aberto, tempo até resolvido, tempo até a versão de correção sair e
 * tempo até o usuário fechar. Campos além de [tempoAbertoSegundos] são nulos
 * quando o marco correspondente ainda não ocorreu.
 */
data class ChamadoMetricas(
    val tempoAbertoSegundos: Long,
    val tempoPrimeiraRespostaSegundos: Long? = null,
    val tempoResolucaoSegundos: Long? = null,
    val tempoParaVersaoSegundos: Long? = null,
    val tempoParaFecharSegundos: Long? = null,
)

data class AvaliacaoChamado(
    val nota: Int,                  // 1 a 5
    val comentario: String? = null,
    val avaliadoEm: LocalDateTime
)

enum class CategoriaChamado(val label: String) {
    BUG("Erro / Bug"),
    SUGESTAO("Sugestão"),
    SUPORTE("Suporte"),
    DUVIDA("Dúvida"),
    DESEMPENHO("Desempenho"),
    OUTRO("Outro"),
    SUPORTE_TECNICO("Suporte Técnico")
}

enum class PrioridadeChamado(val label: String) {
    BAIXA("Baixa"),
    MEDIA("Média"),
    ALTA("Alta"),
    CRITICA("Crítica")
}

enum class StatusChamado(val label: String) {
    ABERTO("Aberto"),
    PACOTE_EXPORTADO("Pacote exportado"),
    ENVIADO_PARA_EQUIPE("Enviado para equipe"),
    EM_ANALISE("Em análise"),
    AGUARDANDO_USUARIO("Aguardando usuário"),
    RESPONDIDO_PELO_USUARIO("Respondido pelo usuário"),
    RESOLVIDO_AGUARDANDO_VERSAO("Resolvido, aguardando publicação da versão"),
    AGUARDANDO_VALIDACAO_USUARIO("Aguardando validação do usuário"),
    REABERTO("Reaberto"),
    RESOLVIDO("Resolvido"),
    CANCELADO("Cancelado");

    companion object {
        const val CORRIGIDO_AGUARDANDO_RELEASE =
            "CORRIGIDO_AGUARDANDO_RELEASE"
        const val NAO_REPRODUZIDO = "NAO_REPRODUZIDO"
        const val DUPLICADO = "DUPLICADO"
    }
}
