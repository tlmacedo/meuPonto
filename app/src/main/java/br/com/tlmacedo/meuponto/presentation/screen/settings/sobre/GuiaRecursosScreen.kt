package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight

/**
 * Tela "Guia de Recursos": exemplos visuais, com capturas de tela reais do app,
 * de como usar cada funcionalidade — caminho até a configuração e o resultado de cada opção.
 *
 * Conteúdo vem de [GuiaRecursosData].
 *
 * @param recursoIdParaDestacar quando informado (ex.: vindo de um link no Histórico de
 *   alterações), a tela rola até o [GuiaRecurso] com esse [GuiaRecurso.id] e o destaca
 *   brevemente — mesmo padrão de destaque usado na busca de configurações.
 *
 * @author Thiago
 * @since 1.2.31
 */
@Composable
fun GuiaRecursosScreen(
    onNavigateBack: () -> Unit,
    recursoIdParaDestacar: String? = null,
    modifier: Modifier = Modifier,
    viewModel: SobreViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val highlightedRecursoId = rememberSearchTargetHighlight(recursoIdParaDestacar)

    LaunchedEffect(recursoIdParaDestacar) {
        val index = GuiaRecursosData.recursos.indexOfFirst { it.id == recursoIdParaDestacar }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Guia de Recursos",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            items(GuiaRecursosData.recursos, key = { it.id }) { recurso ->
                GuiaRecursoCard(
                    recurso = recurso,
                    modifier = Modifier.searchTargetHighlight(
                        active = highlightedRecursoId == recurso.id,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun GuiaRecursoCard(
    recurso: GuiaRecurso,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = recurso.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = recurso.descricao,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            GuiaPassosPager(recurso.passos)
        }
    }
}

@Composable
private fun GuiaPassosPager(
    passos: List<GuiaPasso>,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState { passos.size }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { pagina ->
            val passo = passos[pagina]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(passo.imagem),
                    contentDescription = passo.legenda,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 16.5f)
                        .clip(MaterialTheme.shapes.large)
                )
                Text(
                    text = passo.legenda,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(passos.size) { indice ->
                val selecionado = indice == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selecionado) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (selecionado) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                )
            }
        }
    }
}
