package br.com.tlmacedo.meuponto.util

import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import java.util.Locale

/**
 * Contrato oficial V17 entre o Mobile e o Backend.
 *
 * A matriz de transições evita regressões causadas por eventos atrasados
 * ou por respostas remotas mais antigas que o estado local.
 */
object ChamadoStatusSyncMapper {

    private val statusRemotosTerminais = setOf(
        "RESOLVIDO",
        "CANCELADO",
    )

    fun remotoParaLocal(
        statusRemoto: String,
    ): StatusChamado? =
        when (
            statusRemoto
                .trim()
                .uppercase(Locale.ROOT)
        ) {
            "RECEBIDO",
            "EM_TRIAGEM",
            -> StatusChamado.ENVIADO_PARA_EQUIPE

            "EM_ANALISE" ->
                StatusChamado.EM_ANALISE

            "AGUARDANDO_USUARIO" ->
                StatusChamado.AGUARDANDO_USUARIO

            "RESPONDIDO_PELO_USUARIO" ->
                StatusChamado.RESPONDIDO_PELO_USUARIO

            "RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO",
            "RETORNO_DISPONIVEL",
            -> StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

            "AGUARDANDO_VALIDACAO_USUARIO",
            "AGUARDANDO_VALIDACAO",
            -> StatusChamado.AGUARDANDO_VALIDACAO_USUARIO

            "RESOLVIDO" ->
                StatusChamado.RESOLVIDO

            "REABERTO" ->
                StatusChamado.REABERTO

            "CANCELADO" ->
                StatusChamado.CANCELADO

            else -> ChamadoStatusParser.parse(statusRemoto)
        }

    fun localParaRemoto(
        status: StatusChamado,
    ): String? =
        when (status) {
            StatusChamado.ABERTO,
            StatusChamado.PACOTE_EXPORTADO,
            -> null

            StatusChamado.ENVIADO_PARA_EQUIPE ->
                "RECEBIDO"

            StatusChamado.EM_ANALISE ->
                "EM_ANALISE"

            StatusChamado.AGUARDANDO_USUARIO ->
                "AGUARDANDO_USUARIO"

            StatusChamado.RESPONDIDO_PELO_USUARIO ->
                "RESPONDIDO_PELO_USUARIO"

            StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
                "RESOLVIDO_AGUARDANDO_PUBLICACAO_VERSAO"

            StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ->
                "AGUARDANDO_VALIDACAO_USUARIO"

            StatusChamado.REABERTO ->
                "REABERTO"

            StatusChamado.RESOLVIDO ->
                "RESOLVIDO"

            StatusChamado.CANCELADO ->
                "CANCELADO"
        }

    fun isRemotoTerminal(
        statusRemoto: String,
    ): Boolean =
        statusRemoto
            .trim()
            .uppercase(Locale.ROOT) in statusRemotosTerminais

    fun isPuramenteLocal(
        status: StatusChamado,
    ): Boolean =
        status == StatusChamado.ABERTO ||
            status == StatusChamado.PACOTE_EXPORTADO

    fun podeAplicarTransicaoRemota(
        statusAtual: StatusChamado,
        statusRemoto: StatusChamado,
    ): Boolean {
        if (statusAtual == statusRemoto) {
            return false
        }

        return statusRemoto in
            transicoesRemotasPermitidas(statusAtual)
    }

    private fun transicoesRemotasPermitidas(
        statusAtual: StatusChamado,
    ): Set<StatusChamado> =
        when (statusAtual) {
            StatusChamado.ABERTO,
            StatusChamado.PACOTE_EXPORTADO,
            -> setOf(
                StatusChamado.ENVIADO_PARA_EQUIPE,
                StatusChamado.EM_ANALISE,
                StatusChamado.AGUARDANDO_USUARIO,
                StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                StatusChamado.CANCELADO,
            )

            StatusChamado.ENVIADO_PARA_EQUIPE ->
                setOf(
                    StatusChamado.EM_ANALISE,
                    StatusChamado.AGUARDANDO_USUARIO,
                    StatusChamado.RESPONDIDO_PELO_USUARIO,
                    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.EM_ANALISE ->
                setOf(
                    StatusChamado.AGUARDANDO_USUARIO,
                    StatusChamado.RESPONDIDO_PELO_USUARIO,
                    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.AGUARDANDO_USUARIO ->
                setOf(
                    StatusChamado.RESPONDIDO_PELO_USUARIO,
                    StatusChamado.ENVIADO_PARA_EQUIPE,
                    StatusChamado.EM_ANALISE,
                    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.RESPONDIDO_PELO_USUARIO ->
                setOf(
                    StatusChamado.ENVIADO_PARA_EQUIPE,
                    StatusChamado.EM_ANALISE,
                    StatusChamado.AGUARDANDO_USUARIO,
                    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.REABERTO ->
                setOf(
                    StatusChamado.ENVIADO_PARA_EQUIPE,
                    StatusChamado.EM_ANALISE,
                    StatusChamado.AGUARDANDO_USUARIO,
                    StatusChamado.RESPONDIDO_PELO_USUARIO,
                    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
                    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO ->
                setOf(
                    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO,
                    StatusChamado.REABERTO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.AGUARDANDO_VALIDACAO_USUARIO ->
                setOf(
                    StatusChamado.REABERTO,
                    StatusChamado.RESOLVIDO,
                    StatusChamado.CANCELADO,
                )

            StatusChamado.RESOLVIDO,
            StatusChamado.CANCELADO,
            -> setOf(
                StatusChamado.REABERTO,
            )
        }

    fun isLocalAtivo(
        status: StatusChamado,
    ): Boolean =
        status != StatusChamado.RESOLVIDO &&
            status != StatusChamado.CANCELADO
}
