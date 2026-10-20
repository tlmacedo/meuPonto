package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.DocumentoFeriasEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias

/** Tipo desconhecido no banco (versão futura/dado corrompido) vira [TipoDocumentoFerias.OUTRO]. */
fun DocumentoFeriasEntity.toDomain() = DocumentoFerias(
    id = id,
    ausenciaId = ausenciaId,
    tipo = TipoDocumentoFerias.entries.firstOrNull { it.name == tipo } ?: TipoDocumentoFerias.OUTRO,
    nome = nome,
    arquivoPath = arquivoPath,
    mimeType = mimeType,
    tamanhoBytes = tamanhoBytes,
    hash = hash,
    criadoEm = criadoEm
)

fun DocumentoFerias.toEntity() = DocumentoFeriasEntity(
    id = id,
    ausenciaId = ausenciaId,
    tipo = tipo.name,
    nome = nome,
    arquivoPath = arquivoPath,
    mimeType = mimeType,
    tamanhoBytes = tamanhoBytes,
    hash = hash,
    criadoEm = criadoEm
)
