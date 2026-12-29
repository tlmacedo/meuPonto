// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/GerarRelatorioMensalUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * Caso de uso para gerar relatório de pontos.
 *
 * Suporta:
 * - Período RH mensal, respeitando diaInicioFechamentoRH.
 * - Ciclo atual de banco de horas.
 *
 * Mantém a regra contábil centralizada:
 * tempo considerado = tempo real trabalhado + tempo abonado.
 */
class GerarRelatorioMensalUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository
) {
    enum class TipoRelatorio {
        PERIODO_RH,
        CICLO_BANCO_HORAS
    }

    data class RelatorioMensal(
        val empregoId: Long,
        val mesRef: YearMonth,
        val dataInicio: LocalDate,
        val dataFim: LocalDate,
        val dias: List<ResumoDiaCompleto>,
        val totalTrabalhadoMinutos: Int,
        val totalEsperadoMinutos: Int,
        val totalAbonadoMinutos: Int,
        val saldoMinutos: Int,
        val diasTrabalhados: Int,
        val diasUteis: Int,
        val saldoInicialBancoMinutos: Int = 0,
        val eventosSaldo: List<AjusteSaldo> = emptyList(),
        val tipoRelatorio: TipoRelatorio = TipoRelatorio.PERIODO_RH,
        /** Título do documento; quem gera o CSV ou o PDF resolve a frase no idioma do app (C-88). */
        val titulo: TextoDominio = TextoRelatorio.TITULO_ESPELHO.texto()
    ) {
        val totalConsideradoMinutos: Int
            get() = totalTrabalhadoMinutos + totalAbonadoMinutos

        val saldoFormatado: String
            get() = saldoMinutos.minutosParaSaldoFormatado()

        val totalTrabalhadoFormatado: String
            get() = totalTrabalhadoMinutos.minutosParaHoraMinuto()

        val totalEsperadoFormatado: String
            get() = totalEsperadoMinutos.minutosParaHoraMinuto()

        val totalAbonadoFormatado: String
            get() = totalAbonadoMinutos.minutosParaHoraMinuto()

        val totalConsideradoFormatado: String
            get() = totalConsideradoMinutos.minutosParaHoraMinuto()
    }

    suspend operator fun invoke(empregoId: Long, mes: YearMonth): RelatorioMensal {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
        val diaInicio = versaoJornada?.diaInicioFechamentoRH ?: 1

        val dataInicio = if (diaInicio <= 1) {
            mes.atDay(1)
        } else {
            mes.minusMonths(1).atDay(diaInicio)
        }

        val dataFim = if (diaInicio <= 1) {
            mes.atEndOfMonth()
        } else {
            mes.atDay(diaInicio - 1)
        }

        return gerarRelatorioPeriodo(
            empregoId = empregoId,
            mesRef = mes,
            dataInicio = dataInicio,
            dataFim = dataFim,
            tipoRelatorio = TipoRelatorio.PERIODO_RH,
            titulo = TextoRelatorio.TITULO_ESPELHO_PERIODO_RH.texto()
        )
    }

    suspend fun gerarCicloAtual(
        empregoId: Long,
        dataReferencia: LocalDate = LocalDate.now()
    ): RelatorioMensal {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            ?: throw FalhaDominio(TextoRelatorio.ERRO_SEM_JORNADA_VIGENTE.texto())

        if (!versaoJornada.temBancoHoras) {
            throw FalhaDominio(TextoRelatorio.ERRO_BANCO_NAO_HABILITADO.texto())
        }

        val dataInicio = versaoJornada.dataInicioCicloBancoAtual
            ?: throw FalhaDominio(TextoRelatorio.ERRO_INICIO_CICLO_NAO_CONFIGURADO.texto())

        val dataFimConfigurada = versaoJornada.calcularDataFimCicloAtual()
            ?: throw FalhaDominio(TextoRelatorio.ERRO_PERIODO_CICLO_NAO_CONFIGURADO.texto())

        val hoje = LocalDate.now()
        val dataFim = minOf(dataFimConfigurada, hoje)

        if (dataReferencia.isBefore(dataInicio)) {
            throw FalhaDominio(TextoRelatorio.ERRO_REFERENCIA_ANTES_DO_CICLO.texto())
        }

        return gerarRelatorioPeriodo(
            empregoId = empregoId,
            mesRef = YearMonth.from(dataFim),
            dataInicio = dataInicio,
            dataFim = dataFim,
            tipoRelatorio = TipoRelatorio.CICLO_BANCO_HORAS,
            titulo = TextoRelatorio.TITULO_ESPELHO_CICLO_BANCO.texto()
        )
    }

    private suspend fun gerarRelatorioPeriodo(
        empregoId: Long,
        mesRef: YearMonth,
        dataInicio: LocalDate,
        dataFim: LocalDate,
        tipoRelatorio: TipoRelatorio,
        titulo: TextoDominio
    ): RelatorioMensal {
        val resumoPeriodo = gerarResumoPeriodoUseCase(empregoId, dataInicio, dataFim)

        val saldoInicial = try {
            // Usa a mesma fonte histórica exibida no saldo acumulado do dia anterior.
            // Exemplo: relatório iniciado em 11/05 deve herdar exatamente o banco de 10/05.
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(
                empregoId = empregoId,
                ateData = dataInicio.minusDays(1)
            )
        } catch (_: Exception) {
            0
        }

        val eventosSaldo = ajusteSaldoRepository
            .buscarPorPeriodo(empregoId, dataInicio, dataFim)
            .sortedWith(compareBy({ it.data }, { it.criadoEm }))

        return RelatorioMensal(
            empregoId = empregoId,
            mesRef = mesRef,
            dataInicio = dataInicio,
            dataFim = dataFim,
            dias = resumoPeriodo.resumos,
            totalTrabalhadoMinutos = resumoPeriodo.totalTrabalhadoMinutos,
            totalEsperadoMinutos = resumoPeriodo.totalEsperadoMinutos,
            totalAbonadoMinutos = resumoPeriodo.totalAbonadoMinutos,
            saldoMinutos = resumoPeriodo.saldoPeriodoMinutos,
            diasTrabalhados = resumoPeriodo.diasTrabalhados,
            diasUteis = resumoPeriodo.diasUteis,
            saldoInicialBancoMinutos = saldoInicial,
            eventosSaldo = eventosSaldo,
            tipoRelatorio = tipoRelatorio,
            titulo = titulo
        )
    }
}
