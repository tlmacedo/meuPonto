package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoData
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Folha de filtros: só a moldura (ModalBottomSheet); o conteúdo vive em [ChamadoFiltroConteudo] (capturável). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChamadoFilterBottomSheet(
    filtros: ChamadoListFiltros,
    onDismiss: () -> Unit,
    onApply: (ChamadoListFiltros) -> Unit,
    onClear: () -> Unit
) {
    var draft by remember(filtros) { mutableStateOf(filtros) }

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ChamadoFiltroConteudo(
            draft = draft,
            onDraftChange = { draft = it },
            onClose = onDismiss,
            onClear = onClear,
            onApply = { onApply(draft) },
        )
    }
}

/**
 * Conteúdo da folha de filtros (sem o ModalBottomSheet): ordenação em dois campos de seleção, chips de
 * multisseleção com contorno + check, período personalizado em campos de data e "Aplicar" como único verde.
 * Regras de filtro e ordenação inalteradas: só muda a apresentação.
 */
@Composable
internal fun ChamadoFiltroConteudo(
    draft: ChamadoListFiltros,
    onDraftChange: (ChamadoListFiltros) -> Unit,
    onClose: () -> Unit,
    onClear: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fonteGrande = LocalDensity.current.fontScale > 1.3f
    val divisor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Filtros",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Refine a lista de chamados sem sair da tela.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = IconesApp.Fechar,
                    contentDescription = "Fechar filtros",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        HorizontalDivider(color = divisor, thickness = DividerDefaults.Thickness)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SecaoOrdenacao(draft, onDraftChange)
            SecaoStatus(draft, onDraftChange)
            SecaoPeriodo(draft, onDraftChange, fonteGrande)
            SecaoCategoria(draft, onDraftChange)
            SecaoPrioridade(draft, onDraftChange)
        }

        HorizontalDivider(color = divisor, thickness = DividerDefaults.Thickness)

        // Fonte grande: botões empilhados (Aplicar primeiro) para o rótulo não quebrar no meio da palavra.
        if (fonteGrande) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BotaoPrincipal("Aplicar", onApply, Modifier.fillMaxWidth())
                BotaoSecundario("Limpar", onClear, Modifier.fillMaxWidth(), enabled = draft.podeLimpar)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotaoSecundario("Limpar", onClear, Modifier.weight(0.42f), enabled = draft.podeLimpar)
                BotaoPrincipal("Aplicar", onApply, Modifier.weight(0.58f))
            }
        }
    }
}

@Composable
private fun SecaoOrdenacao(draft: ChamadoListFiltros, onDraftChange: (ChamadoListFiltros) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Ordenar por",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Escolha sempre um campo e uma direção.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val campos = OrdenacaoCampoChamado.entries
        CampoOpcoesChamado(
            rotulo = "Campo",
            valorExibido = draft.ordenacao.campo.label,
            opcoes = campos.map { it.label },
            onEscolher = { onDraftChange(draft.copy(ordenacao = draft.ordenacao.comCampo(campos[it]))) },
        )
        val direcoes = OrdenacaoDirecaoChamado.entries
        CampoOpcoesChamado(
            rotulo = "Direção",
            valorExibido = draft.ordenacao.direcao.label,
            opcoes = direcoes.map { it.label },
            onEscolher = { onDraftChange(draft.copy(ordenacao = draft.ordenacao.comDirecao(direcoes[it]))) },
        )
    }
}

@Composable
private fun SecaoStatus(draft: ChamadoListFiltros, onDraftChange: (ChamadoListFiltros) -> Unit) {
    GrupoChipsChamado(titulo = "Status", subtitulo = "Selecione um ou mais status.") {
        ChamadoStatusFiltro.entries.forEach { filtro ->
            ChipFiltroChamado(
                selecionado = draft.status.contains(filtro),
                texto = filtro.label,
                onClick = { onDraftChange(draft.copy(status = alternarStatusChamadoFiltro(draft.status, filtro))) }
            )
        }
    }
}

