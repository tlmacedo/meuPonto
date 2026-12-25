package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.formatarTamanho

/** Seção "Dados no aparelho": as estatísticas do banco local em linhas rótulo/valor. */
@Composable
internal fun DadosNoAparelhoConteudo(uiState: BackupUiState) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp))
        }
        return
    }
    val linhas = listOf(
        stringResource(R.string.backup_empregos) to uiState.totalEmpregos.toString(),
        stringResource(R.string.backup_registros) to uiState.totalPontos.toString(),
        stringResource(R.string.backup_feriados) to uiState.totalFeriados.toString(),
        stringResource(R.string.backup_banco_de_dados) to uiState.tamanhoBanco,
        stringResource(R.string.backup_imagens) to uiState.tamanhoImagens,
        stringResource(R.string.backup_total) to uiState.tamanhoEstimado,
    )
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        linhas.forEach { (rotulo, valor) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = rotulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(text = valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun BackupStatsReaisSection(
    detalhes: BackupArquivoDetalhes
) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.backup_conteudo_real_do_pacote),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            BackupMetricRow(
                metrics = listOf(
                    stringResource(R.string.backup_empregos) to detalhes.empregos.toString(),
                    stringResource(R.string.backup_registros) to detalhes.registros.toString(),
                    stringResource(R.string.backup_feriados) to detalhes.feriados.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    stringResource(R.string.backup_ausencias) to detalhes.ausencias.toString(),
                    stringResource(R.string.backup_fotos) to detalhes.fotosComprovantes.toString(),
                    stringResource(R.string.backup_marcadores) to detalhes.marcadores.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    stringResource(R.string.backup_banco_db) to detalhes.tamanhoBanco.formatarTamanho(),
                    stringResource(R.string.backup_comprovantes) to detalhes.tamanhoComprovantes.formatarTamanho(),
                    stringResource(R.string.backup_logos) to detalhes.tamanhoLogos.formatarTamanho()
                )
            )

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            BackupDetalheItem(
                titulo = stringResource(R.string.backup_manifesto),
                valor = if (detalhes.manifestoOk) stringResource(R.string.backup_encontrado) else stringResource(R.string.backup_ausente)
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_banco_sqlite),
                valor = if (detalhes.bancoOk) stringResource(R.string.backup_encontrado_e_legivel) else stringResource(R.string.backup_nao_validado)
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_entradas_no_zip),
                valor = detalhes.entradasZip.toString()
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_comprovantes_no_pacote),
                valor = "${pluralStringResource(R.plurals.backup_arquivos, formaPlural(detalhes.quantidadeComprovantes), detalhes.quantidadeComprovantes)} • ${detalhes.tamanhoComprovantes.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_logos_no_pacote),
                valor = "${pluralStringResource(R.plurals.backup_arquivos, formaPlural(detalhes.quantidadeLogos), detalhes.quantidadeLogos)} • ${detalhes.tamanhoLogos.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_chamados_no_pacote),
                valor = "${pluralStringResource(R.plurals.backup_arquivos, formaPlural(detalhes.quantidadeChamados), detalhes.quantidadeChamados)} • ${detalhes.tamanhoChamados.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_preferencias_datastore),
                valor = pluralStringResource(R.plurals.backup_arquivos, formaPlural(detalhes.quantidadeDatastore), detalhes.quantidadeDatastore)
            )
            BackupDetalheItem(
                titulo = stringResource(R.string.backup_tabelas_lidas),
                valor = detalhes.tabelasLidas.toString()
            )
        }
    }
}

@Composable
internal fun BackupMetricRow(
    metrics: List<Pair<String, String>>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        metrics.forEach { (label, value) ->
            ThemedOutlinedSurface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun BackupDetalheItem(
    titulo: String,
    valor: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
