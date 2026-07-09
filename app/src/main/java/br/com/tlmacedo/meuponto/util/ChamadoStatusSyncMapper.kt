// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/ChamadoStatusSyncMapper.kt
package br.com.tlmacedo.meuponto.util

import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado

/**
 * Mapeamento canônico entre o status remoto do MeuPontoChamados-Backend
 * e o StatusChamado local do app (tabela do plano de integração, D3).
 *
 * ABERTO e PACOTE_EXPORTADO são estados puramente locais: nunca resultam
 * de evento remoto e nunca são sobrescritos por sync enquanto o chamado
 * não tiver remoteId.
 */
object ChamadoStatusSyncMapper {

    /** Status remotos que encerram o acompanhamento ativo. */
    private val REMOTOS_TERMINAIS = setOf("RESOLVIDO", "CANCELADO")

    fun remotoParaLocal(statusRemoto: String): StatusChamado? = when (statusRemoto.uppercase()) {
        "RECEBIDO", "EM_TRIAGEM", "EM_ANALISE" -> StatusChamado.ENVIADO_PARA_EQUIPE
        "AGUARDANDO_USUARIO" -> StatusChamado.AGUARDANDO_USUARIO
        "RESPONDIDO_PELO_USUARIO" -> StatusChamado.RESPONDIDO_PELO_USUARIO
        "RETORNO_DISPONIVEL" -> StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO
        "AGUARDANDO_VALIDACAO" -> StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE
        "RESOLVIDO" -> StatusChamado.FECHADO
        "REABERTO" -> StatusChamado.REABERTO
        "CANCELADO" -> StatusChamado.CANCELADO
        else -> null // evento de status desconhecido: ignorar com segurança
    }

    fun isRemotoTerminal(statusRemoto: String): Boolean =
        statusRemoto.uppercase() in REMOTOS_TERMINAIS

    /** Estados que nunca devem ser sobrescritos por status remoto. */
    fun isPuramenteLocal(status: StatusChamado): Boolean =
        status == StatusChamado.ABERTO || status == StatusChamado.PACOTE_EXPORTADO

    /** Chamados que justificam manter o polling periódico ligado. */
    fun isLocalAtivo(status: StatusChamado): Boolean = when (status) {
        StatusChamado.FECHADO, StatusChamado.CANCELADO -> false
        else -> true
    }
}
