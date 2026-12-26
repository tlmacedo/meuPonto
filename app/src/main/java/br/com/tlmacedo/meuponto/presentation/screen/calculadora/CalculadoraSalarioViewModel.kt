package br.com.tlmacedo.meuponto.presentation.screen.calculadora

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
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
import kotlin.math.abs

data class ResultadoCalculo(
    val valorHoraNormal: Double,
    val valorBancoReais: Double,
    val valorHorasExtrasReais: Double,
    val projecaoMesReais: Double,
    val totalBrutoReais: Double,
    val bancoPosivito: Boolean
)

data class CalculadoraSalarioUiState(
    val salarioBrutoTexto: String = "",
    val horasContratadasTexto: String = "220",
    val bancoDeSaldoMinutos: Int = 0,
    val nomeEmprego: String = "",
    val carregandoBanco: Boolean = true,
    val resultado: ResultadoCalculo? = null,
    val erro: String? = null
)

@HiltViewModel
class CalculadoraSalarioViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculadoraSalarioUiState())
    val uiState: StateFlow<CalculadoraSalarioUiState> = _uiState.asStateFlow()

    init {
        carregarBancoHorasAtual()
    }

    fun onSalarioChange(valor: String) {
        _uiState.update { it.copy(salarioBrutoTexto = valor, resultado = null) }
    }

    fun onHorasContratadasChange(valor: String) {
        _uiState.update { it.copy(horasContratadasTexto = valor, resultado = null) }
    }

    fun calcular() {
        val estado = _uiState.value
        val salario = estado.salarioBrutoTexto.replace(",", ".").toDoubleOrNull()
        val horasContratadas = estado.horasContratadasTexto.replace(",", ".").toDoubleOrNull()

        if (salario == null || salario <= 0) {
            _uiState.update { it.copy(erro = context.resources.getString(R.string.calculadora_salario_invalido)) }
            return
        }
        if (horasContratadas == null || horasContratadas <= 0) {
            _uiState.update { it.copy(erro = context.resources.getString(R.string.calculadora_carga_invalida)) }
            return
        }

        val valorHora = salario / horasContratadas
        val bancoHoras = abs(estado.bancoDeSaldoMinutos) / 60.0
        val bancoPosivito = estado.bancoDeSaldoMinutos >= 0

        // Horas extras CLT: 50% adicional em dias úteis
        val adicionalHoraExtra = valorHora * 0.50
        val valorHoraExtra = valorHora + adicionalHoraExtra
        val valorBanco = bancoHoras * valorHoraExtra
        val valorBancoSinalizado = if (bancoPosivito) valorBanco else -valorBanco

        // Projeção do mês: salário base + horas extras positivas do banco
        val horasExtrasPositivas = if (bancoPosivito) bancoHoras else 0.0
        val projecao = salario + horasExtrasPositivas * adicionalHoraExtra

        _uiState.update {
            it.copy(
                erro = null,
                resultado = ResultadoCalculo(
                    valorHoraNormal = valorHora,
                    valorBancoReais = valorBancoSinalizado,
                    valorHorasExtrasReais = valorHoraExtra,
                    projecaoMesReais = projecao,
                    totalBrutoReais = salario + (if (bancoPosivito) valorBanco else 0.0),
                    bancoPosivito = bancoPosivito
                )
            )
        }
    }

    fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }

    private fun carregarBancoHorasAtual() {
        viewModelScope.launch {
            try {
                val emprego = obterEmpregoAtivoUseCase.observar().first()
                if (emprego != null) {
                    val resultado = calcularBancoHorasUseCase.calcular(emprego.id, LocalDate.now())
                    _uiState.update {
                        it.copy(
                            bancoDeSaldoMinutos = resultado.saldoTotal.toMinutes().toInt(),
                            nomeEmprego = emprego.nome,
                            carregandoBanco = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(carregandoBanco = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(carregandoBanco = false) }
            }
        }
    }
}
