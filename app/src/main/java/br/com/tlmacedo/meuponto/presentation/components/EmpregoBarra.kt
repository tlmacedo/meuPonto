package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject

/**
 * Identidade do emprego ativo exibida na barra superior: logo (caminho do arquivo) e
 * nome de exibição (apelido, ou o nome quando não há apelido).
 */
data class EmpregoBarra(
    val logo: String? = null,
    val nome: String? = null
)

/**
 * Observa o emprego ativo para a barra superior de qualquer tela (C-24: a logo do emprego
 * atual deve aparecer em todas as telas). Acompanha a troca de emprego e nunca derruba a
 * tela: se a leitura falhar, a barra fica sem logo.
 */
@HiltViewModel
class EmpregoBarraViewModel @Inject constructor(
    obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
) : ViewModel() {

    val estado: StateFlow<EmpregoBarra> = obterEmpregoAtivoUseCase.observar()
        .map { emprego ->
            EmpregoBarra(logo = emprego?.logo, nome = emprego?.let { it.apelido ?: it.nome })
        }
        .catch { e ->
            Timber.w(e, "EmpregoBarra: falha ao observar o emprego ativo; barra sem logo")
            emit(EmpregoBarra())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EmpregoBarra())
}

/** Logo e nome do emprego ativo, prontos para `MeuPontoTopBar(logo = ...)`. */
@Composable
fun rememberEmpregoAtivoBarra(): EmpregoBarra {
    val viewModel: EmpregoBarraViewModel = hiltViewModel()
    val barra by viewModel.estado.collectAsStateWithLifecycle()
    return barra
}
