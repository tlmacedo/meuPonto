// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaDetalhe.kt
package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes

/** Folha de detalhes do log: cabeçalho com ícone neutro, linhas rótulo/valor em cartão e diff neutro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogDetalhesBottomSheet(log: AuditLog, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formatoDataHora = stringResource(R.string.audit_formato_data_hora)
    val dateTimeFormatter = remember(formatoDataHora) { DateTimeFormatter.ofPattern(formatoDataHora) }
    val logDateTime = remember(log.timestamp) {
        Instant.ofEpochMilli(log.timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
    }

    ThemedModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconeDaAcao(acao = log.acao, tamanho = 48.dp, tamanhoIcone = 24.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(log.acao.rotuloRes()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = log.entidade,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    LinhaDetalhe(stringResource(R.string.audit_descricao), log.descricaoMostrada())
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LinhaDetalhe(stringResource(R.string.audit_data_hora), logDateTime.format(dateTimeFormatter))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LinhaDetalhe(stringResource(R.string.audit_id_registro), "#${log.entidadeId}")
                }
            }

            if (log.dadosAnteriores != null || log.dadosNovos != null) {
                Spacer(modifier = Modifier.height(16.dp))
                DiffSection(anterior = log.dadosAnteriores, novo = log.dadosNovos)
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.btn_fechar))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** Linha rótulo (esquerda) / valor (direita). */
@Composable
private fun LinhaDetalhe(rotulo: String, valor: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Diff neutro: blocos em fonte monoespaçada; só o sinal − (erro) e + (acento secundário) carregam cor. */
@Composable
private fun DiffSection(anterior: String?, novo: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.audit_alteracoes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (anterior != null) {
            BlocoDiff(sinal = "−", sinalCor = MaterialTheme.colorScheme.error, texto = anterior)
        }
        if (anterior != null && novo != null) {
            Icon(
                imageVector = IconesApp.SetaBaixo,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.CenterHorizontally)
            )
        }
        if (novo != null) {
            BlocoDiff(sinal = "+", sinalCor = acentoSecundario(), texto = novo)
        }
    }
}

@Composable
private fun BlocoDiff(sinal: String, sinalCor: Color, texto: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "$sinal  ",
                color = sinalCor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = texto,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
