// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/chamado/ExportarRespostaChamadoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.chamado

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoUsuarioResolver
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TIPO_CHAMADO_RESPOSTA_USUARIO
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import javax.inject.Inject

/**
 * Cria um ZIP de resposta do usuário para solicitação da equipe ou para informar que a solução instalada não resolveu.
 *
 * O ZIP de resposta inclui:
 * - manifest.json com tipo [TIPO_CHAMADO_RESPOSTA_USUARIO], sequencia = atual+1, mesmo tokenSync
 * - relato.json com descrição adicional fornecida pelo usuário e informações do dispositivo
 * - logs.txt com logs recentes
 * - anexos/ com novos arquivos selecionados pelo usuário
 *
 * A sequência NÃO é incrementada no banco de dados ao exportar — apenas ao IMPORTAR uma
 * resposta da equipe. Isso garante que o usuário possa re-exportar sem invalidar a contagem.
 */
class ExportarRespostaChamadoUseCase @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoPackageService: ChamadoPackageService,
    private val chamadoUsuarioResolver: ChamadoUsuarioResolver
) {

    /**
     * @param chamadoId          ID local do chamado
     * @param descricaoAdicional Texto com as informações adicionais solicitadas pela equipe
     * @param novosAnexos        URIs de novos arquivos a incluir no ZIP
     */
    suspend fun executar(
        chamadoId: Long,
        descricaoAdicional: String,
        novosAnexos: List<Uri>
    ): Result<ChamadoPackageResult> {
        val chamado = chamadoRepository.buscarPorId(chamadoId)
            ?: return Result.failure(Exception("Chamado não encontrado."))

        val podeResponder = chamado.status == StatusChamado.AGUARDANDO_USUARIO ||
                chamado.status == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ||
                chamado.status == StatusChamado.REABERTO

        if (!podeResponder) {
            return Result.failure(
                Exception(
                    "Este chamado não permite resposta do usuário neste momento " +
                        "(status atual: ${chamado.status.label})."
                )
            )
        }

        if (chamado.tokenSync.isBlank()) {
            return Result.failure(
                Exception(
                    "Este chamado não possui token de sincronização. " +
                        "Pode ser um chamado antigo criado antes desta funcionalidade."
                )
            )
        }

        val usuario = chamadoUsuarioResolver.resolver()
            ?: return Result.failure(Exception("Nenhum usuário encontrado no aplicativo."))

        // Sequência do ZIP de saída = última importada + 1
        val proximaSequencia = chamado.sequenciaSync + 1

        return runCatching {
            val historico = chamadoRepository.buscarHistorico(chamadoId)
            val descricaoPadrao = if (
                chamado.status == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ||
                chamado.status == StatusChamado.REABERTO
            ) {
                "Usuário informou que a solução instalada não resolveu o problema."
            } else {
                "Informações adicionais solicitadas pela equipe de suporte."
            }

            val pacote = chamadoPackageService.criarPacote(
                ChamadoPackageParams(
                    identificador = chamado.identificador,
                    titulo = chamado.titulo,
                    descricao = descricaoAdicional.ifBlank { descricaoPadrao },
                    passosParaReproduzir = null,
                    categoria = chamado.categoria,
                    prioridade = chamado.prioridade,
                    usuario = usuario,
                    anexos = novosAnexos,
                    criadoEm = chamado.criadoEm,
                    empregoId = chamado.empregoId,
                    tokenSync = chamado.tokenSync,
                    sequencia = proximaSequencia,
                    tipo = TIPO_CHAMADO_RESPOSTA_USUARIO,
                    historico = historico
                )
            )

            val usuarioInformouNaoResolvido =
                chamado.status == StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE ||
                        chamado.status == StatusChamado.REABERTO

            val mensagemHistorico = if (usuarioInformouNaoResolvido) {
                "USUARIO_INFORMOU_NAO_RESOLVIDO: usuário testou a versão corrigida, informou que o problema continua e exportou nova revisão com logs/evidências."
            } else {
                "RESPOSTA_USUARIO_REGISTRADA: usuário respondeu à solicitação da equipe e exportou nova revisão com logs/evidências."
            }

            val statusDestino = if (usuarioInformouNaoResolvido) {
                StatusChamado.REABERTO
            } else {
                StatusChamado.RESPONDIDO_PELO_USUARIO
            }

            if (chamado.status != statusDestino) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = statusDestino,
                    mensagem = mensagemHistorico
                ).getOrThrow()
            }

            pacote
        }
    }
}
