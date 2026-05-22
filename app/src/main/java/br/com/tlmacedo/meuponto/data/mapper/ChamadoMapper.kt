// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/mapper/ChamadoMapper.kt
package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.domain.model.chamado.AvaliacaoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.HistoricoChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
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
    tipo = runCatching { TipoChamado.valueOf(tipo) }.getOrDefault(TipoChamado.SUPORTE),
    severidade = severidade?.let { runCatching { SeveridadeChamado.valueOf(it) }.getOrNull() },
    status = runCatching { StatusChamado.valueOf(status) }.getOrDefault(StatusChamado.ABERTO),
    prioridade = runCatching { PrioridadeChamado.valueOf(prioridade) }
        .getOrDefault(PrioridadeChamado.P3_BACKLOG),
    area = area,
    empregoId = empregoId,
    usuarioEmail = usuarioEmail,
    usuarioNome = usuarioNome,
    responsavelQA = responsavelQA,
    responsavelDev = responsavelDev,
    buildEncontrado = buildEncontrado,
    buildAlvo = buildAlvo,
    resultadoAtual = resultadoAtual,
    resultadoEsperado = resultadoEsperado,
    hipoteseInicial = hipoteseInicial,
    causaRaiz = causaRaiz,
    solucaoAplicada = solucaoAplicada,
    criteriosAceite = criteriosAceite,
    versaoCorrigida = versaoCorrigida,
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
    atualizadoEm = runCatching { LocalDateTime.parse(atualizadoEm) }.getOrDefault(LocalDateTime.now())
)

fun Chamado.toEntity(): ChamadoEntity = ChamadoEntity(
    id = id,
    identificador = identificador,
    titulo = titulo,
    descricao = descricao,
    passosParaReproduzir = passosParaReproduzir,
    deviceInfo = deviceInfo,
    tipo = (tipo ?: TipoChamado.SUPORTE).name,
    status = status.name,
    prioridade = prioridade.name,
    severidade = severidade?.name,
    area = area,
    empregoId = empregoId,
    usuarioNome = usuarioNome,
    usuarioEmail = usuarioEmail,
    responsavelQA = responsavelQA,
    responsavelDev = responsavelDev,
    buildEncontrado = buildEncontrado,
    buildAlvo = buildAlvo,
    resultadoAtual = resultadoAtual,
    resultadoEsperado = resultadoEsperado,
    hipoteseInicial = hipoteseInicial,
    causaRaiz = causaRaiz,
    solucaoAplicada = solucaoAplicada,
    criteriosAceite = criteriosAceite,
    versaoCorrigida = versaoCorrigida,
    resposta = resposta,
    anexos = anexos?.let { list -> Gson().toJson(list) },
    avaliacaoNota = avaliacaoNota?.nota?.toString(),
    avaliacaoComentario = avaliacaoComentario,
    avaliadoEm = avaliadoEm?.toString(),
    resolvidoEm = resolvidoEm?.toString(),
    criadoEm = criadoEm.toString(),
    atualizadoEm = atualizadoEm.toString()
)

fun List<ChamadoEntity>.toDomain(): List<Chamado> = map { it.toDomain() }
fun List<Chamado>.toEntity(): List<ChamadoEntity> = map { it.toEntity() }

fun HistoricoChamadoEntity.toDomain(): HistoricoChamado = HistoricoChamado(
    id = id,
    chamadoId = chamadoId,
    statusAnterior = statusAnterior?.let {
        runCatching { StatusChamado.valueOf(it) }.getOrNull()
    },
    statusNovo = runCatching { StatusChamado.valueOf(statusNovo) }
        .getOrDefault(StatusChamado.ABERTO),
    mensagem = mensagem,
    autor = autor,
    criadoEm = runCatching { LocalDateTime.parse(criadoEm) }.getOrDefault(LocalDateTime.now())
)

fun HistoricoChamado.toEntity(): HistoricoChamadoEntity = HistoricoChamadoEntity(
    id = id,
    chamadoId = chamadoId,
    chamadoIdentificador = "",
    statusAnterior = statusAnterior?.name,
    statusNovo = statusNovo.name,
    mensagem = mensagem,
    autor = autor,
    criadoEm = criadoEm.toString()
)
