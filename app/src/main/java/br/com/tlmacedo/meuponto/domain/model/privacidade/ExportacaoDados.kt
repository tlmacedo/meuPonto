// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/privacidade/ExportacaoDados.kt
package br.com.tlmacedo.meuponto.domain.model.privacidade

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.FotoComprovante
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import kotlinx.serialization.Serializable

/**
 * Envelope completo exportado pela funcionalidade "Exportar meus dados" (LGPD Art. 17).
 *
 * Datas/horas são serializadas como String (via `.toString()`) em vez de tipos `java.time`,
 * seguindo o mesmo padrão adotado em [br.com.tlmacedo.meuponto.domain.model.importacao.ImportacaoResultadoPendente].
 * O conteúdo binário de fotos/comprovantes não entra no JSON — apenas os metadados
 * (o arquivo em si continua salvo localmente em `filesDir/comprovantes`).
 */
@Serializable
data class ExportacaoDadosDto(
    val exportadoEm: String,
    val pontos: List<PontoExportDto>,
    val empregos: List<EmpregoExportDto>,
    val ausencias: List<AusenciaExportDto>,
    val configuracoesEmprego: List<ConfiguracaoEmpregoExportDto>,
    val fotosComprovante: List<FotoComprovanteExportDto>,
    val eventosBancoHoras: List<EventoBancoHorasExportDto>,
    val ajustesSaldo: List<AjusteSaldoExportDto>,
    // Férias (Fase 1): opcionais com padrão vazio para continuar lendo documentos exportados antes
    val periodosAquisitivos: List<PeriodoAquisitivoExportDto> = emptyList(),
    val configuracoesFerias: List<ConfiguracaoFeriasExportDto> = emptyList(),
    // Documentos das férias: só metadados (sem binário e sem caminho interno)
    val documentosFerias: List<DocumentoFeriasExportDto> = emptyList(),
    // Justificativas de dia sem ponto: opcional com padrão vazio para ler exportações antigas
    val justificativasDia: List<JustificativaDiaExportDto> = emptyList()
)

@Serializable
data class PontoExportDto(
    val id: Long,
    val empregoId: Long,
    val dataHora: String,
    val horaConsiderada: String,
    val nsr: String?,
    val observacao: String?,
    val latitude: Double?,
    val longitude: Double?,
    val endereco: String?,
    val justificativaInconsistencia: String?,
    val fotoComprovantePath: String?,
    val criadoEm: String,
    val atualizadoEm: String
)

@Serializable
data class EmpregoExportDto(
    val id: Long,
    val nome: String,
    val razaoSocial: String?,
    val cnpj: String?,
    val apelido: String?,
    val endereco: String?,
    val dataInicioTrabalho: String?,
    val dataTerminoTrabalho: String?,
    val descricao: String?,
    val ativo: Boolean,
    val arquivado: Boolean,
    val criadoEm: String,
    val atualizadoEm: String
)

@Serializable
data class AusenciaExportDto(
    val id: Long,
    val empregoId: Long,
    val tipo: String,
    val tipoFolga: String?,
    val dataInicio: String,
    val dataFim: String,
    val descricao: String?,
    val observacao: String?,
    val horaInicio: String?,
    val duracaoDeclaracaoMinutos: Int?,
    val duracaoAbonoMinutos: Int?,
    val dataInicioPeriodoAquisitivo: String?,
    val dataFimPeriodoAquisitivo: String?,
    // Campos de férias e anexo (opcionais para ler documentos antigos). O anexo segue a convenção
    // das fotos: só a referência (URI/caminho) é exportada, nunca o conteúdo binário.
    val periodoAquisitivo: String? = null,
    val periodoAquisitivoId: Long? = null,
    val exibirContadorFerias: Boolean = false,
    val imagemUri: String? = null,
    val ativo: Boolean,
    val criadoEm: String,
    val atualizadoEm: String
)

/** Ciclo de férias (período aquisitivo) de um emprego. */
@Serializable
data class PeriodoAquisitivoExportDto(
    val id: Long,
    val empregoId: Long,
    val dataInicio: String,
    val dataFim: String,
    val dataFimConcessivo: String,
    val faltasInjustificadasAjuste: Int?,
    val ignorado: Boolean,
    val motivoIgnorado: String?,
    val origem: String,
    val diasVendidos: Int,
    val vendaSolicitadaEm: String?,
    val observacao: String?
)

/** Configuração de férias por emprego (ponto de corte e avisos). */
@Serializable
data class ConfiguracaoFeriasExportDto(
    val empregoId: Long,
    val controlarAPartirDe: String?,
    val avisoMarcarFerias: Boolean,
    val avisoPrazoVenda: Boolean,
    val avisoConcessivoVencendo: Boolean,
    val avisoPagamento: Boolean,
    val antecedenciaConcessivoDias: Int
)

