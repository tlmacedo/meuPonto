package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow

@Composable
internal fun TelaRevisao(
    uiState: ImportarPontoFacilUiState,
    pendenciaSelecionada: PendenciaImportacaoAssistidaPontoFacil?,
    onAbrirPendencia: (java.time.LocalDate, String) -> Unit,
    onFecharPendencia: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
    onConcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    val sessao = uiState.sessaoAssistida ?: return
    val dias = sessao.dias.sortedByDescending { it.data }
    val diasComPendencia = dias.filter { it.temPendenciaAberta }
    val diasResolvidos = dias.filter { !it.temPendenciaAberta && it.decisoes.isNotEmpty() }
    val diasAutomaticos = dias.filter { !it.temPendenciaAberta && it.decisoes.isEmpty() }
    var filtroSelecionado by rememberSaveable(sessao.id) {
        mutableStateOf(RevisaoFiltro.PENDENCIAS)
    }

    // Se o filtro atual ficar vazio por causa de uma resolução, e houver pendências em outros filtros,
    // não mudamos automaticamente para não confundir o usuário, mas o filtro de Pendências
    // agora está mais robusto: um dia só sai dele quando TODAS as pendências do dia forem resolvidas.

    if (pendenciaSelecionada != null) {
        ResolucaoPendenciaSheet(
            sessao = sessao,
            pendencia = pendenciaSelecionada,
            onDismiss = onFecharPendencia,
            onAplicarDecisao = onAplicarDecisao,
        )
    }

    val diasFiltrados = when (filtroSelecionado) {
        RevisaoFiltro.PENDENCIAS -> diasComPendencia
        RevisaoFiltro.REVISADOS -> diasResolvidos
        RevisaoFiltro.AUTOMATICOS -> diasAutomaticos
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            ResumoRevisaoCard(
                sessao = sessao,
                diasComPendencia = diasComPendencia.size,
                diasResolvidos = diasResolvidos.size,
                diasAutomaticos = diasAutomaticos.size,
            )
        }
        item {
            RevisaoFiltroRow(
                filtroSelecionado = filtroSelecionado,
                diasComPendencia = diasComPendencia.size,
                diasResolvidos = diasResolvidos.size,
                diasAutomaticos = diasAutomaticos.size,
                onFiltroSelecionado = { filtroSelecionado = it },
            )
        }

        item {
            SecaoTitulo(
                titulo = filtroSelecionado.titulo,
                descricao = when (filtroSelecionado) {
                    RevisaoFiltro.PENDENCIAS -> "Resolva ou ignore esses pontos para liberar a importação final."
                    RevisaoFiltro.REVISADOS -> "Esses dias já receberam uma decisão manual e estão prontos para seguir."
                    RevisaoFiltro.AUTOMATICOS -> "Dias sem conflito, já validados para importação automática."
                },
            )
        }

        if (diasFiltrados.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Nada por aqui",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Nenhum dia se encaixa nesse filtro no momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(diasFiltrados) { dia ->
                DiaRevisaoCard(
                    dia = dia,
                    onAbrirPendencia = onAbrirPendencia,
                    destaquePendencia = filtroSelecionado == RevisaoFiltro.PENDENCIAS && dia.temPendenciaAberta,
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCancelar,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = onConcluir,
                    enabled = sessao.podeConcluirImportacao,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Concluir importação")
                }
            }
        }
    }
}

@Composable
internal fun ResumoRevisaoCard(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    diasComPendencia: Int,
    diasResolvidos: Int,
    diasAutomaticos: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Central de revisão",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Revise apenas o que precisa de intervenção. Nada é gravado no app antes de concluir a importação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias no lote", "${sessao.totalDias}", Modifier.weight(1f))
                    ResumoMetricCard(
                        "Pendências abertas",
                        "${sessao.pendenciasAbertas}",
                        Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias com pendência", "$diasComPendencia", Modifier.weight(1f))
                    ResumoMetricCard("Dias revisados", "$diasResolvidos", Modifier.weight(1f))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias automáticos", "$diasAutomaticos", Modifier.weight(1f))
                    ResumoMetricCard(
                        "Pendências resolvidas",
                        "${sessao.pendenciasResolvidas}",
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ResumoMetricCard(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CardDefaults.shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun RevisaoFiltroRow(
    filtroSelecionado: RevisaoFiltro,
    diasComPendencia: Int,
    diasResolvidos: Int,
    diasAutomaticos: Int,
    onFiltroSelecionado: (RevisaoFiltro) -> Unit,
) {
    AppFilterChipFlow {
        RevisaoFiltro.entries.forEach { filtro ->
            val contador = when (filtro) {
                RevisaoFiltro.PENDENCIAS -> diasComPendencia
                RevisaoFiltro.REVISADOS -> diasResolvidos
                RevisaoFiltro.AUTOMATICOS -> diasAutomaticos
            }
            BadgeFilterChip(
                label = filtro.rotulo,
                contador = contador,
                selected = filtroSelecionado == filtro,
                onClick = { onFiltroSelecionado(filtro) },
            )
        }
    }
}

@Composable
internal fun BadgeFilterChip(
    label: String,
    contador: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AppFilterChip(
        selected = selected,
        label = "$label ($contador)",
        onClick = onClick,
    )
}

internal enum class RevisaoFiltro(
    val rotulo: String,
    val titulo: String,
) {
    PENDENCIAS("Pendências", "Pendências para resolver"),
    REVISADOS("Revisados", "Dias revisados"),
    AUTOMATICOS("Automáticos", "Dias automáticos"),
}
