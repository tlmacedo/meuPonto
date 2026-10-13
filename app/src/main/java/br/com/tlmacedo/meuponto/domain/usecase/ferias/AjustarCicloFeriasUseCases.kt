package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * Grava o ciclo convertendo a exceção de "ciclo removido" (IllegalStateException do repositório)
 * em [Result.failure] com mensagem em português para a UI.
 */
private suspend fun PeriodoAquisitivoRepository.salvarSeguro(ciclo: CicloFerias): Result<CicloFerias> =
    try {
        Result.success(salvar(ciclo))
    } catch (e: IllegalStateException) {
        Result.failure(IllegalStateException(MENSAGEM_CICLO_INEXISTENTE, e))
    }

/** Ignora um ciclo específico (some dos alertas e do saldo; pode ser reativado). Devolve [Result] (falha se o ciclo não existe mais). */
class IgnorarCicloUseCase @Inject constructor(private val repo: PeriodoAquisitivoRepository) {
    suspend operator fun invoke(ciclo: CicloFerias, motivo: String? = null): Result<CicloFerias> =
        repo.salvarSeguro(ciclo.copy(ignorado = true, motivoIgnorado = motivo?.takeIf { it.isNotBlank() }))
}

/** Reativa um ciclo ignorado. Devolve [Result] (falha se o ciclo não existe mais). */
class ReativarCicloUseCase @Inject constructor(private val repo: PeriodoAquisitivoRepository) {
    suspend operator fun invoke(ciclo: CicloFerias): Result<CicloFerias> =
        repo.salvarSeguro(ciclo.copy(ignorado = false, motivoIgnorado = null))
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
        repo.salvarSeguro(ciclo.copy(faltasAjuste = faltas?.coerceAtLeast(0)))
}

/**
 * Liga uma férias existente (sem ciclo) a um ciclo. Devolve `false` se a ausência não existe, não é
 * do tipo férias ou o ciclo não existe mais; nesses casos nada é gravado.
 */
class VincularFeriasAoCicloUseCase @Inject constructor(
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val ausenciaRepository: AusenciaRepository
) {
    suspend operator fun invoke(ausenciaId: Long, ciclo: CicloFerias): Boolean {
        val ausencia = ausenciaRepository.buscarPorId(ausenciaId) ?: return false
        if (ausencia.tipo != TipoAusencia.Ferias) return false
        val gravado = if (ciclo.id == null) {
            periodoRepository.salvarSeguro(ciclo).getOrNull() ?: return false
        } else {
            // Ciclo já gravado: confirma que ainda existe para não deixar a ausência apontando para um id órfão.
            if (periodoRepository.listar(ciclo.empregoId).none { it.id == ciclo.id }) return false
            ciclo
        }
        ausenciaRepository.atualizar(
            ausencia.copy(
                periodoAquisitivoId = gravado.id,
                dataInicioPeriodoAquisitivo = gravado.inicioAquisitivo,
                dataFimPeriodoAquisitivo = gravado.fimAquisitivo
            )
        )
        return true
    }
}
