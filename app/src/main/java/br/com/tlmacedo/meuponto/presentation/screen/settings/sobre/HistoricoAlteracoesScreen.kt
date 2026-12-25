package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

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
                title = stringResource(R.string.config_historico_de_alteracoes),
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { padding ->
        HistoricoAlteracoesConteudo(
            versoes = HistoricoAlteracoesData.versoes,
            onNavigateToGuiaRecurso = onNavigateToGuiaRecurso,
            modifier = Modifier.padding(padding)
        )
    }
}

/**
 * Lista de versões em seções recolhíveis dentro de um só cartão (sem Hilt, reaproveitada pelas capturas).
 *
 * A versão mais recente começa aberta; várias podem ficar abertas ao mesmo tempo (decisão 8 do G4).
 * [versoesAbertasIniciais] só existe para o teste escolher o estado inicial.
 */
@Composable
internal fun HistoricoAlteracoesConteudo(
    versoes: List<VersaoHistorico>,
    onNavigateToGuiaRecurso: (recursoId: String) -> Unit,
    modifier: Modifier = Modifier,
    versoesAbertasIniciais: Set<String> = versoes.take(1).map { it.versionName }.toSet()
) {
    // Conjunto de versões abertas; sobrevive à rotação (LinkedHashSet é Serializable).
    var abertas by rememberSaveable { mutableStateOf(versoesAbertasIniciais) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                versoes.forEachIndexed { indice, versao ->
                    if (indice > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    val aberta = versao.versionName in abertas
                    SecaoVersao(
                        versao = versao,
                        aberta = aberta,
                        onAlternar = {
                            abertas = if (aberta) abertas - versao.versionName else abertas + versao.versionName
                        },
                        onNavigateToGuiaRecurso = onNavigateToGuiaRecurso
                    )
                }
            }
        }
    }
}

@Composable
private fun SecaoVersao(
    versao: VersaoHistorico,
    aberta: Boolean,
    onAlternar: () -> Unit,
    onNavigateToGuiaRecurso: (recursoId: String) -> Unit
) {
    val total = versao.notas.size
    val resumo = pluralStringResource(R.plurals.config_data_e_notas, formaPlural(total), versao.data, total)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = IconesApp.Historico,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.config_versao, versao.versionName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = resumo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (aberta) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = stringResource(if (aberta) R.string.config_recolher_versao else R.string.config_expandir_versao),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        if (aberta) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                versao.notas.forEach { nota ->
                    NotaVersaoRow(nota = nota, onNavigateToGuiaRecurso = onNavigateToGuiaRecurso)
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
    // Nota com guia: texto principal em peso médio e seta de acento; as demais, texto secundário.
    val corTexto =
        if (temGuia) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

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
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                imageVector = IconesApp.Seguir,
                contentDescription = stringResource(R.string.config_ver_guia_de_recursos),
                tint = acentoSecundario(),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(16.dp)
            )
        }
    }
}
