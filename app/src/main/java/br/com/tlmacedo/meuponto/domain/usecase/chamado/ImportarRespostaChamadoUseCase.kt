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
        val manifest = parser.parsear(uri).getOrElse { erro ->
            Timber.w(erro, "Falha ao parsear resposta de chamado")
            return Result.failure(erro)
        }

        // Validar tipo
        if (manifest.tipo != TIPO_RESPOSTA_SUPORTE) {
            return Result.failure(
                Exception(
                    "Arquivo inválido: este não é um arquivo de resposta do suporte. " +
                        "Verifique se selecionou o arquivo correto."
                )
            )
        }

        // Validar versão do protocolo
        val versao = manifest.versao ?: 0
        if (versao > VERSAO_MAX_SUPORTADA) {
            return Result.failure(
                Exception(
                    "Este arquivo de resposta requer uma versão mais recente do app. " +
                        "Atualize o meuPonto e tente novamente."
                )
            )
        }

        // Validar campos obrigatórios
        val identificador = manifest.identificador
            ?: return Result.failure(Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."))
        val sequencia = manifest.sequencia
            ?: return Result.failure(Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."))
        val tokenSync = manifest.tokenSync
            ?: return Result.failure(Exception("Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."))

        // Validar status
        val novoStatus = manifest.novoStatus?.let {
            runCatching { StatusChamado.valueOf(it) }.getOrNull()
        } ?: return Result.failure(
            Exception(
                "Arquivo de resposta corrompido ou incompleto. Solicite um novo envio à equipe de suporte."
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
                solucaoDisponivelVersionCode = manifest.solucaoDisponivelVersionCode,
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
            ?: return Result.failure(Exception("Chamado não encontrado neste dispositivo."))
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
                    "Este arquivo de resposta não corresponde a este chamado. " +
                        "Verifique se selecionou o arquivo correto."
                )
            )
        }

        // Validar tokenSync — verificação de autenticidade principal
        if (chamado.tokenSync.isBlank()) {
            return Result.failure(
                Exception(
                    "Este chamado não possui código de autenticação. " +
                        "Pode ser um chamado antigo; entre em contato com o suporte."
                )
            )
        }
        if (chamado.tokenSync != resposta.tokenSync) {
            return Result.failure(
                Exception(
                    "Não foi possível autenticar o arquivo de resposta. " +
                        "O arquivo pode ter sido alterado ou não pertence a este chamado."
                )
            )
        }

        // Validar sequência — proteção anti-replay
        if (resposta.sequencia <= chamado.sequenciaSync) {
            return Result.failure(
                Exception(
                    "Esta resposta já foi importada anteriormente. " +
                        "Não é possível importar o mesmo arquivo duas vezes."
                )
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
}