/**
 * Metadados de um documento anexado às férias. O arquivo em si não é exportado e
 * [arquivoNome] é apenas o nome do arquivo, nunca o caminho interno do app.
 */
@Serializable
data class DocumentoFeriasExportDto(
    val id: Long,
    val ausenciaId: Long,
    val tipo: String,
    val nome: String?,
    val arquivoNome: String,
    val mimeType: String,
    val tamanhoBytes: Long,
    val criadoEm: String
)

/** Justificativa de um dia útil sem ponto (o dia vale 0h em vez de falta). */
@Serializable
data class JustificativaDiaExportDto(
    val empregoId: Long,
    val data: String,
    val motivo: String,
    val criadoEm: String
)

@Serializable
data class ConfiguracaoEmpregoExportDto(
    val empregoId: Long,
    val habilitarNsr: Boolean,
    val tipoNsr: String,
    val nsrObrigatorio: Boolean,
    val habilitarLocalizacao: Boolean,
    val localizacaoAutomatica: Boolean,
    val localizacaoObrigatoria: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val raioGeofencing: Int,
    val fotoHabilitada: Boolean,
    val fotoObrigatoria: Boolean,
    val fotoFormato: String,
    val fotoQualidade: Int,
    val fotoBackupNuvemHabilitado: Boolean,
    val fotoRegistrarPontoOcr: Boolean,
    val fotoValidarComprovante: Boolean,
    val comentarioHabilitado: Boolean,
    val comentarioObrigatorioHoraExtra: Boolean
)

@Serializable
data class FotoComprovanteExportDto(
    val id: Long,
    val pontoId: Long,
    val empregoId: Long,
    val data: String,
    val hora: String,
    val nsr: String?,
    val latitude: Double?,
    val longitude: Double?,
    val enderecoFormatado: String?,
    val horasTrabalhadasDiaMinutos: Long,
    val saldoDiaMinutos: Long,
    val saldoBancoHorasMinutos: Long,
    val fotoPath: String,
    val fotoHashSha256: String,
    val observacao: String?,
    val criadoEm: String
)

@Serializable
data class EventoBancoHorasExportDto(
    val id: Long,
    val empregoId: Long,
    val dataHoraEvento: String,
    val tipoEvento: String,
    val saldoAnteriorMinutos: Int,
    val saldoNovoMinutos: Int,
    val motivo: String,
    val observacao: String?,
    val automatico: Boolean,
    val criadoEm: String
)

@Serializable
data class AjusteSaldoExportDto(
    val id: Long,
    val empregoId: Long,
    val data: String,
    val minutos: Int,
    val tipo: String,
    val justificativa: String,
    val criadoEm: String
)

fun Ponto.toExportDto() = PontoExportDto(
    id = id,
    empregoId = empregoId,
    dataHora = dataHora.toString(),
    horaConsiderada = horaConsiderada.toString(),
    nsr = nsr,
    observacao = observacao,
    latitude = latitude,
    longitude = longitude,
    endereco = endereco,
    justificativaInconsistencia = justificativaInconsistencia,
    fotoComprovantePath = fotoComprovantePath,
    criadoEm = criadoEm.toString(),
    atualizadoEm = atualizadoEm.toString()
)

fun Emprego.toExportDto() = EmpregoExportDto(
    id = id,
    nome = nome,
    razaoSocial = razaoSocial,
    cnpj = cnpj,
    apelido = apelido,
    endereco = endereco,
    dataInicioTrabalho = dataInicioTrabalho?.toString(),
    dataTerminoTrabalho = dataTerminoTrabalho?.toString(),
    descricao = descricao,
    ativo = ativo,
    arquivado = arquivado,
    criadoEm = criadoEm.toString(),
    atualizadoEm = atualizadoEm.toString()
)

fun Ausencia.toExportDto() = AusenciaExportDto(
    id = id,
    empregoId = empregoId,
    tipo = tipo::class.simpleName ?: tipo.toString(),
    tipoFolga = tipoFolga?.name,
    dataInicio = dataInicio.toString(),
    dataFim = dataFim.toString(),
    descricao = descricao,
    observacao = observacao,
    horaInicio = horaInicio?.toString(),
    duracaoDeclaracaoMinutos = duracaoDeclaracaoMinutos,
    duracaoAbonoMinutos = duracaoAbonoMinutos,
    dataInicioPeriodoAquisitivo = dataInicioPeriodoAquisitivo?.toString(),
    dataFimPeriodoAquisitivo = dataFimPeriodoAquisitivo?.toString(),
    periodoAquisitivo = periodoAquisitivo,
    periodoAquisitivoId = periodoAquisitivoId,
    exibirContadorFerias = exibirContadorFerias,
    imagemUri = imagemUri,
    ativo = ativo,
    criadoEm = criadoEm.toString(),
    atualizadoEm = atualizadoEm.toString()
)

