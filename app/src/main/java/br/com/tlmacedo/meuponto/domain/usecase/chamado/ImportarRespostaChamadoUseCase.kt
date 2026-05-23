// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/chamado/ImportarRespostaChamadoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.chamado

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoRespostaParser
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.RespostaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_RESPOSTA_SUPORTE
import br.com.tlmacedo.meuponto.domain.model.chamado.VERSAO_MAX_SUPORTADA
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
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
        val manifest = parser.parsear(uri).getOrElse { return Result.failure(it) }

        // Validar tipo
        if (manifest.tipo != TIPO_RESPOSTA_SUPORTE) {
            return Result.failure(
                Exception(
                    "Tipo de documento inválido: '${manifest.tipo}'. " +
                        "Esperado: '$TIPO_RESPOSTA_SUPORTE'. " +
                        "Certifique-se de selecionar uma resposta da equipe de suporte."
                )
            )
        }

        // Validar versão do protocolo
        val versao = manifest.versao ?: 0
        if (versao > VERSAO_MAX_SUPORTADA) {
            return Result.failure(
                Exception(
                    "Versão do protocolo não suportada ($versao). " +
                        "Atualize o aplicativo para importar esta resposta."
                )
            )
        }

        // Validar campos obrigatórios
        val identificador = manifest.identificador
            ?: return Result.failure(Exception("Manifest inválido: campo 'identificador' ausente."))
        val sequencia = manifest.sequencia
            ?: return Result.failure(Exception("Manifest inválido: campo 'sequencia' ausente."))
        val tokenSync = manifest.tokenSync
            ?: return Result.failure(Exception("Manifest inválido: campo 'tokenSync' ausente."))

        // Validar status
        val novoStatus = manifest.novoStatus?.let {
            runCatching { StatusChamado.valueOf(it) }.getOrNull()
        } ?: return Result.failure(
            Exception(
                "Status '${manifest.novoStatus}' não reconhecido. " +
                    "Verifique se o arquivo de resposta é válido."
            )
        )

        return Result.success(
            RespostaChamado(
                identificador = identificador,
                sequencia = sequencia,
                tokenSync = tokenSync,
                novoStatus = novoStatus,
                mensagem = manifest.mensagem ?: "",
                comentarios = manifest.comentarios ?: emptyList(),
                solicitacoes = manifest.solicitacoes ?: emptyList(),
                respondidoPor = manifest.respondidoPor ?: "Equipe de Suporte",
                processadoEm = manifest.processadoEm?.let {
                    runCatching { LocalDateTime.parse(it) }.getOrElse { LocalDateTime.now() }
                } ?: LocalDateTime.now(),
                solucaoDisponivelVersionName = manifest.solucaoDisponivelVersionName,
                solucaoDisponivelVersionCode = manifest.solucaoDisponivelVersionCode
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
            ?: return Result.failure(Exception("Chamado não encontrado."))

        // Validar identificador
        if (chamado.identificador != resposta.identificador) {
            return Result.failure(
                Exception(
                    "O documento não corresponde a este chamado. " +
                        "Identificador esperado: '${chamado.identificador}', " +
                        "recebido: '${resposta.identificador}'."
                )
            )
        }

        // Validar tokenSync — verificação de autenticidade principal
        if (chamado.tokenSync.isBlank()) {
            return Result.failure(
                Exception(
                    "Este chamado não possui token de sincronização. " +
                        "Pode ser um chamado antigo criado antes desta funcionalidade."
                )
            )
        }
        if (chamado.tokenSync != resposta.tokenSync) {
            return Result.failure(
                Exception(
                    "Token de validação inválido. " +
                        "O arquivo não é uma resposta autêntica para este chamado."
                )
            )
        }

        // Validar sequência — proteção anti-replay
        if (resposta.sequencia <= chamado.sequenciaSync) {
            return Result.failure(
                Exception(
                    "Este documento já foi importado anteriormente " +
                        "(sequência ${resposta.sequencia} ≤ ${chamado.sequenciaSync})."
                )
            )
        }

        return chamadoRepository.aplicarResposta(chamadoId, resposta)
    }
}
