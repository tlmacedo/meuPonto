package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Seção "Restaurar ou importar": pacote .zip de qualquer pasta e planilha do Ponto Fácil. */
@Composable
internal fun RestaurarImportarConteudo(
    importando: Boolean,
    onRestaurarDeArquivo: () -> Unit,
    onImportarPontoFacil: () -> Unit,
) {
    Column {
        LinhaAcaoBackup(
            titulo = stringResource(R.string.backup_restaurar_de_um_arquivo),
            descricao = stringResource(R.string.backup_escolha_um_arquivo_zip_de),
            icone = IconesApp.Restaurar,
            ocupado = importando,
            onClick = onRestaurarDeArquivo,
        )
        DivisorBackup()
        LinhaAcaoBackup(
            titulo = stringResource(R.string.backup_importar_do_ponto_facil),
            descricao = stringResource(R.string.backup_importe_pontos_e_ausencias_de),
            icone = IconesApp.ImportarArquivo,
            onClick = onImportarPontoFacil,
        )
    }
}

@Composable
private fun LinhaAcaoBackup(
    titulo: String,
    descricao: String,
    icone: ImageVector,
    onClick: () -> Unit,
    ocupado: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = !ocupado, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (ocupado) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Seção "Manutenção": quantos meses manter e a limpeza dos registros antigos (confirmada em diálogo). */
@Composable
internal fun ManutencaoConteudo(
    meses: Int,
    onAlterarMeses: (Int) -> Unit,
    onLimpar: () -> Unit,
) {
    val rotulo: @Composable (Modifier) -> Unit = { modificador ->
        Text(stringResource(R.string.backup_manter_ultimos), style = MaterialTheme.typography.bodyLarge, modifier = modificador)
    }
    val passo: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoPasso("−", stringResource(R.string.backup_diminuir_meses), habilitado = meses > 1) { onAlterarMeses(meses - 1) }
            Text(stringResource(R.string.backup_meses, meses), style = MaterialTheme.typography.bodyLarge)
            BotaoPasso("+", stringResource(R.string.backup_aumentar_meses)) { onAlterarMeses(meses + 1) }
        }
    }
    Column {
        val margem = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        if (LocalAdaptiveInfo.current.isLargeFont) {
            Column(modifier = margem, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rotulo(Modifier)
                passo()
            }
        } else {
            Row(modifier = margem, verticalAlignment = Alignment.CenterVertically) {
                rotulo(Modifier.weight(1f))
                passo()
            }
        }
        DivisorBackup()
        BlocoBackup {
            BotaoContornadoBackup(
                texto = stringResource(R.string.backup_limpar_dados_antigos_2),
                onClick = onLimpar,
                icone = IconesApp.LimparTudo,
                destrutivo = true,
            )
            Text(
                text = stringResource(R.string.backup_apaga_registros_de_ponto_anteriores),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BotaoPasso(sinal: String, descricao: String, habilitado: Boolean = true, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = habilitado,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(48.dp).semantics { contentDescription = descricao },
    ) {
        Text(sinal, style = MaterialTheme.typography.titleMedium)
    }
}
