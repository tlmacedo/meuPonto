package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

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
                title = stringResource(R.string.config_guia_de_recursos),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        GuiaRecursosConteudo(
            recursos = GuiaRecursosData.recursos,
            recursoDestacadoId = highlightedRecursoId,
            listState = listState,
            modifier = Modifier.padding(padding)
        )
    }
}

/**
 * Lista de recursos do guia, sem Hilt e sem Scaffold (reaproveitada pela tela e pelas capturas de teste).
 *
 * [imagemPasso] desenha a captura de cada passo; o padrão usa o drawable real e só o teste o troca.
 */
@Composable
internal fun GuiaRecursosConteudo(
    recursos: List<GuiaRecurso>,
    recursoDestacadoId: String?,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    imagemPasso: @Composable (GuiaPasso, Modifier) -> Unit = { passo, mod -> GuiaImagemPasso(passo, mod) }
) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(recursos, key = { it.id }) { recurso ->
            GuiaRecursoCard(
                recurso = recurso,
                destacado = recursoDestacadoId == recurso.id,
                imagemPasso = imagemPasso
            )
        }
    }
}

@Composable
private fun GuiaImagemPasso(passo: GuiaPasso, modifier: Modifier = Modifier) {
    // As capturas reais ficam como estão (decisão 9): só moldura e proporção são do tema.
    Image(
        painter = painterResource(passo.imagem),
        contentDescription = stringResource(passo.legenda),
        contentScale = ContentScale.FillWidth,
        modifier = modifier
    )
}

@Composable
private fun GuiaRecursoCard(
    recurso: GuiaRecurso,
    destacado: Boolean,
    imagemPasso: @Composable (GuiaPasso, Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    // Destaque temporário (deep-link do Histórico): contorno de 2dp no acento secundário, sem mudar o tamanho.
    val borda = if (destacado) BorderStroke(2.dp, acentoSecundario())
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = borda,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(recurso.titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(recurso.descricao),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            GuiaPassosPager(recurso.passos, imagemPasso)
        }
    }
}

@Composable
private fun GuiaPassosPager(
    passos: List<GuiaPasso>,
    imagemPasso: @Composable (GuiaPasso, Modifier) -> Unit,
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
                imagemPasso(
                    passo,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 16.5f)
                        .clip(MaterialTheme.shapes.large)
                )
                Text(
                    text = stringResource(passo.legenda),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pontos do pager em tom neutro: o ativo em texto principal, os demais em contorno suave.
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
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                )
            }
        }
    }
}
