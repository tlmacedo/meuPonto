// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeBuscaDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.screen.home.search.DiaSearchResult
import br.com.tlmacedo.meuponto.presentation.screen.home.search.HomeDaySearchContentState
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * CHM-20260808-DEC2531B: preview leve de um dia vizinho, exibido nas páginas adjacentes do
 * carrossel enquanto o usuário arrasta na Home. Não interativo (sem edição/registro de ponto) —
 * é só uma prévia; a página só vira o [HomeContent] completo depois que o gesto assenta e o dia
 * passa a ser oficialmente o [HomeUiState.dataSelecionada].
 */
@Composable
internal fun HomeDiaPreviewContent(
    data: LocalDate,
    carregarPreview: suspend (LocalDate) -> DiaPreviewUiState,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val preview by produceState(initialValue = DiaPreviewUiState(data = data), key1 = data) {
        value = carregarPreview(data)
    }
    val dataFormatada = remember(data) {
        data.format(DateTimeFormatter.ofPattern("EEEE, dd/MM", Locale.forLanguageTag("pt-BR")))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptive.screenHorizontalPadding, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dataFormatada.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    preview.carregando -> CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    preview.isFeriado -> Text(stringResource(R.string.home_feriado), style = MaterialTheme.typography.bodyLarge)
                    preview.tipoAusencia != null -> Text(
                        stringResource(preview.tipoAusencia!!.rotuloRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )

                    !preview.temPontos -> Text(
                        stringResource(R.string.home_sem_pontos_registrados),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    else -> {
                        Text(
                            stringResource(
                                R.string.home_trabalhado, preview.horasTrabalhadasMinutos.minutosParaHoraMinuto()
                            ),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.home_saldo, preview.saldoDiaMinutos.minutosParaSaldoFormatado()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeDaySearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    ThemedOutlinedSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Folha)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = IconesApp.Anterior,
                    contentDescription = stringResource(R.string.home_fechar_pesquisa),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconesApp.Buscar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                Text(
                                    text = stringResource(R.string.home_pesquisar_pontos_comentarios_e_dias),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    }
                }
            )

            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = IconesApp.Fechar,
                        contentDescription = stringResource(R.string.home_limpar_pesquisa),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeDaySearchContent(
    query: String,
    state: HomeDaySearchContentState,
    onRetry: () -> Unit,
    onResultClick: (DiaSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = adaptive.screenHorizontalPadding,
            vertical = adaptive.screenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing)
    ) {
        when {
            state.isLoading -> item(key = "search-loading") {
                HomeDaySearchMessage(
                    title = stringResource(R.string.home_preparando_pesquisa),
                    description = stringResource(R.string.home_lendo_o_historico_do_emprego_e),
                    showProgress = true
                )
            }

            state.error != null -> item(key = "search-error") {
                HomeDaySearchMessage(
                    title = stringResource(R.string.home_nao_foi_possivel_pesquisar),
                    description = state.error,
                    actionLabel = stringResource(R.string.home_tentar_novamente),
                    onAction = onRetry
                )
            }

            query.isBlank() -> item(key = "search-start") {
                HomeDaySearchMessage(
                    title = stringResource(R.string.home_pesquise_nos_registros_por_dia),
                    description = stringResource(R.string.home_busque_por_data_horario_comentario_inconsistencia)
                )
            }

            state.results.isEmpty() -> item(key = "search-empty") {
                HomeDaySearchMessage(
                    title = stringResource(R.string.home_nenhum_resultado),
                    description = stringResource(R.string.home_nao_encontrei_registros_para_tente_uma, query.trim())
                )
            }

            else -> {
                item(key = "search-summary") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.home_resultados),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pluralStringResource(
                        R.plurals.home_resultados_para,
                        formaPlural(state.results.size),
                        state.results.size,
                        query.trim()
                    ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(
                    items = state.results,
                    key = { it.id }
                ) { result ->
                    HomeDaySearchResultRow(result = result, onClick = { onResultClick(result) })
                }
            }
        }
    }
}

@Composable
private fun HomeDaySearchMessage(
    title: String,
    description: String,
    showProgress: Boolean = false,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Folha)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showProgress) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            } else {
                Icon(
                    imageVector = IconesApp.Buscar,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            actionLabel?.let { label ->
                TextButton(onClick = onAction) { Text(label) }
            }
        }
    }
}

@Composable
private fun HomeDaySearchResultRow(
    result: DiaSearchResult,
    onClick: () -> Unit
) {
    ThemedOutlinedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button),
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        accentColor = acentoSecundario()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.data.format(DateFormatters.DATA),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = result.origem?.let { "${stringResource(result.category.label)} • $it" }
                        ?: stringResource(result.category.label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = acentoSecundario()
                )
            }
            Text(
                text = result.value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
