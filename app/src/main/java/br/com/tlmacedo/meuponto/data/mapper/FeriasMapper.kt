package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoFeriasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.PeriodoAquisitivoEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.OrigemCiclo
import java.time.LocalDateTime

/** Converte a entidade em ciclo de domínio; `numero` é calculado fora (posição na linha do tempo). */
fun PeriodoAquisitivoEntity.toDomain(numero: Int = 0): CicloFerias = CicloFerias(
    id = id,
    empregoId = empregoId,
    numero = numero,
    inicioAquisitivo = dataInicio,
    fimAquisitivo = dataFim,
    fimConcessivo = dataFimConcessivo,
    faltasAjuste = faltasInjustificadasAjuste,
    ignorado = ignorado,
    motivoIgnorado = motivoIgnorado,
    origem = OrigemCiclo.entries.firstOrNull { it.name == origem } ?: OrigemCiclo.AUTOMATICO,
    diasVendidos = diasVendidos,
    vendaSolicitadaEm = vendaSolicitadaEm,
    observacao = observacao
)

/** Ciclo derivado (sem id) vira entidade com id 0, para o Room gerar a chave. */
fun CicloFerias.toEntity(): PeriodoAquisitivoEntity = PeriodoAquisitivoEntity(
    id = id ?: 0,
    empregoId = empregoId,
    dataInicio = inicioAquisitivo,
    dataFim = fimAquisitivo,
    dataFimConcessivo = fimConcessivo,
    faltasInjustificadasAjuste = faltasAjuste,
    ignorado = ignorado,
    motivoIgnorado = motivoIgnorado,
    origem = origem.name,
    diasVendidos = diasVendidos,
    vendaSolicitadaEm = vendaSolicitadaEm,
    observacao = observacao,
    atualizadoEm = LocalDateTime.now()
)

fun ConfiguracaoFeriasEntity.toDomain(): ConfiguracaoFerias = ConfiguracaoFerias(
    empregoId = empregoId,
    controlarAPartirDe = controlarAPartirDe,
    avisoMarcarFerias = avisoMarcarFerias,
    avisoPrazoVenda = avisoPrazoVenda,
    avisoConcessivoVencendo = avisoConcessivoVencendo,
    avisoPagamento = avisoPagamento,
    antecedenciaConcessivoDias = antecedenciaConcessivoDias
)

fun ConfiguracaoFerias.toEntity(): ConfiguracaoFeriasEntity = ConfiguracaoFeriasEntity(
    empregoId = empregoId,
    controlarAPartirDe = controlarAPartirDe,
    avisoMarcarFerias = avisoMarcarFerias,
    avisoPrazoVenda = avisoPrazoVenda,
    avisoConcessivoVencendo = avisoConcessivoVencendo,
    avisoPagamento = avisoPagamento,
    antecedenciaConcessivoDias = antecedenciaConcessivoDias
)
