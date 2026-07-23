// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/mapper/ChamadoMapper.kt
package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.ChamadoMetricas
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.util.ChamadoStatusParser
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDateTime

fun ChamadoEntity.toDomain(): Chamado = Chamado(
    id = id,
    identificador = identificador,
    titulo = titulo,
    descricao = descricao,
    passosParaReproduzir = passosParaReproduzir,
    deviceInfo = deviceInfo,
    categoria = runCatching { CategoriaChamado.valueOf(categoria) }
        .getOrDefault(CategoriaChamado.OUTRO),
    status = ChamadoStatusParser.parse(status) ?: StatusChamado.ABERTO,
    prioridade = runCatching { PrioridadeChamado.valueOf(prioridade) }
        .getOrDefault(PrioridadeChamado.MEDIA),
    empregoId = empregoId,
    usuarioEmail = usuarioEmail,
    usuarioNome = usuarioNome,
    resposta = resposta,
    anexos = anexos?.let { json ->
        Gson().fromJson(json, object : TypeToken<ArrayList<String>>() {}.type)
    },
    avaliacaoNota = if (avaliacaoNota != null) AvaliacaoChamado(
        nota = avaliacaoNota.toIntOrNull() ?: 0,
        comentario = avaliacaoComentario,
        avaliadoEm = avaliadoEm?.let {
            runCatching { LocalDateTime.parse(it) }.getOrDefault(LocalDateTime.now())
        } ?: LocalDateTime.now()
    ) else null,
    avaliacaoComentario = avaliacaoComentario,
    avaliadoEm = avaliadoEm?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
    resolvidoEm = resolvidoEm?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
    criadoEm = runCatching { LocalDateTime.parse(criadoEm) }.getOrDefault(LocalDateTime.now()),
    atualizadoEm = runCatching { LocalDateTime.parse(atualizadoEm) }.getOrDefault(LocalDateTime.now()),
    tokenSync = tokenSync,
    sequenciaSync = sequenciaSync,
    solucaoDisponivelVersionName = solucaoDisponivelVersionName,
    solucaoDisponivelVersionCode = solucaoDisponivelVersionCode,
    updateAlertadoEm = updateAlertadoEm?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
    remoteId = remoteId,
    codigoPublico = codigoPublico,
    syncStatus = syncStatus,
    lastSyncedAt = lastSyncedAt,
    recebidoEmRemoto = recebidoEmRemoto,
    atualizadoEmRemoto = atualizadoEmRemoto,
    analiseTecnicaJson = analiseTecnicaJson,
    analiseAtualizadaEmRemoto = analiseAtualizadaEmRemoto,
    verificadoCompletoEm = verificadoCompletoEm,
    versaoIntegridade = versaoIntegridade,
    estadoIntegridade = estadoIntegridade,
    hashPacoteMobile = hashPacoteMobile,
    hashDiagnostico = hashDiagnostico,
    hashEstadoRemoto = hashEstadoRemoto,
    sequenciaRemota = sequenciaRemota,
    estadoVerificacaoIntegridade = estadoVerificacaoIntegridade,
    detalheVerificacaoIntegridade = detalheVerificacaoIntegridade,
    metricas = metricasJson?.let {
        runCatching { Gson().fromJson(it, ChamadoMetricas::class.java) }.getOrNull()
    },
)

fun Chamado.toEntity(): ChamadoEntity = ChamadoEntity(
    id = id,
    identificador = identificador,
    titulo = titulo,
    descricao = descricao,
    passosParaReproduzir = passosParaReproduzir,
    deviceInfo = deviceInfo,
    categoria = categoria.name,
    status = status.name,
    prioridade = prioridade.name,
    empregoId = empregoId,
    usuarioNome = usuarioNome,
    usuarioEmail = usuarioEmail,
    resposta = resposta,
    anexos = anexos?.let { list -> Gson().toJson(list) },
    avaliacaoNota = avaliacaoNota?.nota?.toString(),
    avaliacaoComentario = avaliacaoComentario,
    avaliadoEm = avaliadoEm?.toString(),
    resolvidoEm = resolvidoEm?.toString(),
    criadoEm = criadoEm.toString(),
    atualizadoEm = atualizadoEm.toString(),
    tokenSync = tokenSync,
    sequenciaSync = sequenciaSync,
    solucaoDisponivelVersionName = solucaoDisponivelVersionName,
    solucaoDisponivelVersionCode = solucaoDisponivelVersionCode,
    updateAlertadoEm = updateAlertadoEm?.toString(),
    remoteId = remoteId,
    codigoPublico = codigoPublico,
    syncStatus = syncStatus,
    lastSyncedAt = lastSyncedAt,
    recebidoEmRemoto = recebidoEmRemoto,
    atualizadoEmRemoto = atualizadoEmRemoto,
    analiseTecnicaJson = analiseTecnicaJson,
    analiseAtualizadaEmRemoto = analiseAtualizadaEmRemoto,
    verificadoCompletoEm = verificadoCompletoEm,
    versaoIntegridade = versaoIntegridade,
    estadoIntegridade = estadoIntegridade,
    hashPacoteMobile = hashPacoteMobile,
    hashDiagnostico = hashDiagnostico,
    hashEstadoRemoto = hashEstadoRemoto,
    sequenciaRemota = sequenciaRemota,
    estadoVerificacaoIntegridade = estadoVerificacaoIntegridade,
    detalheVerificacaoIntegridade = detalheVerificacaoIntegridade,
    metricasJson = metricas?.let { Gson().toJson(it) },
)

fun List<ChamadoEntity>.toDomain(): List<Chamado> = map { it.toDomain() }
fun List<Chamado>.toEntity(): List<ChamadoEntity> = map { it.toEntity() }

fun HistoricoChamadoEntity.toDomainOrNull(): HistoricoChamado? {
    val parsedStatusNovo = ChamadoStatusParser.parse(statusNovo) ?: return null
    val parsedCriadoEm = runCatching { LocalDateTime.parse(criadoEm) }.getOrNull() ?: return null
    return HistoricoChamado(
        id = id,
        chamadoId = chamadoId,
        statusAnterior = ChamadoStatusParser.parse(statusAnterior),
        statusNovo = parsedStatusNovo,
        mensagem = mensagem,
        autor = autor,
        criadoEm = parsedCriadoEm,
    )
}

fun HistoricoChamado.toEntity(): HistoricoChamadoEntity = HistoricoChamadoEntity(
    id = id,
    chamadoId = chamadoId,
    chamadoIdentificador = "", // Preencher se necessário
    statusAnterior = statusAnterior?.name,
    statusNovo = statusNovo.name,
    mensagem = mensagem,
    autor = autor,
    criadoEm = criadoEm.toString()
)
