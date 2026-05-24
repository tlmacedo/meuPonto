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
 * Cria um ZIP de resposta do usuário para um chamado com status [StatusChamado.AGUARDANDO_USUARIO].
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

        if (chamado.status != StatusChamado.AGUARDANDO_USUARIO) {
            return Result.failure(
                Exception(
                    "O chamado não está aguardando informações " +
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
            chamadoPackageService.criarPacote(
                ChamadoPackageParams(
                    identificador = chamado.identificador,
                    titulo = chamado.titulo,
                    descricao = descricaoAdicional.ifBlank {
                        "Informações adicionais solicitadas pela equipe de suporte."
                    },
                    passosParaReproduzir = null,
                    categoria = chamado.categoria,
                    prioridade = chamado.prioridade,
                    usuario = usuario,
                    anexos = novosAnexos,
                    criadoEm = chamado.criadoEm,
                    empregoId = chamado.empregoId,
                    tokenSync = chamado.tokenSync,
                    sequencia = proximaSequencia,
                    tipo = TIPO_CHAMADO_RESPOSTA_USUARIO
                )
            )
        }
    }
}
