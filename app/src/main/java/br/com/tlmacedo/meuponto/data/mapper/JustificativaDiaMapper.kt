package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import br.com.tlmacedo.meuponto.domain.model.JustificativaDia

fun JustificativaDiaEntity.toDomain() = JustificativaDia(
    empregoId = empregoId,
    data = data,
    motivo = motivo,
    criadoEm = criadoEm
)
