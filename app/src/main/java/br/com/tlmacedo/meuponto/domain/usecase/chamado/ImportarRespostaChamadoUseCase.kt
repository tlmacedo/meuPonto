// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/chamado/ImportarRespostaChamadoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.chamado

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoRespostaParser
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.DESTINO_AMBOS
import br.com.tlmacedo.meuponto.domain.model.chamado.DESTINO_APP_MOBILE
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_CHAMADO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_COMPLEMENTO_USUARIO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_PREENCHIMENTO_RETORNO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_PACOTE_RETORNO_CHAMADO
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_RESPOSTA_SUPORTE
import br.com.tlmacedo.meuponto.domain.model.chamado.VERSAO_MAX_SUPORTADA
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.util.ChamadoStatusParser
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Protocolo de importação de respostas via ZIP — em dois passos:
 *
 * 1. [parsear]: lê e valida o formato do ZIP/manifest (sem acessar BD).
 *    Retorna [RespostaChamado] para pré-visualização antes da confirmação do usuário.
 *
 * 2. [aplicar]: valida o [tokenSync] contra o BD e aplica as mudanças no chamado.
 *
 * Separar os dois passos permite mostrar ao usuário o que mudará (status, mensagem)
 * antes de confirmar a importação.
 */
class ImportarRespostaChamadoUseCase @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val parser: ChamadoRespostaParser
) {

    /**
     * Passo 1 — Parse e validação de formato.
     *
     * Lê o manifest.json do ZIP, valida tipo, versão e campos obrigatórios.
     * NÃO valida tokenSync nem acessa o banco de dados.
     */
    suspend fun parsear(uri: Uri): Result<RespostaChamado> {
        Timber.i("Iniciando parse de resposta de chamado")
        val pacote = parser.parsear(uri).getOrElse { erro ->
            Timber.w(erro, "Falha ao parsear resposta de chamado")
            return Result.failure(erro)
        }

        val envelopeV2 = pacote.envelopeV2
        if (envelopeV2 != null) {
            if (envelopeV2.tipoPacote == TIPO_PACOTE_PREENCHIMENTO_RETORNO) {
                return TextoChamado.PACOTE_PARA_DESKTOP.texto().comoFalha()
            }
            if (envelopeV2.tipoPacote == TIPO_PACOTE_CHAMADO_USUARIO ||
                envelopeV2.tipoPacote == TIPO_PACOTE_COMPLEMENTO_USUARIO
            ) {
                return TextoChamado.PACOTE_PARA_EQUIPE.texto().comoFalha()
            }
            if (envelopeV2.tipoPacote != TIPO_PACOTE_RETORNO_CHAMADO) {
                return TextoChamado.TIPO_PACOTE_NAO_SUPORTADO.texto().comoFalha()
            }
            if (envelopeV2.destino != DESTINO_APP_MOBILE && envelopeV2.destino != DESTINO_AMBOS) {
                return TextoChamado.PACOTE_PARA_EQUIPE.texto().comoFalha()
            }
            val payloadName = envelopeV2.payload.arquivoPrincipal
            if (!pacote.entryNames.contains(payloadName) || pacote.retornoV2 == null) {
                return TextoChamado.RESPOSTA_CORROMPIDA.texto().comoFalha()
            }

            val retorno = pacote.retornoV2
            val novoStatus = mapearStatus(retorno.supportStatus)
                ?: return TextoChamado.RESPOSTA_CORROMPIDA.texto().comoFalha()
            val mensagem = buildString {
                val principal = retorno.mensagemUsuario?.mensagem
                    ?: retorno.analise?.resumo
                    ?: "Retorno importado da equipe técnica."
                append(principal)
                retorno.mensagemUsuario?.proximaAcao
                    ?.takeIf { it.isNotBlank() }
                    ?.let {
                        append("\n\nPróxima ação: ")
                        append(it)
                    }
            }
            val comentarios = buildList {
                retorno.analise?.causaRaiz
                    ?.takeIf { it.isNotBlank() }
                    ?.let { add("Causa raiz: $it") }
                addAll(retorno.analise?.notasTecnicas.orEmpty())
            }

            return Result.success(
                RespostaChamado(
                    identificador = envelopeV2.chamadoId,
                    sequencia = envelopeV2.packageRevision,
                    supportRevision = retorno.supportRevision,
                    protocoloV2 = true,
                    tokenSync = retorno.tokenSync
                        ?: pacote.manifestEntrada?.tokenSync.orEmpty(),
                    novoStatus = novoStatus,
                    supportStatus = retorno.supportStatus,
                    mensagem = mensagem,
                    tituloMensagemUsuario = retorno.mensagemUsuario?.titulo,
                    proximaAcao = retorno.mensagemUsuario?.proximaAcao,
                    resumoAnalise = retorno.analise?.resumo,
                    causaRaiz = retorno.analise?.causaRaiz,
                    comentarios = comentarios,
                    solicitacoes = retorno.solicitacoes,
                    respondidoPor = retorno.respondidoPor.ifBlank { "Equipe de Suporte" },
                    processadoEm = runCatching { LocalDateTime.parse(retorno.respondidoEm) }
                        .getOrElse { LocalDateTime.now() },
                    solucaoDisponivelVersionName = retorno.resolucao?.fixedInVersionName,
                    solucaoDisponivelVersionCode = retorno.resolucao?.fixedInVersionCode,
                    documentoHumano = pacote.documentoHumano,
                    usuarioNomeManifest = pacote.manifestEntrada?.usuarioNome
                )
            )
        }

        val manifest = pacote.manifestEntrada
            ?: return TextoChamado.RESPOSTA_CORROMPIDA.texto().comoFalha()

        // Validar tipo
        if (manifest.tipo != TIPO_RESPOSTA_SUPORTE) {
            return TextoChamado.TIPO_DOCUMENTO_INVALIDO.texto().comoFalha()
        }

        // Validar versão do protocolo
        val versao = manifest.versao ?: 0
        if (versao > VERSAO_MAX_SUPORTADA) {
            return TextoChamado.VERSAO_PROTOCOLO_NAO_SUPORTADA.texto().comoFalha()
        }

        // Validar campos obrigatórios
        val identificador = manifest.identificador
            ?: return TextoChamado.RESPOSTA_SEM_IDENTIFICADOR.texto().comoFalha()
        val sequencia = manifest.sequencia
            ?: return TextoChamado.RESPOSTA_CORROMPIDA.texto().comoFalha()
        val tokenSync = manifest.tokenSync
            ?: return TextoChamado.RESPOSTA_CORROMPIDA.texto().comoFalha()

        // Validar status
        val novoStatus = manifest.novoStatus?.let(::mapearStatus) ?: return TextoChamado.STATUS_INVALIDO.texto().comoFalha()

        Timber.i(
            "Resposta de chamado parseada identificador=%s sequencia=%d status=%s",
            identificador,
            sequencia,
            novoStatus.name
        )
        return Result.success(
            RespostaChamado(
                identificador = identificador,
                sequencia = sequencia,
                supportRevision = null,
                protocoloV2 = false,
                tokenSync = tokenSync,
                novoStatus = novoStatus,
                supportStatus = manifest.novoStatus ?: "",
                mensagem = manifest.mensagem ?: "",
                tituloMensagemUsuario = null,
                proximaAcao = null,
                resumoAnalise = null,
                causaRaiz = null,
                comentarios = manifest.comentarios ?: emptyList(),
                solicitacoes = manifest.solicitacoes ?: emptyList(),
                respondidoPor = manifest.respondidoPor ?: "Equipe de Suporte",
                processadoEm = manifest.processadoEm?.let {
                    runCatching { LocalDateTime.parse(it) }.getOrElse { LocalDateTime.now() }
                } ?: LocalDateTime.now(),
                solucaoDisponivelVersionName = manifest.solucaoDisponivelVersionName,
                solucaoDisponivelVersionCode = manifest.solucaoDisponivelVersionCode,
                documentoHumano = null,
                usuarioNomeManifest = manifest.usuarioNome
            )
        )
    }

    /**
     * Passo 2 — Validação de segurança e aplicação no banco de dados.
     *
     * Verifica que:
     * - O chamado existe e pertence ao usuário correto
     * - O [identificador] da resposta corresponde ao chamado
     * - O [tokenSync] é idêntico ao armazenado no banco (prova de autenticidade)
     * - A [sequencia] é maior que a última importada (proteção anti-replay)
     *
     * Se tudo válido, aplica status, mensagem, comentários e atualiza o histórico.
     */
    suspend fun aplicar(chamadoId: Long, resposta: RespostaChamado): Result<Chamado> {
        val chamado = chamadoRepository.buscarPorId(chamadoId)
            ?: return TextoChamado.RETORNO_DE_OUTRO_CHAMADO.texto(resposta.identificador).comoFalha()
        Timber.i(
            "Aplicando resposta de chamado chamadoId=%d identificador=%s sequencia=%d",
            chamadoId,
            chamado.identificador,
            resposta.sequencia
        )

        // Validar identificador
        if (chamado.identificador != resposta.identificador) {
            return TextoChamado.RETORNO_DE_OUTRO_CHAMADO.texto(resposta.identificador).comoFalha()
        }

        /*
         * Validar vínculo e autenticidade.
         *
         * No protocolo legado, tokenSync é obrigatório e deve coincidir.
         *
         * No protocolo V2, o desktop pode omitir o token por segurança. O
         * pacote já passou pela validação do envelope, destino, arquivos e
         * hashes; ainda exigimos chamado local com token, identificador exato
         * e revisão posterior. Quando o V2 trouxer token, ele também deve
         * coincidir.
         */
        if (chamado.tokenSync.isBlank()) {
            return TextoChamado.PACOTE_NAO_CORRESPONDE.texto().comoFalha()
        }

        val tokenResposta = resposta.tokenSync.trim()

        val tokenInvalido = when {
            resposta.protocoloV2 && tokenResposta.isBlank() -> false
            else -> chamado.tokenSync != tokenResposta
        }

        if (tokenInvalido) {
            return TextoChamado.PACOTE_NAO_CORRESPONDE.texto().comoFalha()
        }

        // Validar sequência — proteção anti-replay
        if (resposta.sequencia <= chamado.sequenciaSync) {
            return TextoChamado.PACOTE_JA_IMPORTADO.texto().comoFalha()
        }

        if (chamado.status == StatusChamado.RESOLVIDO || chamado.status == StatusChamado.CANCELADO) {
            return TextoChamado.CHAMADO_FECHADO.texto().comoFalha()
        }

        return chamadoRepository.aplicarResposta(chamadoId, resposta)
            .onSuccess {
                Timber.i(
                    "Resposta aplicada com sucesso chamadoId=%d status=%s",
                    chamadoId,
                    it.status.name
                )
            }
            .onFailure {
                Timber.w(it, "Falha ao aplicar resposta chamadoId=%d", chamadoId)
            }
    }

    private fun mapearStatus(status: String): StatusChamado? = when (status) {
        StatusChamado.CORRIGIDO_AGUARDANDO_RELEASE -> StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO
        "RESOLVIDO" -> StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO
        StatusChamado.NAO_REPRODUZIDO -> StatusChamado.AGUARDANDO_USUARIO
        StatusChamado.DUPLICADO -> StatusChamado.CANCELADO
        else -> ChamadoStatusParser.parse(status)
    }
}