@Composable
private fun SecaoPeriodo(
    draft: ChamadoListFiltros,
    onDraftChange: (ChamadoListFiltros) -> Unit,
    fonteGrande: Boolean,
) {
    GrupoChipsChamado(
        titulo = "Período",
        conteudoExtra = if (draft.periodo == ChamadoPeriodoFiltro.PERSONALIZADO) {
            {
                // Cada ponta pode ficar aberta (o CampoPeriodo exige início e fim juntos), como na Auditoria.
                val inicial = draft.dataInicial
                val final = draft.dataFinal
                if (fonteGrande) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoData(
                            data = inicial,
                            onDataChange = { onDraftChange(draft.copy(dataInicial = it, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) },
                            rotulo = "Inicial",
                            maximo = final,
                            onLimpar = if (inicial != null) {
                                { onDraftChange(draft.copy(dataInicial = null, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CampoData(
                            data = final,
                            onDataChange = { onDraftChange(draft.copy(dataFinal = it, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) },
                            rotulo = "Final",
                            minimo = inicial,
                            onLimpar = if (final != null) {
                                { onDraftChange(draft.copy(dataFinal = null, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Em Row o weight precisa vir do RowScope: cada campo ocupa metade.
                        CampoData(
                            data = inicial,
                            onDataChange = { onDraftChange(draft.copy(dataInicial = it, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) },
                            rotulo = "Inicial",
                            maximo = final,
                            onLimpar = if (inicial != null) {
                                { onDraftChange(draft.copy(dataInicial = null, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) }
                            } else null,
                            modifier = Modifier.weight(1f),
                        )
                        CampoData(
                            data = final,
                            onDataChange = { onDraftChange(draft.copy(dataFinal = it, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) },
                            rotulo = "Final",
                            minimo = inicial,
                            onLimpar = if (final != null) {
                                { onDraftChange(draft.copy(dataFinal = null, periodo = ChamadoPeriodoFiltro.PERSONALIZADO)) }
                            } else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else null
    ) {
        ChamadoPeriodoFiltro.entries.forEach { filtro ->
            ChipFiltroChamado(
                selecionado = draft.periodo == filtro,
                texto = filtro.label,
                onClick = { onDraftChange(draft.copy(periodo = filtro)) }
            )
        }
    }
}

@Composable
private fun SecaoCategoria(draft: ChamadoListFiltros, onDraftChange: (ChamadoListFiltros) -> Unit) {
    GrupoChipsChamado(titulo = "Categoria", subtitulo = "Selecione uma ou mais categorias.") {
        ChipFiltroChamado(
            selecionado = draft.categorias.isEmpty(),
            texto = "Todas categorias",
            onClick = { onDraftChange(draft.copy(categorias = emptySet())) }
        )
        CategoriaChamado.entries.forEach { categoria ->
            ChipFiltroChamado(
                selecionado = draft.categorias.contains(categoria),
                texto = categoria.label,
                onClick = {
                    onDraftChange(draft.copy(categorias = alternarCategoriaChamadoFiltro(draft.categorias, categoria)))
                }
            )
        }
    }
}

@Composable
private fun SecaoPrioridade(draft: ChamadoListFiltros, onDraftChange: (ChamadoListFiltros) -> Unit) {
    GrupoChipsChamado(titulo = "Prioridade", subtitulo = "Selecione uma ou mais prioridades.") {
        ChipFiltroChamado(
            selecionado = draft.prioridades.isEmpty(),
            texto = "Todas prioridades",
            onClick = { onDraftChange(draft.copy(prioridades = emptySet())) }
        )
        PrioridadeChamado.entries.forEach { prioridade ->
            ChipFiltroChamado(
                selecionado = draft.prioridades.contains(prioridade),
                texto = prioridade.label,
                onClick = {
                    onDraftChange(draft.copy(prioridades = alternarPrioridadeChamadoFiltro(draft.prioridades, prioridade)))
                }
            )
        }
    }
}
