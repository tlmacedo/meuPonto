// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/privacidade/ExportarDadosUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.privacidade.ExportacaoDadosDto
import br.com.tlmacedo.meuponto.domain.model.privacidade.toExportDto
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FotoComprovanteRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.io.OutputStream
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Monta o pacote completo de dados pessoais do usuário (LGPD Art. 17 - portabilidade de dados)
 * e grava como JSON válido no [OutputStream] recebido.
 *
 * Ao contrário da implementação anterior (concatenação manual de strings), usa um encoder JSON
 * real ([kotlinx.serialization]), então qualquer caractere no texto do usuário (aspas, quebras
 * de linha, etc.) é escapado corretamente. Também cobre todas as entidades pessoais do app, não
 * só pontos e empregos: ausências, configurações por emprego, metadados de fotos/comprovantes,
 * eventos de banco de horas, ajustes de saldo manuais e, para férias, os ciclos
 * (períodos aquisitivos), a configuração por emprego os metadados dos documentos anexados e as justificativas de dia sem ponto.
 */
class ExportarDadosUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val fotoComprovanteRepository: FotoComprovanteRepository,
    private val eventoBancoHorasRepository: EventoBancoHorasRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val periodoAquisitivoRepository: PeriodoAquisitivoRepository,
    private val configuracaoFeriasRepository: ConfiguracaoFeriasRepository,
    private val documentoFeriasRepository: DocumentoFeriasRepository,
    private val justificativaDiaRepository: JustificativaDiaRepository
) {
    private val json = Json {
        prettyPrint = true
        // Exporta também valores padrão (false/null/listas vazias), para o documento ser completo
        encodeDefaults = true
    }

    suspend fun executar(outputStream: OutputStream): Result<Unit> = runCatching {
        val empregos = empregoRepository.observarTodos().first()
        val empregoIds = empregos.map { it.id }

        val dto = ExportacaoDadosDto(
            exportadoEm = LocalDateTime.now().toString(),
            pontos = pontoRepository.listarTodos().first().map { it.toExportDto() },
            empregos = empregos.map { it.toExportDto() },
            ausencias = ausenciaRepository.buscarTodas().map { it.toExportDto() },
            configuracoesEmprego = configuracaoEmpregoRepository.listarTodas().map { it.toExportDto() },
            fotosComprovante = empregoIds
                .flatMap { fotoComprovanteRepository.listarPorEmprego(it).first() }
                .map { it.toExportDto() },
            eventosBancoHoras = empregoIds
                .flatMap { eventoBancoHorasRepository.buscarPorEmpregoId(it) }
                .map { it.toExportDto() },
            ajustesSaldo = empregoIds
                .flatMap { ajusteSaldoRepository.buscarPorEmprego(it) }
                .map { it.toExportDto() },
            periodosAquisitivos = periodoAquisitivoRepository.listarTodos().map { it.toExportDto() },
            configuracoesFerias = configuracaoFeriasRepository.listarTodas().map { it.toExportDto() },
            documentosFerias = documentoFeriasRepository.listarTodos().map { it.toExportDto() },
            justificativasDia = justificativaDiaRepository.listarTodas().map { it.toExportDto() }
        )

        val texto = json.encodeToString(ExportacaoDadosDto.serializer(), dto)
        outputStream.use { it.write(texto.toByteArray(Charsets.UTF_8)) }
    }
}
