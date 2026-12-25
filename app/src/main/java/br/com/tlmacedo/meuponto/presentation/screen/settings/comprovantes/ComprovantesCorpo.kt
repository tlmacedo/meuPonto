package br.com.tlmacedo.meuponto.presentation.screen.settings.comprovantes

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.util.Locale

/** Rótulo do filtro de associação (mesmas opções do menu antigo, agora num campo de seleção). */
@StringRes
private fun rotuloDoFiltro(filtro: FiltroAssociacao): Int = when (filtro) {
    FiltroAssociacao.TODOS -> R.string.config_todos_os_registros
    FiltroAssociacao.COM_PONTO -> R.string.config_apenas_vinculados
    FiltroAssociacao.SEM_PONTO -> R.string.config_nao_vinculados
}

/**
 * Corpo sem estado da tela (C-80): cartão neutro de filtros (período e associação), total em linha e a grade
 * de miniaturas, ou o vazio. Testável sem Hilt.
 */
@Composable
internal fun ComprovantesCorpo(
    uiState: ComprovantesUiState,
    onPeriodoChange: (java.time.LocalDate, java.time.LocalDate) -> Unit,
    onFiltroChange: (FiltroAssociacao) -> Unit,
    onAlterarPeriodoVazio: () -> Unit,
    onItemClick: (br.com.tlmacedo.meuponto.domain.model.FotoComprovante) -> Unit,
    onItemLongClick: (br.com.tlmacedo.meuponto.domain.model.FotoComprovante) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        CartaoDeFiltros(uiState, onPeriodoChange, onFiltroChange)
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.items.isEmpty() -> Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                VazioDeComprovantes(onAlterarPeriodoVazio)
            }

            else -> ComprovantesGrade(
                items = uiState.items,
                selectedIds = uiState.selectedIds,
                onItemClick = onItemClick,
                onItemLongClick = onItemLongClick,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun CartaoDeFiltros(
    uiState: ComprovantesUiState,
    onPeriodoChange: (java.time.LocalDate, java.time.LocalDate) -> Unit,
    onFiltroChange: (FiltroAssociacao) -> Unit
) {
    val recursos = LocalContext.current.resources
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(IconesApp.Filtro, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(18.dp))
                Text(
                    stringResource(R.string.config_filtros),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CampoPeriodo(
                inicio = uiState.dataInicio,
                fim = uiState.dataFim,
                onPeriodoChange = onPeriodoChange,
                rotulo = stringResource(R.string.config_periodo)
            )
            CampoSelecao(
                valorExibido = stringResource(rotuloDoFiltro(uiState.filtroAssociacao)),
                opcoes = FiltroAssociacao.entries.toList(),
                rotuloDaOpcao = { recursos.getString(rotuloDoFiltro(it)) },
                onSelecionar = onFiltroChange,
                rotulo = stringResource(R.string.config_associacao)
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.config_total), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = stringResource(
                        R.string.config_total_de_fotos,
                        uiState.totalCount,
                        String.format(Locale.forLanguageTag("pt-BR"), "%.2f", uiState.totalSizeMb)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** Vazio em cartão neutro com uma única ação principal. */
@Composable
private fun VazioDeComprovantes(onAlterarPeriodo: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Icon(
                    IconesApp.Imagem, contentDescription = null, tint = acentoSecundario(),
                    modifier = Modifier.padding(12.dp).size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.config_nenhum_comprovante_encontrado),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.config_tente_outro_periodo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
            BotaoPrincipal(texto = stringResource(R.string.config_alterar_periodo), onClick = onAlterarPeriodo)
        }
    }
}
