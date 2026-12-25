package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Cartão neutro das fases da importação: fundo `surfaceContainerHigh` e borda fina, sem cor por tipo. */
@Composable
internal fun CartaoFaseImportacao(
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = conteudo,
        )
    }
}

/** Título de cartão com ícone em Pergaminho (ou cor própria, como o aviso âmbar). */
@Composable
internal fun TituloCartaoImportacao(
    texto: String,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    corIcone: androidx.compose.ui.graphics.Color = acentoSecundario(),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(22.dp))
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Linha rótulo/valor; com fonte muito grande empilha em coluna para o texto nunca quebrar letra a letra. */
@Composable
internal fun LinhaDadoImportacao(rotulo: String, valor: String) {
    val empilhar = LocalDensity.current.fontScale > 1.3f
    if (empilhar) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                rotulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                valor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun TelaPreview(
    uiState: ImportarPontoFacilUiState,
    onAlterarEmprego: (Long) -> Unit,
    onAlterarEstrategia: (EstrategiaConflitoPonto) -> Unit,
    onIniciarRevisao: () -> Unit,
    onCancelar: () -> Unit,
) {
    val preview = uiState.previewInfo ?: return
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { ResumoArquivoCard(preview) }
        item { ResumoAnaliseCard(preview) }
        item { AlertaPendenciasCard(preview) }
        item {
            SeletorEmprego(
                empregos = uiState.empregos,
                empregoSelecionadoId = uiState.empregoSelecionadoId,
                onAlterarEmprego = onAlterarEmprego,
            )
        }
        item {
            SeletorEstrategia(
                estrategia = uiState.estrategia,
                onAlterarEstrategia = onAlterarEstrategia,
            )
        }
        item {
            AcoesPreview(
                iniciarHabilitado = uiState.empregoSelecionadoId != null,
                onIniciarRevisao = onIniciarRevisao,
                onCancelar = onCancelar,
            )
        }
    }
}

/** "Cancelar" e "Iniciar revisão" (o único botão principal da fase); em fonte grande, um sob o outro. */
@Composable
internal fun AcoesPreview(
    iniciarHabilitado: Boolean,
    onIniciarRevisao: () -> Unit,
    onCancelar: () -> Unit,
) {
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BotaoPrincipal(
                texto = stringResource(R.string.importar_iniciar_revisao),
                onClick = onIniciarRevisao,
                enabled = iniciarHabilitado,
                modifier = Modifier.fillMaxWidth(),
            )
            BotaoSecundario(texto = stringResource(R.string.backup_cancelar), onClick = onCancelar, modifier = Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            BotaoSecundario(texto = stringResource(R.string.backup_cancelar), onClick = onCancelar, modifier = Modifier.weight(1f))
            BotaoPrincipal(
                texto = stringResource(R.string.importar_iniciar_revisao),
                onClick = onIniciarRevisao,
                enabled = iniciarHabilitado,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun ResumoArquivoCard(preview: PreviewInfo) {
    CartaoFaseImportacao {
        TituloCartaoImportacao(stringResource(R.string.importar_arquivo_reconhecido), IconesApp.ImportarArquivo)
        LinhaDadoImportacao(stringResource(R.string.importar_app_de_origem), preview.appOrigem)
        LinhaDadoImportacao(stringResource(R.string.importar_gerado_em_2), preview.geradoEm)
        LinhaDadoImportacao(stringResource(R.string.importar_periodo_2), preview.periodoFormatado)
    }
}

@Composable
internal fun ResumoAnaliseCard(preview: PreviewInfo) {
    CartaoFaseImportacao {
        TituloCartaoImportacao(stringResource(R.string.importar_resumo_da_analise), IconesApp.UsarItem)
        LinhaDadoImportacao(stringResource(R.string.importar_dias_encontrados), "${preview.diasEncontrados}")
        LinhaDadoImportacao(stringResource(R.string.importar_dias_com_batidas), "${preview.diasComBatidas}")
        LinhaDadoImportacao(stringResource(R.string.importar_batidas_encontradas), "${preview.pontosEncontrados}")
        LinhaDadoImportacao(stringResource(R.string.importar_ausencias_reconhecidas), "${preview.ausenciasImportaveis}")
        LinhaDadoImportacao(stringResource(R.string.importar_pendencias), "${preview.pendencias}")
    }
}

/** Aviso de pendências: cartão neutro com ícone e título em âmbar (warning), nunca verde. */
@Composable
internal fun AlertaPendenciasCard(preview: PreviewInfo) {
    CartaoFaseImportacao {
        TituloCartaoImportacao(stringResource(R.string.importar_pendencias_para_revisao), IconesApp.Alerta, MaterialTheme.appColors.warning)
        Text(
            stringResource(R.string.importar_a_importacao_final_so_sera),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (preview.pendenciasBancoZerado > 0) LinhaDadoImportacao(stringResource(R.string.importar_banco_zerado), "${preview.pendenciasBancoZerado}")
        if (preview.pendenciasAjusteManual > 0) LinhaDadoImportacao(stringResource(R.string.importar_ajustes_manuais), "${preview.pendenciasAjusteManual}")
        if (preview.pendenciasBatidaImpar > 0) LinhaDadoImportacao(stringResource(R.string.importar_batidas_impares), "${preview.pendenciasBatidaImpar}")
    }
}

@Composable
internal fun SeletorEmprego(
    empregos: List<Emprego>,
    empregoSelecionadoId: Long?,
    onAlterarEmprego: (Long) -> Unit,
) {
    if (empregos.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val empregoAtual = empregos.find { it.id == empregoSelecionadoId }
    Box(modifier = Modifier.fillMaxWidth()) {
        CampoSelecao(
            valorExibido = empregoAtual?.let { it.apelido ?: it.nome },
            onClick = { expanded = true },
            rotulo = stringResource(R.string.importar_importar_para_o_emprego),
            dica = stringResource(R.string.importar_selecionar_emprego),
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            empregos.forEach { emprego ->
                DropdownMenuItem(
                    text = { Text(emprego.apelido ?: emprego.nome) },
                    onClick = {
                        onAlterarEmprego(emprego.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun SeletorEstrategia(
    estrategia: EstrategiaConflitoPonto,
    onAlterarEstrategia: (EstrategiaConflitoPonto) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        CampoSelecao(
            valorExibido = when (estrategia) {
                EstrategiaConflitoPonto.MANTER_ADICIONANDO -> stringResource(R.string.importar_manter_dados_atuais_e_adicionar)
                EstrategiaConflitoPonto.SOBRESCREVER_DIA -> stringResource(R.string.importar_sobrescrever_registros_do_dia)
            },
            onClick = { expanded = true },
            rotulo = stringResource(R.string.importar_tipo_de_importacao),
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.importar_manter_dados_atuais_e_adicionar)) },
                onClick = {
                    onAlterarEstrategia(EstrategiaConflitoPonto.MANTER_ADICIONANDO)
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.importar_sobrescrever_registros_do_dia)) },
                onClick = {
                    onAlterarEstrategia(EstrategiaConflitoPonto.SOBRESCREVER_DIA)
                    expanded = false
                },
            )
        }
    }
}
