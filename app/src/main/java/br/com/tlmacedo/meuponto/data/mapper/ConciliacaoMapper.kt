package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import timber.log.Timber

/**
 * Converte a entidade para o domínio de forma tolerante: categoria ou tipo desconhecidos (por exemplo,
 * gravados por uma versão futura do app e restaurados de um backup) devolvem nulo e registram aviso,
 * em vez de derrubar a listagem inteira com IllegalArgumentException.
 */
fun ConciliacaoMovimentoEntity.toDomainOrNull(): ConciliacaoMovimento? {
    val categoriaEnum = CategoriaHora.entries.find { it.name == categoria }
    val tipoEnum = TipoMovimentoConciliacao.entries.find { it.name == tipo }
    if (categoriaEnum == null || tipoEnum == null) {
        Timber.w(
            "evento=movimento_conciliacao_ignorado id=%d esperado=categoria/tipo_conhecidos recebido=%s/%s",
            id, categoria, tipo
        )
        return null
    }
    return ConciliacaoMovimento(
        id = id, empregoId = empregoId, dataReferencia = dataReferencia,
        categoria = categoriaEnum, tipo = tipoEnum,
        minutos = minutos, chaveIdempotencia = chaveIdempotencia, extratoEventoId = extratoEventoId,
        competencia = competencia, justificativa = justificativa, ajusteSaldoId = ajusteSaldoId,
        criadoEm = criadoEm, revertidoEm = revertidoEm
    )
}

/** Converte a lista pulando (e registrando) os movimentos com enum desconhecido. */
fun List<ConciliacaoMovimentoEntity>.toDomainSeguro(): List<ConciliacaoMovimento> = mapNotNull { it.toDomainOrNull() }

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
