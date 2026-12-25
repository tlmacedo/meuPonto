package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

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
                titulo = stringResource(filtroSelecionado.titulo),
                descricao = when (filtroSelecionado) {
                    RevisaoFiltro.PENDENCIAS -> stringResource(R.string.importar_resolva_ou_ignore_esses_pontos)
                    RevisaoFiltro.REVISADOS -> stringResource(R.string.importar_esses_dias_ja_receberam_uma)
                    RevisaoFiltro.AUTOMATICOS -> stringResource(R.string.importar_dias_sem_conflito_ja_validados)
                },
            )
        }

        if (diasFiltrados.isEmpty()) {
            item {
                CartaoNeutroColuna {
                    Text(
                        stringResource(R.string.importar_nada_por_aqui),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.importar_nenhum_dia_se_encaixa_nesse),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
            // Cancelar fica discreto; o único verde da fase é "Concluir importação".
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BotaoPrincipal(
                    texto = stringResource(R.string.importar_concluir_importacao),
                    onClick = onConcluir,
                    enabled = sessao.podeConcluirImportacao,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoTexto(
                    texto = stringResource(R.string.backup_cancelar),
                    onClick = onCancelar,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Cartão neutro em coluna (fundo `surfaceContainerHigh`, borda `outlineVariant`, forma `large`).
 * Com [faixaAviso], desenha uma faixa âmbar (`warning`) à esquerda, sem pintar o cartão inteiro.
 */
@Composable
internal fun CartaoNeutroColuna(
    modifier: Modifier = Modifier,
    faixaAviso: Boolean = false,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            if (faixaAviso) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.appColors.warning),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = conteudo,
            )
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
    CartaoNeutroColuna {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = IconesApp.Pendencias,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(20.dp),
            )
            Text(
                stringResource(R.string.importar_central_de_revisao),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            stringResource(R.string.importar_revise_apenas_o_que_precisa),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Grade neutra de rótulo/valor: uma linha por métrica, separadas por divisores finos.
        Column {
            ResumoMetricCard(stringResource(R.string.importar_dias_no_lote), "${sessao.totalDias}")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ResumoMetricCard(stringResource(R.string.importar_pendencias_abertas_2), "${sessao.pendenciasAbertas}")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ResumoMetricCard(stringResource(R.string.importar_dias_com_pendencia), "$diasComPendencia")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ResumoMetricCard(stringResource(R.string.importar_dias_revisados), "$diasResolvidos")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ResumoMetricCard(stringResource(R.string.importar_dias_automaticos), "$diasAutomaticos")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ResumoMetricCard(stringResource(R.string.importar_pendencias_resolvidas), "${sessao.pendenciasResolvidas}")
        }
    }
}

/** Linha neutra rótulo/valor (mantém o nome por compatibilidade). Com fonte grande, empilha em coluna. */
@Composable
internal fun ResumoMetricCard(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    val estiloRotulo = MaterialTheme.typography.bodyMedium
    val estiloValor = MaterialTheme.typography.titleMedium
    if (fonteGrande) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(titulo, style = estiloRotulo, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = estiloValor, fontWeight = FontWeight.Bold)
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                titulo,
                style = estiloRotulo,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(valor, style = estiloValor, fontWeight = FontWeight.Bold)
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
                label = stringResource(filtro.rotulo),
                contador = contador,
                selected = filtroSelecionado == filtro,
                onClick = { onFiltroSelecionado(filtro) },
            )
        }
    }
}

/** Chip de filtro neutro: selecionado = fundo mais claro e borda Pergaminho; sem cor por status. */
@Composable
internal fun BadgeFilterChip(
    label: String,
    contador: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("$label ($contador)") },
        shape = MaterialTheme.shapes.large,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = acentoSecundario(),
            selectedBorderWidth = 1.5.dp,
        ),
    )
}

internal enum class RevisaoFiltro(
    @param:StringRes val rotulo: Int,
    @param:StringRes val titulo: Int,
) {
    PENDENCIAS(R.string.importar_pendencias, R.string.importar_pendencias_para_resolver),
    REVISADOS(R.string.importar_revisados, R.string.importar_dias_revisados),
    AUTOMATICOS(R.string.importar_automaticos, R.string.importar_dias_automaticos),
}
