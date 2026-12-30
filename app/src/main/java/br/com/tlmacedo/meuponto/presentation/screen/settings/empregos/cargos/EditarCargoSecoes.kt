package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.AvisoNeutro
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.CartaoFormulario
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.DivisorDeSecao
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.TituloDeSecao
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.pluralizar
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/*
 * Seções de "Editar cargo": três cartões neutros (Dados, Período, Reajustes e premiações), no roteiro dos formulários
 * (CartaoFormulario + TituloDeSecao). Os campos já usam a família padrão e a marca de alterado (valorAnterior, C-92).
 */

/** Faixa de aviso em cor de warning (divergência de cascata). */
@Composable
internal fun FaixaDeAviso(texto: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.appColors.warningContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = IconesApp.Alerta,
                contentDescription = null,
                tint = MaterialTheme.appColors.onWarningContainer,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.appColors.onWarningContainer,
            )
        }
    }
}

/** Cartão "Dados do cargo": função e salário inicial. */
@Composable
internal fun SecaoDadosDoCargo(uiState: EditarCargoUiState, onAction: (EditarCargoAction) -> Unit) {
    CartaoFormulario {
        TituloDeSecao(IconesApp.Emprego, stringResource(R.string.config_dados_do_cargo))
        CampoTexto(
            valor = uiState.funcao,
            onValorChange = { onAction(EditarCargoAction.AlterarFuncao(it)) },
            rotulo = stringResource(R.string.config_funcao_cargo),
            dica = stringResource(R.string.config_ex_analista_pleno_gerente),
            erro = uiState.funcaoErro,
            valorAnterior = uiState.anterior(CampoCargo.FUNCAO),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        CampoMoeda(
            centavos = uiState.salarioInicialCentavos,
            onCentavosChange = { onAction(EditarCargoAction.AlterarSalarioInicial(it)) },
            rotulo = stringResource(R.string.config_salario_inicial_2),
            erro = uiState.salarioErro,
            valorAnterior = uiState.anterior(CampoCargo.SALARIO),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Cartão "Período": início, interruptor "Cargo atual" e, desligado, a data de término. */
@Composable
internal fun SecaoPeriodo(uiState: EditarCargoUiState, onAction: (EditarCargoAction) -> Unit) {
    CartaoFormulario {
        TituloDeSecao(IconesApp.Calendario, stringResource(R.string.config_periodo))
        CampoData(
            data = uiState.dataInicio,
            onDataChange = { onAction(EditarCargoAction.AlterarDataInicio(it)) },
            rotulo = stringResource(R.string.config_data_de_inicio),
            erro = uiState.dataInicioErro,
            valorAnterior = uiState.anterior(CampoCargo.DATA_INICIO),
            modifier = Modifier.fillMaxWidth(),
        )
        // "Cargo atual": a marca de alteração do término aparece aqui quando o que mudou foi o interruptor.
        LinhaSwitch(
            titulo = stringResource(R.string.config_cargo_atual),
            subtitulo = stringResource(R.string.config_sem_data_de_termino_cargo_em_exercicio),
            checked = uiState.isCargoAtual,
            onCheckedChange = { onAction(EditarCargoAction.ToggleCargoAtual(it)) },
            valorAnterior = uiState.anteriorCargoAtual(LocalContext.current.resources),
        )
        AnimatedVisibility(
            visible = !uiState.isCargoAtual,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            CampoData(
                data = uiState.dataFim,
                onDataChange = { onAction(EditarCargoAction.AlterarDataFim(it)) },
                // Mantém o "Limpar" que o seletor antigo oferecia (data de término opcional).
                onLimpar = { onAction(EditarCargoAction.AlterarDataFim(null)) },
                // O término não pode ser antes do início: o calendário desabilita esses dias.
                minimo = uiState.dataInicio,
                rotulo = stringResource(R.string.config_data_de_termino),
                valorAnterior = uiState.anteriorDataFim(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Cartão "Reajustes e premiações": resumo de divergência, ajustes separados por linha fina e botão de adicionar. */
@Composable
internal fun SecaoReajustes(uiState: EditarCargoUiState, onAction: (EditarCargoAction) -> Unit) {
    var menuAberto by remember { mutableStateOf(false) }
    CartaoFormulario {
        TituloDeSecao(IconesApp.Graficos, stringResource(R.string.config_reajustes_e_premiacoes))

        if (uiState.totalDivergencias > 0) {
            FaixaDeAviso(
                pluralStringResource(R.plurals.config_ajustes_com_divergencia, formaPlural(uiState.totalDivergencias), uiState.totalDivergencias),
            )
        }

        if (uiState.ajustes.isEmpty()) {
            AvisoNeutro(
                icone = IconesApp.Informacao,
                texto = stringResource(R.string.config_nenhum_registro_salarial_adicione_aumentos_ajustes_dissidios),
            )
        }

        uiState.ajustes.forEachIndexed { index, ajuste ->
            if (index > 0) DivisorDeSecao()
            AjusteFormCard(
                index = index,
                ajuste = ajuste,
                situacao = uiState.situacaoDoAjuste(ajuste)?.let { stringResource(it) },
                onAlterarTipo = { onAction(EditarCargoAction.AlterarTipoAjuste(index, it)) },
                onAlterarData = { onAction(EditarCargoAction.AlterarDataAjuste(index, it)) },
                onAlterarPercentual = { onAction(EditarCargoAction.AlterarPercentualAjuste(index, it)) },
                onAlterarValor = { onAction(EditarCargoAction.AlterarValorAjuste(index, it)) },
                onRemover = { onAction(EditarCargoAction.RemoverAjuste(index)) },
            )
        }

        // Botão secundário no rodapé do cartão; o menu lista os tipos de ajuste.
        Column {
            BotaoSecundario(
                texto = stringResource(R.string.config_adicionar_reajuste_ou_premiacao),
                icone = IconesApp.Adicionar,
                onClick = { menuAberto = true },
                modifier = Modifier.fillMaxWidth(),
            )
            DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                TipoAjusteSalarial.entries.forEach { tipo ->
                    DropdownMenuItem(
                        text = { Text(stringResource(tipo.rotuloRes())) },
                        onClick = {
                            menuAberto = false
                            onAction(EditarCargoAction.AdicionarAjuste(tipo))
                        },
                    )
                }
            }
        }
    }
}
