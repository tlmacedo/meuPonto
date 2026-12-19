package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Seção recolhível de formulário (padrão único do app; antes Editar Emprego e Editar Versão tinham cada uma a sua).
 *
 * Segue o DESIGN.md: ícone Phosphor ([IconesApp]) em `acentoSecundario()` (Pergaminho no Escuro 1), sem verde
 * decorativo (regra 60/30/10); seta neutra de 20dp; com a seção fechada mostra o [subtitulo] como resumo. O botão
 * de salvar da seção aparece só aberta e com mudanças ([mostrarSalvar]).
 */
@Composable
fun SecaoFormulario(
    titulo: String,
    icone: ImageVector,
    expandida: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    mostrarSalvar: Boolean = false,
    onSalvar: () -> Unit = {},
    salvando: Boolean = false,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onAlternar),
            ) {
                Icon(icone, contentDescription = null, tint = acentoSecundario(), modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!expandida && !subtitulo.isNullOrBlank()) {
                        Text(
                            text = subtitulo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (mostrarSalvar && expandida) {
                    IconButton(onClick = onSalvar, enabled = !salvando) {
                        if (salvando) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            // Salvar é ação da seção: usa o primário (controle), como o DESIGN.md permite.
                            Icon(IconesApp.Salvar, contentDescription = "Salvar seção", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Icon(
                    imageVector = if (expandida) IconesApp.Recolher else IconesApp.Expandir,
                    contentDescription = if (expandida) "Recolher" else "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedVisibility(
                visible = expandida,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    conteudo()
                }
            }
        }
    }
}
