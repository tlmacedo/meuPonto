package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.domain.model.assinatura.EstadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.model.assinatura.ResultadoCompraAssinatura
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.CarregarProdutosAssinaturaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.ComprarAssinaturaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.ObservarAssinaturaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.ObservarProdutosAssinaturaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.RestaurarComprasUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel do paywall.
 */
@HiltViewModel
class AssinaturaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val observarAssinaturaUseCase: ObservarAssinaturaUseCase,
    private val observarProdutosAssinaturaUseCase: ObservarProdutosAssinaturaUseCase,
    private val carregarProdutosAssinaturaUseCase: CarregarProdutosAssinaturaUseCase,
    private val comprarAssinaturaUseCase: ComprarAssinaturaUseCase,
    private val restaurarComprasUseCase: RestaurarComprasUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssinaturaUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observarAssinatura()
        observarProdutos()
        onAction(AssinaturaAction.Carregar)
    }

    fun onAction(action: AssinaturaAction) {
        when (action) {
            AssinaturaAction.Carregar -> carregar()
            is AssinaturaAction.Comprar -> comprar(action)
            AssinaturaAction.Restaurar -> restaurar()
        }
    }

    private fun observarAssinatura() {
        viewModelScope.launch {
            observarAssinaturaUseCase().collect { assinatura ->
                _uiState.update { it.copy(assinatura = assinatura) }
            }
        }
    }

    private fun observarProdutos() {
        viewModelScope.launch {
            observarProdutosAssinaturaUseCase().collect { produtos ->
                _uiState.update { it.copy(produtos = produtos) }
            }
        }
    }

    private fun carregar() {
        viewModelScope.launch {
            _uiState.update { it.copy(estadoCompra = EstadoCompraAssinatura.Carregando) }

            runCatching {
                carregarProdutosAssinaturaUseCase()
            }.onSuccess {
                _uiState.update { it.copy(estadoCompra = EstadoCompraAssinatura.Idle) }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(
                        estadoCompra = EstadoCompraAssinatura.Erro(
                            textos.mensagem(erro, R.string.assinatura_erro_planos)
                        )
                    )
                }
            }
        }
    }

    private fun comprar(action: AssinaturaAction.Comprar) {
        viewModelScope.launch {
            _uiState.update { it.copy(estadoCompra = EstadoCompraAssinatura.Comprando) }

            AnalyticsHelper.logAssinaturaIniciada(action.produto.productId)

            runCatching {
                comprarAssinaturaUseCase(action.activity, action.produto)
            }.onSuccess { resultado ->
                if (resultado == ResultadoCompraAssinatura.Iniciada) {
                    AnalyticsHelper.logAssinaturaConcluida(action.produto.productId)
                }
                _uiState.update {
                    it.copy(
                        estadoCompra = when (resultado) {
                            ResultadoCompraAssinatura.Iniciada -> EstadoCompraAssinatura.Idle
                            ResultadoCompraAssinatura.Cancelada -> EstadoCompraAssinatura.Idle
                            else -> EstadoCompraAssinatura.Erro(
                                resultado.textoUsuario?.let { texto -> textos.de(texto) }
                                    ?: context.getString(R.string.assinatura_erro_compra)
                            )
                        }
                    )
                }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(
                        estadoCompra = EstadoCompraAssinatura.Erro(
                            textos.mensagem(erro, R.string.assinatura_erro_compra)
                        )
                    )
                }
            }
        }
    }

    private fun restaurar() {
        viewModelScope.launch {
            _uiState.update { it.copy(estadoCompra = EstadoCompraAssinatura.Restaurando) }

            runCatching {
                restaurarComprasUseCase()
            }.onSuccess {
                _uiState.update { it.copy(estadoCompra = EstadoCompraAssinatura.Idle) }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(
                        estadoCompra = EstadoCompraAssinatura.Erro(
                            textos.mensagem(erro, R.string.assinatura_erro_restaurar)
                        )
                    )
                }
            }
        }
    }
}

