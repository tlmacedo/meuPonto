// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCicloBancoHoras.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.usecase.banco.FecharCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.InicializarCiclosRetroativosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.RecalcularSaldosFechamentosBancoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.VerificarCicloPendenteUseCase
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import android.content.Context
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/**
 * Ciclo do banco de horas na Home: estado do ciclo, fechamento (manual e garantia dos
 * zeramentos automáticos), fechamento do ciclo anterior e atalhos de navegação do ciclo.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeCicloBancoHoras(
    private val context: Context,
    private val textos: ResolvedorTextos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val uiState: StateFlow<HomeUiState>,
    private val verificarCicloPendenteUseCase: VerificarCicloPendenteUseCase,
    private val fecharCicloUseCase: FecharCicloUseCase,
    private val gerenciarCicloBancoHorasUseCase: GerenciarCicloBancoHorasUseCase,
    private val inicializarCiclosRetroativosUseCase: InicializarCiclosRetroativosUseCase,
    private val recalcularSaldosFechamentosBancoUseCase: RecalcularSaldosFechamentosBancoUseCase,
    private val bancoHorasPreferences: BancoHorasPreferences,
    private val fechamentoPeriodoRepository: FechamentoPeriodoRepository,
    private val carregarBancoHoras: () -> Unit,
    private val recarregarAjustesSaldoDoDiaAtual: suspend () -> Unit
) {
    internal fun observarGarantiaZeramentosAutomaticosBancoHoras() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id }
                .distinctUntilChanged()
                .collectLatest { empregoId ->
                    if (empregoId == null || empregoId <= 0L) {
                        return@collectLatest
                    }

                    runCatching {
                        gerenciarCicloBancoHorasUseCase(empregoId)
                    }

                    // Correção retroativa única (CHM-20260811-FC61133A): unifica o motor de
                    // cálculo dos saldos já salvos em fechamentos antigos, que podiam divergir
                    // do valor exibido no card por terem sido gravados com um motor mais simples.
                    if (!bancoHorasPreferences.recalculoSaldosFechamentoV1Executado) {
                        runCatching {
                            recalcularSaldosFechamentosBancoUseCase(empregoId)
                        }
                        bancoHorasPreferences.recalculoSaldosFechamentoV1Executado = true
                    }

                    recarregarAjustesSaldoDoDiaAtual()
                    carregarBancoHoras()
                    // Recalcula estadoCiclo após o fechamento automático rodar em background.
                    // Isso NÃO esconde o card sozinho: VerificarCicloPendenteUseCase agora reporta
                    // "Pendente" enquanto houver um FechamentoPeriodo não reconhecido pelo usuário,
                    // então o banner some apenas quando o usuário clicar em "Fechar Ciclo".
                    Timber.d("evento=home_ciclo_estado_recalculo_apos_fechamento_automatico empregoId=$empregoId")
                    verificarCicloBancoHoras()
                }
        }
    }

    internal fun verificarCicloBancoHoras() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id
            Timber.d("verificarCicloBancoHoras - empregoId: $empregoId")

            if (empregoId == null) {
                Timber.d("empregoId é null, retornando")
                return@launch
            }

            // Inicializar ciclos retroativos
            val resultadoInit = inicializarCiclosRetroativosUseCase(empregoId)
            Timber.d("inicializarCiclos resultado: $resultadoInit")

            // Verificar estado do ciclo atual
            val resultado = verificarCicloPendenteUseCase(empregoId)
            Timber.d("verificarCicloPendente resultado: $resultado")

            when (resultado) {
                is VerificarCicloPendenteUseCase.Resultado.CicloPendente -> {
                    Timber.d("CICLO PENDENTE detectado!")
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.Pendente(
                                ciclo = resultado.ciclo,
                                diasAposVencimento = resultado.diasAposVencimento
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim -> {
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.ProximoDoFim(
                                ciclo = resultado.ciclo,
                                diasRestantes = resultado.diasRestantes
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.CicloEmAndamento -> {
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.EmAndamento(
                                ciclo = resultado.ciclo,
                                diasRestantes = resultado.diasRestantes
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.SemVersaoJornada,
                is VerificarCicloPendenteUseCase.Resultado.BancoNaoHabilitado,
                is VerificarCicloPendenteUseCase.Resultado.CicloNaoConfigurado -> {
                    _uiState.update { it.copy(estadoCiclo = EstadoCiclo.Nenhum) }
                }
            }
        }
    }

    internal fun abrirDialogFechamentoCiclo() {
        _uiState.update { it.copy(showFechamentoCicloDialog = true) }
    }

    internal fun fecharDialogFechamentoCiclo() {
        _uiState.update { it.copy(showFechamentoCicloDialog = false) }
    }

    internal fun confirmarFechamentoCiclo() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch

            _uiState.update { it.copy(isLoading = true, showFechamentoCicloDialog = false) }

            when (val resultado = fecharCicloUseCase.fecharCiclosPendentes(empregoId)) {
                is FecharCicloUseCase.ResultadoMultiplo.Sucesso -> {
                    val qtd = resultado.ciclosFechados.size
                    val saldoTotal = resultado.ciclosFechados.sumOf { it.saldoAtualMinutos }

                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem(
                            context.resources.getQuantityString(
                                R.plurals.home_ciclos_fechados, formaPlural(qtd), qtd, formatarMinutos(saldoTotal)
                            )
                        )
                    )

                    resultado.novoCiclo?.let { novoCiclo ->
                        _uiState.update {
                            it.copy(
                                estadoCiclo = EstadoCiclo.EmAndamento(
                                    ciclo = novoCiclo,
                                    diasRestantes = ChronoUnit.DAYS
                                        .between(LocalDate.now(), novoCiclo.dataFim).toInt()
                                )
                            )
                        }
                    }

                    carregarBancoHoras()
                }

                is FecharCicloUseCase.ResultadoMultiplo.Reconhecido -> {
                    // O fechamento automático já tinha fechado este ciclo em segundo plano;
                    // este clique só reconhece/confirma, fazendo o banner sumir da Home.
                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem(
                            context.getString(
                                R.string.home_ciclo_fechado_saldo_zerado,
                                formatarMinutos(resultado.cicloReconhecido.saldoAtualMinutos)
                            )
                        )
                    )
                    Timber.d("evento=home_ciclo_reconhecido_manualmente empregoId=$empregoId")
                    verificarCicloBancoHoras()
                    carregarBancoHoras()
                }

                is FecharCicloUseCase.ResultadoMultiplo.NenhumPendente -> {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(context.getString(R.string.home_nenhum_ciclo_pendente)))
                }

                is FecharCicloUseCase.ResultadoMultiplo.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(textos.de(resultado.texto)))
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    internal fun navegarParaHistoricoCiclos() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaHistoricoCiclos)
        }
    }

    internal fun navegarParaGraficosDoCiclo() {
        viewModelScope.launch {
            val dataReferencia = (_uiState.value.estadoCiclo as? EstadoCiclo.Pendente)
                ?.ciclo?.dataFim
                ?: LocalDate.now()
            _uiEvent.emit(HomeUiEvent.NavegarParaGraficos(dataReferencia.toString()))
        }
    }

    private fun formatarMinutos(minutos: Int): String {
        val sinal = if (minutos >= 0) "+" else "-"
        val total = abs(minutos)
        val horas = total / 60
        val mins = total % 60
        return "$sinal${String.format("%02d:%02d", horas, mins)}"
    }

    internal fun carregarFechamentoCicloAnterior() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch
            val dataSelecionada = _uiState.value.dataSelecionada

            val fechamento = fechamentoPeriodoRepository.buscarUltimoFechamentoBancoAteData(
                empregoId = empregoId,
                ateData = dataSelecionada.plusDays(1)
            )

            val fechamentoRelevante = fechamento?.takeIf {
                it.dataFimPeriodo.plusDays(1) == dataSelecionada
            }

            _uiState.update { it.copy(fechamentoCicloAnterior = fechamentoRelevante) }
        }
    }
}
