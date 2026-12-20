package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPercentual
import br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

/** Cartão de um reajuste ou premiação do cargo, com os campos da família padrão (C-87). */
@OptIn(ExperimentalLayoutApi::class)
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
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (situacao != null) PontoDeNaoSalvo()
                Text(
                    text = "${ajuste.tipo.rotulo} ${index + 1}" + (situacao?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRemover,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remover ${ajuste.tipo.rotulo.lowercase()}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TipoAjusteSalarial.entries.forEach { tipo ->
                    FilterChip(
                        selected = ajuste.tipo == tipo,
                        onClick = { onAlterarTipo(tipo) },
                        label = { Text(tipo.rotulo) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            CampoData(
                data = ajuste.dataAjuste,
                onDataChange = onAlterarData,
                rotulo = "Data",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (ajuste.tipo.alteraSalario) {
                Text(
                    text = "Salário vigente antes: " +
                        MascaraCampo.formatarMoeda(CalculosSalariais.centavosDe(ajuste.baseVigente), localeDosCampos()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Fonte grande (≥ 1,3×): os dois campos não cabem lado a lado em 360dp, então empilham.
                val empilhar = LocalDensity.current.fontScale >= 1.3f
                val campos: @Composable (Modifier, Modifier) -> Unit = { modPercentual, modValor ->
                    CampoPercentual(
                        percentual = ajuste.percentual,
                        onPercentualChange = onAlterarPercentual,
                        rotulo = "Reajuste",
                        modifier = modPercentual
                    )
                    CampoMoeda(
                        centavos = ajuste.valorCentavos,
                        onCentavosChange = onAlterarValor,
                        rotulo = "Valor com ajuste",
                        imeAction = ImeAction.Done,
                        modifier = modValor
                    )
                }
                if (empilhar) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { campos(Modifier.fillMaxWidth(), Modifier.fillMaxWidth()) }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { campos(Modifier.weight(1f), Modifier.weight(1.4f)) }
                }
            } else {
                CampoMoeda(
                    centavos = ajuste.valorCentavos,
                    onCentavosChange = onAlterarValor,
                    rotulo = "Valor da premiação",
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ajuste.divergencia?.let { divergencia ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.appColors.warningContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.appColors.onWarningContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = divergencia.texto(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.appColors.onWarningContainer
                        )
                    }
                }
            }
        }
    }
}

