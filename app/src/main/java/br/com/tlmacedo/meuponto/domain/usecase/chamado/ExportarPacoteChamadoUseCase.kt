package br.com.tlmacedo.meuponto.domain.usecase.chamado

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoUsuarioResolver
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import java.io.File
import javax.inject.Inject

class ExportarPacoteChamadoUseCase @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoPackageService: ChamadoPackageService,
    private val chamadoUsuarioResolver: ChamadoUsuarioResolver
) {
    suspend fun executar(chamadoId: Long): Result<ChamadoPackageResult> {
        val chamado = chamadoRepository.buscarPorId(chamadoId)
            ?: return Result.failure(Exception("Chamado não encontrado."))
        val usuario = chamadoUsuarioResolver.resolver()
            ?: return Result.failure(Exception("Nenhum usuário encontrado no aplicativo."))

        val anexosSalvos = chamado.anexos
            .orEmpty()
            .map(::File)
            .filter { it.exists() && it.isFile }
            .map(Uri::fromFile)

        return runCatching {
            chamadoPackageService.criarPacote(
                ChamadoPackageParams(
                    identificador = chamado.identificador,
                    titulo = chamado.titulo,
                    descricao = chamado.descricao,
                    passosParaReproduzir = chamado.passosParaReproduzir,
                    categoria = chamado.categoria,
                    prioridade = chamado.prioridade,
                    usuario = usuario,
                    anexos = anexosSalvos,
                    criadoEm = chamado.criadoEm,
                    empregoId = chamado.empregoId,
                    tokenSync = chamado.tokenSync,
                    sequencia = 1
                )
            )
        }
    }
}
