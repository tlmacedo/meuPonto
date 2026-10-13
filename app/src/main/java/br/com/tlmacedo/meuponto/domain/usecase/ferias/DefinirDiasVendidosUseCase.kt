package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import java.time.LocalDate
import javax.inject.Inject

sealed class ResultadoVenda {
    data class Sucesso(val ciclo: CicloFerias) : ResultadoVenda()
    data class Aviso(val ciclo: CicloFerias, val validacao: ResultadoValidacaoFerias) : ResultadoVenda()
    data class Recusado(val validacao: ResultadoValidacaoFerias) : ResultadoVenda()
    data class Erro(val mensagem: String) : ResultadoVenda()
}

/** Define os dias vendidos (abono pecuniário) de um ciclo, validando limite de 1/3 e o direito do ciclo. */
class DefinirDiasVendidosUseCase @Inject constructor(
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val ausenciaRepository: AusenciaRepository
) {
    /** @param hoje reservado (não influencia a regra); mantido na assinatura para fixar a data em testes. */
    @Suppress("UNUSED_PARAMETER")
    suspend operator fun invoke(
        ciclo: CicloFerias,
        diasVendidos: Int,
        solicitadaEm: LocalDate?,
        hoje: LocalDate = LocalDate.now()
    ): ResultadoVenda {
        val faltas = ciclo.faltasAjuste
            ?: CalcularSaldoCiclo.contarFaltas(ciclo, ausenciaRepository.buscarAtivasPorEmprego(ciclo.empregoId))
        val direito = RegrasFerias.diasDeDireito(faltas)
        val venda = RegrasFerias.validarVenda(diasVendidos, direito, solicitadaEm, ciclo.fimAquisitivo)
        if (venda.bloqueia) return ResultadoVenda.Recusado(venda)

        val existentes = ciclo.id?.let { ausenciaRepository.buscarFeriasDoPeriodo(it) }.orEmpty()
        val frac = RegrasFerias.validarFracionamento(
            existentes.map { IntervaloFerias(it.dataInicio, it.dataFim) }, direito, diasVendidos
        )
        if (frac.bloqueia) return ResultadoVenda.Recusado(frac)

        val gravado = try {
            periodoRepository.salvar(ciclo.copy(diasVendidos = diasVendidos, vendaSolicitadaEm = solicitadaEm))
        } catch (e: IllegalStateException) {
            return ResultadoVenda.Erro(MENSAGEM_CICLO_INEXISTENTE)
        }
        return if (venda.codigo == CodigoValidacaoFerias.VENDA_FORA_DO_PRAZO) ResultadoVenda.Aviso(gravado, venda)
        else ResultadoVenda.Sucesso(gravado)
    }
}
