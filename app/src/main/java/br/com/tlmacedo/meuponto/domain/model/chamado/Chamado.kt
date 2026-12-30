// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/Chamado.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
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

/**
 * Categoria do chamado. O rótulo não fica aqui (C-88): a constante é a própria chave do texto. A tela usa
 * `rotuloRes()`; o pacote do chamado resolve `categoria.texto()` pela porta `Textos` em pt-BR fixo.
 */
enum class CategoriaChamado : ChaveTexto {
    BUG,
    SUGESTAO,
    SUPORTE,
    DUVIDA,
    DESEMPENHO,
    OUTRO,
    SUPORTE_TECNICO
}

/** Prioridade do chamado. Rótulo fora do domínio, como em [CategoriaChamado]. */
enum class PrioridadeChamado : ChaveTexto {
    BAIXA,
    MEDIA,
    ALTA,
    CRITICA
}

/** Status do chamado. Rótulo fora do domínio, como em [CategoriaChamado]; entra como argumento de frase de erro. */
enum class StatusChamado : ChaveTexto {
    ABERTO,
    PACOTE_EXPORTADO,
    ENVIADO_PARA_EQUIPE,
    EM_ANALISE,
    AGUARDANDO_USUARIO,
    RESPONDIDO_PELO_USUARIO,
    RESOLVIDO_AGUARDANDO_VERSAO,
    AGUARDANDO_VALIDACAO_USUARIO,
    REABERTO,
    RESOLVIDO,
    CANCELADO;

    companion object {
        const val CORRIGIDO_AGUARDANDO_RELEASE =
            "CORRIGIDO_AGUARDANDO_RELEASE"
        const val NAO_REPRODUZIDO = "NAO_REPRODUZIDO"
        const val DUPLICADO = "DUPLICADO"
    }
}
