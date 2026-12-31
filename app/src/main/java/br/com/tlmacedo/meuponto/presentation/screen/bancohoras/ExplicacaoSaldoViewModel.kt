package br.com.tlmacedo.meuponto.presentation.screen.bancohoras

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ExplicacaoDiaUI(
    val data: LocalDate,
    val minutosTrabalhados: Int,
    val minutosPrevistos: Int,
    val saldoDiaMinutos: Int,
    val tipoAusencia: TipoAusencia?,
    val motivo: String?,
    val isFuturo: Boolean,
    val isDiaUtil: Boolean
)

data class ExplicacaoSaldoUiState(
    val carregando: Boolean = true,
    val dias: List<ExplicacaoDiaUI> = emptyList(),
    val saldoTotalMinutos: Int = 0,
    val nomeEmprego: String = "",
    val erro: String? = null
)

@HiltViewModel
class ExplicacaoSaldoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExplicacaoSaldoUiState())
    val uiState: StateFlow<ExplicacaoSaldoUiState> = _uiState.asStateFlow()

    init {
        carregarDados()
    }

    fun carregarDados() {
        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erro = null) }
            try {
                val emprego = obterEmpregoAtivoUseCase.observar().first()
                    ?: run {
                        _uiState.update { it.copy(carregando = false, erro = context.resources.getString(R.string.explicacaosaldo_nenhum_emprego)) }
                        return@launch
                    }

                val resultado = calcularBancoHorasUseCase.calcular(emprego.id, LocalDate.now())
                val hoje = LocalDate.now()

                // Itera do mais recente para o mais antigo
                val dias = mutableListOf<ExplicacaoDiaUI>()
                var data = resultado.dataFim
                while (!data.isBefore(resultado.dataInicio)) {
                    val resumo = obterResumoDiaCompletoUseCase(emprego.id, data)
                    dias.add(
                        ExplicacaoDiaUI(
                            data = data,
                            minutosTrabalhados = resumo.horasTrabalhadasMinutos,
                            minutosPrevistos = resumo.resumoDia.jornadaPrevistaMinutos,
                            saldoDiaMinutos = resumo.saldoDiaMinutos,
                            tipoAusencia = resumo.tipoAusencia,
                            motivo = resumo.descricaoDiaEspecial?.resolver(textos),
                            isFuturo = data.isAfter(hoje),
                            isDiaUtil = resumo.isDiaUtil
                        )
                    )
                    data = data.minusDays(1)
                }

                _uiState.update {
                    it.copy(
                        carregando = false,
                        dias = dias,
                        saldoTotalMinutos = resultado.saldoTotal.toMinutes().toInt(),
                        nomeEmprego = emprego.nome
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(carregando = false, erro = textos.deFalha(e)) }
            }
        }
    }
}
