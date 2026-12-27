package br.com.tlmacedo.meuponto.presentation.screen.settings.design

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.IconeEmCirculo
import br.com.tlmacedo.meuponto.presentation.components.SubitensComLinhaGuia
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Cartão neutro único da tela (mesmo padrão do CartaoDoAno): superfície elevada com borda fina. */
@Composable
internal fun CartaoNeutroPrivacidade(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
        content = conteudo,
    )
}

/**
 * Seção recolhível dentro do cartão: cabeçalho com ícone da seção, título, [resumo] (só quando fechada) e seta.
 * O ícone fica na seção porque as linhas de switch não têm ícone próprio.
 *
 * Aberta, os filhos usam [SubitensComLinhaGuia], o mesmo recuo e linha guia de `SecaoFormulario`. Cada filho deve
 * aplicar o próprio padding horizontal de 16dp (o do cabeçalho) para o texto alinhar ao título. As divisórias
 * dos filhos começam no recuo; a que fica sob o cabeçalho vai de ponta a ponta.
 */
@Composable
internal fun SecaoRecolhivelPrivacidade(
    titulo: String,
    icone: ImageVector,
    resumo: String,
    expandido: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit,
) {
    val estado = stringResource(if (expandido) R.string.config_expandido else R.string.config_recolhido)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAlternar)
                .semantics { stateDescription = estado }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (!expandido) {
                    Text(
                        text = resumo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        if (expandido) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SubitensComLinhaGuia(margemDoCabecalho = 16.dp, folga = 6.dp) { conteudo() }
        }
    }
}

/** Linha de ação do cartão (exportar/excluir): ícone em círculo neutro, título e descrição. [destrutiva] usa cor de erro só no texto e no ícone. */
@Composable
internal fun LinhaAcaoPrivacidade(
    titulo: String,
    descricao: String,
    icone: ImageVector,
    ocupado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destrutiva: Boolean = false,
) {
    val cor = if (destrutiva) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = !ocupado, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (ocupado) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = cor, strokeWidth = 2.dp)
        } else {
            IconeEmCirculo(icone = icone, cor = cor)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = cor)
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall,
                color = if (destrutiva) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Linha informativa neutra (dica de segurança), sem emoji e sem cor de destaque. */
@Composable
internal fun DicaSegurancaPrivacidade(modifier: Modifier = Modifier) {
    CartaoNeutroPrivacidade(modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(
                imageVector = IconesApp.Informacao,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.config_dica_de_seguranca),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.config_seus_dados_ficam_salvos_no_seu),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
