// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeSaldoBancoHoras.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Cálculo do saldo do banco de horas exibido na Home (ciclo até a data selecionada e até ontem).
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeSaldoBancoHoras(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val viewModelScope: CoroutineScope,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {
    private var bancoHorasCollectionJob: Job? = null

    private fun Throwable.isCancelamentoCoroutine(): Boolean {
        if (this is CancellationException) return true
        return generateSequence(this) { it.cause }
            .any { throwable ->
                throwable is CancellationException ||
                        throwable::class.qualifiedName?.contains("JobCancellationException") == true ||
                        throwable.message?.contains(
                            "StandaloneCoroutine was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains(
                            "Job was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains("was cancelled", ignoreCase = true) == true
            }
    }

    internal fun carregarBancoHoras() {
        _uiState.update { it.copy(isBancoHorasCalculando = true) }

        bancoHorasCollectionJob?.cancel()

        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        val dataSelecionada = _uiState.value.dataSelecionada

        bancoHorasCollectionJob = viewModelScope.launch {
            try {
                val saldoBancoCicloAteData = calcularBancoHorasDoCicloAteData(
                    empregoId = empregoId,
                    dataReferencia = dataSelecionada
                )

                val saldoBancoCicloAteOntem = calcularBancoHorasDoCicloAteData(
                    empregoId = empregoId,
                    dataReferencia = dataSelecionada.minusDays(1)
                )

                _uiState.update {
                    it.copy(
                        bancoHoras = BancoHoras(
                            saldoTotal = Duration.ofMinutes(saldoBancoCicloAteData.toLong())
                        ),
                        // Regra da Home:
                        // banco visual com turno aberto = soma do ciclo até ontem + saldo visual de hoje.
                        bancoHorasDiaAnteriorMinutos = saldoBancoCicloAteOntem,
                        isBancoHorasCalculando = false
                    )
                }
            } catch (e: CancellationException) {
                // Cancelamento de coroutine é esperado quando a Home recarrega/troca de data.
                // Não deve virar erro fatal nem poluir o Logcat como crash.
                throw e
            } catch (e: Exception) {
                if (e.isCancelamentoCoroutine()) {
                    Timber.d("Cálculo do banco de horas do ciclo cancelado pela navegação/recarga da Home.")
                    return@launch
                }

                Timber.e(e, "Erro ao calcular banco de horas do ciclo atual")
                _uiState.update {
                    it.copy(
                        bancoHorasDiaAnteriorMinutos = null,
                        isBancoHorasCalculando = false
                    )
                }
            }
        }
    }

    private suspend fun calcularBancoHorasDoCicloAteData(
        empregoId: Long,
        dataReferencia: LocalDate
    ): Int = calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, dataReferencia)
}
