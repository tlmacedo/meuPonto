// path: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/chamado/Chamado.kt
package br.com.tlmacedo.meuponto.domain.model.chamado

import java.time.LocalDateTime

data class Chamado(
    val id: Long = 0,
    val identificador: String,
    val titulo: String,
    val descricao: String,
    val passosParaReproduzir: String? = null,
    val deviceInfo: String? = null,
    val tipo: TipoChamado? = null,
    val severidade: SeveridadeChamado? = null,
    val prioridade: PrioridadeChamado,
    val status: StatusChamado,
    val area: String? = null,
    val empregoId: Long?,
    val usuarioEmail: String,
    val usuarioNome: String,
    val responsavelQA: String? = null,
    val responsavelDev: String? = null,
    val buildEncontrado: String? = null,
    val buildAlvo: String? = null,
    val resultadoAtual: String? = null,
    val resultadoEsperado: String? = null,
    val hipoteseInicial: String? = null,
    val causaRaiz: String? = null,
    val solucaoAplicada: String? = null,
    val criteriosAceite: String? = null,
    val versaoCorrigida: String? = null,
    val resposta: String? = null,
    val anexos: ArrayList<String>? = null,
    val criadoEm: LocalDateTime,
    val atualizadoEm: LocalDateTime,
    val resolvidoEm: LocalDateTime? = null,
    val avaliacaoNota: AvaliacaoChamado? = null,
    val avaliacaoComentario: String? = null,
    val avaliadoEm: LocalDateTime? = null
)

data class AvaliacaoChamado(
    val nota: Int,
    val comentario: String? = null,
    val avaliadoEm: LocalDateTime
)

enum class TipoChamado(val label: String) {
    BUG("Bug"),
    CRASH("Crash"),
    FEATURE("Feature"),
    MELHORIA_UX_UI("Melhoria UX/UI"),
    PERFORMANCE("Performance"),
    INTEGRACAO("Integração"),
    DOCUMENTACAO("Documentação"),
    SUPORTE("Suporte")
}

enum class SeveridadeChamado(val label: String) {
    S0_BLOQUEANTE("S0 — Bloqueante"),
    S1_ALTA("S1 — Alta"),
    S2_MEDIA("S2 — Média"),
    S3_BAIXA("S3 — Baixa"),
    S4_IDEIA("S4 — Ideia")
}

enum class PrioridadeChamado(val label: String) {
    P0_AGORA("P0 — Agora"),
    P1_PROXIMA_BUILD("P1 — Próxima build"),
    P2_BACKLOG_CURTO("P2 — Backlog curto"),
    P3_BACKLOG("P3 — Backlog"),
    P4_IDEIA("P4 — Ideia")
}

enum class StatusChamado(val label: String) {
    ABERTO("Aberto"),
    EM_TRIAGEM_QA("Em triagem QA"),
    PRECISA_EVIDENCIAS("Precisa evidências"),
    REPRODUZIDO("Reproduzido"),
    NAO_REPRODUZIDO("Não reproduzido"),
    DUPLICADO("Duplicado"),
    PRIORIZADO("Priorizado"),
    EM_DESENVOLVIMENTO("Em desenvolvimento"),
    AGUARDANDO_CODE_REVIEW("Aguardando code review"),
    EM_QA_INTERNO("Em QA interno"),
    AGUARDANDO_BUILD("Aguardando build"),
    DISPONIVEL_EM_BUILD("Disponível em build"),
    VALIDADO("Validado"),
    CONCLUIDO("Concluído"),
    REABERTO("Reaberto"),
    CANCELADO("Cancelado"),
    // Legado — mantidos para compatibilidade com dados anteriores à migração 53
    EM_ANALISE("Em análise"),
    EM_PROGRESSO("Em progresso"),
    AGUARDANDO_USUARIO("Aguardando usuário"),
    RESOLVIDO("Resolvido"),
    FECHADO("Fechado")
}
