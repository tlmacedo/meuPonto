package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPercentual
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.form.AvisoNeutro
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import java.time.LocalDate
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Bloco de um reajuste ou premiação do cargo, com os campos da família padrão (C-87). Fica dentro do cartão
 * "Reajustes e premiações" (sem cartão próprio); o tipo é escolhido por [CampoSelecao] porque 4 opções não cabem
 * num seletor segmentado a 360dp.
 */
@Composable
internal fun AjusteFormCard(
    index: Int,
    ajuste: AjusteFormItem,
    /** "novo" ou "alterado" em relação ao salvo; nulo se igual (padrão de salvar, C-92). */
    situacao: String? = null,
    onAlterarTipo: (TipoAjusteSalarial) -> Unit,
    onAlterarData: (LocalDate) -> Unit,
    onAlterarPercentual: (Double?) -> Unit,
    onAlterarValor: (Long?) -> Unit,
    onRemover: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (situacao != null) PontoDeNaoSalvo()
            Text(
                text = "${stringResource(ajuste.tipo.rotuloRes())} ${index + 1}" + (situacao?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRemover) {
                Icon(
                    imageVector = IconesApp.Lixeira,
                    contentDescription = stringResource(R.string.config_remover, stringResource(ajuste.tipo.rotuloRes()).lowercase()),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        var menuTipo by remember { mutableStateOf(false) }
        Box {
            CampoSelecao(
                valorExibido = stringResource(ajuste.tipo.rotuloRes()),
                onClick = { menuTipo = true },
                rotulo = stringResource(R.string.config_tipo),
                modifier = Modifier.fillMaxWidth()
            )
            DropdownMenu(expanded = menuTipo, onDismissRequest = { menuTipo = false }) {
                TipoAjusteSalarial.entries.forEach { tipo ->
                    DropdownMenuItem(
                        text = { Text(stringResource(tipo.rotuloRes())) },
                        onClick = {
                            menuTipo = false
                            onAlterarTipo(tipo)
                        }
                    )
                }
            }
        }

        CampoData(
            data = ajuste.dataAjuste,
            onDataChange = onAlterarData,
            rotulo = stringResource(R.string.config_data),
            modifier = Modifier.fillMaxWidth()
        )

        if (ajuste.tipo.alteraSalario) {
            AvisoNeutro(
                icone = IconesApp.Informacao,
                texto = stringResource(R.string.config_salario_vigente_antes) +
                    MascaraCampo.formatarMoeda(CalculosSalariais.centavosDe(ajuste.baseVigente), localeDosCampos()),
            )
            // Fonte grande (≥ 1,3×): os dois campos não cabem lado a lado em 360dp, então empilham.
            val empilhar = LocalDensity.current.fontScale >= 1.3f
            val campos: @Composable (Modifier, Modifier) -> Unit = { modPercentual, modValor ->
                CampoPercentual(
                    percentual = ajuste.percentual,
                    onPercentualChange = onAlterarPercentual,
                    rotulo = stringResource(R.string.config_reajuste),
                    modifier = modPercentual
                )
                CampoMoeda(
                    centavos = ajuste.valorCentavos,
                    onCentavosChange = onAlterarValor,
                    rotulo = stringResource(R.string.config_valor_com_ajuste),
                    imeAction = ImeAction.Done,
                    modifier = modValor
                )
            }
            if (empilhar) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    campos(Modifier.fillMaxWidth(), Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    campos(Modifier.weight(1f), Modifier.weight(1.4f))
                }
            }
        } else {
            CampoMoeda(
                centavos = ajuste.valorCentavos,
                onCentavosChange = onAlterarValor,
                rotulo = stringResource(R.string.config_valor_da_premiacao),
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ajuste.divergencia?.let { FaixaDeAviso(it.texto(LocalContext.current.resources)) }
    }
}
