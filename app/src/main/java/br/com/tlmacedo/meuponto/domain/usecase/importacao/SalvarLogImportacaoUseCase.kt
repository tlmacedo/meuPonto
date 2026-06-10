package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.ItemLogImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.LogImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusLogImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoItemLog
import br.com.tlmacedo.meuponto.domain.repository.LogImportacaoRepository
import java.time.LocalDateTime
import javax.inject.Inject

class SalvarLogImportacaoUseCase @Inject constructor(
    private val logImportacaoRepository: LogImportacaoRepository,
) {
    suspend operator fun invoke(
        resultado: ResultadoImportacaoPontoFacil,
        empregoId: Long,
        estrategia: EstrategiaConflitoPonto,
    ): Result<Long> = runCatching {
        val status = when {
            resultado.temErros -> StatusLogImportacao.ERRO
            resultado.temPendencias -> StatusLogImportacao.PARCIAL
            else -> StatusLogImportacao.SUCESSO
        }

        val itens = buildList {
            resultado.pendencias.forEach { p ->
                add(ItemLogImportacao(
                    logImportacaoId = 0,
                    data = p.data,
                    descricao = p.descricao,
                    tipo = TipoItemLog.PENDENCIA,
                    subtipo = p.tipo.name,
                ))
            }
            resultado.erros.forEach { e ->
                add(ItemLogImportacao(
                    logImportacaoId = 0,
                    data = e.data,
                    descricao = e.descricao,
                    tipo = TipoItemLog.ERRO,
                    subtipo = "ERRO_GERAL",
                ))
            }
            resultado.auditoria.forEach { a ->
                add(
                    ItemLogImportacao(
                        logImportacaoId = 0,
                        data = a.data,
                        descricao = buildString {
                            append(a.acao)
                            a.valorOriginal?.let { append(" | original: $it") }
                            a.valorAplicado?.let { append(" | aplicado: $it") }
                            a.observacao?.let { append(" | obs: $it") }
                        },
                        tipo = TipoItemLog.AUDITORIA,
                        subtipo = a.tipoPendencia.name,
                    )
                )
            }
        }

        val log = LogImportacao(
            empregoId = empregoId,
            dataHora = LocalDateTime.now(),
            periodoInicio = resultado.periodoInicio,
            periodoFim = resultado.periodoFim,
            appOrigem = resultado.appOrigem,
            estrategia = estrategia,
            diasProcessados = resultado.diasProcessados,
            pontosImportados = resultado.pontosImportados,
            pontosIgnorados = resultado.pontosIgnorados,
            pontosSubstituidos = resultado.pontosSubstituidos,
            ausenciasImportadas = resultado.ausenciasImportadas,
            ausenciasIgnoradas = resultado.ausenciasIgnoradas,
            totalPendencias = resultado.pendencias.size,
            totalErros = resultado.erros.size,
            status = status,
            itens = itens,
        )
        logImportacaoRepository.salvar(log)
    }
}
