package br.com.tlmacedo.meuponto.presentation.screen.ausencias.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

// ============================================================================
// MODELOS E FORMATADORES INTERNOS DA TELA
// ============================================================================

/**
 * Texto renderizado em "No banco" do Período Aquisitivo.
 *
 * A tela exibe as datas em linhas separadas para evitar quebra vertical em telas
 * estreitas ou cards com pouca largura disponível.
 */
internal data class PeriodoAquisitivoNoBancoUiText(
    val dataInicio: String,
    val separador: String,
    val dataFim: String
)

/**
 * Monta os textos de "No banco" preservando as datas completas.
 *
 * O separador textual "até" deixa a leitura natural quando as datas são exibidas
 * em coluna, evitando o layout anterior no formato "início - fim", que podia
 * quebrar caractere por caractere em alguns aparelhos.
 */
internal fun montarPeriodoAquisitivoNoBancoUiText(
    dataInicioFormatada: String,
    dataFimFormatada: String
): PeriodoAquisitivoNoBancoUiText {
    return PeriodoAquisitivoNoBancoUiText(
        dataInicio = dataInicioFormatada.trim(),
        separador = "até",
        dataFim = dataFimFormatada.trim()
    )
}

/**
 * Seção de férias do formulário: seletor de ciclos reais (com admissão), saldo do ciclo escolhido,
 * regra da CLT em tempo real, "Vincular a um ciclo" para férias antigas e, como fallback (sem
 * admissão ou sem ciclos), o período aquisitivo manual (um campo de período, no calendário padrão).
 *
 * O "antes" da C-92 ([CampoAusencia.PERIODO_AQUISITIVO]) aparece no campo que está visível: o seletor de ciclos ou o
 * período manual.
 */
@Composable
internal fun CicloFeriasFormSection(
    uiState: AusenciaFormUiState,
    onAction: (AusenciaFormAction) -> Unit,
) {
    val vinculada = uiState.feriasVinculadaAoCiclo
    val anterior = uiState.anterior(CampoAusencia.PERIODO_AQUISITIVO)
    val rotulo = "${stringResource(R.string.ausencia_periodo_aquisitivo)} *"
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (uiState.ciclosDisponiveis.isNotEmpty()) {
            CampoSelecao(
                valorExibido = uiState.cicloSelecionado?.let { rotuloCicloFerias(it) },
                opcoes = uiState.ciclosDisponiveis,
                rotuloDaOpcao = { rotuloCicloFerias(it) },
                onSelecionar = { onAction(AusenciaFormAction.SelecionarCicloFerias(it)) },
                rotulo = rotulo,
                dica = "Selecione um ciclo",
                habilitado = !vinculada && !uiState.isVinculando && !uiState.isSalvando,
                valorAnterior = anterior,
                modifier = Modifier.fillMaxWidth(),
            )
            uiState.cicloSelecionado?.let { SaldoCicloResumo(it) }
            if (vinculada) {
                AvisoNeutro(
                    icone = IconesApp.Informacao,
                    texto = "Estas férias já estão ligadas ao ciclo; o vínculo é mantido ao salvar.",
                )
            }
        }

        if (uiState.podeVincular) {
            AvisoNeutro(
                icone = IconesApp.Informacao,
                texto = "Estas férias ainda não estão ligadas a um ciclo. Escolha o ciclo acima e vincule.",
            )
            val alvo = uiState.cicloSelecionado
            BotaoSecundario(
                texto = if (uiState.isVinculando) "Vinculando…" else "Vincular a um ciclo",
                onClick = { alvo?.let { onAction(AusenciaFormAction.VincularAoCiclo(it)) } },
                enabled = alvo != null && !uiState.isVinculando && !uiState.isSalvando,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (uiState.mostrarDicaAdmissao) {
            AvisoNeutro(icone = IconesApp.Informacao, texto = "Informe a data de admissão para usar os ciclos")
        }

        if (uiState.mostrarDatasManuaisPA) {
            CampoPeriodo(
                inicio = uiState.dataInicioPeriodoAquisitivo,
                fim = uiState.dataFimPeriodoAquisitivo,
                onPeriodoChange = { inicio, fim ->
                    onAction(AusenciaFormAction.SelecionarDataInicioPeriodoAquisitivo(inicio))
                    onAction(AusenciaFormAction.SelecionarDataFimPeriodoAquisitivo(fim))
                },
                rotulo = rotulo,
                valorAnterior = anterior,
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (uiState.cicloSelecionado == null && uiState.dataInicioPeriodoAquisitivo != null) {
            // Vínculo com ciclo que não está na lista (ex.: ignorado): mostra o que está gravado.
            val periodoNoBanco = montarPeriodoAquisitivoNoBancoUiText(
                dataInicioFormatada = uiState.dataInicioPeriodoAquisitivoFormatada,
                dataFimFormatada = uiState.dataFimPeriodoAquisitivoFormatada
            )
            Text(
                text = "No banco: ${periodoNoBanco.dataInicio} ${periodoNoBanco.separador} ${periodoNoBanco.dataFim}",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        uiState.validacaoCiclo?.let { mensagem ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Icon(
                    IconesApp.Informacao, null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Saldo do ciclo escolhido, abaixo do seletor (estimativa informativa). */
@Composable
private fun SaldoCicloResumo(ciclo: CicloComSaldo) {
    val saldo = ciclo.saldo
    val texto = "Direito ${saldo.diasDeDireito} · já usados ${saldo.gozados + saldo.marcados} · " +
        "vendidos ${saldo.vendidos} · restam ${saldo.restante}"
    AvisoNeutro(
        icone = IconesApp.BancoHoras,
        texto = texto,
        descricaoAcessivel = "Saldo do ciclo ${ciclo.ciclo.numero}: direito de ${saldo.diasDeDireito} dias, " +
            "${saldo.gozados + saldo.marcados} já usados, ${saldo.vendidos} vendidos, restam ${saldo.restante} dias",
    )
}
