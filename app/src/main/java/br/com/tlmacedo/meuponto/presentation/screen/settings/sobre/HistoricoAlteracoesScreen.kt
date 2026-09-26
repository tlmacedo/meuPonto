package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold

/**
 * Tela "Histórico de alterações": lista as novidades e correções de cada versão publicada.
 *
 * Conteúdo vem de [HistoricoAlteracoesData], mantido manualmente a cada release. Notas com
 * [NotaVersao.guiaRecursoId] são clicáveis e abrem o guia correspondente em [GuiaRecursosScreen].
 *
 * @author Thiago
 * @since 1.2.31
 */
@Composable
fun HistoricoAlteracoesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGuiaRecurso: (recursoId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SobreViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Histórico de alterações",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(HistoricoAlteracoesData.versoes) { versao ->
                VersaoHistoricoCard(
                    versao = versao,
                    onNavigateToGuiaRecurso = onNavigateToGuiaRecurso
                )
            }
        }
    }
}

@Composable
private fun VersaoHistoricoCard(
    versao: VersaoHistorico,
    onNavigateToGuiaRecurso: (recursoId: String) -> Unit,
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Versão ${versao.versionName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = versao.data,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    versao.notas.forEach { nota ->
                        NotaVersaoRow(
                            nota = nota,
                            onNavigateToGuiaRecurso = onNavigateToGuiaRecurso
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotaVersaoRow(
    nota: NotaVersao,
    onNavigateToGuiaRecurso: (recursoId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val temGuia = nota.guiaRecursoId != null
    val corTexto =
        if (temGuia) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .let { base ->
                if (temGuia) {
                    base.clickable(role = Role.Button) { onNavigateToGuiaRecurso(nota.guiaRecursoId!!) }
                } else {
                    base
                }
            }
    ) {
        Text(
            text = "•  ",
            style = MaterialTheme.typography.bodyMedium,
            color = corTexto
        )
        Text(
            text = nota.texto,
            style = MaterialTheme.typography.bodyMedium,
            color = corTexto,
            fontWeight = if (temGuia) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (temGuia) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Ver guia de recursos",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    }
}
