// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/relatorios/RelatoriosConteudo.kt
package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarRelatorioMensalUseCase.TipoRelatorio
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FormatoMes: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

/**
 * Conteúdo da tela de relatórios (Espelho de Ponto), sem Hilt nem launchers: o cartão do tipo (seletor neutro,
 * descrição e competência) e o cartão de formatos com duas linhas. Só visual; as ações chegam por callback.
 */
@Composable
internal fun RelatoriosConteudo(
    uiState: RelatoriosUiState,
    onTipoSelecionado: (TipoRelatorio) -> Unit,
    onMesAnterior: () -> Unit,
    onMesSeguinte: () -> Unit,
    onExportarPdf: () -> Unit,
    onExportarCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CartaoRelatorio {
            CabecalhoCartao(IconesApp.Documento, "Tipo de relatório")
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeletorNeutro(
                    opcoes = listOf(TipoRelatorio.PERIODO_RH, TipoRelatorio.CICLO_BANCO_HORAS),
                    selecionada = uiState.tipoRelatorio,
                    rotuloDaOpcao = { if (it == TipoRelatorio.PERIODO_RH) "Período RH" else "Ciclo" },
                    onSelecionar = onTipoSelecionado,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (uiState.isPeriodoRhSelecionado) {
                        "Gera por competência usando a data de fechamento do RH."
                    } else {
                        "Gera pelo ciclo atual do banco de horas."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (uiState.isPeriodoRhSelecionado) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        text = "Competência",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SetaMes(IconesApp.Anterior, "Mês anterior", onMesAnterior)
                        Text(
                            text = uiState.mesSelecionado.format(FormatoMes).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        SetaMes(IconesApp.Avancar, "Próximo mês", onMesSeguinte)
                    }
                }
            } else {
                // Ciclo: linha informativa neutra (ícone de info), sem cor de aviso nem de status.
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        IconesApp.Informacao, contentDescription = null,
                        tint = acentoSecundario(), modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Ciclo atual do banco de horas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "O período será calculado pela configuração vigente do emprego. O relatório vai até hoje quando o ciclo ainda estiver aberto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        CartaoRelatorio {
            CabecalhoCartao(IconesApp.ExportarArquivo, "Formatos disponíveis")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaFormato(
                icone = IconesApp.EspelhoPonto,
                titulo = "Espelho de Ponto (PDF)",
                descricao = "Inclui real, considerado, abono, total considerado e saldo.",
                exportando = uiState.isExportandoPdf,
                // A outra linha fica a 40% e sem toque enquanto uma exportação roda.
                desabilitada = uiState.isExportando && !uiState.isExportandoPdf,
                onClick = onExportarPdf
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaFormato(
                icone = IconesApp.Documento,
                titulo = "Exportar CSV",
                descricao = "Ideal para conferir a contabilidade no Excel ou Planilhas Google.",
                exportando = uiState.isExportandoCsv,
                desabilitada = uiState.isExportando && !uiState.isExportandoCsv,
                onClick = onExportarCsv
            )
        }
    }
}

/** Cartão neutro (superfície elevada com borda fina), padrão do app. */
@Composable
private fun CartaoRelatorio(conteudo: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column { conteudo() }
    }
}

@Composable
private fun CabecalhoCartao(icone: ImageVector, titulo: String) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SetaMes(icone: ImageVector, descricao: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icone, contentDescription = descricao, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
    }
}

/**
 * Linha de formato: ícone em círculo neutro, título e descrição, e à direita o ícone de exportar ou o spinner.
 * Em fonte grande o texto continua ocupando a largura restante (nunca letra por letra).
 */
@Composable
private fun LinhaFormato(
    icone: ImageVector,
    titulo: String,
    descricao: String,
    exportando: Boolean,
    desabilitada: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (desabilitada) 0.4f else 1f)
            .clickable(enabled = !desabilitada && !exportando, role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        if (exportando) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = acentoSecundario()
            )
        } else {
            Icon(
                IconesApp.ExportarArquivo, contentDescription = null,
                tint = acentoSecundario(), modifier = Modifier.size(22.dp)
            )
        }
    }
}
