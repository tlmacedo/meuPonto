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
                return Result.failure(
                    Exception("Este pacote é destinado ao aplicativo desktop da equipe técnica e não pode ser importado no Meu Ponto.")
                )
            }
            if (envelopeV2.tipoPacote == TIPO_PACOTE_CHAMADO_USUARIO ||
                envelopeV2.tipoPacote == TIPO_PACOTE_COMPLEMENTO_USUARIO
            ) {
                return Result.failure(
                    Exception("Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.")
                )
            }
            if (envelopeV2.tipoPacote != TIPO_PACOTE_RETORNO_CHAMADO) {
                return Result.failure(Exception("Tipo de pacote não suportado pelo Meu Ponto."))
            }
            if (envelopeV2.destino != DESTINO_APP_MOBILE && envelopeV2.destino != DESTINO_AMBOS) {
                return Result.failure(
                    Exception("Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.")
                )
            }
            val payloadName = envelopeV2.payload.arquivoPrincipal
            if (!pacote.entryNames.contains(payloadName) || pacote.retornoV2 == null) {
                return Result.failure(
                    Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.")
                )
            }

            val retorno = pacote.retornoV2
            val novoStatus = mapearStatus(retorno.supportStatus)
                ?: return Result.failure(
                    Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.")
                )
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
            ?: return Result.failure(
                Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte.")
            )

        // Validar tipo
        if (manifest.tipo != TIPO_RESPOSTA_SUPORTE) {
            return Result.failure(
                Exception(
                    "Tipo de documento inválido: este não é um arquivo de resposta do suporte. " +
                            "Verifique se selecionou o arquivo correto."
                )
            )
        }

        // Validar versão do protocolo
        val versao = manifest.versao ?: 0
        if (versao > VERSAO_MAX_SUPORTADA) {
            return Result.failure(
                Exception(
                    "Versão do protocolo não suportada. Este arquivo de resposta requer uma versão mais recente do app. " +
                        "Atualize o meuPonto e tente novamente."
                )
            )
        }

        // Validar campos obrigatórios
        val identificador = manifest.identificador
            ?: return Result.failure(Exception("Arquivo de resposta corrompido: identificador ausente. Solicite um novo envio à equipe de suporte."))
        val sequencia = manifest.sequencia
            ?: return Result.failure(Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."))
        val tokenSync = manifest.tokenSync
            ?: return Result.failure(Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."))

        // Validar status
        val novoStatus = manifest.novoStatus?.let(::mapearStatus) ?: return Result.failure(
            Exception(
                "Status inválido no arquivo de resposta. Solicite um novo envio à equipe de suporte."
            )
        )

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
            ?: return Result.failure(Exception("Este retorno pertence ao chamado ${resposta.identificador}, mas ele não existe neste aparelho."))
        Timber.i(
            "Aplicando resposta de chamado chamadoId=%d identificador=%s sequencia=%d",
            chamadoId,
            chamado.identificador,
            resposta.sequencia
        )

        // Validar identificador
        if (chamado.identificador != resposta.identificador) {
            return Result.failure(
                Exception(
                    "Este retorno pertence ao chamado ${resposta.identificador}, mas ele não existe neste aparelho."
                )
            )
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
            return Result.failure(
                Exception(
                    "Este pacote não corresponde ao chamado original deste aparelho."
                )
            )
        }

        val tokenResposta = resposta.tokenSync.trim()

        val tokenInvalido = when {
            resposta.protocoloV2 && tokenResposta.isBlank() -> false
            else -> chamado.tokenSync != tokenResposta
        }

        if (tokenInvalido) {
            return Result.failure(
                Exception(
                    "Este pacote não corresponde ao chamado original deste aparelho."
                )
            )
        }

        // Validar sequência — proteção anti-replay
        if (resposta.sequencia <= chamado.sequenciaSync) {
            return Result.failure(
                Exception(
                    "Este pacote já foi importado ou pertence a uma revisão anterior do chamado."
                )
            )
        }

        if (chamado.status == StatusChamado.RESOLVIDO || chamado.status == StatusChamado.CANCELADO) {
            return Result.failure(
                Exception("Chamados fechados ou cancelados não aceitam novos retornos importados.")
            )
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
