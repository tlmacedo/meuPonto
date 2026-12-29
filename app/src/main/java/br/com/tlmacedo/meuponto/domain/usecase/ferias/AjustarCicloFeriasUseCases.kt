package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import javax.inject.Inject

/**
 * Relê o ciclo gravado, aplica SÓ a alteração [alterar] e grava. Qualquer exceção (ciclo removido,
 * erro de banco) vira [Result.failure] com uma `FalhaDominio` de [TextoFerias].
 */
private suspend fun PeriodoAquisitivoRepository.alterarCiclo(
    cicloDaTela: CicloFerias,
    alterar: (CicloFerias) -> CicloFerias
): Result<CicloFerias> = try {
    val atual = resolverCicloAtual(cicloDaTela)
    if (atual == null) TextoFerias.CICLO_INEXISTENTE.texto().comoFalha()
    else Result.success(salvar(alterar(atual)))
} catch (e: Exception) {
    textoDeFalha(TextoFerias.FALHA_SALVAR_CICLO, e).comoFalha(e)
}

/** Ignora um ciclo específico (some dos alertas e do saldo; pode ser reativado). Devolve [Result]. */
class IgnorarCicloUseCase @Inject constructor(private val repo: PeriodoAquisitivoRepository) {
    suspend operator fun invoke(ciclo: CicloFerias, motivo: String? = null): Result<CicloFerias> =
        repo.alterarCiclo(ciclo) { it.copy(ignorado = true, motivoIgnorado = motivo?.takeIf { m -> m.isNotBlank() }) }
}

/** Reativa um ciclo ignorado. Devolve [Result]. */
class ReativarCicloUseCase @Inject constructor(private val repo: PeriodoAquisitivoRepository) {
    suspend operator fun invoke(ciclo: CicloFerias): Result<CicloFerias> =
        repo.alterarCiclo(ciclo) { it.copy(ignorado = false, motivoIgnorado = null) }
}

/** Define o ponto de corte ("controlar a partir de"); `null` remove o corte. */
class DefinirPontoDeCorteUseCase @Inject constructor(private val repo: ConfiguracaoFeriasRepository) {
    suspend operator fun invoke(empregoId: Long, data: LocalDate?) {
        repo.salvar(repo.obter(empregoId).copy(controlarAPartirDe = data))
    }
}

/** Ajusta manualmente as faltas injustificadas do ciclo (null volta à contagem automática). Devolve [Result]. */
class AjustarFaltasCicloUseCase @Inject constructor(private val repo: PeriodoAquisitivoRepository) {
    suspend operator fun invoke(ciclo: CicloFerias, faltas: Int?): Result<CicloFerias> =
        repo.alterarCiclo(ciclo) { it.copy(faltasAjuste = faltas?.coerceAtLeast(0)) }
}

sealed class ResultadoVinculo {
    data class Sucesso(val ausencia: Ausencia, val ciclo: CicloFerias) : ResultadoVinculo()
    data class Recusado(val validacao: ResultadoValidacaoFerias) : ResultadoVinculo()
    data class Erro(val texto: TextoDominio) : ResultadoVinculo()
}

/**
 * Liga uma férias existente (sem ciclo) a um ciclo, validando o fracionamento da CLT com as férias já
 * do ciclo, a venda e o direito (faltas). Recusa devolve o motivo; nada é gravado em recusa ou erro.
 */
class VincularFeriasAoCicloUseCase @Inject constructor(
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val ausenciaRepository: AusenciaRepository
) {
    suspend operator fun invoke(ausenciaId: Long, ciclo: CicloFerias): ResultadoVinculo = try {
        vincular(ausenciaId, ciclo)
    } catch (e: Exception) {
        ResultadoVinculo.Erro(textoDeFalha(TextoFerias.FALHA_VINCULAR, e))
    }

    private suspend fun vincular(ausenciaId: Long, cicloDaTela: CicloFerias): ResultadoVinculo {
        val ausencia = ausenciaRepository.buscarPorId(ausenciaId)
            ?: return ResultadoVinculo.Erro(TextoFerias.AUSENCIA_NAO_ENCONTRADA.texto())
        if (ausencia.tipo != TipoAusencia.Ferias) return ResultadoVinculo.Erro(TextoFerias.VINCULO_SO_FERIAS.texto())
        val ciclo = periodoRepository.resolverCicloAtual(cicloDaTela)
            ?: return ResultadoVinculo.Erro(TextoFerias.CICLO_INEXISTENTE.texto())

        val ativas = ausenciaRepository.buscarAtivasPorEmprego(ciclo.empregoId)
        val faltas = ciclo.faltasAjuste ?: CalcularSaldoCiclo.contarFaltas(ciclo, ativas)
        val doCiclo = ciclo.id?.let { ausenciaRepository.buscarFeriasDoPeriodo(it) }.orEmpty().filter { it.id != ausencia.id }
        val validacao = RegrasFerias.validarFracionamento(
            (doCiclo + ausencia).map { IntervaloFerias(it.dataInicio, it.dataFim) },
            RegrasFerias.diasDeDireito(faltas), ciclo.diasVendidos
        )
        if (validacao.bloqueia) return ResultadoVinculo.Recusado(validacao)

        val gravado = if (ciclo.id == null) periodoRepository.salvar(ciclo) else ciclo
        val vinculada = ausencia.copy(
            periodoAquisitivoId = gravado.id,
            dataInicioPeriodoAquisitivo = gravado.inicioAquisitivo,
            dataFimPeriodoAquisitivo = gravado.fimAquisitivo
        )
        ausenciaRepository.atualizar(vinculada)
        return ResultadoVinculo.Sucesso(vinculada, gravado)
    }
}
