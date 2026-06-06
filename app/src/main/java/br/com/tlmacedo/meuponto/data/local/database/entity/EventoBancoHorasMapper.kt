package br.com.tlmacedo.meuponto.data.local.database.entity

import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras

fun EventoBancoHorasEntity.toDomain(): EventoBancoHoras =
    EventoBancoHoras(
        id = id,
        empregoId = empregoId,
        dataHoraEvento = dataHoraEvento,
        tipoEvento = TipoEventoBancoHoras.fromString(tipoEvento),
        saldoAnteriorMinutos = saldoAnteriorMinutos,
        saldoNovoMinutos = saldoNovoMinutos,
        motivo = motivo,
        observacao = observacao,
        referenciaCicloInicio = referenciaCicloInicio,
        referenciaCicloFim = referenciaCicloFim,
        automatico = automatico,
        criadoEm = criadoEm,
        atualizadoEm = atualizadoEm
    )

fun EventoBancoHoras.toEntity(): EventoBancoHorasEntity =
    EventoBancoHorasEntity(
        id = id,
        empregoId = empregoId,
        dataHoraEvento = dataHoraEvento,
        tipoEvento = tipoEvento.name,
        saldoAnteriorMinutos = saldoAnteriorMinutos,
        saldoNovoMinutos = saldoNovoMinutos,
        motivo = motivo,
        observacao = observacao,
        referenciaCicloInicio = referenciaCicloInicio,
        referenciaCicloFim = referenciaCicloFim,
        automatico = automatico,
        criadoEm = criadoEm,
        atualizadoEm = atualizadoEm
    )
