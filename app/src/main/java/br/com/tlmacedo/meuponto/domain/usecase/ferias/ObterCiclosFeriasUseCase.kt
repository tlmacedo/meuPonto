package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import java.time.LocalDate
import javax.inject.Inject

data class CicloComSaldo(
    val ciclo: CicloFerias,
    val saldo: SaldoCiclo,
    val estado: EstadoCiclo,
    val ferias: List<Ausencia>,
    /** Faltas que a contagem automática encontrou no período aquisitivo (vale mesmo com ajuste manual). */
    val faltasAutomaticas: List<FaltaDoCiclo> = emptyList()
)

data class VisaoFerias(
    val empregoId: Long,
    val admissao: LocalDate?,
    val configuracao: ConfiguracaoFerias,
    val ciclos: List<CicloComSaldo>,
    val feriasSemCiclo: List<Ausencia>
)

/** Monta a visão de férias de um emprego: ciclos (derivados + gravados), saldo e estado de cada um. */
class ObterCiclosFeriasUseCase @Inject constructor(
    private val empregoRepository: EmpregoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val configuracaoRepository: ConfiguracaoFeriasRepository
) {
    suspend operator fun invoke(empregoId: Long, hoje: LocalDate = LocalDate.now()): VisaoFerias {
        val admissao = empregoRepository.buscarPorId(empregoId)?.dataInicioTrabalho
        val config = configuracaoRepository.obter(empregoId)
        val todas = ausenciaRepository.buscarAtivasPorEmprego(empregoId)
        val feriasAtivas = todas.filter { it.tipo == TipoAusencia.Ferias }
        val faltas = todas.filter { it.tipo == TipoAusencia.Falta.Injustificada }

        val ciclos = GerarCiclosFerias.gerar(
            empregoId, admissao, hoje, periodoRepository.listar(empregoId), config.controlarAPartirDe
        )
        val idsDosCiclos = ciclos.mapNotNull { it.id }.toSet()
        val comSaldo = ciclos.map { ciclo ->
            // Só entram no saldo as férias explicitamente vinculadas ao ciclo (id gravado).
            val feriasDoCiclo = feriasAtivas.filter { it.periodoAquisitivoId != null && it.periodoAquisitivoId == ciclo.id }
            val saldo = CalcularSaldoCiclo.saldo(ciclo, feriasDoCiclo, faltas, hoje)
            CicloComSaldo(
                ciclo, saldo, CalcularSaldoCiclo.estado(ciclo, saldo, hoje), feriasDoCiclo,
                faltasAutomaticas = CalcularSaldoCiclo.faltasDoCiclo(ciclo, faltas)
            )
        }
        // Sem vínculo, ou vínculo com ciclo que não existe mais: ficam disponíveis para vincular.
        val semCiclo = feriasAtivas.filter { it.periodoAquisitivoId == null || it.periodoAquisitivoId !in idsDosCiclos }
        return VisaoFerias(empregoId, admissao, config, comSaldo, semCiclo)
    }
}
