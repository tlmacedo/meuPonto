// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeResumoEAcao.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.ProximoPontoCard
import br.com.tlmacedo.meuponto.presentation.components.ResumoCard
import br.com.tlmacedo.meuponto.presentation.components.aparecer
import br.com.tlmacedo.meuponto.presentation.screen.home.components.CompartilharDiaSheet
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo

/**
 * Resumo do dia + botão de registro do próximo ponto, versão rolável (dentro da lista).
 * Extraído de [HomeContent] sem alterar comportamento.
 */
@Composable
internal fun HomeResumoEAcaoRolavel(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
) {
    val abrirCompartilhar = rememberCompartilharDia(uiState, onAction)
    val resumo: @Composable (Modifier) -> Unit = { m ->
        ResumoCard(
            resumoDia = uiState.resumoDia,
            bancoHoras = uiState.bancoHoras,
                    versaoJornada = uiState.versaoJornadaAtual,
            horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
            tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos
                ?: 0,
            saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
            bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
            isResumoDiaCalculando = uiState.isResumoDiaCalculando,
            isBancoHorasCalculando = uiState.isBancoHorasCalculando,
            classificacaoDia = uiState.classificacaoResumoDia,
            retidoMinutos = uiState.resumoDiaCompleto?.retidoMinutos ?: 0,
            estilo = uiState.estiloResumoDia,
            onCompartilhar = abrirCompartilhar,
            onToggleExpandido = {
                onAction(HomeAction.DefinirEstiloResumoDia(uiState.estiloResumoDia.proximo()))
            },
            isResumoBotaoRegistroFixo = uiState.manterResumoBotaoRegistroFixos,
            onToggleResumoBotaoRegistroFixo = {
                onAction(
                    HomeAction.DefinirResumoBotaoRegistroFixos(
                        !uiState.manterResumoBotaoRegistroFixos
                    )
                )
            },
            modifier = m
        )
    }
    val botaoRegistro: @Composable (Modifier) -> Unit = { m ->
        val horaAtualState = rememberHoraAtualSegundoASegundo()
        ProximoPontoCard(
            uiState.proximoTipo,
            { horaAtualState.value },
            {
                when {
                    uiState.isHoje || uiState.isPassado -> onAction(HomeAction.RegistrarPontoAgora)
                }
            },
            modifier = m,
            habilitado = uiState.podeRegistrarPonto
        )
    }
    if (adaptive.isCompactHeight && adaptive.screenWidthDp >= 560) {
        // Paisagem: resumo e botão de bater ponto lado a lado, o botão fica visível sem rolar.
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            resumo(Modifier.weight(1f))
            botaoRegistro(Modifier.weight(1f))
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            resumo(Modifier.fillMaxWidth())
            botaoRegistro(Modifier.fillMaxWidth())
        }
    }
}

/**
 * Resumo do dia + botão de registro do próximo ponto, versão fixa (fora da lista).
 * Extraído de [HomeContent] sem alterar comportamento.
 */
@Composable
internal fun HomeResumoEAcaoFixa(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
    animarEntrada: Boolean = false,
    // Em dois painéis o ThemedScaffold já deu o respiro lateral: o painel passa 0.dp.
    paddingHorizontal: Dp = adaptive.screenHorizontalPadding,
    // Dois painéis: resumo e botão são fixos pelo layout, então o alfinete de fixar não teria efeito.
    fixoPeloLayout: Boolean = false,
) {
    val abrirCompartilhar = rememberCompartilharDia(uiState, onAction)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = paddingHorizontal,
                top = 8.dp,
                end = paddingHorizontal,
                bottom = 3.dp
            )
    ) {
        ResumoCard(
            resumoDia = uiState.resumoDia,
            bancoHoras = uiState.bancoHoras,
            versaoJornada = uiState.versaoJornadaAtual,
            horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
            tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos ?: 0,
            saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
            bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
            isResumoDiaCalculando = uiState.isResumoDiaCalculando,
            isBancoHorasCalculando = uiState.isBancoHorasCalculando,
            classificacaoDia = uiState.classificacaoResumoDia,
            retidoMinutos = uiState.resumoDiaCompleto?.retidoMinutos ?: 0,
            estilo = uiState.estiloResumoDia,
            onCompartilhar = abrirCompartilhar,
            onToggleExpandido = {
                onAction(HomeAction.DefinirEstiloResumoDia(uiState.estiloResumoDia.proximo()))
            },
            isResumoBotaoRegistroFixo = fixoPeloLayout || uiState.manterResumoBotaoRegistroFixos,
            exibirAlfineteFixar = !fixoPeloLayout,
            onToggleResumoBotaoRegistroFixo = {
                onAction(
                    HomeAction.DefinirResumoBotaoRegistroFixos(
                        !uiState.manterResumoBotaoRegistroFixos
                    )
                )
            },
            // Cartão de destaque: aparece ao abrir a Home (posição 0 da cascata).
            modifier = Modifier
                .fillMaxWidth()
                .then(if (animarEntrada) Modifier.aparecer() else Modifier)
        )
        val horaAtualState = rememberHoraAtualSegundoASegundo()
        ProximoPontoCard(
            uiState.proximoTipo,
            { horaAtualState.value },
            {
                when {
                    uiState.isHoje || uiState.isPassado -> onAction(HomeAction.RegistrarPontoAgora)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            habilitado = uiState.podeRegistrarPonto
        )
    }
}

/**
 * Folha "Compartilhar o dia" (CHM-20261110-DED31C20): a visibilidade é estado local da tela (sobrevive à
 * rotação) e não entra no HomeUiState. Devolve o gatilho que o ícone do card chama para abrir a folha.
 */
@Composable
private fun rememberCompartilharDia(uiState: HomeUiState, onAction: (HomeAction) -> Unit): () -> Unit {
    var aberta by rememberSaveable { mutableStateOf(false) }
    if (aberta) {
        CompartilharDiaSheet(
            uiState = uiState,
            aoCompartilhar = { onAction(HomeAction.CompartilharDia(it)) },
            aoFechar = { aberta = false }
        )
    }
    return { aberta = true }
}
