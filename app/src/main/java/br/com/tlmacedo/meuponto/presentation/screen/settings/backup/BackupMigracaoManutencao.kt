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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
            titulo = "Restaurar de um arquivo",
            descricao = "Escolha um arquivo .zip de backup em qualquer pasta do aparelho, sem precisar conceder " +
                "acesso a uma pasta inteira. Nome esperado: meuponto_back_yyyymmdd_hhmmss.zip",
            icone = IconesApp.Restaurar,
            ocupado = importando,
            onClick = onRestaurarDeArquivo,
        )
        DivisorBackup()
        LinhaAcaoBackup(
            titulo = "Importar do Ponto Fácil",
            descricao = "Importe pontos e ausências de outro app (.xlsx) diretamente para o MeuPonto.",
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
        Text("Manter últimos", style = MaterialTheme.typography.bodyLarge, modifier = modificador)
    }
    val passo: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoPasso("−", "Diminuir meses", habilitado = meses > 1) { onAlterarMeses(meses - 1) }
            Text("$meses meses", style = MaterialTheme.typography.bodyLarge)
            BotaoPasso("+", "Aumentar meses") { onAlterarMeses(meses + 1) }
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
                texto = "Limpar dados antigos",
                onClick = onLimpar,
                icone = IconesApp.LimparTudo,
                destrutivo = true,
            )
            Text(
                text = "Apaga registros de ponto anteriores a esse período. Faça um backup antes.",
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
