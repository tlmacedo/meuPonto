// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/CalcularSaudeDoEmpregoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarBackupSaudavelUseCase
import java.time.YearMonth
import javax.inject.Inject

/**
 * Calcula um score de saúde para o emprego baseado em pendências e backup.
 *
 * @author Thiago
 * @since 14.0.0
 * @updated 14.1.0 - Adicionado suporte a período específico para o cálculo de pendências
 */
class CalcularSaudeDoEmpregoUseCase @Inject constructor(
    private val listarPendenciasPontoUseCase: ListarPendenciasPontoUseCase,
    private val verificarBackupSaudavelUseCase: VerificarBackupSaudavelUseCase
) {
    data class SaudeEmprego(
        /*
         * Mantido para compatibilidade com a UI atual, mas agora representa
         * apenas pendências abertas que ainda precisam de ação.
         */
        val totalPendenciasMes: Int,
        val temBloqueantes: Boolean,
        val backupStatus: VerificarBackupSaudavelUseCase.StatusBackup,
        val percentualSaude: Int, // 0-100
        val totalPendenciasAbertas: Int = totalPendenciasMes,
        val totalPendenciasJustificadas: Int = 0,
        val totalInformativosMes: Int = 0
    )

    suspend operator fun invoke(
        empregoId: Long,
        mesReferencia: YearMonth = YearMonth.now()
    ): SaudeEmprego {
        val pendencias = listarPendenciasPontoUseCase(
            empregoId = empregoId,
            dataInicio = mesReferencia.atDay(1),
            dataFim = mesReferencia.atEndOfMonth()
        )

        val backup = verificarBackupSaudavelUseCase()

        /*
         * Regras da saúde:
         * - pendências abertas penalizam;
         * - inconsistências justificadas continuam visíveis como informativas,
         *   mas não penalizam porque já foram tratadas pelo usuário;
         * - informativos puros também não reduzem a saúde.
         */
        val totalPendenciasAbertas =
            pendencias.bloqueados.size + pendencias.pendentes.size + pendencias.emAndamento.size
        val totalPendenciasJustificadas =
            pendencias.informativos.count { it.temJustificativa }
        val totalInformativosMes = pendencias.informativos.size

        // Lógica de Score
        var score = 100

        // Cada dia com pendência aberta reduz 5 pontos (máx 40)
        score -= (totalPendenciasAbertas * 5).coerceAtMost(40)

        // Se houver bloqueados tiram 30 pontos fixos
        if (pendencias.bloqueados.isNotEmpty()) {
            score -= 30
        }

        // Backup atrasado tira 20 pontos, nunca feito tira 40
        // Nota: O backup é um estado GLOBAL, não do mês.
        when (backup) {
            is VerificarBackupSaudavelUseCase.StatusBackup.Atrasado -> score -= 20
            is VerificarBackupSaudavelUseCase.StatusBackup.NuncaRealizado -> score -= 40
            else -> {}
        }

        return SaudeEmprego(
            totalPendenciasMes = totalPendenciasAbertas,
            temBloqueantes = pendencias.bloqueados.isNotEmpty(),
            backupStatus = backup,
            percentualSaude = score.coerceIn(0, 100),
            totalPendenciasAbertas = totalPendenciasAbertas,
            totalPendenciasJustificadas = totalPendenciasJustificadas,
            totalInformativosMes = totalInformativosMes
        )
    }
}
