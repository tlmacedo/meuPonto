package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import javax.inject.Inject

sealed class ResultadoVenda {
    data class Sucesso(val ciclo: CicloFerias) : ResultadoVenda()
    data class Aviso(val ciclo: CicloFerias, val validacao: ResultadoValidacaoFerias) : ResultadoVenda()
    data class Recusado(val validacao: ResultadoValidacaoFerias) : ResultadoVenda()
    data class Erro(val texto: TextoDominio) : ResultadoVenda()
}

/**
 * Define os dias vendidos (abono pecuniário) de um ciclo, validando limite de 1/3 e o direito do ciclo.
 * Reduzir a venda (ou mantê-la) nunca é recusado por exceder o direito: só aumentar é.
 */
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
    ): ResultadoVenda = try {
        definir(ciclo, diasVendidos, solicitadaEm)
    } catch (e: Exception) {
        ResultadoVenda.Erro(textoDeFalha(TextoFerias.FALHA_DEFINIR_VENDA, e))
    }

    private suspend fun definir(cicloDaTela: CicloFerias, diasVendidos: Int, solicitadaEm: LocalDate?): ResultadoVenda {
        // Relê o ciclo gravado e altera só diasVendidos/vendaSolicitadaEm.
        val ciclo = periodoRepository.resolverCicloAtual(cicloDaTela)
            ?: return ResultadoVenda.Erro(TextoFerias.CICLO_INEXISTENTE.texto())
        if (ciclo.estaIgnorado) return ResultadoVenda.Erro(TextoFerias.CICLO_IGNORADO.texto())

        val faltas = ciclo.faltasAjuste
            ?: CalcularSaldoCiclo.contarFaltas(ciclo, ausenciaRepository.buscarAtivasPorEmprego(ciclo.empregoId))
        val direito = RegrasFerias.diasDeDireito(faltas)
        val venda = RegrasFerias.validarVenda(diasVendidos, direito, solicitadaEm, ciclo.fimAquisitivo)
        if (venda.bloqueia) return ResultadoVenda.Recusado(venda)

        val existentes = ciclo.id?.let { ausenciaRepository.buscarFeriasDoPeriodo(it) }.orEmpty()
        val frac = RegrasFerias.validarFracionamento(
            existentes.map { IntervaloFerias(it.dataInicio, it.dataFim) }, direito, diasVendidos
        )
        // Não aumentar a venda nunca piora o estado: se o direito caiu depois (ex.: novas faltas), reduzir
        // (ou só trocar a data do pedido) não pode ser recusado por exceder o direito, senão o ciclo fica travado.
        val naoAumenta = diasVendidos <= ciclo.diasVendidos
        val recusaPorExcesso = frac.codigo == CodigoValidacaoFerias.EXCEDE_DIREITO && naoAumenta
        if (frac.bloqueia && !recusaPorExcesso) return ResultadoVenda.Recusado(frac)

        val gravado = periodoRepository.salvar(ciclo.copy(diasVendidos = diasVendidos, vendaSolicitadaEm = solicitadaEm))
        return if (venda.codigo == CodigoValidacaoFerias.VENDA_FORA_DO_PRAZO) ResultadoVenda.Aviso(gravado, venda)
        else ResultadoVenda.Sucesso(gravado)
    }
}
