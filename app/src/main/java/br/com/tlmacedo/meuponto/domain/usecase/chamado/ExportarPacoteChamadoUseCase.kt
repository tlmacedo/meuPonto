package br.com.tlmacedo.meuponto.domain.usecase.chamado

import android.net.Uri
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageParams
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageResult
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoPackageService
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoUsuarioResolver
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import timber.log.Timber
import java.io.File
import javax.inject.Inject

class ExportarPacoteChamadoUseCase @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoPackageService: ChamadoPackageService,
    private val chamadoUsuarioResolver: ChamadoUsuarioResolver
) {
    suspend fun executar(chamadoId: Long): Result<ChamadoPackageResult> {
        val chamado = chamadoRepository.buscarPorId(chamadoId)
            ?: return TextoChamadoDados.CHAMADO_NAO_ENCONTRADO.texto().comoFalha()
        val usuario = chamadoUsuarioResolver.resolver()
            ?: return TextoChamado.USUARIO_NAO_ENCONTRADO.texto().comoFalha()

        val anexosSalvos = chamado.anexos
            .orEmpty()
            .map(::File)
            .filter { it.exists() && it.isFile }
            .map(Uri::fromFile)
        Timber.i(
            "Exportando pacote de chamado identificador=%s status=%s anexos=%d",
            chamado.identificador,
            chamado.status.name,
            anexosSalvos.size
        )

        return runCatching {
            val historico = chamadoRepository.buscarHistorico(chamadoId)
            val pacote = chamadoPackageService.criarPacote(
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
                    sequencia = 1,
                    historico = historico
                )
            )

            if (chamado.status == StatusChamado.ABERTO) {
                chamadoRepository.atualizarStatus(
                    chamadoId = chamadoId,
                    novoStatus = StatusChamado.PACOTE_EXPORTADO,
                    mensagem = "PACOTE_EXPORTADO: pacote inicial do chamado gerado para envio à equipe."
                ).getOrThrow()
            }

            pacote
        }
    }
}
