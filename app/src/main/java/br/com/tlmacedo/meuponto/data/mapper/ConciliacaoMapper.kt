package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao

fun ConciliacaoMovimentoEntity.toDomain() = ConciliacaoMovimento(
    id = id, empregoId = empregoId, dataReferencia = dataReferencia,
    categoria = CategoriaHora.valueOf(categoria), tipo = TipoMovimentoConciliacao.valueOf(tipo),
    minutos = minutos, chaveIdempotencia = chaveIdempotencia, extratoEventoId = extratoEventoId,
    competencia = competencia, justificativa = justificativa, ajusteSaldoId = ajusteSaldoId,
    criadoEm = criadoEm, revertidoEm = revertidoEm
)

fun ConciliacaoMovimento.toEntity() = ConciliacaoMovimentoEntity(
    id = id, empregoId = empregoId, dataReferencia = dataReferencia,
    categoria = categoria.name, tipo = tipo.name,
    minutos = minutos, chaveIdempotencia = chaveIdempotencia, extratoEventoId = extratoEventoId,
    competencia = competencia, justificativa = justificativa, ajusteSaldoId = ajusteSaldoId,
    criadoEm = criadoEm, revertidoEm = revertidoEm
)

fun ExtratoOficialEventoEntity.toDomain() = ExtratoOficialEvento(
    id = id, empregoId = empregoId, data = data, codigoEvento = codigoEvento, descricao = descricao,
    minutosCredito = minutosCredito, minutosDebito = minutosDebito, saldoOficialMin = saldoOficialMin,
    statusOficial = statusOficial, criadoEm = criadoEm
)

fun ExtratoOficialEvento.toEntity() = ExtratoOficialEventoEntity(
    id = id, empregoId = empregoId, data = data, codigoEvento = codigoEvento, descricao = descricao,
    minutosCredito = minutosCredito, minutosDebito = minutosDebito, saldoOficialMin = saldoOficialMin,
    statusOficial = statusOficial, criadoEm = criadoEm
)
