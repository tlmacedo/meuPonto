package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.screen.chamado.icone
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun ChamadoSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    ThemedOutlinedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                focusManager.clearFocus()
                onClose()
            }) {
                Icon(
                    imageVector = IconesApp.Voltar,
                    contentDescription = stringResource(R.string.chamado_fechar_busca),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(acentoSecundario()),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = IconesApp.Buscar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                Text(
                                    text = stringResource(R.string.chamado_buscar_dica),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    }
                },
            )

            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = IconesApp.Fechar,
                        contentDescription = stringResource(R.string.chamado_limpar_busca),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChamadoSearchContent(
    state: ChamadoListUiState.Success,
    query: String,
    initialScrollIndex: Int,
    initialScrollOffset: Int,
    onQueryChange: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onScrollPositionChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) {
        ChamadoSearchStartState(modifier)
        return
    }

    val listState = rememberLazyListState(initialScrollIndex, initialScrollOffset)
    var previousQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (previousQuery != query) {
            previousQuery = query
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) -> onScrollPositionChange(index, offset) }
    }

    val grupos = state.resultadosBusca.groupBy { it.chamado.status }
        .toSortedMap(compareBy { it.ordinal })

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "search-summary") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = pluralStringResource(
                        R.plurals.chamado_busca_encontrados,
                        formaPlural(state.resultadosBusca.size),
                        state.resultadosBusca.size,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.chamado_busca_disponiveis,
                        formaPlural(state.totalFiltrado),
                        state.totalFiltrado,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.resultadosBusca.isEmpty()) {
            item(key = "search-empty") {
                ChamadoSearchEmptyState(
                    hasFilters = state.filtros.possuiFiltrosAtivos,
                    onClearQuery = { onQueryChange("") },
                    onClearFilters = onClearFilters,
                )
            }
        } else {
            grupos.forEach { (status, resultados) ->
                item(key = "status-${status.name}") {
                    // Grupo por status: ícone do mapa único + texto, sem cor por status.
                    Row(
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = status.icone(),
                            contentDescription = null,
                            tint = acentoSecundario(),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${stringResource(status.rotuloRes())} · ${resultados.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                items(resultados, key = { "search-${it.chamado.id}" }) { resultado ->
                    ChamadoSearchResultCard(resultado, onItemClick)
                }
            }
        }
    }
}

@Composable
internal fun ChamadoSearchStartState(modifier: Modifier = Modifier) {
    EstadoPadraoChamado(
        icone = IconesApp.Buscar,
        titulo = stringResource(R.string.chamado_busca_inicio_titulo),
        mensagem = stringResource(R.string.chamado_busca_inicio_mensagem),
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
    )
}

@Composable
internal fun ChamadoSearchResultCard(
    resultado: ChamadoSearchResult,
    onItemClick: (Long) -> Unit,
) {
    val chamado = resultado.chamado
    CartaoNeutro(onClick = { onItemClick(chamado.id) }) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = chamado.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = chamado.codigoPublico ?: chamado.identificador,
                style = MaterialTheme.typography.labelLarge,
                color = acentoSecundario(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.chamado_busca_resumo_item,
                    stringResource(chamado.categoria.rotuloRes()),
                    stringResource(chamado.prioridade.rotuloRes()),
                    UserDateTimeFormatter.formatDateTime(chamado.atualizadoEm),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.chamado_busca_encontrado_em,
                    resultado.camposEncontrados.map { stringResource(it) }.joinToString(", "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ChamadoSearchEmptyState(
    hasFilters: Boolean,
    onClearQuery: () -> Unit,
    onClearFilters: () -> Unit,
) {
    EstadoPadraoChamado(
        icone = IconesApp.Buscar,
        titulo = stringResource(R.string.chamado_nenhum_encontrado),
        mensagem = stringResource(
            if (hasFilters) R.string.chamado_busca_sem_resultado_filtros else R.string.chamado_busca_outros_termos
        ),
        modifier = Modifier.fillMaxWidth(),
        acao = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BotaoTexto(texto = stringResource(R.string.chamado_limpar_busca), onClick = onClearQuery)
                if (hasFilters) BotaoTexto(texto = stringResource(R.string.chamado_limpar_filtros), onClick = onClearFilters)
            }
        },
    )
}
