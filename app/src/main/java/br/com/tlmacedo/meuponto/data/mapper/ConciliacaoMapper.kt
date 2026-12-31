package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import timber.log.Timber

/**
 * Converte a entidade para o domínio de forma tolerante (use só em listagens de UI/histórico): categoria ou tipo desconhecidos (por exemplo,
 * gravados por uma versão futura do app e restaurados de um backup) devolvem nulo e registram aviso,
 * em vez de derrubar a listagem inteira com IllegalArgumentException.
 */
fun ConciliacaoMovimentoEntity.toDomainOrNull(): ConciliacaoMovimento? {
    val categoriaEnum = CategoriaHora.entries.find { it.name == categoria }
    val tipoEnum = TipoMovimentoConciliacao.entries.find { it.name == tipo }
    // Linha corrompida (minutos <= 0) ou combinação tipo x categoria inválida conta como desconhecida:
    // o init do domínio rejeitaria e derrubaria a listagem inteira.
    if (categoriaEnum == null || tipoEnum == null || minutos <= 0 || !tipoEnum.aceitaCategoria(categoriaEnum)) {
        Timber.w(
            "evento=movimento_conciliacao_ignorado id=%d esperado=categoria/tipo_conhecidos_e_minutos_positivos recebido=%s/%s/%d",
            id, categoria, tipo, minutos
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

/**
 * Conversão estrita, para os caminhos que decidem pendente e idempotência: enum desconhecido não pode ser
 * ignorado em silêncio, então lança [MovimentoConciliacaoDesconhecidoException]. A mensagem da exceção é só para
 * log; a frase para a pessoa é a chave em `texto`.
 */
fun ConciliacaoMovimentoEntity.toDomainEstrito(): ConciliacaoMovimento = toDomainOrNull()
    ?: throw MovimentoConciliacaoDesconhecidoException()

fun List<ConciliacaoMovimentoEntity>.toDomainEstrito(): List<ConciliacaoMovimento> = map { it.toDomainEstrito() }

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