fun ConfiguracaoEmprego.toExportDto() = ConfiguracaoEmpregoExportDto(
    empregoId = empregoId,
    habilitarNsr = habilitarNsr,
    tipoNsr = tipoNsr.name,
    nsrObrigatorio = nsrObrigatorio,
    habilitarLocalizacao = habilitarLocalizacao,
    localizacaoAutomatica = localizacaoAutomatica,
    localizacaoObrigatoria = localizacaoObrigatoria,
    latitude = latitude,
    longitude = longitude,
    raioGeofencing = raioGeofencing,
    fotoHabilitada = fotoHabilitada,
    fotoObrigatoria = fotoObrigatoria,
    fotoFormato = fotoFormato.name,
    fotoQualidade = fotoQualidade,
    fotoBackupNuvemHabilitado = fotoBackupNuvemHabilitado,
    fotoRegistrarPontoOcr = fotoRegistrarPontoOcr,
    fotoValidarComprovante = fotoValidarComprovante,
    comentarioHabilitado = comentarioHabilitado,
    comentarioObrigatorioHoraExtra = comentarioObrigatorioHoraExtra
)

fun FotoComprovante.toExportDto() = FotoComprovanteExportDto(
    id = id,
    pontoId = pontoId,
    empregoId = empregoId,
    data = data.toString(),
    hora = hora.toString(),
    nsr = nsr,
    latitude = latitude,
    longitude = longitude,
    enderecoFormatado = enderecoFormatado,
    horasTrabalhadasDiaMinutos = horasTrabalhadasDiaMinutos,
    saldoDiaMinutos = saldoDiaMinutos,
    saldoBancoHorasMinutos = saldoBancoHorasMinutos,
    fotoPath = fotoPath,
    fotoHashSha256 = fotoHashSha256,
    observacao = observacao,
    criadoEm = criadoEm.toString()
)

fun EventoBancoHoras.toExportDto() = EventoBancoHorasExportDto(
    id = id,
    empregoId = empregoId,
    dataHoraEvento = dataHoraEvento.toString(),
    tipoEvento = tipoEvento.name,
    saldoAnteriorMinutos = saldoAnteriorMinutos,
    saldoNovoMinutos = saldoNovoMinutos,
    motivo = motivo,
    observacao = observacao,
    automatico = automatico,
    criadoEm = criadoEm.toString()
)

fun AjusteSaldo.toExportDto() = AjusteSaldoExportDto(
    id = id,
    empregoId = empregoId,
    data = data.toString(),
    minutos = minutos,
    tipo = tipo.name,
    justificativa = justificativa,
    criadoEm = criadoEm.toString()
)

fun CicloFerias.toExportDto() = PeriodoAquisitivoExportDto(
    // Ciclo exportado vem sempre do banco (id preenchido)
    id = requireNotNull(id) { textoTecnico("Ciclo de férias sem id não pode ser exportado.") },
    empregoId = empregoId,
    dataInicio = inicioAquisitivo.toString(),
    dataFim = fimAquisitivo.toString(),
    dataFimConcessivo = fimConcessivo.toString(),
    faltasInjustificadasAjuste = faltasAjuste,
    ignorado = ignorado,
    motivoIgnorado = motivoIgnorado,
    origem = origem.name,
    diasVendidos = diasVendidos,
    vendaSolicitadaEm = vendaSolicitadaEm?.toString(),
    observacao = observacao
)

fun ConfiguracaoFerias.toExportDto() = ConfiguracaoFeriasExportDto(
    empregoId = empregoId,
    controlarAPartirDe = controlarAPartirDe?.toString(),
    avisoMarcarFerias = avisoMarcarFerias,
    avisoPrazoVenda = avisoPrazoVenda,
    avisoConcessivoVencendo = avisoConcessivoVencendo,
    avisoPagamento = avisoPagamento,
    antecedenciaConcessivoDias = antecedenciaConcessivoDias
)

fun DocumentoFerias.toExportDto() = DocumentoFeriasExportDto(
    id = id,
    ausenciaId = ausenciaId,
    tipo = tipo.name,
    nome = nome,
    // Só o nome do arquivo: o caminho relativo é detalhe interno do app
    arquivoNome = arquivoPath.substringAfterLast('/').substringAfterLast('\\'),
    mimeType = mimeType,
    tamanhoBytes = tamanhoBytes,
    criadoEm = criadoEm.toString()
)

fun JustificativaDia.toExportDto() = JustificativaDiaExportDto(
    empregoId = empregoId,
    data = data.toString(),
    motivo = motivo,
    criadoEm = criadoEm.toString()
)
