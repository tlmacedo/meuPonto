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
import java.time.LocalDate
import androidx.compose.ui.platform.LocalContext

/**
 * Resumo do dia dentro da lista; com o telefone deitado leva junto o botão de registro.
 */
@Composable
internal fun HomeResumoEAcaoRolavel(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
) {
    val abrirCompartilhar = rememberCompartilharDia(uiState, onAction)
    val resumo: @Composable (Modifier) -> Unit = { m ->
        ResumoDoDia(uiState, onAction, abrirCompartilhar, modifier = m)
    }
    // Em pé o botão mora na barra fixa do pé; aqui fica só o resumo.
    if (barraDeAcoesFixa(adaptive)) {
        resumo(Modifier.fillMaxWidth())
        return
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
            habilitado = uiState.podeRegistrarPonto,
            noDia = textoNoDia(LocalContext.current.resources, uiState.dataSelecionada, LocalDate.now())
        )
    }
    if (adaptive.screenWidthDp >= 560) {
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
 * Resumo do dia fixo no alto (fora da lista).
 */
@Composable
internal fun HomeResumoFixo(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    adaptive: AdaptiveInfo,
    animarEntrada: Boolean = false,
    // Em dois painéis o ThemedScaffold já deu o respiro lateral: o painel passa 0.dp.
    paddingHorizontal: Dp = adaptive.screenHorizontalPadding,
    // Dois painéis: o resumo é fixo pelo layout, então o alfinete não teria efeito.
    fixoPeloLayout: Boolean = false,
) {
    val abrirCompartilhar = rememberCompartilharDia(uiState, onAction)
    ResumoDoDia(
        uiState = uiState,
        onAction = onAction,
        onCompartilhar = abrirCompartilhar,
        fixoPeloLayout = fixoPeloLayout,
        // Cartão de destaque: aparece ao abrir a Home (posição 0 da cascata).
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = paddingHorizontal, top = 8.dp, end = paddingHorizontal, bottom = 3.dp)
            .then(if (animarEntrada) Modifier.aparecer() else Modifier)
    )
}

/** Liga o [ResumoCard] ao estado da Home; o contador usa as mesmas regras da linha do tempo. */
@Composable
private fun ResumoDoDia(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onCompartilhar: () -> Unit,
    modifier: Modifier = Modifier,
    fixoPeloLayout: Boolean = false,
) {
    val horaAtual = rememberHoraAtualSegundoASegundo()
    ResumoCard(
        resumoDia = uiState.resumoDia,
        bancoHoras = uiState.bancoHoras,
        horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
        tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos ?: 0,
        saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
        bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
        isResumoDiaCalculando = uiState.isResumoDiaCalculando,
        isBancoHorasCalculando = uiState.isBancoHorasCalculando,
        classificacaoDia = uiState.classificacaoResumoDia(LocalContext.current.resources),
        retidoMinutos = uiState.resumoDiaCompleto?.retidoMinutos ?: 0,
        estilo = uiState.estiloResumoDia,
        onCompartilhar = onCompartilhar,
        onToggleExpandido = {
            onAction(HomeAction.DefinirEstiloResumoDia(uiState.estiloResumoDia.proximo()))
        },
        isResumoBotaoRegistroFixo = fixoPeloLayout || uiState.manterResumoBotaoRegistroFixos,
        exibirAlfineteFixar = !fixoPeloLayout,
        onToggleResumoBotaoRegistroFixo = {
            onAction(
                HomeAction.DefinirResumoBotaoRegistroFixos(!uiState.manterResumoBotaoRegistroFixos)
            )
        },
        temPontos = uiState.temPontos,
        isHoje = uiState.isHoje,
        // Mesma hora do cálculo (com tolerância), para o total não saltar ao fechar o turno.
        turnoDesde = uiState.intervaloAberto?.entradaParaCalculo,
        turnosFechadosMinutos = uiState.intervalos
            .filterNot { it.aberto }.sumOf { it.duracaoTurnoMinutos },
        intervaloDesde = uiState.dataHoraInicioIntervaloParaCard
            ?.takeIf { uiState.deveExibirCardIntervaloAberto },
        agora = { uiState.dataSelecionada.atTime(horaAtual.value) },
        modifier = modifier
    )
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
